import {strict as assert} from 'node:assert'
import type {Page} from 'playwright-core'
import {controls} from './h5-browser.mts'

export async function verifyFilters(page: Page) {
    const {show, click, response, loaded, checkWidth, back, tab} = controls(page)
    console.log('工作台信息失败、重试、用户列表与详情、列设置、日期筛选与重置')
    await tab('我的')
    await show('.mine-container').waitFor()
    await page.route('**/qa-api/getInfo', route => route.fulfill({
        json: {code: 500, msg: '测试工作台信息读取失败'}
    }), {times: 1})
    await response('/getInfo', () => tab('工作台'), false)
    await show('.work-page .page-retry').waitFor()
    assert.equal(await page.locator('.work-entry:visible').count(), 0)
    await response('/getInfo', () => click('.work-page .page-retry'))
    const users = show('.work-entry:has-text("用户管理")')
    await users.waitFor()
    await users.locator('.module-glyph img').evaluate(img => (img as HTMLImageElement).decode())
    // 仅首个请求注入失败，重试必须成功访问真实接口。
    await page.route('**/qa-api/system/user/list', route => route.fulfill({
        json: {code: 500, msg: '测试临时故障'}
    }), {times: 1})
    const keyword = show('.work-search input')
    const searchField = show('.work-search .uni-easyinput__content')
    const fieldStyle = () => searchField.evaluate(el => ({
        height: el.getBoundingClientRect().height,
        image: getComputedStyle(el).backgroundImage
    }))
    const idle = await fieldStyle()
    await keyword.fill('找不到的菜单')
    await show('.work-search .uni-easyinput__content.is-focused').waitFor()
    const focused = await fieldStyle()
    assert.equal(focused.height, idle.height)
    assert(focused.image.includes('radial-gradient') && focused.image !== idle.image, '聚焦时应显示边缘反光')
    await click('.work-page .page-retry')
    // 快速替换输入后立即回车，不能用节流前的搜索词判断结果数。
    await keyword.fill('管理')
    await keyword.fill('用户管理')
    await keyword.press('Enter')
    const retry = show('.list-status uni-button:has-text("重新加载")')
    await retry.waitFor()
    await response('/system/user/list', () => retry.click())
    await loaded()
    const first = page.locator('.record:visible').first()
    await page.route('**/qa-api/system/user/detail', route => route.fulfill({
        json: {code: 500, msg: '测试详情读取失败'}
    }), {times: 1})
    await response('/system/user/detail', () => first.locator('.summary').click(), false)
    await response('/system/user/detail', () => first.locator('.detail .page-retry').click())
    await first.locator('.detail-row').first().waitFor()
    await first.locator('.detail .field-icon img').first().evaluate(img => (img as HTMLImageElement).decode())
    assert(await first.evaluate(row => row.classList.contains('expanded') && getComputedStyle(row).backgroundImage.includes('gradient(')))
    await first.locator('.summary').click()
    await click('.column-button')
    const column = page.locator('.column-choice:visible').nth(1)
    const tick = column.locator('.choice-check.is-checked')
    assert(await tick.evaluate(el => getComputedStyle(el).backgroundImage.includes('gradient(')))
    await column.click()
    await tick.waitFor({state: 'detached'})
    assert(await show('.column-choice.is-disabled .choice-check.is-checked').isVisible(), '主列不可取消勾选')
    await click('.column-settings-header uni-button')
    await tick.waitFor()
    await tick.click()
    await tick.waitFor({state: 'detached'})
    await column.locator('.choice-check').click()
    await tick.waitFor()
    await click('.column-button')
    await click('.query-actions uni-button:has-text("更多筛选")')
    const picker = page.locator('.query-date .uni-date-editor:visible').first()
    // 当前月份可能连带查询相邻年度，仅让当前年度失败，重试仍访问隔离后端。
    const currentYear = await page.evaluate(() => new Date().getFullYear())
    const calendarApi = '**/qa-api/system/holiday/detail'
    await page.route(calendarApi, route => route.request().postDataJSON().year === currentYear
        ? route.fulfill({json: {code: 500, msg: '测试年度日历读取失败'}}) : route.continue())
    await picker.click()
    const calendar = show('.uni-calendar__content')
    await calendar.waitFor()
    assert(await show('.query-date.is-focused .uni-date-editor--x').evaluate(el => getComputedStyle(el).backgroundImage.includes('radial-gradient')))
    const retryCalendar = calendar.locator('.range-notice uni-button:has-text("重试")')
    await retryCalendar.waitFor()
    await page.unroute(calendarApi)
    const [retried] = await Promise.all([
        page.waitForResponse(r => r.url().endsWith('/system/holiday/detail') && r.request().postDataJSON().year === currentYear),
        retryCalendar.click()
    ])
    assert.equal((await retried.json()).code, 200)
    await click('[aria-label="上个月"]')
    await click('[aria-label="下个月"]')
    const dates = calendar.locator('.uni-calendar-item__weeks-box')
    const confirmRange = show('.uni-date-btn--ok .uni-datetime-picker--btn')
    assert(await confirmRange.evaluate(button => button.hasAttribute('disabled')))
    // 反向选择，覆盖单日、区间和已选周在横屏的滚动定位。
    const day = async (i: number) => (await dates.nth(i).getAttribute('aria-label'))?.slice(0, 10)
    const start = await day(10), end = await day(16)
    await dates.nth(16).click()
    assert.equal(await confirmRange.innerText(), '确认单日')
    await dates.nth(10).click()
    const viewport = page.viewportSize()
    try {
        for (const size of [{width: 320, height: 550}, {width: 568, height: 320}]) {
            await page.setViewportSize(size)
            await page.waitForFunction(() => {
                const root = document.querySelector('.uni-calendar__content')
                const grid = root?.querySelector('.calendar-days')?.getBoundingClientRect()
                const chosen = root?.querySelectorAll('.uni-calendar-item__weeks-box')[10]?.getBoundingClientRect()
                if (!grid || !chosen || chosen.y < grid.y - 1 || chosen.bottom > grid.bottom + 1) return false
                return ['.calendar-cancel', '.uni-datetime-picker--btn', '.calendar-feedback'].every(css => {
                    const box = root?.querySelector(css)?.getBoundingClientRect()
                    return box && box.width && box.y >= 0 && box.bottom <= innerHeight + 1 && box.right <= innerWidth + 1
                })
            })
            await checkWidth()
        }
    } finally {
        if (viewport) await page.setViewportSize(viewport)
    }
    await confirmRange.click()
    await calendar.waitFor({state: 'hidden'})
    const committed = await picker.innerText()
    await picker.click()
    await dates.nth(20).click()
    await click('.calendar-cancel')
    await calendar.waitFor({state: 'hidden'})
    assert(!await show('.query-date.is-focused').isVisible())
    assert.equal(await picker.innerText(), committed)
    await show('.query-date .uni-date__icon-clear').waitFor()
    await checkWidth()
    const res = await response('/system/user/list', () => click('.action-search'))
    const {beginCreateTime, endCreateTime} = res.request().postDataJSON()
    assert.equal(beginCreateTime, start + ' 00:00:00')
    assert.equal(endCreateTime, end + ' 23:59:59')
    await loaded()
    await click('.query-actions uni-button:has-text("更多筛选")')
    await click('.uni-date__icon-clear')
    await response('/system/user/list', () => click('.query-actions uni-button:has-text("重置")'))
    await loaded()
    await response('/getInfo', back)
    await show('.work-entry:has-text("用户管理")').waitFor()
    await keyword.fill('')
    await show('.work-entry:has-text("菜单管理")').waitFor()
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
    // 先展开第一条，把响应延后到第二条之后，确保旧详情不会覆盖当前展开行。
    const records = page.locator('.record:visible')
    const gate = Promise.withResolvers<void>()
    const path = '/system/menu/detail'
    await page.route('**/qa-api' + path, async route => {
        await gate.promise
        await route.continue()
    }, {times: 1})
    const [slow] = await Promise.all([
        page.waitForRequest(r => r.url().endsWith(path)),
        records.first().locator('.summary').click()
    ])
    const second = records.nth(1)
    const title = second.locator('.detail-row .detail-value').first()
    let firstDone = false
    const delayed = slow.response().then(result => {
        firstDone = true
        return result
    })
    const name = await second.locator('.record-title').innerText()
    try {
        await response(path, () => second.locator('.summary').click())
        await title.waitFor()
        assert(!firstDone)
    } finally {
        gate.resolve()
    }
    const previous = await delayed
    assert(previous && (await previous.json()).code === 200)
    await page.evaluate(() => new Promise(done => requestAnimationFrame(() => requestAnimationFrame(done))))
    assert((await title.innerText()).includes(name))
    await checkWidth()
    await back()
    await show('.work-entry').waitFor()
    await click('.appearance-button')
    await page.setViewportSize({width: 390, height: 844})
}

