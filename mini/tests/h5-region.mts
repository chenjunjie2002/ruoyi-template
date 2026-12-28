import {strict as assert} from 'node:assert'
import {randomInt} from 'node:crypto'
import type {Page, Response, Route, Locator} from 'playwright-core'
import {testId} from '../../shared/tests/fixtures.ts'
import {expectedSuccessCode} from '../../shared/tests/assertions.ts'
import {disabledStatus, normalStatus, rootRegion} from '../../shared/ui-fields.ts'
import type {Region} from '../../shared/api/system/region.ts'
import {controls, whileSaving, type Controls} from './h5-browser.mts'

/**
 * 从工作台验证地区树、筛选、表单校验与真实写入。地区没有删除能力，只能在一次性隔离库运行。
 *
 * @param page - 已登录管理员的工作台页面
 * @returns 检查完成后回到工作台
 */
export async function verifyRegion(page: Page): Promise<void> {
    const {show, click, field, fill, checkWidth, back, response, confirm}: Controls = controls(page)
    const path: string = '/system/region/'
    const list: Response = await response(path + 'list', (): Promise<void> => click('.work-entry:has-text("地区管理")'))
    const rows: Region[] = (await list.json()).data
    const codes: Set<string> = new Set<string>(rows.map((item: Region): string => item.regionCode))
    let code: string
    do {
        code = String(randomInt(900000, 1000000))
    } while (codes.has(code))
    const name: string = testId()
    const row: Locator = show('.region-row:has(.row-title:has-text("' + name + '"))')
    const action: (label: string) => Promise<void> = (label: string): Promise<void> =>
        row.locator('.row-actions uni-button').filter({hasText: label}).click()
    const search: () => Promise<void> = (): Promise<void> => click('.work-panel .mobile-action:has-text("搜索")')
    const submit: () => Promise<void> = (): Promise<void> => click('.editor-actions .primary')
    async function save(method: 'add' | 'edit' | 'status', act: () => Promise<void>): Promise<Partial<Region>> {
        const [result]: [Response, Response] = await Promise.all([
            response(path + method, act),
            page.waitForResponse((reply: Response): boolean => reply.url().endsWith(path + 'list'))
        ])
        const data: Partial<Region> = result.request().postDataJSON()
        assert.equal(data.regionCode, code)
        if (method === 'add') assert(!('version' in data))
        else assert(Number.isInteger(data.version))
        return data
    }
    await show('.region-row').waitFor()
    await checkWidth()
    await click('.region-head [aria-expanded="false"].mobile-action')
    await show('.region-head [aria-expanded="true"].mobile-action').waitFor()
    await click('.mobile-action:has-text("全部折叠")')
    await click('.mobile-action:has-text("全部展开")')
    await click('.mobile-action:has-text("全部折叠")')
    await fill('regionName', name)
    await search()
    await click('.page-state .mobile-action:has-text("重置筛选")')
    assert.equal(await field('regionName').inputValue(), '')
    await click('.mobile-action:has-text("更多筛选")')
    await field('centerLatitude').waitFor()
    await click('.mobile-action:has-text("收起")')
    await click('.mobile-action:has-text("新增"):not(:has-text("下级"))')
    await submit()
    await show('#field-edit-regionName:has-text("请输入地区名称")').waitFor()
    await fill('edit-regionName', name)
    await fill('edit-regionCode', code)
    await fill('edit-postalCode', '010001')
    await fill('edit-centerLongitude', '120.12345678')
    await submit()
    await show('#field-edit-centerLatitude:has-text("请同时填写经度和纬度")').waitFor()
    await fill('edit-centerLatitude', '-10')
    await checkWidth()
    const created: Partial<Region> = await whileSaving(page, path + 'add', (): Promise<Partial<Region>> => save('add', submit),
        async (): Promise<void> => assert(!await field('edit-regionName').isEditable()))
    assert.equal(created.parentCode, rootRegion)
    assert.equal(created.status, normalStatus)
    assert.equal(created.postalCode, '010001')
    await fill('regionCode', code)
    await search()
    await row.locator('.row-title').click()
    await row.locator('.field-value:has-text("120.12345678")').waitFor()
    const detail: Response = await response(path + 'detail', (): Promise<void> => action('详情'))
    assert.equal((await detail.json()).data.regionName, name)
    await click('.work-card .mobile-action:has-text("关闭")')
    await action('新增下级')
    await show('.parent-value:has-text("' + name + '")').waitFor()
    await click('.parent-value')
    await show('.parent-option.selected').waitFor()
    await back()
    await response(path + 'detail', (): Promise<void> => action('修改'))
    assert(!await field('edit-regionCode').isEditable())
    await fill('edit-regionName', name + '改')
    await fill('edit-centerLongitude', '')
    await fill('edit-centerLatitude', '')
    const changed: Partial<Region> = await save('edit', submit)
    assert.equal(changed.centerLongitude, null)
    assert.equal(changed.centerLatitude, null)
    assert(!('status' in changed))
    await row.locator('.row-title:has-text("' + name + '改")').waitFor()
    for (const [label, status] of [['停用', disabledStatus], ['启用', normalStatus]]) {
        await action(label)
        const result: Partial<Region> = await save('status', confirm)
        assert.equal(result.status, status)
        await row.locator('.status').filter({hasText: status === normalStatus ? '正常' : '停用'}).waitFor()
        const child: Locator = row.locator('.row-actions uni-button:has-text("新增下级")')
        assert.equal(await child.getAttribute('disabled') !== null, status === disabledStatus)
    }
    await checkWidth()
    await back()
    await show('.work-grid').waitFor()
}

