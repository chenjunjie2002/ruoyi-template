/** 隔离模拟字典预览分页、请求乱序和选项失败，恢复后使用真实服务复查。 */
import {strict as assert} from 'node:assert'
import type {Route} from 'playwright-core'
import {active, action, api, closeModal, Resource, run, tag} from './support.ts'

await run(async page => {
  if (!active('dict')) return
  const type = new Resource(page, 'dict/type', '/system/dict')
  const types = await type.open()
  const [first, second] = types
  assert.ok(second)
  const data = new Resource(page, 'dict/data', '/system/dict-data/index/' + first.dictId)
  const {dialog} = type
  const open = (code: string) => type.row(code).getByText(code, {exact: true}).click()
  const list = '**' + data.list
  const error = (code: number) => (route: Route) => route.fulfill({json: {code, msg: '隔离测试'}})
  const failures: string[] = []
  const total = 101
  const rows = Array.from({length: total}, (_, n) => ({
    dictCode: String(9007199254740993n + BigInt(n)), dictValue: String(n),
    dictLabel: tag + n, status: n === total - 1 ? '1' : '0'
  }))
  const full = async (route: Route) => {
    const {pageNum, pageSize} = route.request().postDataJSON()
    await route.fulfill({json: {code: 200, data: rows.slice((pageNum - 1) * pageSize, pageNum * pageSize),
      pageNum, pageSize, total, pages: Math.ceil(total / pageSize)}})
  }
  await page.route(list, full)
  await open(first.dictType)
  await dialog.locator('.dict-item').first().waitFor()
  if (await dialog.locator('.dict-item').count() !== total) failures.push('预览条目缺失')
  await dialog.getByRole('tab', {name: '共计条目'}).click()
  const counts = (await dialog.locator('.stat-num').allTextContents()).map(Number)
  if (String(counts) !== [total, total - 1, 1].join()) failures.push('统计有误 ' + counts)
  await closeModal(page)
  await page.unroute(list, full)
  await page.route(list, route => route.fulfill({json: {code: 200, data: [], pages: 0, total: 0}}), {times: 1})
  await open(first.dictType)
  await dialog.getByText('暂无字典数据', {exact: true}).waitFor()
  await closeModal(page)

  // 第一条请求在关闭后才返回，后开的字典必须只显示第二条请求的结果。
  const delayed = Promise.withResolvers<void>()
  await page.route(list, async route => {
    await delayed.promise
    await route.fulfill({json: {code: 200, data: [rows[0]], pages: 1, total: 1}})
  }, {times: 1})
  await Promise.all([page.waitForRequest(list), open(first.dictType)])
  await closeModal(page)
  const result = await api(page, data.list, () => open(second.dictType))
  const previous = page.waitForResponse(list)
  delayed.resolve()
  await (await previous).finished()
  await page.evaluate(() => new Promise(done => requestAnimationFrame(() => requestAnimationFrame(done))))
  if (await dialog.locator('.dict-item').count() !== result.total || await dialog.getByText(tag + '0').count()) {
    failures.push('已关闭字典覆盖当前字典')
  }
  await closeModal(page)
  for (const code of [403, 500]) {
    await page.route(list, error(code), {times: 1})
    await api(page, data.list, () => open(first.dictType), {fail: true})
    await dialog.getByText(code === 403 ? '无权限访问' : '加载失败', {exact: true}).waitFor()
    assert.equal(await dialog.getByText('暂无字典数据', {exact: true}).count(), 0)
    if (code === 500) {
      await api(page, data.list, () => action(dialog, 'retry').click())
      await dialog.locator('.dict-item').first().waitFor()
    } else assert.equal(await action(dialog, 'retry').count(), 0)
    await closeModal(page)
  }

  const options = '/system/dict/type/optionselect'
  const main = data.main
  for (const code of [403, 500]) {
    await page.route('**' + options, error(code), {times: 1})
    await api(page, options, () => page.goto(new URL(data.url, page.url()).href), {fail: true})
    await main.locator('.table-filters').waitFor()
    const state = main.locator('.table-error')
    await state.getByText(code === 403 ? '无权限访问' : '加载失败', {exact: true}).waitFor()
    assert(await data.bar('add').isDisabled())
    if (code === 500) {
      await api(page, data.list, () => action(state, 'refresh').click(), {
        inspect: body => assert.equal(body.dictType, first.dictType)
      })
      assert(await data.bar('add').isEnabled())
    } else assert.equal(await action(state, 'refresh').count(), 0)
  }
  assert.deepEqual(failures, [])
  console.log('  预览跨页与统计、乱序响应、预览和字典类型加载失败与重试通过')
})
