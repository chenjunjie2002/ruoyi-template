/**
 * 仅用于可清理的隔离实例。Node 24 + Chrome，playwright-core 由本地依赖或 NODE_PATH 提供。
 * 设置 RUOYI_WEB、RUOYI_USER、RUOYI_PASS、RUOYI_ALLOW_WRITES=isolated 后，运行
 * node --experimental-strip-types tests/system/catalog.ts（或 accounts.ts、authorization.ts、trees.ts、
 * content.ts、linkage.ts、views.ts、role-tree.ts、dictionary.ts、recovery.ts）。后两项在浏览器内注入错误、延迟和边界数据。
 * 服务需提供可直接登录的隔离账号。每组创建独立记录，地区无删除接口，完成后停用。
 */
import type {Browser, BrowserContext, Download, Page, Locator, Request, Response} from 'playwright-core'
import type {WorkBook} from '@e965/xlsx'
import {strict as assert} from 'node:assert'
import {createRequire} from 'node:module'
import {testId} from '../../../shared/tests/fixtures.ts'
import {assertBusinessCode, assertJsonRequest, assertPagination, type JsonRow, type JsonResult} from '../../../shared/tests/assertions.ts'

export {generatedPassword} from '../../../shared/tests/fixtures.ts'
export type {JsonRow, JsonResult} from '../../../shared/tests/assertions.ts'

const require: NodeJS.Require = createRequire(import.meta.url)
const {chromium}: typeof import('playwright-core') = require('playwright-core')
export const xlsx: typeof import('@e965/xlsx') = require('@e965/xlsx')
const {RUOYI_WEB: base, RUOYI_USER: account, RUOYI_PASS: password}: typeof process.env = process.env
if (!base || !account || !password || process.env.RUOYI_ALLOW_WRITES !== 'isolated') {
  throw new Error('需要配置隔离环境 URL、账号、密码并启用隔离写入')
}
const origin: string = new URL(base).origin
const timeout: number = 45_000
/** 本次浏览器用例的隔离数据前缀。 */
export const tag: string = testId()
const visible: Set<string> = new Set<string>()
export function hasRoute(path: string): boolean {return visible.has(path)}
export function active(name: string): boolean {
  const available: boolean = visible.has('/system/' + name)
  if (!available) console.log('跳过未开启的菜单', name)
  return available
}
function indexMenus(items: MenuRoute[], prefix: string): void {
  for (const route of items) {
    if (route.hidden) continue
    const path: string = /^(?:https?:)?\//.test(route.path) ? route.path : prefix + '/' + route.path
    visible.add(path)
    if (route.children) indexMenus(route.children, path)
  }
}
export const action: (target: Page | Locator, kind: string) => Locator = (target: Page | Locator, kind: string): Locator => target.locator('button[data-action="' + kind + '"]:visible')
export const field: (dialog: Locator, label: string) => Locator = (dialog: Locator, label: string): Locator => dialog.locator('.field-item').filter({
  has: dialog.page().locator('.el-form-item__label').filter({hasText: label})
}).first()
export const input: (dialog: Locator, label: string) => Locator = (dialog: Locator, label: string): Locator => field(dialog, label).locator('input:visible, textarea:visible').first()
export const findRow: (target: Locator, value: string) => Locator = (target: Locator, value: string): Locator => target.locator('.el-table-v2__row:visible').filter({hasText: value}).first()
export const modal: (page: Page) => Locator = (page: Page): Locator => page.locator('.el-dialog:visible').last()
export const confirmBox: (page: Page) => Locator = (page: Page): Locator => page.locator('.el-message-box:visible').last()
export const accept: (page: Page) => Promise<void> = (page: Page): Promise<void> => confirmBox(page).locator('.el-message-box__btns button').last().click()
export const closeModal: (page: Page) => Promise<void> = async (page: Page): Promise<void> => {
  const box: Locator = modal(page)
  await action(box, 'close').click()
  await box.waitFor({state: 'hidden'})
}

export interface MenuRoute {
  path: string
  hidden?: boolean
  children?: MenuRoute[]
  query?: string
}
export type TestUser = {userId: string, userName: string, nickName: string, version: number, deptId: string, sex: string, email: string}
export type UserDetail = {user: TestUser, postIds: string[], roleIds: string[]}
type Click = () => Promise<unknown>
type Options = {fail?: boolean, inspect?: (body: JsonRow) => void}
/**
 * 等待一次界面操作触发的 POST 请求并核对请求体、业务码和分页结构。
 *
 * @typeParam T - 响应 data 字段的预期类型
 * @param page - 发起业务操作的浏览器页面
 * @param path - 接口路径
 * @param click - 触发请求的操作
 * @param options - 是否预期业务拒绝及额外请求检查
 * @returns 验证后的 JSON 响应
 * @throws 请求超时或接口不符合约定时抛出异常
 */
