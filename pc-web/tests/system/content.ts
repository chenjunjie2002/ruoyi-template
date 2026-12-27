import {strict as assert} from 'node:assert'
import type {Page} from 'playwright-core'
import {REGION_VERSION_CONFLICT_CODE} from '../../../shared/error-code.ts'
import {run, tag, active, Resource, api, action, accept, confirmBox, closeModal, field, input, findRow} from './support.ts'

async function notices(page: Page) {
  const table = new Resource(page, 'notice')
  await table.open()
  await table.search('公告标题', tag)
  const first = tag + 'a', second = tag + 'b', updated = tag + 'c'
  for (const name of [first, second]) {
    await table.add()
    await table.fill({'公告标题': name})
    if (name === first) {
      await action(table.dialog, 'confirm').click()
      const type = field(table.dialog, '公告类型')
      await type.locator('.el-form-item__error').waitFor()
      await page.waitForFunction(el => el.querySelector('.el-form-item__content')?.contains(document.activeElement),
          await type.elementHandle(), {timeout: 3000})
    }
    await field(table.dialog, '公告类型').getByText(name === first ? '通知' : '公告', {exact: true}).click()
    const editor = table.dialog.locator('.ql-editor')
    await editor.click()
    await page.keyboard.press('Control+b')
    await page.keyboard.insertText('正文' + name)
    await page.keyboard.press('Control+b')
    await editor.locator('strong').waitFor()
    if (name === first) {
      await page.keyboard.press('Enter')
      await page.keyboard.insertText('第二段')
      await editor.locator('p').nth(1).filter({hasText: '第二段'}).waitFor({timeout: 3000})
      assert(await table.dialog.isVisible(), '富文本回车应换行并保留编辑状态')
    }
    await table.submit('add')
    await table.row(name).waitFor()
  }
  await table.command(first, 'detail')
  await table.dialog.locator('.notice-content strong').filter({hasText: '正文' + first}).waitFor()
  await closeModal(page)
  const previous = await table.edit(first)
  assert(previous.noticeContent.includes('正文' + first))
  await table.fill({'公告标题': updated})
  await table.dialog.locator('.ql-editor').click()
  await page.keyboard.press('Control+End')
  await page.keyboard.insertText('已更新')
  await table.submit('edit')
  await table.row(updated).waitFor()
  await table.row(updated).getByText(updated, {exact: true}).click()
  await table.dialog.locator('.notice-content').filter({hasText: '已更新'}).waitFor()
  await closeModal(page)
  const bell = page.locator('.notice-trigger:visible').first()
  const panel = page.locator('.notice-popover:visible')
  await bell.hover()
  await panel.locator('.notice-item').filter({hasText: updated}).waitFor()
  await api(page, table.root + '/markRead', () => panel.getByText(updated, {exact: true}).click())
  await table.dialog.locator('.notice-content').filter({hasText: '已更新'}).waitFor()
  await closeModal(page)
  await page.mouse.move(5, 5)
  await bell.hover()
  await panel.locator('.notice-item.is-read').filter({hasText: updated}).waitFor()
  await api(page, table.root + '/markReadAll', () => panel.getByText('全部已读').click(), {
    inspect: body => assert(body.ids.length && body.ids.every((id: unknown) => typeof id === 'string'))
  })
  await panel.locator('.notice-item.is-read').filter({hasText: second}).waitFor()
  await page.mouse.move(5, 5)
  await panel.waitFor({state: 'hidden'})
  for (const name of [updated, second]) {
    const url = table.root + '/readUsers/list'
    const readers = await api(page, url, () => table.command(name, 'readers', '阅读用户'))
    assert(readers.total && readers.total >= 1)
    await findRow(table.dialog, process.env.RUOYI_USER!).waitFor()
    await table.dialog.getByPlaceholder('请输入登录名称/用户名称').fill(process.env.RUOYI_USER!)
    const search = await api(page, url, () => action(table.dialog, 'search').click())
    assert.equal(search.data[0].userName, process.env.RUOYI_USER)
    await api(page, url, () => action(table.dialog, 'reset').click())
    await closeModal(page)
  }
  await table.history(updated)
  await table.search('公告标题', tag)
  await table.batchRemove([updated, second])
  assert.equal((await table.search('公告标题', tag)).length, 0)
}