// verifyAccount 的真实资料冲突会生成可清理的失败记录。只删除本轮临时账号自己的记录。
export async function verifyOperationLog(page: Page, actor: string) {
    const {show, click, loaded, response, back, field, fill, confirm} = controls(page)
    const list = '/monitor/operlog/list'
    const changes = '/monitor/operlog/changes'
    const records = page.locator('.record:visible')
    const reset = () => click('.query-actions uni-button:has-text("重置")')
    const operation = () => new URLSearchParams(new URL(page.url()).hash.split('?')[1]).get('operationId')
    console.log('操作日志错误详情、按选定编号删除临时账号的日志及变更记录联动')
    await response(list, () => click('.work-entry:has-text("日志")'))
    await loaded()
    if (!await field('operName').isVisible()) await click('.query-actions uni-button:has-text("更多筛选")')
    await fill('operName', actor)
    const search = await response(list, () => click('.action-search'))
    assert.equal(search.request().postDataJSON().operName, actor)
    const before = await search.json()
    await loaded()
    type Log = {operId: string, operName: string, clearable: boolean, status: number, changeEventId?: string}
    const failedStatus = 1
    const failed = before.data.findIndex((row: Log) => row.clearable && row.operName === actor && row.status === failedStatus)
    assert(failed >= 0)
    const item = records.nth(failed)
    const operId = before.data[failed].operId
    const detail = await response('/monitor/operlog/detail', () => item.locator('.summary').click())
    assert.equal(detail.request().postDataJSON().operId, operId)
    assert((await detail.json()).data.errorMsg)
    await item.locator('.log-message').filter({hasText: /[^\s-]/}).waitFor()
    await item.locator('.summary').click()
    const remove = item.locator('[aria-label="删除"]')
    await remove.click()
    await click('.confirm-cancel')
    await remove.click()
    const [deleted, refreshed] = await Promise.all([
        response('/monitor/operlog/remove', confirm),
        page.waitForResponse(r => r.url().endsWith(list))
    ])
    assert.deepEqual(deleted.request().postDataJSON().operIds, [operId])
    const after = await refreshed.json()
    assert.equal(after.code, 200)
    assert.equal(after.total, before.total - 1)
    assert(!after.data.some((row: Log) => row.operId === operId))
    await loaded()
    const recent = await (await response(list, reset)).json()
    await loaded()
    const index = recent.data.findIndex((row: Log) => row.changeEventId)
    assert(index >= 0)
    const id = recent.data[index].changeEventId
    const linked = await response(changes, () => records.nth(index).locator('[aria-label*="变更"]').click())
    assert.equal(linked.request().postDataJSON().operationId, id)
    await loaded()
    assert.equal(operation(), id)
    const again = await response(changes, () => page.reload())
    assert.equal(again.request().postDataJSON().operationId, id)
    await loaded()
    await response(changes, reset)
    await loaded()
    assert.equal(operation(), null)
    const cleared = await response(changes, () => page.reload())
    assert.equal(cleared.request().postDataJSON().operationId, undefined)
    await loaded()
    await back()
    await show('.work-entry').waitFor()
}

