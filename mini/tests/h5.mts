/**
 * 仅供空白隔离库。Node 24、Chrome 和外置 playwright-core（可通过 NODE_PATH 提供）。
 * 可选 H5_TEST_WEBKIT 指向本机 Playwright WebKit 可执行文件，以同样的场景检查另一浏览器内核。
 * 在 mini 目录用 VITE_APP_BASE_API=/qa-api、UNI_OUTPUT_DIR=<临时目录> 构建
 * node node_modules/@dcloudio/vite-plugin-uni/bin/uni.js build -p h5 --mode production
 * 然后设置 H5_TEST_DIST、H5_TEST_API（回环地址）、H5_TEST_USER、H5_TEST_PASSWORD，
 * 执行 node tests/h5.mts。注册和验证码应维持关闭，管理员需要全部功能权限。
 */
import type {Route, Page, Response} from 'playwright-core'
import type {EditablePage} from '../src/utils/constant.ts'
import {strict as assert} from 'node:assert'
import {readFileSync} from 'node:fs'
import {generatedPassword, testId} from '../../shared/tests/fixtures.ts'
import {controls, launch, required, type Controls, type BrowserSession} from './h5-browser.mts'
import {verifyAccount, verifyPublic} from './h5-account.mts'
import {verifyFilters, verifyLayout, verifyLogs, verifyOperationLog} from './h5-lists.mts'
import {workspace, type Workspace} from './h5-work.mts'
import {verifyRegion, verifyCalendar} from './h5-region.mts'
import {verifyAccess, verifyLock, verifyRegister, verifyTools} from './h5-management.mts'
import {verifySharedSession, verifyVersion} from './h5-session.mts'

const user: string = required('H5_TEST_USER')
const password: string = required('H5_TEST_PASSWORD')
delete process.env.H5_TEST_PASSWORD
const id: string = testId()
const tempPassword: string = generatedPassword()
const app: BrowserSession = await launch()
const page: Page = await app.open()
const {login, tab, logout, show}: Controls = controls(page)
const selected: string[] = process.argv.slice(2)
const run: (key: string) => boolean = (key: string): boolean => !selected.length || selected.includes(key)

