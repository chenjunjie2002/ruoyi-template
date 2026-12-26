/** 历法、跳转、单次网络故障恢复。RUOYI_SYNC_HOLIDAYS=1 时额外调用真实同步功能。 */
import {strict as assert} from 'node:assert'
import {action, api, hasRoute, run} from '../system/support.ts'

await run(async page => {
    if (!hasRoute('/tool/calendar')) return
    const detail = '/system/holiday/detail'
    const current = await page.evaluate(() => new Date().getFullYear())
    await api(page, detail, () => page.goto(new URL('/tool/calendar', page.url()).href))
    const panel = page.locator('.holiday-page')
    const selected = panel.locator('.selection')
    const step = (name: string) => panel.getByRole('button', {name, exact: true})
    const select = async (kind: 'year' | 'month', value: number) => {
        await panel.locator('.navigation .' + kind + ' .el-select__wrapper').click()
        await page.locator('.el-select-dropdown:visible').getByText(value + (kind === 'year' ? ' 年' : ' 月'), {exact: true}).click()
    }
    const faultYear = 2023
    await page.route('**' + detail, route => route.request().postDataJSON().year === faultYear
        ? route.abort('failed') : route.continue())
    await select('year', faultYear)
    await panel.locator('.error').filter({hasText: '后端接口连接异常'}).waitFor()
    await page.unroute('**' + detail)
    await api(page, detail, () => step('重试').click())
    await panel.locator('.error').waitFor({state: 'hidden'})
    await select('year', 2024)
    await select('month', 2)
    await panel.locator('.day[aria-label^="2024-02-29"]').press('Enter')
    assert((await selected.innerText()).includes('2024-02-29'))
    for (const [key, date] of [['ArrowRight', '2024-03-01'], ['ArrowLeft', '2024-02-29'],
        ['PageDown', '2024-03-29'], ['PageUp', '2024-02-29']]) {
        await page.keyboard.press(key)
        await panel.locator('.day[aria-label^="' + date + '"][aria-pressed=true]:focus').waitFor()
        assert((await selected.innerText()).includes(date))
    }
    await step('上个月').click()
    assert((await selected.innerText()).includes('2024-01'))
    await step('下个月').click()
    assert((await selected.innerText()).includes('2024-02'))
    await select('year', 2007)
    await select('month', 1)
    assert(await step('上个月').isDisabled())
    await select('year', current + 1)
    await select('month', 12)
    assert(await step('下个月').isDisabled())
    await step('今天').click()
    if (process.env.RUOYI_SYNC_HOLIDAYS === '1') {
        await api(page, '/system/holiday/sync', () => action(panel, 'sync').click())
        await page.getByText(current + ' 年节假日已同步', {exact: true}).waitFor()
    }
    for (const mode of ['常见节日', '节气', '放假调休']) {
        await panel.getByText(mode, {exact: true}).click()
        const period = panel.locator('.period').first()
        await period.click()
        await panel.locator('.period.active').waitFor()
        assert((await selected.innerText()).includes(String(current)))
    }
    console.log('日历读取重试、闰日、年度边界及日程跳转通过')
})
