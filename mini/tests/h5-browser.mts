import type {AddressInfo} from 'node:net'
import {assertBusinessCode, assertJsonRequest, assertLoginLocked, assertPagination, expectedSuccessCode, type JsonResult} from '../../shared/tests/assertions.ts'
import {strict as assert} from 'node:assert'
import {createServer, type Server, type ServerResponse, type IncomingMessage} from 'node:http'
import {readFile} from 'node:fs/promises'
import {createRequire} from 'node:module'
import {extname, resolve, sep} from 'node:path'
import type {Page, Response, Locator, Frame, Route, Browser, BrowserContext, ConsoleMessage, FileChooser} from 'playwright-core'

// 仅运行在隔离环境。口令只从进程读取，不记录请求体、响应正文、页面截图或跟踪文件。
export function required(name: string): string {
    const value: string | undefined = process.env[name]
    if (!value) throw new Error('缺少环境变量 ' + name)
    return value
}

const backend: URL = new URL(required('H5_TEST_API'))
assert(backend.protocol === 'http:' && backend.hostname === '127.0.0.1' && backend.port && backend.pathname === '/')
const root: string = resolve(required('H5_TEST_DIST'))
const prefix: string = '/qa-api'
const types: Record<string, string> = {
    '.html': 'text/html', '.css': 'text/css', '.js': 'text/javascript', '.json': 'application/json',
    '.png': 'image/png', '.jpg': 'image/jpeg', '.webp': 'image/webp', '.woff2': 'font/woff2'
}

export interface BrowserSession {
    open(width?: number, height?: number): Promise<Page>
    close(): Promise<void>
    host: string
    routes: Set<string>
    paths: Set<string>
    errors: string[]
}

/**
 * 启动隔离的 H5 预览服务和浏览器，逐个检查业务请求及分页响应。
 *
 * @returns 包含页面工厂、访问记录和关闭方法的会话
 * @throws 无法启动本地服务器或浏览器时拒绝
 */
