/**
 * 仅用于可清理的隔离实例。Node 24 + Chrome，playwright-core 由本地依赖或 NODE_PATH 提供。
 * 设置 RUOYI_WEB、RUOYI_USER、RUOYI_PASS、RUOYI_ALLOW_WRITES=isolated 后，运行
 * node --experimental-strip-types tests/system/catalog.ts（或 accounts.ts、authorization.ts、trees.ts、content.ts、linkage.ts、views.ts）。
 * 服务需提供可直接登录的隔离账号。每组创建独立记录，地区无删除接口，完成后停用。
 */
import {strict as assert} from 'node:assert'
import {createRequire} from 'node:module'
import {randomBytes} from 'node:crypto'
import type {Locator, Page} from 'playwright-core'

const require = createRequire(import.meta.url)
const {chromium} = require('playwright-core') as typeof import('playwright-core')
export const xlsx = require('@e965/xlsx') as typeof import('@e965/xlsx')
const {RUOYI_WEB: base, RUOYI_USER: account, RUOYI_PASS: password} = process.env
if (!base || !account || !password || process.env.RUOYI_ALLOW_WRITES !== 'isolated') {
    throw new Error('需要配置隔离环境 URL、账号、密码并启用隔离写入')
}
const origin = new URL(base).origin
const timeout = 45_000
export const tag = 'qa' + randomBytes(4).toString('hex')
const visible = new Set<string>()

export function hasRoute(path: string) {
    return visible.has(path)
}

export function active(name: string) {
    const available = visible.has('/system/' + name)
    if (!available) console.log('跳过未开启的菜单', name)
    return available
}

function indexMenus(items: JsonRow[], prefix: string) {
    for (const route of items) {
        if (route.hidden) continue
        const path = /^(?:https?:)?\//.test(route.path) ? route.path : prefix + '/' + route.path
        visible.add(path)
        if (route.children) indexMenus(route.children, path)
    }
}

export const generatedPassword = () => 'Qa!' + randomBytes(6).toString('hex') + '1'
export const action = (target: Page | Locator, kind: string) => target.locator('button[data-action="' + kind + '"]:visible')
export const field = (dialog: Locator, label: string) => dialog.locator('.field-item').filter({
    has: dialog.page().locator('.el-form-item__label').filter({hasText: label})
}).first()
export const input = (dialog: Locator, label: string) => field(dialog, label).locator('input:visible, textarea:visible').first()
export const findRow = (target: Locator, value: string) => target.locator('.el-table-v2__row:visible').filter({hasText: value}).first()
export const modal = (page: Page) => page.locator('.el-dialog:visible').last()
export const confirmBox = (page: Page) => page.locator('.el-message-box:visible').last()
export const accept = (page: Page) => confirmBox(page).locator('.el-message-box__btns button').last().click()
export const closeModal = async (page: Page) => {
    const box = modal(page)
    await action(box, 'close').click()
    await box.waitFor({state: 'hidden'})
}

type JsonRow = Record<string, any>
type JsonResult = {
    code: number,
    msg?: string,
    data: any,
    total?: number,
    pageSize?: number,
    pages?: number,
    pageNum?: number
}
type Click = () => Promise<unknown>
type Options = { fail?: boolean, inspect?: (body: JsonRow) => void }

export async function api(page: Page, path: string, click: Click, options: Options = {}) {
    const [res] = await Promise.all([
        page.waitForResponse(response => response.request().method() === 'POST' && new URL(response.url()).pathname.endsWith(path), {timeout}), click()
    ])
    const req = res.request()
    assert.equal(req.method(), 'POST', path)
    assert.match(req.headers()['content-type'], /application\/json/, path)
    const body = req.postDataJSON()
    assert(body && typeof body === 'object' && !Array.isArray(body), path)
    options.inspect?.(body)
    const result: JsonResult = await res.json()
    if (options.fail) {
        assert(result.code && result.code !== 200, '应当拒绝 ' + path)
        console.log('  正确拒绝', path, result.code)
    } else {
        assert.equal(result.code, 200, path + ' ' + (result.msg || result.code))
        if (result.total != null && result.pageSize != null) {
            assert.equal(result.pageNum, body.pageNum)
            assert.equal(result.pageSize, body.pageSize)
            assert.equal(result.pages, Math.ceil(result.total / result.pageSize))
            assert(Array.isArray(result.data) && result.data.length <= result.pageSize)
        }
    }
    return result
}

