/**
 * 在隔离浏览器临时补全关闭的菜单，不修改菜单表。监控重试读取真实隔离服务，
 * 注册结果、验证码与嵌入目标仅在当前页模拟，不开放注册或外部服务。
 * 生产构建应排除表单构建器。仅测试包显式包含此组件时设置 RUOYI_TEST_BUILDER=isolated。
 */
import {strict as assert} from 'node:assert'
import {readFile} from 'node:fs/promises'
import type {APIResponse, Download, Locator, Page, Response, Route} from 'playwright-core'
import {accept, action, api, checkPasswordNotice, generatedPassword, modal, run, tag, type JsonResult, type MenuRoute} from '../system/support.ts'

const entries: readonly (readonly [string, string, string])[] = [
  ['/monitor', 'server', '服务监控'], ['/monitor', 'cache', '缓存监控'], ['/monitor', 'druid', '数据监控'],
  ['/tool', 'swagger', '系统接口'], ['/tool', 'build', '表单构建']
]

/**
 * 将待检查页面加入本浏览器的菜单数据。
 *
 * @param route - 该浏览器的菜单请求
 */
async function injectMenu(route: Route): Promise<void> {
  const response: APIResponse<JsonResult<MenuRoute[]>> = await route.fetch()
  const json: JsonResult<MenuRoute[]> = await response.json()
  for (const [group, path, title] of entries) {
    const children: MenuRoute[] | undefined = json.data.find((item: MenuRoute): boolean => item.path === group)?.children
    assert(children)
    if (children.some((child: MenuRoute): boolean => child.path === path)) continue
    const child: MenuRoute & {name: string, component: string, meta: {title: string}} = {
      path, name: 'Test' + path, component: group.slice(1) + '/' + path + '/index', meta: {title}
    }
    children.push(child)
  }
  await route.fulfill({response, json})
}

/**
 * 仅模拟当前标签页身份响应中的密码提醒标志，不修改真实账号或服务器密码策略。
 *
 * @param page - 已登录的管理端
 */
async function reminders(page: Page): Promise<void> {
  type Policy = {isDefaultModifyPwd: boolean, isPasswordExpired: boolean}
  for (const initial of [true, false]) {
    await page.route('**/getInfo', async (route: Route): Promise<void> => {
      const response: APIResponse<JsonResult<Policy>> = await route.fetch()
      const json: JsonResult<Policy> = await response.json()
      json.data.isDefaultModifyPwd = initial
      json.data.isPasswordExpired = !initial
      await route.fulfill({response, json})
    }, {times: 1})
    const enter: () => Promise<Response | null> = (): Promise<Response | null> => page.goto(new URL('/index', page.url()).href)
    if (initial) {
      await checkPasswordNotice(page, enter)
      assert.equal(new URL(page.url()).pathname, '/index')
    } else {
      await enter()
      await page.getByRole('dialog', {name: '安全提示'}).getByText('密码已过期').waitFor()
      await accept(page)
      await page.getByPlaceholder('请输入旧密码').waitFor()
      assert.equal(new URL(page.url()).pathname, '/user/profile/resetPwd')
    }
  }
  console.log('模拟初始密码提示取消和过期密码转修改页通过')
}

/**
 * 权限拒绝后允许恢复，切换页签校验真实表格或图表已渲染。
 *
 * @param page - 已登录的管理端
 */
async function monitor(page: Page): Promise<void> {
  const area: Locator = page.locator('main')
  for (const path of ['/monitor/server', '/monitor/cache']) {
    const endpoint: string = '**/*-api' + path
    await page.route(endpoint, (route: Route): Promise<void> => route.fulfill({json: {code: 403, msg: '隔离权限模拟'}}), {times: 1})
    await api(page, path, (): Promise<Response | null> => page.goto(new URL(path, page.url()).href), {fail: true})
    await area.getByText('暂无权限', {exact: true}).waitFor()
    await api(page, path, (): Promise<void> => action(area, 'refresh').click())
    const tabs: Locator = area.getByRole('tab')
    await tabs.first().waitFor()
    assert.equal(await tabs.count(), path.endsWith('/cache') ? 3 : 5)
    for (const entry of await tabs.all()) {
      await entry.click()
      await area.locator('[role=tabpanel]:visible').locator('.el-table-v2__row:visible, canvas:visible').first().waitFor()
    }
    console.log(path, '临时菜单、权限拒绝后重试及监控页签通过')
  }
}

/**
 * 校验 iframe 的同服务地址和具名加载状态，使用本地替身响应。
 *
 * @param page - 已登录的管理端
 */
async function frames(page: Page): Promise<void> {
  for (const [path, src, title] of [
    ['/monitor/druid', '/druid/login.html', '数据源监控'], ['/tool/swagger', '/swagger-ui/index.html', '系统接口']
  ]) {
    await page.route('**' + src, (route: Route): Promise<void> => route.fulfill({contentType: 'text/html', body: '<main>isolated</main>'}), {times: 1})
    await page.goto(new URL(path, page.url()).href)
    const frame: Locator = page.locator('.embedded-page iframe[title="' + title + '"]')
    await frame.contentFrame().getByText('isolated').waitFor()
    const target: URL = new URL((await frame.getAttribute('src'))!, page.url())
    assert.equal(target.origin, new URL(page.url()).origin)
    assert(target.pathname.endsWith(src))
    await page.locator('.embedded-page .el-loading-mask').waitFor({state: 'hidden'})
  }
  console.log('Druid 和 Swagger 的地址、标题与模拟页加载完成通过')
}

