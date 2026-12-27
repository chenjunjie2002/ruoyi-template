import {strict as assert} from 'node:assert'
import {run, active, Resource, api, action, closeModal} from './support.ts'

async function organization(user: Resource) {
  const {page, main} = user
  const panel = main.locator('.tree-sidebar')
  const byLabel = (label: string) => panel.getByRole('button', {name: label, exact: true})
  const checkTooltip = async (label: string, neighbor: string) => {
    await byLabel(label).hover()
    await page.getByRole('tooltip').filter({hasText: label}).first().waitFor({timeout: 5000})
    assert(await byLabel(neighbor).evaluate(el => {
      const rect = el.getBoundingClientRect()
      return el.contains(document.elementFromPoint(rect.left + rect.width / 2, rect.top + rect.height / 2))
    }), label + '的提示框遮挡了' + neighbor)
  }
  await byLabel('收起').click()
  await byLabel('展开').click()
  await checkTooltip('收起全部', '刷新')
  await byLabel('收起全部').click()
  await byLabel('展开全部').click()
  await checkTooltip('刷新', '收起')
  const result = await api(page, user.root + '/deptTree', () => byLabel('刷新').click())
  const parent = result.data.find((item: {disabled: boolean}) => !item.disabled)
  assert(parent)
  const keyword = panel.getByPlaceholder('请输入部门名称')
  await keyword.fill(parent.label)
  await api(page, user.list, () => panel.locator('.node-label').getByText(parent.label, {exact: true}).first().click(), {
    inspect: body => assert.equal(body.deptId, parent.id)
  })
  await keyword.clear()
  await user.reset()
  const name = process.env.RUOYI_USER!
  const account = (await user.search('用户名称', name)).find(row => row.userName === name)
  assert(account)
  const filters = main.locator('.table-filters')
  await action(filters, 'filter').click()
  await filters.getByPlaceholder('请输入用户编号').fill(account.userId)
  const result2 = await api(page, user.list, () => action(filters, 'search').click(), {
    inspect: body => assert.equal(body.filterUserId, account.userId)
  })
  assert.deepEqual(result2.data.map((row: {userId: string}) => row.userId), [account.userId])
  await api(page, user.root + '/detail', () => user.row(name).getByText(name, {exact: true}).first().click())
  await user.dialog.getByText(name, {exact: true}).first().waitFor()
  await closeModal(page)
  if (await action(filters, 'collapse').isVisible()) await action(filters, 'collapse').click()
  await user.reset()
  console.log('  部门树展开、筛选、重置、用户高级搜索和账号查看通过')
}

async function dateRange(user: Resource) {
  const {page, main} = user
  const filters = main.locator('.table-filters:visible').first()
  const range = filters.locator('.filter-range').first()
  if (!await range.isVisible()) await action(filters, 'filter').click()
  const start = range.locator('input').first()
  const panel = page.locator('.filter-range-panel:visible')
  const month = panel.locator('.el-date-table:visible').first()
  const day = (n: number) => month.locator('td.available .el-date-table-cell__text')
      .filter({hasText: new RegExp('^' + n + '$')})
  await start.click()
  await day(10).click()
  await page.keyboard.press('Escape')
  await panel.waitFor({state: 'hidden'})
  assert.equal(await start.inputValue(), '')
  await start.click()
  await day(16).click()
  await day(10).click()
  assert(await panel.evaluate(el => {
    const box = el.getBoundingClientRect()
    if (box.x < -1 || box.right > innerWidth + 1 || box.bottom > innerHeight + 1) return false
    return [...el.querySelectorAll('.holiday-cell')].every(cell => {
      const number = cell.querySelector('.el-date-table-cell__text')!.getBoundingClientRect()
      return [...cell.querySelectorAll('.day-mark,.festival-label')].every(label => {
        const mark = label.getBoundingClientRect()
        return !mark.width || mark.left >= number.right || mark.right <= number.left
            || mark.bottom <= number.top || mark.top >= number.bottom
      })
    })
  }), '日期浮层越界或数字与节日标记重叠')
  await page.keyboard.press('Enter')
  await panel.waitFor({state: 'hidden'})
  const viewport = page.viewportSize()
  try {
    for (const size of [{width: 844, height: 390}, {width: 568, height: 320}]) {
      await page.setViewportSize(size)
      await start.click()
      const header = panel.locator('.el-date-range-picker__time-header input')
      for (const i of [1, 3]) {
        await header.nth(i).click()
        const confirm = panel.locator('.el-time-panel:visible .el-time-panel__btn.confirm')
        await confirm.waitFor()
        // 点击前就能命中，不能依赖浏览器自动把隐藏在底栏下面的按钮滚进视区。
        await page.waitForFunction(() => {
          const buttons = [...document.querySelectorAll('.filter-range-panel .el-time-panel button')]
              .filter(button => button.getClientRects().length)
          return buttons.length === 2 && buttons.every(button => {
            const box = button.getBoundingClientRect()
            return button.contains(document.elementFromPoint(box.x + box.width / 2, box.y + box.height / 2))
          })
        })
        await confirm.click()
        await confirm.waitFor({state: 'hidden'})
      }
      await page.keyboard.press('Escape')
      await panel.waitFor({state: 'hidden'})
    }
  } finally {
    if (viewport) await page.setViewportSize(viewport)
  }
  await api(page, user.list, () => action(filters, 'search').click(), {
    inspect: body => {
      assert.match(body.beginCreateTime, /-10 00:00:00$/)
      assert.match(body.endCreateTime, /-16 23:59:59$/)
    }
  })
  await user.reset()
  console.log('  日期浮层、取消、反选与起止时间通过')
}