async function regions(page: Page) {
  const table = new Resource(page, 'region', '/system/region', 'regionCode')
  const existing = await table.open()
  if (existing.length) {
    const viewport = page.viewportSize()!
    try {
      await page.setViewportSize({width: 1280, height: 800})
      const control = table.main.locator('.el-switch:visible').first()
      const state = control.getByRole('switch')
      const checked = await state.isChecked()
      assert(await control.locator('.el-switch__core').evaluate(el => {
        const track = el.getBoundingClientRect()
        const cell = el.closest('.el-table-v2__row-cell')!.getBoundingClientRect()
        return track.left >= cell.left - 1 && track.right <= cell.right + 1
      }), '地区状态列应完整显示开关')
      await state.press('Space')
      const cancel = confirmBox(page).locator('.cancel-danger')
      await cancel.waitFor()
      assert(await state.isDisabled())
      assert.equal(await state.isChecked(), checked, '确认前不能预先改变状态')
      await cancel.click()
      await confirmBox(page).waitFor({state: 'hidden'})
      assert(!await state.isDisabled())
      assert.equal(await state.isChecked(), checked)
    } finally {
      await page.setViewportSize(viewport)
    }
  }
  const free = Array.from({length: 9900}, (_, i) => String(990001 + i)).filter(code => !existing.some(r => r.regionCode === code))
  const [a, b] = free
  const parent = tag + '省', child = tag + '市', edited = tag + '地方'
  await table.add()
  await table.fill({'地区名称': parent, '行政区划代码': '0', '中心经度': '180.1'})
  await action(table.dialog, 'confirm').click()
  await table.dialog.locator('.el-form-item__error').first().waitFor()
  await table.fill({'行政区划代码': a, '地区简称': '测试', '默认邮编': '001234', '中心经度': '110.12300000', '中心纬度': '-2.5'})
  await table.submit('add')
  await table.search('地区名称', tag, true)
  const info = await table.detail(parent)
  assert.equal(info.postalCode, '001234')
  assert.equal(info.centerLongitude, 110.123)
  await table.command(parent, 'add')
  await table.fill({'地区名称': child, '行政区划代码': b})
  await table.submit('add')
  await table.search('地区名称', tag, true)
  const row = await table.edit(child)
  assert.equal(row.parentCode, a)
  assert(await input(table.dialog, '行政区划代码').isDisabled())
  await table.fill({'地区名称': edited, '备注': '行政区划回归'})
  await table.submit('edit')
  await table.search('地区名称', edited, true)
  assert.equal((await table.detail(edited)).version, row.version + 1)
  await table.bar('expand').click()
  await table.row(edited).waitFor({state: 'hidden'})
  await table.bar('expand').click()
  // 另一窗口修改备注，页面保留的旧版本必须被拒绝，自动取回新版本后才能再次切换。
  const other = await page.context().newPage()
  try {
    const current = new Resource(other, 'region')
    await current.open()
    await current.search('地区名称', edited, true)
    await current.edit(edited)
    await current.fill({'备注': '并发修改' + tag})
    await current.submit('edit')
  } finally {
    await other.close()
  }
  await table.row(edited).locator('.el-switch').click()
  const refreshed = page.waitForResponse(res => new URL(res.url()).pathname.endsWith(table.list), {timeout: 8000})
  const [conflict, list] = await Promise.all([
    api(page, table.root + '/status', () => accept(page), {fail: true}),
    refreshed
  ])
  assert.equal(conflict.code, REGION_VERSION_CONFLICT_CODE)
  const current = (await list.json()).data.find((item: {regionCode: string}) => item.regionCode === b)
  assert.equal(current.remark, '并发修改' + tag)
  assert.equal(current.status, '0')
  console.log('  地区并发冲突被拒绝，自动刷新后保留筛选')
  for (const item of [edited, edited, edited, parent]) {
    await table.row(item).locator('.el-switch').click()
    await api(page, table.list, () => api(page, table.root + '/status', () => accept(page)))
  }
  await table.search('地区名称', tag, true)
  assert.equal((await table.detail(edited)).status, '1')
  assert.equal((await table.detail(parent)).status, '1')
  console.log('  新增地区已停用', a, b)
  await action(table.main.locator('.table-filters:visible'), 'reset').click()
}
await run(async page => {
  if (process.env.CASE !== 'region' && active('notice')) await notices(page)
  if (process.env.CASE !== 'notice' && active('region')) await regions(page)
})
