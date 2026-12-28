/** 历法、跳转、单次网络故障恢复。只在 RUOYI_SYNC_HOLIDAYS=1 时调用真实同步功能。 */
import type {Page, Locator, Route, Request, Response} from 'playwright-core'
import {strict as assert} from 'node:assert'
import {run, api, hasRoute, action} from '../system/support.ts'

await run(async (page: Page): Promise<void>=>{
  if (!hasRoute('/tool/calendar')) return
  const detail: string = '/system/holiday/detail'
  const sync: string = '/system/holiday/sync'
  let syncRequests: number = 0
  page.on('request', (request: Request): void => {
    if (new URL(request.url()).pathname.endsWith(sync)) syncRequests++
  })
  const current: number = await page.evaluate((): number=>new Date().getFullYear())
  await api(page,detail,(): Promise<Response | null>=>page.goto(new URL('/tool/calendar',page.url()).href))
  const panel: Locator = page.locator('.holiday-page')
  const selected: Locator = panel.locator('.selection')
  const step: (name: string) => Locator = (name:string): Locator => panel.getByRole('button',{name,exact:true})
  const select: (kind: 'year' | 'month', value: number) => Promise<void> = async (kind:'year'|'month', value:number): Promise<void> => {
    await panel.locator('.navigation .'+kind+' .el-select__wrapper').click()
    await page.locator('.el-select-dropdown:visible').getByText(value+(kind==='year'?' 年':' 月'),{exact:true}).click()
  }
  const faultYear: number=2023
  await page.route('**' + detail, (route: Route): Promise<void> => {
    const body: {year: number} = route.request().postDataJSON()
    return body.year === faultYear ? route.abort('failed') : route.continue()
  })
  await select('year',faultYear)
  await panel.locator('.error').filter({hasText:'后端接口连接异常'}).waitFor()
  await page.unroute('**'+detail)
  await api(page,detail,(): Promise<void>=>step('重试').click())
  await panel.locator('.error').waitFor({state:'hidden'})
  await select('year',2024)
  await select('month',2)
  await panel.locator('.day[aria-label^="2024-02-29"]').press('Enter')
  assert((await selected.innerText()).includes('2024-02-29'))
  for (const [key, date] of [['ArrowRight','2024-03-01'], ['ArrowLeft','2024-02-29'],
    ['PageDown','2024-03-29'], ['PageUp','2024-02-29'], ['ArrowUp','2024-02-22'],
    ['ArrowDown','2024-02-29'], ['Home','2024-02-25'], ['End','2024-03-02']]) {
    await page.keyboard.press(key)
    await panel.locator('.day[aria-label^="' + date + '"][aria-pressed=true]:focus').waitFor()
    assert((await selected.innerText()).includes(date))
  }
  await panel.locator('.day[aria-label^="2024-03-31"]').press('Enter')
  await page.keyboard.press('PageUp')
  assert((await selected.innerText()).includes('2024-02-29'))
  await step('上个月').click()
  assert((await selected.innerText()).includes('2024-01'))
  await panel.locator('.day[aria-label^="2024-01-01"]').press('Enter')
  await page.keyboard.press('ArrowLeft')
  assert((await selected.innerText()).includes('2023-12-31'))
  await page.keyboard.press('ArrowRight')
  await step('下个月').click()
  assert((await selected.innerText()).includes('2024-02'))
  await select('year',2007)
  await select('month',1)
  assert(await step('上个月').isDisabled())
  await panel.locator('.day[aria-label^="2007-01-01"]').press('ArrowLeft')
  assert((await selected.innerText()).includes('2007-01-01'))
  await select('year',current+1)
  await select('month',12)
  assert(await step('下个月').isDisabled())
  const lastDay: string = (current+1)+'-12-31'
  await panel.locator('.day[aria-label^="'+lastDay+'"]').press('Enter')
  await page.keyboard.press('ArrowRight')
  assert((await selected.innerText()).includes(lastDay))
  await step('今天').click()
  assert.equal(syncRequests,0,'查询、重试和跨年只应读取日历')
  const realSync: boolean = process.env.RUOYI_SYNC_HOLIDAYS === '1'
  if (realSync || await action(panel, 'sync').isVisible()) {
    // 默认拦截写入，保留真实年度重读。避免测试环境向外部日历源发请求。
    if (!realSync) await page.route('**' + sync, (route: Route): Promise<void> => route.fulfill({json: {code: 200}}))
    const reload: Promise<Response> = page.waitForResponse((res: Response): boolean =>
      new URL(res.url()).pathname.endsWith(detail) && res.request().postDataJSON().year === current)
    await api(page, sync, (): Promise<void> => action(panel, 'sync').click(), {
      inspect: (body: Record<string, unknown>): void => assert.equal(body.year, current)
    })
    assert.equal((await reload).status(), 200)
    assert.equal(syncRequests,1)
    await page.getByText(current+' 年节假日已同步',{exact:true}).waitFor()
    console.log(realSync ? '真实年度同步并重读通过' : '模拟年度同步后真实日历重读通过')
  }
  for (const mode of ['常见节日','节气','放假调休']) {
    await panel.getByText(mode,{exact:true}).click()
    const period: Locator = panel.locator('.period').first()
    await period.click()
    await panel.locator('.period.active').waitFor()
    assert((await selected.innerText()).includes(String(current)))
  }
  console.log('日历读取重试、闰日、年度边界及日程跳转通过')
})
