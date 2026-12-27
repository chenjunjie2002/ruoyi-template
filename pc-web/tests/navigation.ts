/** 仅在隔离环境运行，配置见 system/support.ts。外链仅校验跳转目标。 */
import type {Page, Locator, Route, Response, APIResponse} from 'playwright-core'
import type {JsonResult, MenuRoute} from './system/support.ts'
import assert from 'node:assert/strict'
import {action, api, hasRoute, run} from './system/support.ts'

await run(async (page: Page): Promise<void> => {
  const origin: string = new URL(page.url()).origin
  const home: Locator = page.locator('.home')
  const tag: (path: string) => Locator = (path:string): Locator => page.locator('.tags-view-item[data-path="' + path + '"]')
  const menu: (path: string) => Locator = (path:string): Locator => home.locator('a[href="' + path + '"]')
  const hidden: {readonly state: 'hidden'} = {state: 'hidden'}
  const entries: Set<string> = new Set<string>()
  await home.waitFor()
  for (const pane of await home.getByRole('tab').all()) {
    await pane.click()
    const current: Locator = home.locator('[role=tabpanel]:visible')
    await current.waitFor()
    assert.ok((await current.innerText()).trim() || await current.locator('img').count())
    for (const link of await current.locator('.menu-entry').all()) {
      const target: string | null = await link.getAttribute('href')
      assert.ok(target)
      if (target.startsWith('http')) {
        assert(hasRoute(target), target)
        assert.equal(await link.getAttribute('target'), '_blank')
        assert.equal(await link.getAttribute('rel'), 'noopener')
      } else assert(hasRoute(new URL(target, origin).pathname), target)
      entries.add(target)
    }
  }
  console.log('首页各栏目及菜单', entries.size, [...entries].join(' '))
  await home.getByRole('tab', {name:'系统管理',exact:true}).click()
  const collapse: Locator = page.locator('#hamburger-container')
  await collapse.click()
  await page.locator('.app-wrapper.hideSidebar').waitFor()
  await collapse.click()
  await page.locator('.app-wrapper.openSidebar').waitFor()
  const full: Locator = page.locator('#screenfull')
  await full.click()
  await page.waitForFunction((): boolean => !!document.fullscreenElement)
  await full.click()
  await page.waitForFunction((): boolean => !document.fullscreenElement)
  console.log('侧栏收展、浏览器全屏通过')
  const post: string = '/system/post', role: string = '/system/role', dept: string = '/system/dept'
  if ([post,role,dept].every(hasRoute)) {
    const search: Locator = page.locator('.menu-search-dialog')
    const query: Locator = search.locator('.search-field input')
    await page.locator('#header-search .search-trigger').click()
    await query.fill('no-match-zzzz999999')
    await search.locator('.empty-state').waitFor()
    await search.locator('.empty-state button').click()
    await page.waitForFunction((): boolean | undefined => document.activeElement?.matches('.menu-search-dialog input'))
    assert.equal(await query.inputValue(), '')
    await page.keyboard.insertText('岗位管理')
    await search.locator('.search-item').first().waitFor()
    await query.press('ArrowDown')
    await query.press('ArrowUp')
    await query.press('ArrowDown')
    await api(page, post+'/list', (): Promise<void> => query.press('Enter'))
    await page.locator('#breadcrumb-container').getByText('岗位管理').waitFor()
    await search.waitFor(hidden)
    await page.keyboard.press('Control+k')
    await page.waitForFunction((): boolean | undefined => document.activeElement?.matches('.menu-search-dialog input'))
    await page.keyboard.type(role)
    await api(page, role+'/list', (): Promise<void> => search.locator('.search-item').filter({hasText:role}).first().click())
    await search.waitFor(hidden)
    await api(page, role+'/list', (): Promise<void> => page.getByLabel('刷新页面',{exact:true}).click())
    await page.waitForURL(origin+role)
    const visit: (path: string) => Promise<void> = async (path:string): Promise<void> => {
      await tag('/index').click()
      await home.getByRole('tab',{name:'系统管理',exact:true}).click()
      await menu(path).click()
      await page.waitForURL(origin+path)
      await tag(path).waitFor()
    }
    await visit(dept)
    const context: (path: string, label: string) => Promise<void> = async (path:string, label:string): Promise<void> => {
      await tag(path).click({button:'right'})
      await page.locator('.contextmenu:visible').getByText(label,{exact:true}).click()
    }
    const dropdown: (label: string) => Promise<void> = async (label:string): Promise<void> => {
      await page.getByLabel('页签操作').click()
      await page.locator('.tags-dropdown-menu:visible').getByText(label,{exact:true}).click()
    }
    await context(role,'关闭右侧')
    await tag(dept).waitFor(hidden)
    await page.waitForURL(origin+role)
    await dropdown('关闭左侧')
    await tag(post).waitFor(hidden)
    await visit(post)
    await page.setViewportSize({width:390,height:844})
    const left: Locator = page.getByLabel('向左切换')
    const right: Locator = page.getByLabel('向右切换')
    if (await left.isEnabled()) await left.click()
    await right.click()
    await left.click()
    await page.setViewportSize({width:1600,height:1040})
    await page.getByLabel('页签操作').click()
    const list: Locator = page.locator('.tags-dropdown-menu:visible')
    assert.equal(await list.getByText('关闭右侧').getAttribute('aria-disabled'),'true')
    assert.notEqual(await list.getByText('关闭左侧').getAttribute('aria-disabled'),'true')
    await page.keyboard.press('Escape')
    await list.waitFor(hidden)
    await dropdown('关闭其他')
    await tag(role).waitFor(hidden)
    await tag(post).waitFor()
    await dropdown('全屏显示')
    await page.locator('.fullscreen-mode').waitFor()
    await page.keyboard.press('Escape')
    await page.locator('.fullscreen-mode').waitFor(hidden)
    await visit(role)
    await tag(post).click({button:'middle'})
    await tag(post).waitFor(hidden)
    await context(role, '关闭当前')
    await page.waitForURL(origin+'/index')
    await visit(post)
    await visit(dept)
    await dropdown('全部关闭')
    await page.waitForURL(origin+'/index')
    await tag(dept).waitFor(hidden)
    assert.equal(await page.locator('.tags-view-item').count(),1)
    console.log('菜单搜索、快捷键、面包屑、刷新和页签操作通过')
  }
  if (hasRoute(post)) {
    for (const query of ['tab=1', '[]', '  ', '{"tab":"1"}']) {
      await page.route('**/getRouters', async (route: Route): Promise<void> => {
        const response: APIResponse<JsonResult<MenuRoute[]>> = await route.fetch()
        const json: JsonResult<MenuRoute[]> = await response.json()
        const system: MenuRoute | undefined = json.data.find((item: {path:string}): boolean => item.path === '/system')
        const entry: MenuRoute | undefined = system?.children?.find((item: {path:string}): boolean => item.path === 'post')
        assert(entry)
        entry.query = query
        await route.fulfill({response, json})
      }, {times: 1})
      await api(page, '/getRouters', (): Promise<Response | null> => page.goto(origin + '/index'))
      await home.getByRole('tab', {name:'系统管理', exact:true}).click()
      const target: string = query.startsWith('{') ? post + '?tab=1' : post
      await api(page, post + '/list', (): Promise<void> => menu(target).click())
      await page.waitForURL(origin + target)
    }
    console.log('异常菜单参数不阻断导航，合法参数保留通过')
  }
  await page.goto(origin+'/401?noGoBack=true')
  await action(page.locator('.error-page'),'back').click()
  await home.waitFor()
  await page.goto(origin+'/qa-not-a-route')
  await page.locator('.error-page').getByText('返回首页').click()
  await home.waitFor()
  console.log('无权限页和 404 返回首页通过')
})
