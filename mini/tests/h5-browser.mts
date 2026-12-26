import {strict as assert} from 'node:assert'
import {createServer} from 'node:http'
import {readFile} from 'node:fs/promises'
import {createRequire} from 'node:module'
import {extname, resolve, sep} from 'node:path'
import type {Page, Response} from 'playwright-core'

// 仅运行在隔离环境。口令只从进程读取，不记录请求体、响应正文、页面截图或跟踪文件。
export function required(name: string) {
    const value = process.env[name]
    if (!value) throw new Error('缺少环境变量 ' + name)
    return value
}

const backend = new URL(required('H5_TEST_API'))
assert(backend.protocol === 'http:' && backend.hostname === '127.0.0.1' && backend.port && backend.pathname === '/')
const root = resolve(required('H5_TEST_DIST'))
const prefix = '/qa-api'
const types: Record<string, string> = {
    '.html': 'text/html', '.css': 'text/css', '.js': 'text/javascript', '.json': 'application/json',
    '.png': 'image/png', '.jpg': 'image/jpeg', '.webp': 'image/webp', '.woff2': 'font/woff2'
}

export async function launch() {
    const server = createServer(async (req, res) => {
        try {
            const path = new URL(req.url!, 'http://127.0.0.1').pathname
            if (path.startsWith(prefix + '/')) {
                assert.equal(req.method, 'POST')
                const body: Buffer[] = []
                for await (const part of req) body.push(part)
                const headers: Record<string, string> = {'Content-Type': 'application/json'}
                if (req.headers.authorization) headers.Authorization = req.headers.authorization
                const result = await fetch(backend.origin + path.slice(prefix.length), {
                    method: 'POST', body: Buffer.concat(body), headers, redirect: 'error'
                })
                res.writeHead(result.status, {'Content-Type': 'application/json'})
                res.end(Buffer.from(await result.arrayBuffer()))
                return
            }
            const target = resolve(root, '.' + (path === '/' ? '/index.html' : path))
            assert(target.startsWith(root + sep))
            const data = await readFile(target)
            res.writeHead(200, {'Content-Type': types[extname(target)] || 'application/octet-stream'})
            res.end(data)
        } catch {
            res.writeHead(502)
            res.end()
        }
    })
    // 选择日期及切换视口期间连接可能空闲。避免 Windows WebKit 复用刚被测试代理关闭的连接。
    server.keepAliveTimeout = 60_000
    const {chromium, webkit} = createRequire(import.meta.url)('playwright-core') as typeof import('playwright-core')
    const executablePath = process.env.H5_TEST_WEBKIT
    const browser = executablePath
        ? await webkit.launch({executablePath, headless: true})
        : await chromium.launch({channel: 'chrome', headless: true, args: ['--disable-background-networking', '--disable-gpu']})
    await new Promise<void>(done => server.listen(0, '127.0.0.1', done))
    const address = server.address()
    assert(address && typeof address === 'object')
    const host = 'http://127.0.0.1:' + address.port
    const routes = new Set<string>()
    const paths = new Set<string>()
    const errors: string[] = []

    async function open(width = 390, height = 844) {
        const context = await browser.newContext({
            viewport: {width, height}, reducedMotion: 'reduce', hasTouch: true, isMobile: true,
            serviceWorkers: 'block', colorScheme: 'light'
        })
        await context.route('**/*', route => {
            const url = new URL(route.request().url())
            if (url.origin === host || url.origin === backend.origin) return route.continue()
            // 协议和官网只验证跳转，不把隔离会话或统计事件发往外网。
            if (route.request().isNavigationRequest()) return route.fulfill({contentType: 'text/html', body: '<p>External</p>'})
            return route.fulfill({status: 204, headers: {'Access-Control-Allow-Origin': '*'}})
        })
        const page = await context.newPage()
        page.setDefaultTimeout(15000)
        page.on('pageerror', error => {
            const msg = /password|token|secret/i.test(error.message) ? '[redacted]' : error.message.slice(0, 85)
            errors.push(['页面异常', new URL(page.url()).hash, error.name, msg].join(' '))
        })
        page.on('console', message => {
            if (message.type() === 'error') errors.push('控制台异常 ' + new URL(message.location().url || host).pathname)
        })
        page.on('framenavigated', frame => {
            if (frame === page.mainFrame()) routes.add(new URL(frame.url()).hash.slice(2).split('?')[0] || 'pages/login')
        })
        page.on('response', res => {
            const url = new URL(res.url())
            if (url.origin !== host || !url.pathname.startsWith(prefix + '/')) return
            const path = url.pathname.slice(prefix.length)
            paths.add(path)
            if (!res.ok() || url.search || res.request().method() !== 'POST') errors.push(path + ' 请求或响应异常')
            const body = res.request().postDataJSON()
            if (!body || Array.isArray(body) || 'params' in body) errors.push(path + ' 非标准请求体')
            if ('pageNum' in body) {
                void res.json().then(json => {
                    if (json.code !== 200) return
                    if (!Array.isArray(json.data) || 'rows' in json || json.pageNum !== body.pageNum ||
                        json.pageSize !== body.pageSize || json.pages !== Math.ceil(json.total / body.pageSize) ||
                        !('message' in json)) errors.push(path + ' 分页契约错误')
                }).catch(() => errors.push(path + ' 分页解析错误'))
            }
        })
        await page.goto(host + '/#/pages/login')
        return page
    }

    async function close() {
        await browser.close()
        server.close()
        server.closeAllConnections()
    }
    return {open, close, host, routes, paths, errors}
}

