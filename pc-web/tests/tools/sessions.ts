/** 在隔离实例创建一次性用户，使用独立浏览器会话核验强退、解锁、缓存清理。
 *  全库清理会使当前 Redis DB 中的会话失效，独占测试库可设置 RUOYI_CLEAR_REDIS=isolated。
 */
import type {Page, Locator, Route, Response} from 'playwright-core'
import type {JsonRow, JsonResult} from '../system/support.ts'
import {strict as assert} from 'node:assert'
import {run, tag, hasRoute, api, login, generatedPassword, action, Resource, accept, closeModal, field, findRow, confirmBox} from '../system/support.ts'

async function sessions(page: Page): Promise<void> {
  const account: string = tag+'user'
  const password: string = generatedPassword()
  const users: Resource = new Resource(page, 'user')
  await users.open()
  await users.search('用户名称', account)
  await users.add()
  await users.fill({'用户名称':account, '用户昵称':tag, '用户密码':password})
  await field(users.dialog, '归属部门').locator('.el-select__wrapper').click()
  await page.locator('.el-select-dropdown:visible .el-tree-node__content').first().click()
  await users.submit('add')
  const visitor: Page = await page.context().browser()!.newPage({locale:'zh-CN'})
  try {
    await login(visitor, account, password)
    const main: Locator = page.locator('main')
    const list: string = '/monitor/online/list'
    await api(page, list, (): Promise<Response | null> => page.goto(new URL('/monitor/online',page.url()).href))
    await main.getByPlaceholder('请输入登录名称').fill(account)
    type OnlineUser = {userName: string, ipaddr: string, tokenId: string}
    const matched: JsonResult<OnlineUser[]> = await api<OnlineUser[]>(page, list, (): Promise<void> => action(main, 'search').first().click())
    assert.equal(matched.total, 1)
    const online: OnlineUser = matched.data[0]
    assert.equal(online.userName, account)
    await main.getByPlaceholder('请输入登录地址').fill(online.ipaddr)
    await action(main,'filter').click()
    await api(page,list,(): Promise<void>=>main.getByPlaceholder('请输入登录名称').press('Enter'))
    const row: Locator = findRow(main, account)
    await action(row,'detail').click()
    await page.getByText('在线用户详情',{exact:true}).waitFor()
    await closeModal(page)
    await action(row,'logout').click()
    await confirmBox(page).getByText('取消',{exact:true}).click()
    await confirmBox(page).waitFor({state:'hidden'})
    await action(row,'logout').click()
    const after: JsonResult = await api(page,list,(): Promise<JsonResult>=>api(page,'/monitor/online/remove',(): Promise<void>=>accept(page),{
      inspect: (body: JsonRow): void => assert(body.tokenId === online.tokenId)
    }))
    assert.equal(after.total,0)
    await row.waitFor({state:'hidden'})
    await page.getByText('强退成功',{exact:true}).waitFor()
    await api(page,list,(): Promise<void>=>action(main,'reset').click())
    const response: JsonResult = await api(visitor, '/getInfo', (): Promise<Response | null> => visitor.reload(), {fail:true})
    assert.equal(response.code,401)
    await visitor.waitForURL('**/login**')
    console.log('强退使目标会话失效，管理员仍可操作')
    if (hasRoute('/system/log/logininfor')) {
      const logList: string = '/monitor/logininfor/list'
      await api(page,logList,(): Promise<Response | null>=>page.goto(new URL('/system/log/logininfor',page.url()).href))
      await main.getByPlaceholder('请输入用户名称').fill(account)
      await api(page,logList,(): Promise<void>=>action(main,'search').first().click())
      await action(findRow(main,account),'unlock').click()
      await api(page,'/monitor/logininfor/unlock',(): Promise<void>=>accept(page),{inspect:(body: JsonRow): void=>assert.equal(body.userName,account)})
      await login(visitor,account,password)
      console.log('解锁后可重新登录')
    }
  } finally {
    await visitor.close()
    await users.open()
    await users.search('用户名称',account)
    await users.remove(account)
  }
}

