import type {Page, Locator} from 'playwright-core'
import type {JsonRow, JsonResult, TestUser} from './support.ts'
import {strict as assert} from 'node:assert'
import {run, active, Resource, api, action, closeModal} from './support.ts'

async function organization(user: Resource): Promise<void> {
  const {page, main}: typeof user = user
  const panel: Locator = main.locator('.tree-sidebar')
  const byLabel: (label: string) => Locator = (label: string): Locator => panel.getByRole('button', {name: label, exact: true})
  const checkTooltip: (label: string, neighbor: string) => Promise<void> = async (label: string, neighbor: string): Promise<void> => {
    await byLabel(label).hover()
    await page.getByRole('tooltip').filter({hasText: label}).first().waitFor({timeout: 5000})
    assert(await byLabel(neighbor).evaluate((el: HTMLElement | SVGElement): boolean => {
      const rect: DOMRect = el.getBoundingClientRect()
      return el.contains(document.elementFromPoint(rect.left + rect.width / 2, rect.top + rect.height / 2))
    }), label + '的提示框遮挡了' + neighbor)
  }
  await byLabel('收起').click()
  await byLabel('展开').click()
  await checkTooltip('收起全部', '刷新')
  await byLabel('收起全部').click()
  await byLabel('展开全部').click()
  await checkTooltip('刷新', '收起')
  type DeptNode = {disabled: boolean, id: string, label: string}
  const result: JsonResult<DeptNode[]> = await api<DeptNode[]>(page, user.root + '/deptTree', (): Promise<void> => byLabel('刷新').click())
  const parent: DeptNode | undefined = result.data.find((item: {disabled: boolean}): boolean => !item.disabled)
  assert(parent)
  const keyword: Locator = panel.getByPlaceholder('请输入部门名称')
  await keyword.fill(parent.label)
  await api(page, user.list, (): Promise<void> => panel.locator('.node-label').getByText(parent.label, {exact: true}).first().click(), {
    inspect: (body: JsonRow): void => assert.equal(body.deptId, parent.id)
  })
  await keyword.clear()
  await user.reset()
  const name: string = process.env.RUOYI_USER!
  const account: TestUser | undefined = (await user.search<TestUser>('用户名称', name)).find((row: JsonRow): boolean => row.userName === name)
  assert(account)
  const filters: Locator = main.locator('.table-filters')
  await action(filters, 'filter').click()
  await filters.getByPlaceholder('请输入用户编号').fill(account.userId)
  const result2: JsonResult<TestUser[]> = await api<TestUser[]>(page, user.list, (): Promise<void> => action(filters, 'search').click(), {
    inspect: (body: JsonRow): void => assert.equal(body.filterUserId, account.userId)
  })
  assert.deepEqual(result2.data.map((row: {userId: string}): string => row.userId), [account.userId])
  await api(page, user.root + '/detail', (): Promise<void> => user.row(name).getByText(name, {exact: true}).first().click())
  await user.dialog.getByText(name, {exact: true}).first().waitFor()
  await closeModal(page)
  if (await action(filters, 'collapse').isVisible()) await action(filters, 'collapse').click()
  await user.reset()
  console.log('  部门树展开、筛选、重置、用户高级搜索和账号查看通过')
}

