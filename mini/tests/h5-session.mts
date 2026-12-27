import {testEmail, testPhone} from '../../shared/tests/fixtures.ts'
import {strict as assert} from 'node:assert'
import type {Page, Frame, Route, Locator, Request, Response} from 'playwright-core'
import {controls, whileSaving, type Controls} from './h5-browser.mts'
import type {workspace, Detail} from './h5-work.mts'

/**
 * 检查同源标签页换号后旧账号的草稿、确认框及延迟响应均失效。
 *
 * @param page - 已打开的浏览器页面
 * @param admin - 隔离管理员账号
 * @param password - 管理员登录口令
 * @param id - 临时测试账号
 * @param temp - 临时测试口令
 * @returns 跨标签页的会话隔离验证任务
 * @throws 旧请求被提交或旧账号内容覆盖当前会话时拒绝
 */
export async function verifySharedSession(page: Page, admin: string, password: string, id: string, temp: string): Promise<void> {
    const other: Page = await page.context().newPage()
    const old: Controls = controls(page)
    const next: Controls = controls(other)
    const mine: string = new URL('/#/pages/mine/index', page.url()).href
    async function openOther(): Promise<void> {
        await other.goto('about:blank')
        await other.goto(mine)
        await next.show('.mine-container').waitFor()
        assert.equal(await next.show('.profile-info .user-name').innerText(), admin)
    }
    async function switchAccount(): Promise<void> {
        await next.logout()
        await next.login(id, temp)
        await next.tab('我的')
        await next.show('.mine-container').waitFor()
    }
    async function checkCurrent(): Promise<void> {
        await other.reload()
        assert.equal(await next.show('.profile-info .user-name').innerText(), id)
        const current: Response = await next.response('/system/user/profile/detail', (): Promise<void> => next.click('.profile-info'))
        assert.equal((await current.json()).data.user.userName, id)
        await next.back()
        await next.logout()
        await page.goto('about:blank')
        await page.goto(new URL('/#/pages/login', mine).href)
        await old.field('username').waitFor()
    }
    try {
        await old.login(admin, password)
        await old.tab('我的')
        await old.text('应用设置').click()
        await old.click('.logout')
        await old.show('.confirm-buttons').waitFor()
        await openOther()
        await switchAccount()
        let logoutRequests: number = 0
        page.on('request', (req: Request): void => {
            if (req.url().endsWith('/logout')) logoutRequests++
        })
        if (await old.show('.confirm-buttons').isVisible()) {
            await Promise.all([page.waitForEvent('framenavigated', (frame: Frame): boolean => frame === page.mainFrame()), old.confirm()])
        }
        assert.equal(logoutRequests, 0, '旧窗口的退出确认不能注销新账号')
        await checkCurrent()
        console.log('同一浏览器换账号，旧标签页退出确认失效')

        await old.login(admin, password)
        await old.tab('我的')
        await old.response('/system/user/profile/detail', (): Promise<void> => old.text('编辑资料').click())
        await old.fill('nickName', '草稿' + id)
        await old.fill('phonenumber', testPhone())
        await old.fill('email', testEmail(id))
        await openOther()
        await switchAccount()
        let submissions: number = 0
        // 若发生回归，只记录误发，不允许草稿真正落入其他账号。
        await page.route('**/qa-api/system/user/profile/edit', (route: Route): Promise<void> => {
            submissions++
            return route.fulfill({json: {code: 500, msg: '测试拦截旧草稿'}})
        })
        if (await old.show('.mobile-panel .primary').isVisible()) {
            const outcome: Promise<Request | Frame> = Promise.race([
                page.waitForRequest((r: Request): boolean => r.url().endsWith('/system/user/profile/edit')),
                page.waitForEvent('framenavigated', (frame: Frame): boolean => frame === page.mainFrame())
            ])
            await old.click('.mobile-panel .primary')
            await outcome
        }
        assert.equal(submissions, 0, '不能使用新账号提交旧草稿')
        await checkCurrent()
        console.log('同一浏览器换账号，旧资料未发出提交请求，新会话仍可用')

        await old.login(admin, password)
        await openOther()
        const ready: PromiseWithResolvers<string> = Promise.withResolvers<string>()
        const release: PromiseWithResolvers<void> = Promise.withResolvers<void>()
        await page.route('**/qa-api/getInfo', async (route: Route): Promise<void> => {
            const info: import('playwright-core').APIResponse = await route.fetch()
            // 旧回包触发重载后 Chrome 会回收响应体。交付前核对其真实归属。
            ready.resolve((await info.json()).data.user.userName)
            await release.promise
            await route.fulfill({response: info})
        }, {times: 1})
        try {
            await Promise.all([page.waitForRequest((req: Request): boolean => req.url().endsWith('/getInfo')), old.tab('工作台')])
            assert.equal(await ready.promise, admin)
            await switchAccount()
            const delivered: Promise<Response> = page.waitForResponse((res: Response): boolean => res.url().endsWith('/getInfo'))
            const refreshed: Promise<Frame> = page.waitForEvent('framenavigated', (frame: Frame): boolean => frame === page.mainFrame())
            release.resolve()
            assert((await delivered).ok())
            await refreshed
            await old.show('.work-entry').waitFor()
            await old.tab('我的')
            assert.equal(await old.show('.profile-info .user-name').innerText(), id)
            await checkCurrent()
            console.log('旧账号的真实用户信息迟到，新账号两页身份和刷新缓存一致')
        } finally {
            release.resolve()
        }
    } finally {
        await other.close()
    }
}