export async function api<T = unknown>(page: Page, path: string, click: Click, options: Options = {}): Promise<JsonResult<T>> {
  const [res]: [Response, unknown] = await Promise.all([
    page.waitForResponse((response: Response): boolean => response.request().method() === 'POST' && new URL(response.url()).pathname.endsWith(path), {timeout}), click()
  ])
  const req: Request = res.request()
  const body: unknown = req.postDataJSON()
  assertJsonRequest(path, req.method(), req.headers()['content-type'], body)
  options.inspect?.(body)
  const result: JsonResult<T> = await res.json()
  assertBusinessCode(path, result.code, !options.fail)
  if (options.fail) console.log('  正确拒绝', path, result.code)
  else if ('pageNum' in body || result.total != null && result.pageSize != null) assertPagination(path, body, result)
  return result
}

export async function login(page: Page, user: string = account!, pass: string = password!): Promise<void> {
  page.setDefaultTimeout(timeout)
  const captcha: JsonResult<{captchaEnabled: boolean}> = await api<{captchaEnabled: boolean}>(page, '/captchaImage', (): Promise<Response | null> => page.goto(origin + '/login'))
  assert.equal(captcha.data.captchaEnabled, false, '请使用隔离测试账号环境')
  await page.getByPlaceholder('账号', {exact: true}).fill(user)
  await page.getByPlaceholder('密码', {exact: true}).fill(pass)
  await api(page, '/login', (): Promise<void> => page.getByRole('button', {name: /登\s*录/}).click())
  await page.waitForURL('**/index')
  await page.locator('main').waitFor()
}

/**
 * 根据本次登录或页面重载取得的真实密码策略，检查提示和取消操作。
 *
 * @param page - 个人资料所在浏览器页面
 * @param enter - 会触发身份查询的登录或导航操作
 * @returns 策略与提示一致且可以继续编辑资料
 */
export async function checkPasswordNotice(page: Page, enter: Click): Promise<void> {
  type Policy = {isDefaultModifyPwd: boolean, isPasswordExpired: boolean}
  const {data}: JsonResult<Policy> = await api<Policy>(page, '/getInfo', enter)
  const warning: Locator = page.getByRole('dialog', {name: '安全提示'})
  if (data.isDefaultModifyPwd || data.isPasswordExpired) {
    await warning.getByText(data.isDefaultModifyPwd ? '初始密码' : '密码已过期').waitFor()
    await warning.getByText('取消', {exact: true}).click()
  }
  await warning.waitFor({state: 'hidden'})
}

export async function run(suite: (page: Page) => Promise<void>): Promise<void> {
  console.log('开始', tag)
  const browser: Browser = await chromium.launch({channel: 'chrome', headless: true})
  const context: BrowserContext = await browser.newContext({viewport: {width: 1600, height: 1040}, locale: 'zh-CN', reducedMotion: 'reduce'})
  const page: Page = await context.newPage()
  const errors: string[] = []
  page.on('pageerror', (error: Error): number => errors.push(error.message))
  page.on('response', (response: Response): void => {
    if (response.status() >= 400) errors.push(response.status() + ' ' + new URL(response.url()).pathname)
  })
  try {
    const menus: JsonResult<MenuRoute[]> = await api<MenuRoute[]>(page, '/getRouters', (): Promise<void> => login(page))
    indexMenus(menus.data, '')
    console.log('已开启菜单', [...visible].join(' '))
    await suite(page)
    assert.deepEqual(errors, [])
    console.log('完成', tag)
  } catch (error: unknown) {
    const issues: string[] = await page.locator('.el-form-item__error:visible, .el-message__content:visible').allTextContents().catch((): string[] => [])
    const reason: string = (error instanceof Error ? error.stack : String(error)) ?? ''
    console.error('失败', new URL(page.url()).pathname, issues.join(' ').replaceAll(password!, '[redacted]').slice(0, 180), errors.slice(-3))
    console.error(reason.replaceAll(password!, '[redacted]').split('\n').slice(0, 15).join('\n'))
    process.exitCode = 1
  } finally {
    await browser.close()
  }
}

