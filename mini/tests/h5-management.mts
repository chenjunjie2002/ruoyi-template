import {strict as assert} from 'node:assert'
import * as XLSX from '@e965/xlsx'
import {testId} from '../../shared/tests/fixtures.ts'
import {readFile} from 'node:fs/promises'
import type {Page, Response, Route, Locator, Download, FileChooser} from 'playwright-core'
import {controls, type Controls, type BrowserSession} from './h5-browser.mts'
import type {Workspace} from './h5-work.mts'

/**
 * 保持服务器注册开关关闭，仅给本次浏览器注册成功回执。
 *
 * @param page - 未登录的本地登录页
 * @param password - 随机测试密码
 * @returns 从注册成功弹窗回到登录页
 */
export async function verifyRegister(page: Page, password: string): Promise<void> {
    const {show, click, fill, confirm, response, checkWidth}: Controls = controls(page)
    console.log('注册页输入校验和成功跳转，注册响应使用浏览器替身')
    await page.goto(new URL('/#/pages/register', page.url()).href)
    await click('.register-btn')
    await show('.feedback-toast').waitFor()
    const id: string = testId()
    await fill('username', id)
    await fill('password', password)
    await fill('confirmPassword', password)
    await checkWidth()
    await page.route('**/qa-api/register', (route: Route): Promise<void> =>
        route.fulfill({json: {code: 200, msg: '注册成功'}}), {times: 1})
    const reply: Response = await response('/register', (): Promise<void> => click('.register-btn'))
    assert.equal(reply.request().postDataJSON().username, id)
    await confirm()
    await show('.login-btn').waitFor()
}

/**
 * 锁屏重载后仍须用本次会话的密码解锁。
 *
 * @param page - 管理员工作台
 * @param password - 隔离账号密码
 * @returns 解锁并回到工作台
 */
export async function verifyLock(page: Page, password: string): Promise<void> {
    const {click, tab, show, response}: Controls = controls(page)
    console.log('个人中心锁屏、刷新和解锁')
    await tab('我的')
    await click('.lock-action')
    await show('.action-btn').waitFor()
    await page.reload()
    await show('.input-item input').fill(password)
    await response('/unlockscreen', (): Promise<void> => click('.action-btn uni-button'))
    await show('.mine-container').waitFor()
    await tab('工作台')
    await show('.work-entry:not([disabled])').waitFor()
}

/**
 * 访问实际工作台和缓存链路，验证二进制工作簿和临时启用的工具。
 *
 * @param page - 管理员工作台
 * @returns 结束后保留原菜单，不写服务端菜单配置
 */