async function compactSelection({page, main}: Resource) {
  const viewport = page.viewportSize()!
  try {
    await page.setViewportSize({width: 390, height: 844})
    const table = main.locator('.virtual-table.is-card-list')
    const row = table.locator('.el-table-v2__row').first()
    const top = () => table.evaluate(el => el.getBoundingClientRect().top)
    await row.waitFor()
    const badge = row.locator('.el-tag').first()
    assert(await badge.evaluate(el => {
      const style = getComputedStyle(el)
      return style.backgroundImage.includes('radial-gradient') && style.animationName === 'none' &&
        parseFloat(style.borderRadius) >= el.clientHeight / 2 && el.scrollWidth <= el.clientWidth + 1
    }), '窄屏状态标签保持静态圆边，文字完整')
    const before = await top()
    await row.locator('.el-checkbox').click()
    const clear = main.locator('.selection-status').getByRole('button', {name: '取消本页选择'})
    await clear.waitFor()
    assert(await row.locator('.el-checkbox__inner').evaluate(el => getComputedStyle(el).backgroundImage.includes('gradient(')))
    assert(Math.abs(await top() - before) < 1, '勾选后工具栏换行挤动表格')
    await clear.hover()
    assert(await row.evaluate(el => el.classList.contains('is-selected') && getComputedStyle(el).backgroundImage.includes('gradient(')))
    await clear.click()
    await clear.waitFor({state: 'hidden'})
    assert.equal(await table.locator('.el-table-v2__row.is-selected').count(), 0)
    assert(Math.abs(await top() - before) < 1, '清空选择后表格位置变化')
  } finally {
    await page.setViewportSize(viewport)
  }
}

async function toolbar(resource: Resource) {
  const {main, page} = resource
  const tools = main.locator('.table-tool-actions:visible').first()
  await action(tools, 'search').click()
  await main.locator('.table-filters').waitFor({state: 'hidden'})
  await action(tools, 'search').click()
  await main.locator('.table-filters').waitFor()
  await action(tools, 'columns').click()
  const pop = page.locator('.table-columns-popover:visible')
  const item = pop.locator('.el-checkbox.is-checked:not(.is-disabled)').first()
  await item.waitFor()
  assert(await item.locator('.el-checkbox__inner').evaluate(el => getComputedStyle(el).backgroundImage.includes('gradient(')))
  const count = await pop.locator('.el-checkbox.is-checked').count()
  await item.click()
  assert.equal(await pop.locator('.el-checkbox.is-checked').count(), count - 1)
  await pop.getByText('恢复默认').click()
  assert.equal(await pop.locator('.el-checkbox.is-checked').count(), count)
  await action(tools, 'columns').click()
  await pop.waitFor({state: 'hidden'})
  return api(page, resource.list, () => action(tools, 'refresh').click())
}

async function scope(resource: Resource, source: string) {
  const {page, main} = resource
  const path = '/monitor/operlog/changes'
  const result = await api(page, path, () => resource.bar('changes').click(), {
    inspect: body => assert.equal(body.sourceKey, source)
  })
  if (result.data.length) {
    await api(page, path, () => action(main, 'detail').first().click(), {inspect: body => assert(body.eventId)})
    await resource.dialog.locator('.event-summary').waitFor()
    await closeModal(page)
  }
  await action(main, 'back').click()
  await page.waitForURL('**' + resource.url)
  await resource.bar('changes').waitFor()
  console.log('  工具栏、变更日志、详情和返回通过')
}

async function pager(resource: Resource) {
  const {main, page} = resource
  const pager = main.locator('.el-pagination:visible').first()
  const next = pager.locator('.btn-next')
  if (await next.isEnabled()) {
    const second = await api(page, resource.list, () => next.click())
    assert.equal(second.pageNum, 2)
    assert(second.data.length)
    const first = await api(page, resource.list, () => pager.locator('.btn-prev').click())
    assert.equal(first.pageNum, 1)
    assert.notDeepEqual(first.data, second.data)
    console.log('  跨页通过')
  }
  await pager.locator('.el-select__wrapper').click()
  const changed = await api(page, resource.list, () => page.locator('.el-select-dropdown:visible .el-select-dropdown__item').filter({hasText: /^20/}).click())
  assert.equal(changed.pageSize, 20)
}

await run(async page => {
  for (const name of ['user', 'role', 'menu', 'dept', 'post', 'dict', 'config', 'notice']) {
    if (process.env.CASE && name !== process.env.CASE) continue
    if (!active(name)) continue
    const resource = name === 'dict' ? new Resource(page, 'dict/type', '/system/dict', 'dictId') : new Resource(page, name)
    await resource.open()
    if (name === 'user') {
      await organization(resource)
      await dateRange(resource)
    }
    const result = await toolbar(resource)
    if (name === 'dict' && result.total) await compactSelection(resource)
    if (result.total && result.pageSize) await pager(resource)
    await scope(resource, name)
  }
})