export async function launch(): Promise<BrowserSession> {
    const server: Server = createServer(async (req: IncomingMessage, res: ServerResponse): Promise<void> => {
        try {
            const path: string = new URL(req.url!, 'http://127.0.0.1').pathname
            if (path.startsWith(prefix + '/')) {
                assert.equal(req.method, 'POST')
                const body: Buffer[] = []
                const chunks: AsyncIterable<Buffer> = req
                for await (const part of chunks) body.push(part)
                const headers: Record<string, string> = {'Content-Type': 'application/json'}
                if (req.headers.authorization) headers.Authorization = req.headers.authorization
                const result: globalThis.Response = await fetch(backend.origin + path.slice(prefix.length), {
                    method: 'POST', body: Buffer.concat(body), headers, redirect: 'error'
                })
                res.writeHead(result.status, {'Content-Type': 'application/json'})
                res.end(Buffer.from(await result.arrayBuffer()))
                return
            }
            const target: string = resolve(root, '.' + (path === '/' ? '/index.html' : path))
            assert(target.startsWith(root + sep))
            const data: Buffer = await readFile(target)
            res.writeHead(200, {'Content-Type': types[extname(target)] || 'application/octet-stream'})
            res.end(data)
        } catch {
            res.writeHead(502)
            res.end()
        }
    })
    // 选择日期及切换视口期间连接可能空闲。避免 Windows WebKit 复用刚被测试代理关闭的连接。
    server.keepAliveTimeout = 60_000
    const {chromium, webkit}: typeof import('playwright-core') = createRequire(import.meta.url)('playwright-core')
    const executablePath: string | undefined = process.env.H5_TEST_WEBKIT
    const browser: Browser = executablePath
        ? await webkit.launch({executablePath, headless: true})
        : await chromium.launch({channel: 'chrome', headless: true, args: ['--disable-background-networking', '--disable-gpu']})
    await new Promise<void>((done: (value: void | PromiseLike<void>) => void): Server => server.listen(0, '127.0.0.1', done))
    const address: string | AddressInfo | null = server.address()
    assert(address && typeof address === 'object')
    const host: string = 'http://127.0.0.1:' + address.port
    const routes: Set<string> = new Set<string>()
    const paths: Set<string> = new Set<string>()
    const errors: string[] = []

    async function open(width: number = 390, height: number = 844): Promise<Page> {
        const context: BrowserContext = await browser.newContext({
            viewport: {width, height}, reducedMotion: 'reduce', hasTouch: true, isMobile: true,
            serviceWorkers: 'block', colorScheme: 'light'
        })
        await context.route('**/*', (route: Route): Promise<void> => {
            const url: URL = new URL(route.request().url())
            if (url.origin === host || url.origin === backend.origin) return route.continue()
            // 协议和官网只验证跳转，不把隔离会话或统计事件发往外网。
            if (route.request().isNavigationRequest()) return route.fulfill({contentType: 'text/html', body: '<p>External</p>'})
            return route.fulfill({status: 204, headers: {'Access-Control-Allow-Origin': '*'}})
        })
        const page: Page = await context.newPage()
        page.setDefaultTimeout(15000)
        page.on('pageerror', (error: Error): void => {
            const msg: string = /password|token|secret/i.test(error.message) ? '[redacted]' : error.message.slice(0, 85)
            errors.push(['页面异常', new URL(page.url()).hash, error.name, msg].join(' '))
        })
        page.on('console', (message: ConsoleMessage): void => {
            if (message.type() === 'error') errors.push('控制台异常 ' + new URL(message.location().url || host).pathname)
        })
        page.on('framenavigated', (frame: Frame): void => {
            if (frame === page.mainFrame()) routes.add(new URL(frame.url()).hash.slice(2).split('?')[0] || 'pages/login')
        })
        page.on('response', (res: Response): void => {
            const url: URL = new URL(res.url())
            if (url.origin !== host || !url.pathname.startsWith(prefix + '/')) return
            if (res.request().isNavigationRequest() && [prefix + '/druid/login.html', prefix + '/swagger-ui/index.html'].includes(url.pathname)) return
            const path: string = url.pathname.slice(prefix.length)
            paths.add(path)
            if (!res.ok() || url.search) errors.push(path + ' 请求或响应异常')
            try {
                const body: unknown = res.request().postDataJSON()
                assertJsonRequest(path, res.request().method(), res.request().headers()['content-type'], body)
                if ('pageNum' in body) {
                    void res.json().then((json: JsonResult): void => {
                        if (json.code === expectedSuccessCode) assertPagination(path, body, json)
                        else assertBusinessCode(path, json.code, false)
                    }).catch((): number => errors.push(path + ' 分页解析或契约错误'))
                }
            } catch {
                errors.push(path + ' 非标准请求体')
            }
        })
        await page.goto(host + '/#/pages/login')
        return page
    }

    async function close(): Promise<void> {
        await browser.close()
        server.close()
        server.closeAllConnections()
    }
    return {open, close, host, routes, paths, errors}
}

// 浏览器发出真实请求后、服务收到请求前检查界面。断言失败也先放行，以免留下挂起的保存。
export async function whileSaving<T>(page: Page, path: string, save: () => Promise<T>, check: () => Promise<void>): Promise<T> {
    let checked: boolean = false
    let failure: unknown
    await page.route('**' + prefix + path, async (route: Route): Promise<void> => {
        try {
            await check()
            checked = true
        } catch (error: unknown) {
            failure = error
        }
        await route.continue()
    }, {times: 1})
    const result: Awaited<T> = await save()
    if (failure) throw failure
    assert(checked, '未检查保存中的界面 ' + path)
    return result
}

export interface Controls {
    show(css: string): Locator
    click(css: string): Promise<void>
    text(label: string): Locator
    field(key: string): Locator
    fill(key: string, value: string): Promise<void>
    tab(label: string): Promise<void>
    back(): Promise<void>
    confirm(): Promise<void>
    loaded(): Promise<void>
    checkWidth(): Promise<void>
    response(path: string, act: () => Promise<unknown>, expected?: boolean): Promise<Response>
    login(user: string, password: string, enter?: boolean): Promise<void>
    logout(): Promise<void>
    chooseImage(selector: string): Promise<void>
}