/**
 * 验证真实年度读取、选日、翻月和三类年表。手动同步拦截上游写入，回读仍用真实隔离库。
 *
 * @param page - 已登录管理员的工作台页面
 * @returns 检查完成后回到工作台
 */
export async function verifyCalendar(page: Page): Promise<void> {
    const {show, click, checkWidth, back, response}: Controls = controls(page)
    const detail: string = '/system/holiday/detail'
    const sync: string = '/system/holiday/sync'
    await response(detail, (): Promise<void> => click('.work-entry:has-text("节假日日历")'))
    await show('.selection .muted:has-text("同步于")').waitFor()
    const selected: Locator = show('.calendar-cell.selected')
    const today: string | null = await selected.getAttribute('id')
    assert(today && /^day-\d{4}-\d{2}-\d{2}$/.test(today))
    const first: string = today.slice(0, -2) + '01'
    const second: string = today.slice(0, -2) + '02'
    await click('#' + first)
    await show('#' + first + '.selected').press('ArrowRight')
    await show('#' + second + '.selected').waitFor()
    await click('.calendar-bar [aria-label="上个月"]')
    assert.notEqual(await selected.getAttribute('id'), second)
    await click('.calendar-bar [aria-label="下个月"]')
    await show('#' + second + '.selected').waitFor()
    await checkWidth()
    for (const [label, kind] of [['常见节日', 'festival'], ['节气', 'term'], ['放假调休', 'rest']]) {
        await click('.work-panel .mobile-tab:has-text("' + label + '")')
        const item: Locator = page.locator('.agenda .period:has(.' + kind + '):visible').first()
        const key: string | null = await item.getAttribute('id')
        assert(key)
        await item.click()
        await show('#' + key.replace('period-', 'day-') + '.selected').waitFor()
        await checkWidth()
    }
    await click('.calendar-bar .mobile-action:has-text("今天")')
    await show('#' + today + '.selected').waitFor()
    await page.route('**/qa-api' + sync, (route: Route): Promise<void> =>
        route.fulfill({json: {code: expectedSuccessCode, msg: '操作成功'}}), {times: 1})
    const [result]: [Response, Response] = await Promise.all([
        response(sync, (): Promise<void> => click('.year-heading .mobile-action')),
        page.waitForResponse((reply: Response): boolean => reply.url().endsWith(detail)
            && reply.request().postDataJSON().year === Number(today.slice(4, 8)))
    ])
    assert.equal(result.request().postDataJSON().year, Number(today.slice(4, 8)))
    await show('.selection .muted:has-text("同步于")').waitFor()
    await back()
    await show('.work-grid').waitFor()
}