/**
 * 新增输入框，配置超长标识，核对下载的代码完整保留默认值。
 *
 * @param page - 已登录的管理端
 */
async function builder(page: Page): Promise<void> {
  await page.goto(new URL('/tool/build', page.url()).href)
  const editor: Locator = page.locator('.form-builder')
  if (process.env.RUOYI_TEST_BUILDER !== 'isolated') {
    await page.locator('.error-page').getByText('返回首页').waitFor()
    assert.equal(await editor.count(), 0)
    console.log('生产构建仍排除表单构建器，即使临时补菜单也不可打开')
    return
  }
  const canvas: Locator = editor.locator('.drawing-board')
  await canvas.waitFor()
  await action(editor, 'clear').click()
  await accept(page)
  await editor.locator('.empty-info').waitFor()
  await editor.locator('.components-item').getByText('单行文本', {exact: true}).click()
  await canvas.locator('.drawing-item').waitFor()
  const properties: Locator = editor.getByRole('tab', {name: '组件属性', exact: true}).first()
  await properties.click()
  const initial: Locator = editor.getByPlaceholder('请输入默认值', {exact: true})
  const longId: string = '9223372036854775807'
  await initial.fill(longId)
  await initial.press('Tab')
  assert.equal(await initial.inputValue(), longId)
  await editor.getByRole('tab', {name: '表单属性', exact: true}).click()
  await editor.getByText('较小', {exact: true}).click()
  await editor.getByText('顶部对齐', {exact: true}).click()
  await editor.getByRole('tab', {name: 'Form Generator'}).click()
  assert.equal(await canvas.locator('input').first().inputValue(), longId)
  await action(editor, 'export').click()
  const dialog: Locator = modal(page)
  await dialog.getByPlaceholder('请输入文件名').fill(tag + '.vue')
  const [download]: [Download, void] = await Promise.all([
    page.waitForEvent('download'), dialog.getByRole('button', {name: /确\s*定/}).click()
  ])
  assert.equal(download.suggestedFilename(), tag + '.vue')
  const source: string = await readFile(await download.path(), 'utf8')
  assert(source.includes(longId) && source.includes('<el-input'))
  assert(source.includes('size="small"') && source.includes('label-position="top"'))
  await download.delete()
  console.log('表单构建清空、新增、默认值回显与文件导出通过')
}

/**
 * 全新未登录的浏览器上下文中验证注册配置失败重试及验证码刷新，避免真实注册。
 *
 * @param page - 用于获得当前隔离站点和浏览器
 */
async function register(page: Page): Promise<void> {
  const guest: Page = await page.context().browser()!.newPage()
  try {
    let issued: number = 0
    let submissions: number = 0
    await guest.route('**/captchaImage', (route: Route): Promise<void> => {
      issued++
      if (issued === 1) return route.abort('failed')
      const data: {captchaEnabled: boolean, uuid: string, img: string} = {
        captchaEnabled: true, uuid: 'image' + issued, img: 'R0lGODlhAQABAIAAAAAAAP///ywAAAAAAQABAAACAUwAOw=='
      }
      return route.fulfill({json: {code: 200, data}})
    })
    await guest.route('**/*-api/register', (route: Route): Promise<void> => {
      submissions++
      return route.fulfill({json: {code: 200}})
    })
    await guest.goto(new URL('/register', page.url()).href)
    const code: Locator = guest.getByPlaceholder('验证码', {exact: true})
    await guest.getByPlaceholder('账号', {exact: true}).fill(tag)
    await api(guest, '/captchaImage', (): Promise<void> => guest.getByText('重新加载验证码配置').click())
    await code.fill('old')
    await api(guest, '/captchaImage', (): Promise<void> => guest.getByRole('button', {name: '刷新验证码'}).click())
    assert.equal(await code.inputValue(), '')
    const password: string = generatedPassword()
    await guest.getByPlaceholder('密码', {exact: true}).fill(password)
    await guest.getByPlaceholder('确认密码', {exact: true}).fill(password)
    await code.fill('new')
    await api(guest, '/register', (): Promise<void> => code.press('Enter'), {
      inspect: (body: Record<string, unknown>): void => {
        assert.equal(body.username, tag)
        assert.equal(body.code, 'new')
        assert.equal(body.uuid, 'image3')
      }
    })
    await accept(guest)
    await guest.waitForURL('**/login')
    assert.equal(submissions, 1)
    console.log('模拟注册配置失败、验证码更新和提交后转登录通过')
  } finally {
    await guest.close()
  }
}

await run(async (page: Page): Promise<void> => {
  await page.route('**/getRouters', injectMenu)
  await register(page)
  await reminders(page)
  await frames(page)
  await monitor(page)
  await builder(page)
})