async function cache(page: Page): Promise<void> {
  if (hasRoute('/system/config')) {
    const config: Resource = new Resource(page, 'config')
    await config.open()
    await api(page, config.root+'/refreshCache', (): Promise<void> => config.bar('refresh').click())
  }
  const panel: Locator = page.locator('.cache-panel')
  const tab: (name: string) => Locator = (name: string): Locator => panel.getByRole('tab',{name,exact:true})
  const details: Locator = panel.locator('.el-form input, .el-form textarea')
  const verifyEmpty: () => Promise<void> = async (): Promise<void> => {
    await tab('缓存内容').click()
    assert(await details.evaluateAll((form: (HTMLElement | SVGElement)[]): boolean=>form.every((el: HTMLElement | SVGElement): boolean =>
        (el instanceof HTMLInputElement || el instanceof HTMLTextAreaElement) && !el.value)))
  }
  const names: string = '/monitor/cache/getNames'
  const keys: string = '/monitor/cache/getKeys'
  await api(page,names,(): Promise<Response | null>=>page.goto(new URL('/monitor/cacheList',page.url()).href))
  await api(page,names,(): Promise<void>=>action(panel,'refresh').click())
  const group: Locator = findRow(panel,'配置信息')
  const prefix: string = 'sys_config:'
  await page.route('**'+keys,(route: Route): Promise<void>=>route.abort('failed'),{times:1})
  await group.click()
  const error: Locator = panel.locator('.table-error:visible')
  await error.getByText('加载失败',{exact:true}).waitFor()
  await api(page,keys,(): Promise<void>=>action(error,'refresh').click())
  await tab('缓存列表').click()
  const groupLink: Locator = group.getByRole('button',{name:prefix.slice(0,-1),exact:true})
  await groupLink.waitFor({timeout:5000})
  await api(page,keys,(): Promise<void>=>groupLink.press('Enter'))
  const current: JsonResult<string[]> = await api<string[]>(page,keys,(): Promise<void>=>action(panel,'refresh').click())
  const key: string | undefined = current.data.find((value: string): boolean=>value.startsWith(prefix+'sys.index.'))
  assert(key, '需要预置系统界面参数缓存')
  const row: Locator = findRow(panel, key.slice(prefix.length))
  const getValue: string = '/monitor/cache/getValue'
  await page.route('**'+getValue,(route: Route): Promise<void>=>route.abort('failed'),{times:1})
  await row.click()
  await page.getByText('后端接口连接异常',{exact:true}).last().waitFor()

  // 切出键名列表后，之前发出的慢请求不得重新打开内容页。
  const release: PromiseWithResolvers<void> = Promise.withResolvers<void>()
  await page.route('**'+getValue,async (route: Route): Promise<void>=>{
    await release.promise
    await route.continue()
  },{times:1})
  await Promise.all([page.waitForRequest('**'+getValue),row.click()])
  await tab('缓存列表').click()
  await tab('键名列表').click()
  await api(page,getValue,async(): Promise<void>=>release.resolve())
  await page.evaluate((): Promise<number> => new Promise<number>((resolve: (value: number) => void): number=>requestAnimationFrame((): number=>requestAnimationFrame(resolve))))
  assert.equal(await tab('键名列表').getAttribute('aria-selected'),'true','晚返回的缓存内容不能强制切换页签')
  const keyLink: Locator = row.getByRole('button',{name:key.slice(prefix.length),exact:true})
  await keyLink.waitFor({timeout:5000})
  const value: JsonResult<{cacheKey: string, cacheValue: string}> = await api<{cacheKey: string, cacheValue: string}>(page,getValue,(): Promise<void>=>keyLink.press('Space'))
  assert.equal(value.data.cacheKey,key.slice(prefix.length))
  assert.equal(await details.last().inputValue(), value.data.cacheValue)
  await tab('键名列表').click()
  await action(row,'clear').click()
  await confirmBox(page).getByText('取消',{exact:true}).click()
  await confirmBox(page).waitFor({state:'hidden'})
  await action(row,'clear').click()
  const remaining: JsonResult<string[]> = await api<string[]>(page,keys,(): Promise<JsonResult>=>api(page,'/monitor/cache/clearCacheKey',(): Promise<void>=>accept(page),{
    inspect:(body: JsonRow): void=>assert.equal(body.cacheKey,key)
  }))
  assert(!remaining.data.includes(key))
  await verifyEmpty()
  await tab('缓存列表').click()
  await action(group,'clear').click()
  await api(page,keys,(): Promise<JsonResult>=>api(page,'/monitor/cache/clearCacheName',(): Promise<void>=>accept(page),{
    inspect:(body: JsonRow): void=>assert.equal(body.cacheName,prefix)
  }))
  const empty: JsonResult<string[]>=await api(page,keys,(): Promise<void>=>group.click())
  assert.equal(empty.data.length,0)
  await verifyEmpty()
  console.log('缓存名称、键、内容、刷新、单键与整组清理通过')
  await action(panel,'clear').click()
  await confirmBox(page).getByText('取消',{exact:true}).click()
  await confirmBox(page).waitFor({state:'hidden'})
  if (process.env.RUOYI_CLEAR_REDIS === 'isolated') {
    await action(panel,'clear').click()
    await api(page,'/monitor/cache/clearCacheAll',(): Promise<void>=>accept(page))
    const response: JsonResult = await api(page,'/getInfo',(): Promise<Response | null>=>page.reload(),{fail:true})
    assert.equal(response.code,401)
    await login(page)
    console.log('清空本测试库后会话失效，可重新登录')
  }
}

await run(async (page: Page): Promise<void>=>{
  if(hasRoute('/monitor/online') && hasRoute('/system/user')) await sessions(page)
  if(hasRoute('/monitor/cacheList')) await cache(page)
})