// 浏览器发出真实请求后、服务收到请求前检查界面。断言失败也先放行，以免留下挂起的保存。
export async function whileSaving<T>(page: Page, path: string, save: () => Promise<T>, check: () => Promise<void>) {
    let checked = false
    let failure: unknown
    await page.route('**' + prefix + path, async route => {
        try {
            await check()
            checked = true
        } catch (error) {
            failure = error
        }
        await route.continue()
    }, {times: 1})
    const result = await save()
    if (failure) throw failure
    assert(checked, '未检查保存中的界面 ' + path)
    return result
}

export function controls(page: Page) {
    const show = (css: string) => page.locator(css + ':visible').last()
    // uni-button 是自定义元素，Playwright 默认不会等它解除 disabled。
    const click = (css: string) => show(css + ':not([disabled])').click()
    const text = (label: string) => page.getByText(label, {exact: true}).filter({visible: true}).last()
    const field = (key: string) => show('#field-' + key + ' input')
    const fill = (key: string, value: string) => field(key).fill(value)
    const tab = (label: string) => click('.mobile-tab:has-text("' + label + '")')
    const back = () => click('.mobile-back')
    const confirm = () => click('.confirm-buttons .primary')
    // 翻页和刷新期间旧卡片仍可见，等新结果提交后再读页面或点击。
    const loaded = () => show('.result-list:not(.refreshing) .summary').or(page.locator('.work-list .list-status:visible')
        .filter({hasText: /暂无数据|没有符合条件的记录/})).first().waitFor()
    const checkWidth = async () => assert(await page.evaluate(() =>
        document.documentElement.scrollWidth <= innerWidth + 1), '水平溢出')

    async function response(path: string, act: () => Promise<unknown>, expected = true): Promise<Response> {
        const [res] = await Promise.all([
            page.waitForResponse(r => new URL(r.url()).pathname === prefix + path), act()
        ])
        const json = await res.json()
        if (expected !== (json.code === 200)) throw new Error(path + ' 业务码 ' + json.code)
        return res
    }

    async function login(user: string, password: string, enter = false) {
        await fill('username', user)
        await show('#field-code').waitFor({state: 'hidden'})
        if (enter) {
            // 最后一位与回车间隔很短时，不能把节流前的值发给登录接口。
            let lockedForm = false
            await page.route('**/qa-api/login', async route => {
                // uni 输入框在不同内核会使用 disabled 或 readonly。
                lockedForm = !await field('username').isEditable() && !await field('password').isEditable()
                if (route.request().postDataJSON().password === password) return route.continue()
                return route.fulfill({json: {code: 500, msg: '输入内容尚未同步'}})
            }, {times: 1})
            await fill('password', password.slice(0, -1))
            await page.keyboard.insertText(password.slice(-1))
            await response('/login', () => field('password').press('Enter'))
            assert(lockedForm, '等待登录时不能切换账号和密码')
        } else {
            await fill('password', password)
            await response('/login', () => click('.login-btn'))
        }
        await show('.home-page').waitFor()
    }

    async function logout() {
        if (!await show('.logout').isVisible()) {
            await tab('我的')
            await text('应用设置').click()
        }
        await click('.logout')
        await response('/logout', confirm)
        await field('username').waitFor()
    }

    async function chooseImage(selector: string) {
        const [picker] = await Promise.all([page.waitForEvent('filechooser'), click(selector)])
        await picker.setFiles(resolve(root, 'static/logo.png'))
    }

    return {show, click, text, field, fill, tab, back, confirm, loaded, checkWidth, response, login, logout, chooseImage}
}