export async function verifyTools(page: Page): Promise<void> {
    const {show, click, response, text, back, loaded, checkWidth, confirm}: Controls = controls(page)
    const home: () => Promise<void> = async (): Promise<void> => {
        await back()
        await show('.work-entry:not([disabled])').waitFor()
    }
    console.log('文件和上传入口、通知阅读、缓存分组与值')
    await click('.work-entry:has-text("文件资源中心")')
    await show('.work-panel .selector').waitFor()
    await checkWidth()
    await home()
    await click('.work-entry:has-text("上传任务")')
    await show('.totals').waitFor()
    await checkWidth()
    await home()
    await click('.work-entry:has-text("通知公告")')
    await loaded()
    await response('/system/notice/readUsers/list', (): Promise<void> => act(page.locator('.record:visible').first(), '阅读用户'))
    await loaded()
    await homeList()
    await home()
    await response('/monitor/cache/getNames', (): Promise<void> => click('.work-entry:has-text("缓存列表")'))
    await response('/monitor/cache/getKeys', (): Promise<void> => click('.key:has-text("sys_dict")'))
    const first: Locator = page.locator('.work-card:visible').first()
    await response('/monitor/cache/getValue', (): Promise<void> => first.locator('.key').click())
    await first.locator('.code').waitFor()
    await checkWidth()
    await first.locator('.mobile-action').click()
    await response('/monitor/cache/clearCacheKey', confirm)
    await click('.mobile-action:has-text("缓存分组")')
    await show('.key:has-text("sys_dict")').waitFor()
    await home()

    console.log('导入模板及用户导出文件')
    const tree: Response = await response('/system/user/deptTree', (): Promise<void> => click('.work-entry:has-text("用户管理")'))
    await loaded()
    const deptId: string = (await tree.json()).data[0].id
    await click('.query-actions uni-button:has-text("更多筛选")')
    await click('#field-departmentTree .uni-select__input-box')
    await page.locator('#field-departmentTree .uni-select__selector-item:visible').first().click()
    const subtree: Response = await response('/system/user/list', (): Promise<void> => click('.action-search'))
    assert.equal(subtree.request().postDataJSON().deptId, deptId)
    await loaded()
    await response('/system/user/list', (): Promise<void> => click('.query-actions uni-button:has-text("重置")'))
    await loaded()
    await click('.list-toolbar uni-button:has-text("隐藏筛选")')
    assert(!await show('.query-actions').isVisible())
    await click('.list-toolbar uni-button:has-text("显示筛选")')
    let template: XLSX.WorkBook | undefined
    for (const label of ['下载模板', '导出']) {
        const [download]: [Download, void] = await Promise.all([page.waitForEvent('download'), click('.list-toolbar uni-button:has-text("' + label + '")')])
        assert.match(download.suggestedFilename(), /\.xlsx$/)
        const bytes: Buffer = await readFile(await download.path())
        assert.equal(bytes.readUInt32LE(0), 0x04034b50)
        if (label === '下载模板') template = XLSX.read(bytes)
        await download.delete()
    }
    assert(template)
    const name: string = testId()
    const sheet: XLSX.WorkSheet = template.Sheets[template.SheetNames[0]]
    XLSX.utils.sheet_add_aoa(sheet, [[deptId, name, name, '', '', '女', '正常']], {origin: 'A2'})
    const buffer: Buffer = XLSX.write(template, {type: 'buffer', bookType: 'xlsx'})
    const [chooser]: [FileChooser, void] = await Promise.all([page.waitForEvent('filechooser'), click('.list-toolbar uni-button:has-text("导入")')])
    await chooser.setFiles({name: 'import.xlsx', buffer, mimeType: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'})
    await click('.confirm-cancel:has-text("仅新增")')
    const added: Response = await response('/system/user/importData', confirm)
    assert.equal(added.request().postDataJSON().updateSupport, false)
    await response('/system/user/list', confirm)
    await loaded()
    await show('#field-userName input').fill(name)
    const filtered: Response = await response('/system/user/list', (): Promise<void> => click('.action-search'))
    const users: {total: number; data: {userName: string}[]} = await filtered.json()
    assert.equal(users.total, 1)
    assert.equal(users.data[0].userName, name)
    await loaded()
    await click('.mobile-action:has-text("全选本页")')
    await click('.list-toolbar uni-button:has-text("删除")')
    const removed: Response = await response('/system/user/remove', confirm)
    assert.equal(removed.request().postDataJSON().userIds.length, 1)
    await loaded()
    await home()

    console.log('通过浏览器菜单替身验证默认隐藏的服务和缓存监控')
    const mock: (route: Route) => Promise<void> = async (route: Route): Promise<void> => {
        const json: {code: number; data: unknown[]} = {code: 200, data: []}
        for (const [component, title] of [['monitor/cache/index', '缓存监控'], ['monitor/server/index', '服务监控'],
            ['monitor/druid/index', '数据监控'], ['tool/swagger/index', '系统接口']]) {
            json.data.push({component, meta: {title}})
        }
        await route.fulfill({json})
    }
    await page.route('**/qa-api/getRouters', mock)
    try {
        await page.reload()
        await show('.work-entry:not([disabled])').waitFor()
        assert(await text('缓存监控').isVisible(), '未加载临时工具菜单')
        for (const label of ['缓存监控', '服务监控']) {
            await click('.work-entry:has-text("' + label + '")')
            await show('.work-card .code').waitFor()
            await checkWidth()
            await home()
        }
        for (const [label, path] of [['数据监控', '/druid/login.html'], ['系统接口', '/swagger-ui/index.html']]) {
            const target: string = '/qa-api' + path
            await page.route('**' + target, (route: Route): Promise<void> =>
                route.fulfill({contentType: 'text/html', body: '<p>内嵌工具测试</p>'}), {times: 1})
            await click('.work-entry:has-text("' + label + '")')
            const frame: Locator = show('.browser-content iframe')
            await frame.waitFor()
            assert.equal(new URL((await frame.getAttribute('src'))!, page.url()).pathname, target)
            await home()
        }
    } finally {
        await page.unroute('**/qa-api/getRouters', mock)
        await page.reload()
        await show('.work-entry:has-text("用户管理"):not([disabled])').waitFor()
    }

    async function homeList(): Promise<void> {
        await back()
        await show('.record').waitFor()
    }
}

/**
 * 触发行内按钮或同名更多菜单操作。
 *
 * @param row - 列表记录
 * @param label - 动作名称
 * @returns 操作触发结果
 */
export async function act(row: Locator, label: string): Promise<void> {
    const direct: Locator = row.locator('[aria-label="' + label + '"]')
    if (await direct.count()) return direct.click()
    await row.locator('[aria-label="更多"]').click()
    await row.locator('.record-menu uni-button').filter({hasText: label}).click()
}

/**
 * 仅操作本轮创建的用户和角色。检查角色、部门、会话和密码之间的联动。
 *
 * @param app - 隔离浏览器会话
 * @param page - 管理员工作台
 * @param work - 该管理员对应的临时业务数据
 * @param id - 临时用户名
 * @param password - 临时账号密码
 * @returns 恢复授权并回到工作台
 */
export async function verifyAccess(app: BrowserSession, page: Page, work: Workspace, id: string, password: string): Promise<void> {
    const {click, text, show, confirm, response, back, loaded, checkWidth}: Controls = controls(page)
    const member: string = '/system/role/authUser/'
    const row: Locator = show('.record:has(.record-title:has-text("' + id + '"))')
    console.log('分配角色、密码重置与在线会话强退')
    await work.open('user')
    await work.search('user')
    for (const label of ['停用', '启用']) {
        await row.locator('.record-actions uni-button').filter({hasText: label}).click()
        const [result]: [Response, Response] = await Promise.all([
            response('/system/user/changeStatus', confirm),
            page.waitForResponse((r: Response): boolean => r.url().endsWith('/system/user/list'))
        ])
        assert(Number.isInteger(result.request().postDataJSON().version))
        await loaded()
    }
    await work.action('分配角色')
    await show('.role-row:has-text("' + id + '")').waitFor()
    await checkWidth()
    await click('.actions .primary')
    await response('/system/user/assignRole', confirm)
    await row.waitFor()
    await work.action('重置密码')
    await show('.work-card input').fill(password)
    await show('.work-card input').press('Enter')
    const reset: Response = await response('/system/user/resetPwd', confirm)
    assert(reset.request().postDataJSON().password === password)
    await row.waitFor()
    await back()
    const account: Page = await app.open(360, 700)
    try {
        const other: Controls = controls(account)
        await other.login(id, password)
        await response('/monitor/online/list', (): Promise<void> => click('.work-entry:has-text("在线用户")'))
        await loaded()
        await act(row, '强退')
        await response('/monitor/online/remove', confirm)
        await account.reload()
        await other.field('username').waitFor()
        await back()
    } finally {
        await account.context().close()
    }
    console.log('角色自定义数据范围、取消授权与重新授权')
    await work.open('role')
    await work.search('role')
    await work.action('数据权限')
    await click('.edit-page .uni-select__input-box')
    await click('.uni-select__selector-item:has-text("自定数据权限")')
    await text('部门权限').click()
    await page.locator('.permission:visible:not(.is-disabled)').last().click()
    await checkWidth()
    const scope: Response = await response('/system/role/dataScope', (): Promise<void> => click('.actions .primary'))
    assert(scope.request().postDataJSON().deptIds.length > 0)
    await row.waitFor()
    await response(member + 'allocatedList', (): Promise<void> => work.action('分配用户'))
    await loaded()
    await act(row, '取消授权')
    await response(member + 'cancel', confirm)
    await loaded()
    await response(member + 'unallocatedList', (): Promise<void> => text('待授权用户').click())
    await loaded()
    await row.locator('.select-row uni-checkbox').click()
    await click('.list-toolbar uni-button:has-text("分配用户")')
    await response(member + 'selectAll', confirm)
    await loaded()
    await response(member + 'allocatedList', (): Promise<void> => text('已授权用户').click())
    await row.waitFor()
    await back()
    await show('.record').waitFor()
    await back()
    await show('.work-entry:not([disabled])').waitFor()
}