export async function login(page: Page, user = account!, pass = password!) {
    page.setDefaultTimeout(timeout)
    const captcha = await api(page, '/captchaImage', () => page.goto(origin + '/login'))
    assert.equal(captcha.data.captchaEnabled, false, '请使用隔离测试账号环境')
    await page.getByPlaceholder('账号', {exact: true}).fill(user)
    await page.getByPlaceholder('密码', {exact: true}).fill(pass)
    await api(page, '/login', () => page.getByRole('button', {name: /登\s*录/}).click())
    await page.waitForURL('**/index')
    await page.locator('main').waitFor()
}

export async function run(suite: (page: Page) => Promise<void>) {
    console.log('开始', tag)
    const browser = await chromium.launch({channel: 'chrome', headless: true})
    const context = await browser.newContext({
        viewport: {width: 1600, height: 1040},
        locale: 'zh-CN',
        reducedMotion: 'reduce'
    })
    const page = await context.newPage()
    const errors: string[] = []
    page.on('pageerror', error => errors.push(error.message))
    page.on('response', response => {
        if (response.status() >= 400) errors.push(response.status() + ' ' + new URL(response.url()).pathname)
    })
    try {
        const menus = await api(page, '/getRouters', () => login(page))
        indexMenus(menus.data, '')
        console.log('已开启菜单', [...visible].join(' '))
        await suite(page)
        assert.deepEqual(errors, [])
        console.log('完成', tag)
    } catch (error) {
        const issues = await page.locator('.el-form-item__error:visible, .el-message__content:visible').allTextContents().catch(() => [])
        const reason = (error instanceof Error ? error.stack : String(error)) ?? ''
        console.error('失败', new URL(page.url()).pathname, issues.join(' ').replaceAll(password!, '[redacted]').slice(0, 180), errors.slice(-3))
        console.error(reason.replaceAll(password!, '[redacted]').split('\n').slice(0, 15).join('\n'))
        process.exitCode = 1
    } finally {
        await browser.close()
    }
}

export async function choose(page: Page, label: string, item: string) {
    const area = field(modal(page), label)
    await area.locator('.el-select__wrapper').click()
    await page.locator('.el-select-dropdown:visible, .el-select__popper:visible').getByText(item, {exact: true}).first().click()
}

export class Resource {
    readonly page: Page
    readonly root: string
    readonly url: string
    readonly list: string
    readonly main: Locator
    readonly dialog: Locator
    readonly key: string

    constructor(page: Page, name: string, url = '/system/' + name, key = name + 'Id') {
        this.page = page
        this.root = '/system/' + name
        this.url = url
        this.list = this.root + '/list'
        this.main = page.locator('main')
        this.dialog = modal(page)
        this.key = key
    }

    async open() {
        console.log('页面', this.url)
        const result = await api(this.page, this.list, () => this.page.goto(origin + this.url))
        await this.main.locator('.table-filters:visible').first().waitFor()
        return result.data as JsonRow[]
    }

    async search(label: string, value: string, local = false) {
        const filters = this.main.locator('.table-filters:visible').last()
        const control = filters.getByPlaceholder('请输入' + label, {exact: true})
        if (!await control.isVisible()) await action(filters, 'filter').click()
        await control.fill(value)
        const send = () => action(filters, 'search').click()
        if (local) {
            await send();
            return []
        }
        const result = await api(this.page, this.list, send)
        return result.data as JsonRow[]
    }

