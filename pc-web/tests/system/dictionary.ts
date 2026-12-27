/** 隔离模拟字典预览分页、请求乱序和选项失败，恢复后使用真实服务复查。 */
import type {Page, Locator, Route, Response} from 'playwright-core'
import type {JsonRow, JsonResult} from './support.ts'
import {strict as assert} from 'node:assert'
import {active, action, api, closeModal, Resource, run, tag} from './support.ts'

await run(async (page: Page): Promise<void> => {
  if (!active('dict')) return
  const type: Resource = new Resource(page, 'dict/type', '/system/dict')
  const types: {dictId: string, dictType: string}[] = await type.open()
  const [first, second]: typeof types = types
  assert.ok(second)
  const data: Resource = new Resource(page, 'dict/data', '/system/dict-data/index/' + first.dictId)
  const {dialog}: typeof type = type
  const open: (code: string) => Promise<void> = (code: string): Promise<void> => type.row(code).getByText(code, {exact: true}).click()
  const list: string = '**' + data.list
  const error: (code: number) => (route: Route) => Promise<void> = (code: number): (route: Route) => Promise<void> => (route: Route): Promise<void> => route.fulfill({json: {code, msg: '隔离测试'}})
  const failures: string[] = []
  const total: number = 101
  const rows: { dictCode: string; dictValue: string; dictLabel: string; status: string }[] = Array.from({length: total}, (_: unknown, n: number): { dictCode: string; dictValue: string; dictLabel: string; status: string } => ({
    dictCode: String(9007199254740993n + BigInt(n)), dictValue: String(n),
    dictLabel: tag + n, status: n === total - 1 ? '1' : '0'
  }))
  const full: (route: Route) => Promise<void> = async (route: Route): Promise<void> => {
    const {pageNum, pageSize}: {pageNum: number, pageSize: number} = route.request().postDataJSON()
    await route.fulfill({json: {code: 200, data: rows.slice((pageNum - 1) * pageSize, pageNum * pageSize),
      pageNum, pageSize, total, pages: Math.ceil(total / pageSize)}})
  }
  await page.route(list, full)
  await open(first.dictType)
  await dialog.locator('.dict-item').first().waitFor()
  if (await dialog.locator('.dict-item').count() !== total) failures.push('预览条目缺失')
  await dialog.getByRole('tab', {name: '共计条目'}).click()
  const counts: number[] = (await dialog.locator('.stat-num').allTextContents()).map(Number)
  if (String(counts) !== [total, total - 1, 1].join()) failures.push('统计有误 ' + counts)
  await closeModal(page)
  await page.unroute(list, full)
  await page.route(list, (route: Route): Promise<void> => route.fulfill({json: {code: 200, data: [], pages: 0, total: 0}}), {times: 1})
  await open(first.dictType)
  await dialog.getByText('暂无字典数据', {exact: true}).waitFor()
  await closeModal(page)

  // 第一条请求在关闭后才返回，后开的字典必须只显示第二条请求的结果。
  const delayed: PromiseWithResolvers<void> = Promise.withResolvers<void>()
  await page.route(list, async (route: Route): Promise<void> => {
    await delayed.promise
    await route.fulfill({json: {code: 200, data: [rows[0]], pages: 1, total: 1}})
  }, {times: 1})
  await Promise.all([page.waitForRequest(list), open(first.dictType)])
  await closeModal(page)
  const result: JsonResult = await api(page, data.list, (): Promise<void> => open(second.dictType))
  const previous: Promise<Response> = page.waitForResponse(list)
  delayed.resolve()
  await (await previous).finished()
  await page.evaluate((): Promise<number> => new Promise<number>((done: (value: number) => void): number => requestAnimationFrame((): number => requestAnimationFrame(done))))
  if (await dialog.locator('.dict-item').count() !== result.total || await dialog.getByText(tag + '0').count()) {
    failures.push('已关闭字典覆盖当前字典')
  }
  await closeModal(page)
  for (const code of [403, 500]) {
    await page.route(list, error(code), {times: 1})
    await api(page, data.list, (): Promise<void> => open(first.dictType), {fail: true})
    await dialog.getByText(code === 403 ? '无权限访问' : '加载失败', {exact: true}).waitFor()
    assert.equal(await dialog.getByText('暂无字典数据', {exact: true}).count(), 0)
    if (code === 500) {
      await api(page, data.list, (): Promise<void> => action(dialog, 'retry').click())
      await dialog.locator('.dict-item').first().waitFor()
    } else assert.equal(await action(dialog, 'retry').count(), 0)
    await closeModal(page)
  }

  const options: string = '/system/dict/type/optionselect'
  const main: Locator = data.main
  for (const code of [403, 500]) {
    await page.route('**' + options, error(code), {times: 1})
    await api(page, options, (): Promise<Response | null> => page.goto(new URL(data.url, page.url()).href), {fail: true})
    await main.locator('.table-filters').waitFor()
    const state: Locator = main.locator('.table-error')
    await state.getByText(code === 403 ? '无权限访问' : '加载失败', {exact: true}).waitFor()
    assert(await data.bar('add').isDisabled())
    if (code === 500) {
      await api(page, data.list, (): Promise<void> => action(state, 'refresh').click(), {
        inspect: (body: JsonRow): void => assert.equal(body.dictType, first.dictType)
      })
      assert(await data.bar('add').isEnabled())
    } else assert.equal(await action(state, 'refresh').count(), 0)
  }
  assert.deepEqual(failures, [])
  console.log('  预览跨页与统计、乱序响应、预览和字典类型加载失败与重试通过')
})