try {
    console.log('开始 H5 验证', id)
    if (run('public')) await verifyPublic(page)
    if (run('register')) await verifyRegister(page, tempPassword)
    if (run('login')) {
        const {fill, field, response, click}: Controls = controls(page)
        await page.route('**/qa-api/getInfo', (route: Route): Promise<void> => route.fulfill({
            json: {code: 500, msg: '测试登录后读取个人信息失败'}
        }), {times: 1})
        await fill('username', user)
        await fill('password', password)
        await response('/getInfo', (): Promise<Response> => response('/login', (): Promise<void> => click('.login-btn')), false)
        await show('.login-btn:not([disabled])').waitFor()
        await page.reload()
        await field('username').waitFor()
        console.log('登录后用户信息失败，刷新不保留未完成的会话')
    }
    await login(user, password)
    if (run('login')) {
        console.log('已登录刷新、已失效会话缓存和重新登录')
        await page.reload()
        await show('.home-page').waitFor()
        const snapshot: [string, string][] = await page.evaluate((): [string, string][] => Object.entries(localStorage))
        assert(snapshot.length > 0)
        await logout()
        await page.evaluate((pairs: [string, string][]): void => {
            for (const [key, value] of pairs) localStorage.setItem(key, value)
        }, snapshot)
        const [failure]: [Response, Response | null] = await Promise.all([
            page.waitForResponse((r: Response): boolean => r.url().endsWith('/system/notice/listTop')), page.reload()
        ])
        assert.equal((await failure.json()).code, 401)
        await show('#field-username input').waitFor()
        await login(user, password, true)
    }
    await tab('工作台')
    await show('.work-entry').waitFor()
    // 日志三项合并成一个入口，定时任务外链和隐藏菜单不会出现在移动工作台。
    const menuTitles: string[] = await page.locator('.work-entry:visible').allInnerTexts()
    assert.deepEqual(menuTitles.map((item: string): string => item.trim()).sort(), [
        '用户管理', '角色管理', '菜单管理', '部门管理', '岗位管理', '字典管理', '参数设置', '通知公告',
        '日志管理', '在线用户', '缓存列表', '地区管理', '文件资源中心', '上传任务', '节假日日历'
    ].sort())
    if (run('lock')) await verifyLock(page, password)
    if (run('tools')) await verifyTools(page)
    if (run('region')) await verifyRegion(page)
    if (run('calendar')) await verifyCalendar(page)
    if (run('filters')) await verifyFilters(page)
    if (run('layout')) await verifyLayout(page)
    const work: Workspace = workspace(page, id, tempPassword)
    if (run('version')) await verifyVersion(page, workspace(page, id + 'v', tempPassword))
    if (run('pagination')) await work.verifyLastPage()
    const resources: EditablePage[] = ['post', 'dept', 'menu', 'dict', 'config', 'notice']
    for (const key of resources) {
        if (run(key)) await work.exercise(key)
    }
    const usedAccount: boolean = run('account') || run('session') || run('access')
    if (usedAccount) {
        await work.exercise('role')
        await work.exercise('user')
        if (run('access')) await verifyAccess(app, page, work, id, tempPassword)
        const account: Page = await app.open(375, 760)
        try {
            if (run('account')) await verifyAccount(account, id, tempPassword, app.open)
            console.log('退出后访问个人页与跨账号切换')
            const next: Controls = controls(account)
            await account.goto(new URL('/#/pages/mine/info/index', account.url()).href)
            await account.waitForFunction((): boolean => location.hash === '#/' || location.hash === '#/pages/login')
            await next.field('username').waitFor()
            await next.login(user, password)
            await next.tab('我的')
            assert.equal(await next.show('.profile-info .user-name').innerText(), user)
            const profile: Response = await next.response('/system/user/profile/detail', (): Promise<void> => next.click('.profile-info'))
            assert.equal((await profile.json()).data.user.userName, user)
            await next.back()
            await next.logout()
            if (run('session')) await verifySharedSession(account, user, password, id, tempPassword)
        } catch (error: unknown) {
            console.error('临时账号状态', new URL(account.url()).hash,
                await account.locator('.uni-forms-item__error:visible, .feedback-toast:visible, .page-state:visible').allInnerTexts(),
                await account.locator('input:visible').evaluateAll((items: (HTMLElement | SVGElement)[]): number[] =>
                    items.map((item: HTMLElement | SVGElement): number => (item as HTMLInputElement).value.length)))
            throw error
        } finally {
            await account.context().close()
            await work.cleanup('user')
            await work.cleanup('role')
        }
    }
    if (run('logs') && run('account')) await verifyOperationLog(page, id)
    if (run('logs')) await verifyLogs(page, usedAccount ? id : undefined)
    await logout()
    assert.deepEqual(app.errors, [])
    if (!selected.length) {
        const manifest: string = readFileSync(new URL('../src/pages.json', import.meta.url), 'utf8')
        const {pages}: {pages: {path: string}[]} = JSON.parse(manifest.replace(/^\s*\/\/.*$/gm, ''))
        const enabled: string[] = pages.map((item: { path: string }): string => item.path)
        assert.deepEqual([...app.routes].sort(), enabled.sort())
    }
    console.log('通过', app.routes.size, '个路由', app.paths.size, '个接口')
} catch (error: unknown) {
    const failure: Error = error instanceof Error ? error : new Error(String(error))
    console.error('失败', failure.name,
        failure.message.replaceAll(password, '[redacted]').replaceAll(tempPassword, '[redacted]').split('\n')[0].slice(0, 180),
        failure.stack?.split('\n').filter((line: string): boolean => line.includes('.mts:')))
    console.error('路由', new URL(page.url()).hash, '最近接口', [...app.paths].slice(-5), app.errors)
    console.error('页面状态', await page.locator('.page-state:visible, .query-label:visible, .feedback-toast:visible, .mobile-title:visible').allInnerTexts())
    process.exitCode = 1
} finally {
    await app.close()
}