/** 仅在独立浏览器中改变资源号和后端版本号，岗位的写入与读回走真实接口。 */
export async function verifyVersion(page: Page, work: ReturnType<typeof workspace>): Promise<void> {
    const {response, show, text, fill, click, loaded}: Controls = controls(page)
    const server: string = '/system/version'
    const trigger: () => Promise<boolean> = (): Promise<boolean> => page.evaluate((): boolean => window.dispatchEvent(new Event('online')))
    const prompt: Locator = text('重新加载')
    await work.open('post')
    await work.add('post')
    const list: string = new URL(page.url()).hash
    const original: Response = await response('/system/post/detail', (): Promise<void> => work.action('修改'))
    const row: {postId: string; version: number} = (await original.json()).data
    await fill('postSort', '8')
    await page.route('**/version.json?*', (route: Route): Promise<void> => route.fulfill({json: {version: 'local-update'}}))
    const edit: string = '/system/post/edit'
    let submissions: number = 0
    page.on('request', (req: Request): void => { if (req.url().endsWith(edit)) submissions++ })
    await whileSaving(page, edit, (): Promise<Response> => response(edit, (): Promise<void> => click('.actions .primary')), async (): Promise<void> => {
        const [check]: [Response, Response] = await Promise.all([
            response(server, trigger),
            page.waitForResponse((res: Response): boolean => res.url().includes('/version.json?'))
        ])
        assert(!check.request().headers().authorization)
        await page.evaluate((): Promise<void> => new Promise<void>((done: () => void): number =>
            requestAnimationFrame((): number => requestAnimationFrame((): void => done()))))
        assert(!await prompt.isVisible(), '写入未结束不能提示刷新')
    })
    await text('更新资源').waitFor()
    await page.waitForURL((url: URL): boolean => url.hash === list)
    await page.unroute('**/version.json?*')
    const [after]: [Response, Response] = await Promise.all([
        response('/system/post/list', (): Promise<void> => prompt.click()),
        page.waitForResponse((res: Response): boolean => res.url().endsWith(server))
    ])
    assert(after.request().headers().authorization === original.request().headers().authorization)
    assert(new URL(page.url()).searchParams.has('_reload'))
    assert.equal(new URL(page.url()).hash, list)
    await loaded()
    await work.search('post')
    const {row: updated}: Detail = await work.detail('post')
    assert.equal(updated.postId, row.postId)
    assert.equal(updated.version, row.version + 1)
    assert.equal(updated.postSort, 8)
    assert.equal(submissions, 1)
    await work.remove('post')
    await show('.work-entry').waitFor()
    console.log('资源更新等待编辑成功、保留登录和列表地址、只保存一次')

    await page.route('**/qa-api/system/version', (route: Route): Promise<void> => route.fulfill({
        json: {code: 200, data: {serverVersion: 'local-server-update'}}
    }), {times: 1})
    await response(server, trigger)
    await text('强制更新').waitFor()
    const path: string = new URL(page.url()).hash
    const [current]: [Response, Page] = await Promise.all([response('/getInfo', (): Promise<void> => prompt.click()), page.waitForEvent('load')])
    await show('.work-entry').waitFor()
    assert.equal(new URL(page.url()).hash, path)
    assert(current.request().headers().authorization === original.request().headers().authorization)
    console.log('后端更新后重新加载工作台，登录仍有效')
}