export async function verifyLogs(page: Page, temporaryUser?: string) {
    const {show, click, loaded, response, checkWidth, back, confirm} = controls(page)
    console.log('操作日志、登录日志、变更记录与分页')
    await click('.work-entry:has-text("日志")')
    await loaded()
    for (const [label, type, path] of [
        ['操作日志', 'operlog', '/monitor/operlog/list'],
        ['登录日志', 'logininfor', '/monitor/logininfor/list'],
        ['变更日志', 'changes', '/monitor/operlog/changes']
    ]) {
        if (!await show('.log-tabs .selected:has-text("' + label + '")').isVisible()) {
            await response(path, () => click('.log-tabs uni-button:has-text("' + label + '")'))
            await loaded()
            assert.equal(new URLSearchParams(new URL(page.url()).hash.split('?')[1]).get('type'), type)
            if (type === 'logininfor') {
                await page.goBack()
                await show('.work-entry').waitFor()
                await response(path, () => page.goForward())
                await loaded()
                assert.equal(await show('.log-tabs .selected').innerText(), label)
            }
            await response(path, () => page.reload())
            await loaded()
            assert.equal(await show('.log-tabs .selected').innerText(), label)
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
            const before = await (await response(path, () => click('.action-search'))).json()
            await loaded()
            const own = page.locator('.record:visible').filter({has: page.locator('.record-title').filter({hasText: temporaryUser})})
            assert(before.total > 0 && before.data[0].userName === temporaryUser)
            assert.equal(await own.count(), before.data.length)
            await own.first().locator('[aria-label="删除"]').click()
            await click('.confirm-cancel')
            await own.first().locator('[aria-label="删除"]').click()
            const [removed, refreshed] = await Promise.all([
                response('/monitor/logininfor/remove', confirm),
                page.waitForResponse(res => res.url().endsWith(path))
            ])
            assert.deepEqual(removed.request().postDataJSON().infoIds, [before.data[0].infoId])
            const after = await refreshed.json()
            assert.equal(after.code, 200)
            assert.equal(after.total, before.total - 1)
            assert.equal(after.pageNum, 1)
            assert(!after.data.some((row: {infoId: string}) => row.infoId === before.data[0].infoId))
            await loaded()
            // 满页时下一条会补位，不能以当前页的行数差推断删除结果。
            assert.equal(await own.count(), Math.min(after.pageSize, after.total))
            console.log('登录日志按选定编号删除，核对分页补位', before.total, after.total)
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
