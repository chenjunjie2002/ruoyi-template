import {strict as assert} from 'node:assert'
import type {Page} from 'playwright-core'
import {controls} from './h5-browser.mts'

export async function verifyFilters(page: Page) {
    const {show, click, response, loaded, checkWidth, back} = controls(page)
    console.log('用户加载失败、重试、列设置、日期筛选与重置')
    // 仅首个请求注入失败，重试必须成功访问真实接口。
    await page.route('**/qa-api/system/user/list', route => route.fulfill({
        json: {code: 500, msg: '测试临时故障'}
    }), {times: 1})
    await click('.work-entry:has-text("用户管理")')
    await show('.page-retry').waitFor()
    await response('/system/user/list', () => click('.page-retry'))
    await loaded()
    await click('.column-button')
    const column = page.locator('.column-choice:visible').nth(1)
    await column.click()
    await click('.column-settings-header uni-button')
    await click('.column-button')
    await click('.query-actions uni-button:has-text("更多筛选")')
    const picker = page.locator('.query-date .uni-date-editor:visible').first()
    await picker.click()
    const calendar = show('.uni-calendar__content')
    await calendar.waitFor()
    await click('[aria-label="上个月"]')
    await click('[aria-label="下个月"]')
    const dates = calendar.locator('.uni-calendar-item__weeks-box')
    await dates.nth(10).click()
    await dates.nth(16).click()
    await show('.calendar-feedback').waitFor()
    await click('.uni-date-btn--ok .uni-datetime-picker--btn')
    await show('.query-date .uni-date__icon-clear').waitFor()
    await checkWidth()
    const res = await response('/system/user/list', () => click('.action-search'))
    const values = Object.values(res.request().postDataJSON()).map(String)
    assert(values.some(v => v.endsWith(' 00:00:00')) && values.some(v => v.endsWith(' 23:59:59')))
    await loaded()
    await click('.query-actions uni-button:has-text("更多筛选")')
    await click('.uni-date__icon-clear')
    await response('/system/user/list', () => click('.query-actions uni-button:has-text("重置")'))
    await loaded()
    await back()
    await show('.work-entry').waitFor()
}

export async function verifyLayout(page: Page) {
    const {show, click, response, loaded, checkWidth, back} = controls(page)
    console.log('小屏、横屏、菜单树第二页')
    await page.setViewportSize({width: 320, height: 640})
    await click('.appearance-button')
    await response('/system/menu/list', () => click('.work-entry:has-text("菜单管理")'))
    await loaded()
    await checkWidth()
    const fields = page.locator('.query-field:visible')
    assert.equal(await fields.count(), 1)
    const first = page.locator('.record-title:visible').first()
    const initial = await first.innerText()
    await response('/system/menu/list', () => click('.uni-pagination__btn'))
    await loaded()
    assert.notEqual(await first.innerText(), initial)
    await page.setViewportSize({width: 844, height: 390})
    await fields.nth(2).waitFor()
    assert.equal(await fields.count(), 3)
    await page.locator('.summary:visible').first().click()
    await show('.detail-row').waitFor()
    await checkWidth()
    await back()
    await show('.work-entry').waitFor()
    await click('.appearance-button')
    await page.setViewportSize({width: 390, height: 844})
}

export async function verifyLogs(page: Page, temporaryUser?: string) {
    const {show, click, loaded, response, checkWidth, back, confirm} = controls(page)
    console.log('操作日志、登录日志、变更记录与分页')
    await click('.work-entry:has-text("日志")')
    await loaded()
    for (const [label, path] of [
        ['操作日志', '/monitor/operlog/list'],
        ['登录日志', '/monitor/logininfor/list'],
        ['变更日志', '/monitor/operlog/changes']
    ]) {
        if (!await show('.log-tabs .selected:has-text("' + label + '")').isVisible()) {
            await response(path, () => click('.log-tabs uni-button:has-text("' + label + '")'))
            await loaded()
        }
        const first = page.locator('.summary:visible').first()
        if (!await first.isVisible()) continue
        await first.click()
        await show(path.endsWith('changes') ? '.audit-detail' : '.detail-row').waitFor()
        await checkWidth()
        await first.click()
        if (await show('.uni-pagination').isVisible()) {
            const result = await response(path, () => click('.uni-pagination__btn'))
            assert.equal(result.request().postDataJSON().pageNum, 2)
            await loaded()
        }
        const query = page.locator('.query-field input:visible:enabled').first()
        if (temporaryUser && label === '登录日志') {
            await query.fill(temporaryUser)
            await response(path, () => click('.action-search'))
            await loaded()
            const own = page.locator('.record:visible').filter({has: page.locator('.record-title').filter({hasText: temporaryUser})})
            const count = await own.count()
            assert(count > 0)
            await own.first().locator('[aria-label="删除"]').click()
            await response('/monitor/logininfor/remove', confirm)
            await loaded()
            assert.equal(await own.count(), count - 1)
        }
        await query.fill('qanosuchentry')
        await response(path, () => click('.action-search'))
        await loaded()
        await response(path, () => click('.query-actions uni-button:has-text("重置")'))
        await loaded()
    }
    await back()
    await show('.work-entry').waitFor()
}