/**
 * 为 H5 页面绑定操作方法，按共享契约检查业务码和登录在途状态。
 *
 * @param page - 当前移动端浏览器页面
 * @returns 页面控件和请求等待方法
 */
export function controls(page: Page): Controls {
    const show: Controls['show'] = (css: string): Locator => page.locator(css + ':visible').last()
    // uni-button 是自定义元素，Playwright 默认不会等它解除 disabled。
    const click: Controls['click'] = (css: string): Promise<void> => show(css + ':not([disabled])').click()
    const text: Controls['text'] = (label: string): Locator => page.getByText(label, {exact: true}).filter({visible: true}).last()
    const field: Controls['field'] = (key: string): Locator => show('#field-' + key + ' input')
    const fill: Controls['fill'] = (key: string, value: string): Promise<void> => field(key).fill(value)
    const tab: Controls['tab'] = (label: string): Promise<void> => click('.mobile-tab:has-text("' + label + '")')
    const back: Controls['back'] = (): Promise<void> => click('.mobile-back')
    const confirm: Controls['confirm'] = (): Promise<void> => click('.confirm-buttons .primary')
    // 翻页和刷新期间旧卡片仍可见，等新结果提交后再读页面或点击。
    const loaded: Controls['loaded'] = (): Promise<void> => show('.result-list:not(.refreshing) .summary').or(page.locator('.work-list .list-status:visible')
        .filter({hasText: /暂无数据|没有符合条件的记录/})).first().waitFor()
    const checkWidth: Controls['checkWidth'] = async (): Promise<void> => assert(await page.evaluate((): boolean =>
        document.documentElement.scrollWidth <= innerWidth + 1), '水平溢出')

    async function response(path: string, act: () => Promise<unknown>, expected: boolean = true): Promise<Response> {
        const [res]: [Response, unknown] = await Promise.all([
            page.waitForResponse((r: Response): boolean => new URL(r.url()).pathname === prefix + path), act()
        ])
        const json: {code: number} = await res.json()
        assertBusinessCode(path, json.code, expected)
        return res
    }

    async function login(user: string, password: string, enter: boolean = false): Promise<void> {
        await fill('username', user)
        await show('#field-code').waitFor({state: 'hidden'})
        if (enter) {
            // 最后一位与回车间隔很短时，不能把节流前的值发给登录接口。
            let lockedForm: boolean = false
            await page.route('**/qa-api/login', async (route: Route): Promise<void> => {
                // uni 输入框在不同内核会使用 disabled 或 readonly。
                lockedForm = !await field('username').isEditable() && !await field('password').isEditable()
                if (route.request().postDataJSON().password === password) return route.continue()
                return route.fulfill({json: {code: 500, msg: '输入内容尚未同步'}})
            }, {times: 1})
            await fill('password', password.slice(0, -1))
            await page.keyboard.insertText(password.slice(-1))
            await response('/login', (): Promise<void> => field('password').press('Enter'))
            assertLoginLocked(lockedForm)
        } else {
            await fill('password', password)
            await response('/login', (): Promise<void> => click('.login-btn'))
        }
        await show('.home-page').waitFor()
    }

    async function logout(): Promise<void> {
        if (!await show('.logout').isVisible()) {
            await tab('我的')
            await text('应用设置').click()
        }
        await click('.logout')
        await response('/logout', confirm)
        await field('username').waitFor()
    }

    async function chooseImage(selector: string): Promise<void> {
        const [picker]: [FileChooser, void] = await Promise.all([page.waitForEvent('filechooser'), click(selector)])
        await picker.setFiles(resolve(root, 'static/logo.png'))
    }

    return {show, click, text, field, fill, tab, back, confirm, loaded, checkWidth, response, login, logout, chooseImage}
}