async function dateRange(user: Resource): Promise<void> {
  const {page, main}: typeof user = user
  const filters: Locator = main.locator('.table-filters:visible').first()
  const range: Locator = filters.locator('.filter-range').first()
  if (!await range.isVisible()) await action(filters, 'filter').click()
  const start: Locator = range.locator('input').first()
  const panel: Locator = page.locator('.filter-range-panel:visible')
  const month: Locator = panel.locator('.el-date-table:visible').first()
  const day: (n: number) => Locator = (n: number): Locator => month.locator('td.available .el-date-table-cell__text')
      .filter({hasText: new RegExp('^' + n + '$')})
  await start.click()
  await day(10).click()
  await page.keyboard.press('Escape')
  await panel.waitFor({state: 'hidden'})
  assert.equal(await start.inputValue(), '')
  await start.click()
  await day(16).click()
  await day(10).click()
  assert(await panel.evaluate((el: HTMLElement | SVGElement): boolean => {
    const box: DOMRect = el.getBoundingClientRect()
    if (box.x < -1 || box.right > innerWidth + 1 || box.bottom > innerHeight + 1) return false
    return [...el.querySelectorAll('.holiday-cell')].every((cell: Element): boolean => {
      const number: DOMRect = cell.querySelector('.el-date-table-cell__text')!.getBoundingClientRect()
      return [...cell.querySelectorAll('.day-mark,.festival-label')].every((label: Element): boolean => {
        const mark: DOMRect = label.getBoundingClientRect()
        return !mark.width || mark.left >= number.right || mark.right <= number.left
            || mark.bottom <= number.top || mark.top >= number.bottom
      })
    })
  }), '日期浮层越界或数字与节日标记重叠')
  await page.keyboard.press('Enter')
  await panel.waitFor({state: 'hidden'})
  const viewport: { width: number; height: number } | null = page.viewportSize()
  try {
    for (const size of [{width: 844, height: 390}, {width: 568, height: 320}]) {
      await page.setViewportSize(size)
      await start.click()
      const header: Locator = panel.locator('.el-date-range-picker__time-header input')
      for (const i of [1, 3]) {
        await header.nth(i).click()
        const confirm: Locator = panel.locator('.el-time-panel:visible .el-time-panel__btn.confirm')
        await confirm.waitFor()
        // 点击前就能命中，不能依赖浏览器自动把隐藏在底栏下面的按钮滚进视区。
        await page.waitForFunction((): boolean => {
          const buttons: Element[] = [...document.querySelectorAll('.filter-range-panel .el-time-panel button')]
              .filter((button: Element): boolean => button.getClientRects().length > 0)
          return buttons.length === 2 && buttons.every((button: Element): boolean => {
            const box: DOMRect = button.getBoundingClientRect()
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
  await api(page, user.list, (): Promise<void> => action(filters, 'search').click(), {
    inspect: (body: JsonRow): void => {
      assert(typeof body.beginCreateTime === 'string' && typeof body.endCreateTime === 'string')
      assert.match(body.beginCreateTime, /-10 00:00:00$/)
      assert.match(body.endCreateTime, /-16 23:59:59$/)
    }
  })
  await user.reset()
  console.log('  日期浮层、取消、反选与起止时间通过')
}

async function compactSelection({page, main}: Resource): Promise<void> {
  const viewport: { width: number; height: number } = page.viewportSize()!
  try {
    await page.setViewportSize({width: 390, height: 844})
    const table: Locator = main.locator('.virtual-table.is-card-list')
    const row: Locator = table.locator('.el-table-v2__row').first()
    const top: () => Promise<number> = (): Promise<number> => table.evaluate((el: HTMLElement | SVGElement): number => el.getBoundingClientRect().top)
    await row.waitFor()
    const badge: Locator = row.locator('.el-tag').first()
    assert(await badge.evaluate((el: HTMLElement | SVGElement): boolean => {
      const style: CSSStyleDeclaration = getComputedStyle(el)
      return style.backgroundImage.includes('radial-gradient') && style.animationName === 'none' &&
        parseFloat(style.borderRadius) >= el.clientHeight / 2 && el.scrollWidth <= el.clientWidth + 1
    }), '窄屏状态标签保持静态圆边，文字完整')
    const before: number = await top()
    await row.locator('.el-checkbox').click()
    const clear: Locator = main.locator('.selection-status').getByRole('button', {name: '取消本页选择'})
    await clear.waitFor()
    assert(await row.locator('.el-checkbox__inner').evaluate((el: HTMLElement | SVGElement): boolean => getComputedStyle(el).backgroundImage.includes('gradient(')))
    assert(Math.abs(await top() - before) < 1, '勾选后工具栏换行挤动表格')
    await clear.hover()
    assert(await row.evaluate((el: HTMLElement | SVGElement): boolean => el.classList.contains('is-selected') && getComputedStyle(el).backgroundImage.includes('gradient(')))
    await clear.click()
    await clear.waitFor({state: 'hidden'})
    assert.equal(await table.locator('.el-table-v2__row.is-selected').count(), 0)
    assert(Math.abs(await top() - before) < 1, '清空选择后表格位置变化')
  } finally {
    await page.setViewportSize(viewport)
  }
}

async function toolbar(resource: Resource): Promise<JsonResult> {
  const {main, page}: typeof resource = resource
  const tools: Locator = main.locator('.table-tool-actions:visible').first()
  await action(tools, 'search').click()
  await main.locator('.table-filters').waitFor({state: 'hidden'})
  await action(tools, 'search').click()
  await main.locator('.table-filters').waitFor()
  await action(tools, 'columns').click()
  const pop: Locator = page.locator('.table-columns-popover:visible')
  const item: Locator = pop.locator('.el-checkbox.is-checked:not(.is-disabled)').first()
  await item.waitFor()
  assert(await item.locator('.el-checkbox__inner').evaluate((el: HTMLElement | SVGElement): boolean => getComputedStyle(el).backgroundImage.includes('gradient(')))
  const count: number = await pop.locator('.el-checkbox.is-checked').count()
  await item.click()
  assert.equal(await pop.locator('.el-checkbox.is-checked').count(), count - 1)
  await pop.getByText('恢复默认').click()
  assert.equal(await pop.locator('.el-checkbox.is-checked').count(), count)
  await action(tools, 'columns').click()
  await pop.waitFor({state: 'hidden'})
  return api(page, resource.list, (): Promise<void> => action(tools, 'refresh').click())
}

async function scope(resource: Resource, source: string): Promise<void> {
  const {page, main}: typeof resource = resource
  const path: string = '/monitor/operlog/changes'
  const result: JsonResult<JsonRow[]> = await api<JsonRow[]>(page, path, (): Promise<void> => resource.bar('changes').click(), {
    inspect: (body: JsonRow): void => assert.equal(body.sourceKey, source)
  })
  if (result.data.length) {
    await api(page, path, (): Promise<void> => action(main, 'detail').first().click(), {inspect: (body: JsonRow): void => assert(body.eventId)})
    await resource.dialog.locator('.event-summary').waitFor()
    await closeModal(page)
  }
  await action(main, 'back').click()
  await page.waitForURL('**' + resource.url)
  await resource.bar('changes').waitFor()
  console.log('  工具栏、变更日志、详情和返回通过')
}

async function pager(resource: Resource): Promise<void> {
  const {main, page}: typeof resource = resource
  const pager: Locator = main.locator('.el-pagination:visible').first()
  const next: Locator = pager.locator('.btn-next')
  if (await next.isEnabled()) {
    const second: JsonResult<JsonRow[]> = await api<JsonRow[]>(page, resource.list, (): Promise<void> => next.click())
    assert.equal(second.pageNum, 2)
    assert(second.data.length)
    const first: JsonResult = await api(page, resource.list, (): Promise<void> => pager.locator('.btn-prev').click())
    assert.equal(first.pageNum, 1)
    assert.notDeepEqual(first.data, second.data)
    console.log('  跨页通过')
  }
  await pager.locator('.el-select__wrapper').click()
  const changed: JsonResult = await api(page, resource.list, (): Promise<void> => page.locator('.el-select-dropdown:visible .el-select-dropdown__item').filter({hasText: /^20/}).click())
  assert.equal(changed.pageSize, 20)
}

await run(async (page: Page): Promise<void> => {
  for (const name of ['user', 'role', 'menu', 'dept', 'post', 'dict', 'config', 'notice']) {
    if (process.env.CASE && name !== process.env.CASE) continue
    if (!active(name)) continue
    const resource: Resource = name === 'dict' ? new Resource(page, 'dict/type', '/system/dict', 'dictId') : new Resource(page, name)
    await resource.open()
    if (name === 'user') {
      await organization(resource)
      await dateRange(resource)
    }
    const result: JsonResult = await toolbar(resource)
    if (name === 'dict' && result.total) await compactSelection(resource)
    if (result.total && result.pageSize) await pager(resource)
    await scope(resource, name)
  }
})
