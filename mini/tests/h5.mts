/**
 * 仅供空白隔离库。Node 24、Chrome 和外置 playwright-core（可通过 NODE_PATH 提供）。
 * 在 mini 目录用 VITE_APP_BASE_API=/qa-api、UNI_OUTPUT_DIR=<临时目录> 构建
 * node node_modules/@dcloudio/vite-plugin-uni/bin/uni.js build -p h5 --mode production
 * 然后设置 H5_TEST_DIST、H5_TEST_API（回环地址）、H5_TEST_USER、H5_TEST_PASSWORD，
 * 执行 node tests/h5.mts。注册和验证码应维持关闭，管理员需要全部功能权限。
 */
import {strict as assert} from 'node:assert'
import {readFileSync} from 'node:fs'
import {randomBytes} from 'node:crypto'
import {controls, launch, required} from './h5-browser.mts'
import {verifyAccount, verifyPublic} from './h5-account.mts'
import {verifyFilters, verifyLayout, verifyLogs} from './h5-lists.mts'
import {workspace} from './h5-work.mts'

const user = required('H5_TEST_USER')
const password = required('H5_TEST_PASSWORD')
delete process.env.H5_TEST_PASSWORD
const id = 'qa' + randomBytes(5).toString('hex')
const tempPassword = randomBytes(8).toString('hex') + 'Ab1'
const app = await launch()
const page = await app.open()
const {login, tab, logout, show} = controls(page)
const selected = process.argv.slice(2)
const run = (key: string) => !selected.length || selected.includes(key)

try {
    console.log('开始 H5 验证', id)
    if (run('public')) await verifyPublic(page)
    await login(user, password)
    if (run('login')) {
        console.log('已登录刷新、已失效会话缓存和重新登录')
        await page.reload()
        await show('.home-page').waitFor()
        const snapshot = await page.evaluate(() => Object.entries(localStorage))
        assert(snapshot.length > 0)
        await logout()
        await page.evaluate(pairs => {
            for (const [key, value] of pairs) localStorage.setItem(key, value)
        }, snapshot)
        const [failure] = await Promise.all([
            page.waitForResponse(r => r.url().endsWith('/system/notice/listTop')), page.reload()
        ])
        assert.equal((await failure.json()).code, 401)
        await show('#field-username input').waitFor()
        await login(user, password, true)
    }
    await tab('工作台')
    await show('.work-entry').waitFor()
    assert.equal(await page.locator('.work-entry:visible').count(), 9)
    if (run('filters')) await verifyFilters(page)
    if (run('layout')) await verifyLayout(page)
    const work = workspace(page, id, tempPassword)
    if (run('pagination')) await work.verifyLastPage()
    for (const key of ['post', 'dept', 'menu', 'dict', 'config', 'notice'] as const) {
        if (run(key)) await work.exercise(key)
    }
    if (run('account')) {
        await work.exercise('role')
        await work.exercise('user')
        const account = await app.open(375, 760)
        try {
            await verifyAccount(account, id, tempPassword)
        } catch (error) {
            console.error('临时账号状态', new URL(account.url()).hash,
                await account.locator('.uni-forms-item__error:visible, .feedback-toast:visible, .page-state:visible').allInnerTexts(),
                await account.locator('input:visible').evaluateAll(items => items.map(item => (item as HTMLInputElement).value.length)))
            throw error
        } finally {
            await account.context().close()
            await work.cleanup('user')
            await work.cleanup('role')
        }
    }
    if (run('logs')) await verifyLogs(page, run('account') ? id : undefined)
    await logout()
    assert.deepEqual(app.errors, [])
    if (!selected.length) {
        const manifest = readFileSync(new URL('../src/pages.json', import.meta.url), 'utf8')
        const {pages} = JSON.parse(manifest.replace(/^\s*\/\/.*$/gm, '')) as { pages: { path: string }[] }
        const enabled = pages.map(item => item.path).filter(path => path !== 'pages/register')
        assert.deepEqual([...app.routes].sort(), enabled.sort())
    }
    console.log('通过', app.routes.size, '个路由', app.paths.size, '个接口')
} catch (error) {
    const failure = error as Error
    console.error('失败', failure.name, failure.message.replaceAll(password, '[redacted]').replaceAll(tempPassword, '[redacted]').split('\n')[0].slice(0, 180), failure.stack?.split('\n').filter(line => line.includes('.mts:')))
    console.error('路由', new URL(page.url()).hash, '最近接口', [...app.paths].slice(-5), app.errors)
    console.error('页面状态', await page.locator('.page-state:visible, .query-label:visible, .feedback-toast:visible, .mobile-title:visible').allInnerTexts())
    process.exitCode = 1
} finally {
    await app.close()
}