export async function choose(page: Page, label: string, item: string): Promise<void> {
  const area: Locator = field(modal(page), label)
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

  constructor(page: Page, name: string, url: string = '/system/' + name, key: string = name + 'Id') {
    this.page = page
    this.root = '/system/' + name
    this.url = url
    this.list = this.root + '/list'
    this.main = page.locator('main')
    this.dialog = modal(page)
    this.key = key
  }

  async open<T extends JsonRow = JsonRow>(): Promise<T[]> {
    console.log('页面', this.url)
    const result: JsonResult<T[]> = await api<T[]>(this.page, this.list, (): Promise<Response | null> => this.page.goto(origin + this.url))
    await this.main.locator('.table-filters:visible').first().waitFor()
    return result.data
  }

  async search<T extends JsonRow = JsonRow>(label: string, value: string, local: boolean = false): Promise<T[]> {
    const filters: Locator = this.main.locator('.table-filters:visible').last()
    const control: Locator = filters.getByPlaceholder('请输入' + label, {exact: true})
    if (!await control.isVisible()) await action(filters, 'filter').click()
    await control.fill(value)
    const send: () => Promise<void> = (): Promise<void> => action(filters, 'search').click()
    if (local) {await send(); return []}
    const result: JsonResult<T[]> = await api<T[]>(this.page, this.list, send)
    return result.data
  }

  async reset<T extends JsonRow = JsonRow>(): Promise<T[]> {
    const button: Locator = action(this.main.locator('.table-filters:visible').last(), 'reset')
    const result: JsonResult<T[]> = await api<T[]>(this.page, this.list, (): Promise<void> => button.click())
    return result.data
  }

  row(value: string): Locator {return findRow(this.main, value)}
  bar(kind: string): Locator {return action(this.main.locator('.mb8:visible').first(), kind).first()}
  async command(value: string, kind: string, menuLabel?: string): Promise<void> {
    const row: Locator = this.row(value)
    await row.waitFor()
    const button: Locator = action(row, kind)
    if (!menuLabel || await button.count()) return button.click()
    await action(row, 'more').click()
    await this.page.locator('.row-action-menu:visible').getByText(menuLabel, {exact: true}).click()
  }

  async add(): Promise<void> {
    await this.bar('add').click()
    await this.dialog.waitFor()
  }

  async fill(fields: Record<string, string>): Promise<void> {
    for (const [label, value] of Object.entries(fields)) {
      await input(this.dialog, label).fill(value)
    }
  }

  async submit(method: 'add' | 'edit', fail: boolean = false): Promise<JsonRow[] | JsonResult> {
    const save: () => Promise<JsonResult> = (): Promise<JsonResult> => api(this.page, this.root + '/' + method, (): Promise<void> => action(this.dialog, 'confirm').click(), {
      fail, inspect: (body: JsonRow): void => {
        if (method === 'edit') assert(Number.isInteger(body.version), '缺少版本号')
        assert(!('delFlag' in body || 'createBy' in body || 'updateBy' in body))
      }
    })
    if (fail) return save()
    const result: JsonResult<JsonRow[]> = await api<JsonRow[]>(this.page, this.list, save)
    await this.dialog.waitFor({state: 'hidden'})
    console.log('  已提交', method)
    return result.data
  }

  async detail<T extends JsonRow = JsonRow>(value: string): Promise<T> {
    const body: JsonResult<T> = await api<T>(this.page, this.root + '/detail', (): Promise<void> => this.command(value, 'detail'))
    await this.dialog.waitFor()
    await this.dialog.getByText(value, {exact: false}).first().waitFor()
    await closeModal(this.page)
    return body.data
  }

  async edit<T extends JsonRow = JsonRow>(value: string): Promise<T> {
    const response: JsonResult<T> = await api<T>(this.page, this.root + '/detail', (): Promise<void> => this.command(value, 'edit'))
    await this.dialog.waitFor()
    return response.data
  }

  async remove(value: string, fail: boolean = false): Promise<JsonResult | undefined> {
    assert(value.includes(tag), '只删除本轮创建的记录')
    await this.command(value, 'remove')
    const send: () => Promise<JsonResult> = (): Promise<JsonResult> => api(this.page, this.root + '/remove', (): Promise<void> => accept(this.page), {fail})
    if (fail) return send()
    await api(this.page, this.list, send)
    await this.row(value).waitFor({state: 'hidden'})
    console.log('  已删除', value)
  }

  async batchRemove(values: string[]): Promise<void> {
    for (const value of values) {
      assert(value.includes(tag))
      await this.row(value).locator('.el-checkbox').click()
    }
    await this.bar('batchRemove').click()
    await api(this.page, this.list, (): Promise<JsonResult> => api(this.page, this.root + '/remove', (): Promise<void> => accept(this.page), {
      inspect: (body: JsonRow): void => {
        const ids: unknown = body[this.key + 's']
        assert(Array.isArray(ids))
        assert.equal(ids.length, values.length)
        assert(ids.every((id: unknown): id is string => typeof id === 'string'))
      }
    }))
    for (const value of values) await this.row(value).waitFor({state: 'hidden'})
    console.log('  已批量删除', values.length)
  }

  async export(value: string): Promise<void> {
    const [res, download]: [Response, Download, void] = await Promise.all([
      this.page.waitForResponse((r: Response): boolean => new URL(r.url()).pathname.endsWith(this.root + '/export')),
      this.page.waitForEvent('download'), this.bar('export').click()
    ])
    assert.equal(res.request().method(), 'POST')
    const filter: JsonRow = res.request().postDataJSON()
    assert(!('pageNum' in filter || 'pageSize' in filter))
    const book: WorkBook = xlsx.read(await res.body())
    const contents: string = xlsx.utils.sheet_to_csv(book.Sheets[book.SheetNames[0]])
    assert(contents.includes(value), '导出结果缺少筛选内容')
    await download.delete()
    console.log('  导出核验通过')
  }

  async history(value: string): Promise<void> {
    const path: string = this.page.url()
    const log: JsonResult<JsonRow[]> = await api<JsonRow[]>(this.page, '/monitor/operlog/changes', (): Promise<void> => this.command(value, 'history', '变更历史'))
    assert(log.data.length > 0, '未找到变更历史')
    await api(this.page, this.list, (): Promise<Response | null> => this.page.goto(path))
    console.log('  历史记录', log.data.length)
  }
}