    async reset() {
        const button = action(this.main.locator('.table-filters:visible').last(), 'reset')
        const result = await api(this.page, this.list, () => button.click())
        return result.data as JsonRow[]
    }

    row(value: string) {
        return findRow(this.main, value)
    }

    bar(kind: string) {
        return action(this.main.locator('.mb8:visible').first(), kind).first()
    }

    async command(value: string, kind: string, menuLabel?: string) {
        const row = this.row(value)
        await row.waitFor()
        const button = action(row, kind)
        if (!menuLabel || await button.count()) return button.click()
        await action(row, 'more').click()
        await this.page.locator('.row-action-menu:visible').getByText(menuLabel, {exact: true}).click()
    }

    async add() {
        await this.bar('add').click()
        await this.dialog.waitFor()
    }

    async fill(fields: Record<string, string>) {
        for (const [label, value] of Object.entries(fields)) {
            await input(this.dialog, label).fill(value)
        }
    }

    async submit(method: 'add' | 'edit', fail = false) {
        const save = () => api(this.page, this.root + '/' + method, () => action(this.dialog, 'confirm').click(), {
            fail, inspect: body => {
                if (method === 'edit') assert(Number.isInteger(body.version), '缺少版本号')
                assert(!('delFlag' in body || 'createBy' in body || 'updateBy' in body))
            }
        })
        if (fail) return save()
        const result = await api(this.page, this.list, save)
        await this.dialog.waitFor({state: 'hidden'})
        console.log('  已提交', method)
        return result.data as JsonRow[]
    }

    async detail(value: string) {
        const body = await api(this.page, this.root + '/detail', () => this.command(value, 'detail'))
        await this.dialog.waitFor()
        await this.dialog.getByText(value, {exact: false}).first().waitFor()
        await closeModal(this.page)
        return body.data as JsonRow
    }

    async edit(value: string) {
        const response = await api(this.page, this.root + '/detail', () => this.command(value, 'edit'))
        await this.dialog.waitFor()
        return response.data as JsonRow
    }

    async remove(value: string, fail = false) {
        assert(value.includes(tag), '只删除本轮创建的记录')
        await this.command(value, 'remove')
        const send = () => api(this.page, this.root + '/remove', () => accept(this.page), {fail})
        if (fail) return send()
        await api(this.page, this.list, send)
        await this.row(value).waitFor({state: 'hidden'})
        console.log('  已删除', value)
    }

    async batchRemove(values: string[]) {
        for (const value of values) {
            assert(value.includes(tag))
            await this.row(value).locator('.el-checkbox').click()
        }
        await this.bar('batchRemove').click()
        await api(this.page, this.list, () => api(this.page, this.root + '/remove', () => accept(this.page), {
            inspect: body => {
                const ids = body[this.key + 's']
                assert.equal(ids.length, values.length)
                assert(ids.every((id: unknown) => typeof id === 'string'))
            }
        }))
        for (const value of values) await this.row(value).waitFor({state: 'hidden'})
        console.log('  已批量删除', values.length)
    }

    async export(value: string) {
        const [res, download] = await Promise.all([
            this.page.waitForResponse(r => new URL(r.url()).pathname.endsWith(this.root + '/export')),
            this.page.waitForEvent('download'), this.bar('export').click()
        ])
        assert.equal(res.request().method(), 'POST')
        const filter = res.request().postDataJSON()
        assert(!('pageNum' in filter || 'pageSize' in filter))
        const book = xlsx.read(await res.body())
        const contents = xlsx.utils.sheet_to_csv(book.Sheets[book.SheetNames[0]])
        assert(contents.includes(value), '导出结果缺少筛选内容')
        await download.delete()
        console.log('  导出核验通过')
    }

    async history(value: string) {
        const path = this.page.url()
        const log = await api(this.page, '/monitor/operlog/changes', () => this.command(value, 'history', '变更历史'))
        assert(log.data.length > 0, '未找到变更历史')
        await api(this.page, this.list, () => this.page.goto(path))
        console.log('  历史记录', log.data.length)
    }
}
