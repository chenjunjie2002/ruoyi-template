import {invalidMenuQueries, testEmail} from '../../../shared/tests/fixtures.ts'
import type {Page, Locator, Route} from 'playwright-core'
import type {JsonRow, JsonResult} from './support.ts'
import {strict as assert} from 'node:assert'
import {VERSION_CONFLICT_CODE} from '../../../shared/error-code.ts'
import {maxSortOrder} from '../../../shared/ui-fields.ts'
import {run, active, tag, Resource, api, action, field, input, confirmBox, closeModal} from './support.ts'

/**
 * 检查菜单切换时保留可见输入并排除隐藏路由、外链和权限字符。
 *
 * @param tree - 当前菜单树测试对象
 * @returns 菜单参数与字段切换验证任务
 */
async function menuTypes(tree: Resource): Promise<void> {
  const {page, dialog}: typeof tree = tree
  await tree.add()
  // 上级菜单只在整行绘制选中态，内层 option 不能再画一层压住首字的边框。
  const parentField: Locator = field(dialog, '上级菜单')
  await parentField.locator('.field-caption img').evaluate((image: HTMLElement | SVGElement): Promise<void> => {
      if (!(image instanceof HTMLImageElement)) throw new Error('未找到图片')
      return image.decode()
    })
  const parent: Locator = parentField.locator('.el-select__wrapper')
  await parent.click()
  const current: Locator = page.locator('.el-tree-select__popper:visible .el-select-dropdown__item.is-selected')
  await current.waitFor()
  const selection: { height: number; selected: boolean; nested: boolean } = await current.evaluate((option: HTMLElement | SVGElement): { height: number; selected: boolean; nested: boolean } => {
    const row: Element = option.closest('.el-tree-node__content')!
    const label: CSSStyleDeclaration = getComputedStyle(option)
    return {
      height: row.clientHeight,
      selected: getComputedStyle(row).backgroundImage !== 'none',
      nested: label.boxShadow !== 'none' || label.backgroundImage !== 'none'
    }
  })
  assert(selection.height >= 34 && selection.selected && !selection.nested)
  await parent.click()
  await current.waitFor({state: 'hidden'})
  const select: (label: string, value: string) => Promise<void> = (label: string, value: string): Promise<void> => field(dialog, label).getByText(value, {exact: true}).click()
  const visibility: (type: '目录' | '菜单' | '按钮') => Promise<void> = async (type: '目录' | '菜单' | '按钮'): Promise<void> => {
    for (const label of ['菜单图标', '路由地址', '是否外链', '显示状态']) {
      assert.equal(await field(dialog, label).isVisible(), type !== '按钮', type + ' / ' + label)
    }
    for (const label of ['组件路径', '路由参数', '路由名称', '是否缓存']) {
      assert.equal(await field(dialog, label).isVisible(), type === '菜单', type + ' / ' + label)
    }
    assert.equal(await field(dialog, '权限字符').isVisible(), type !== '目录')
  }
  await visibility('目录')
  await select('菜单类型', '菜单')
  await visibility('菜单')
  await tree.fill({'菜单名称': tag, '显示排序': '0', '路由地址': tag, '权限字符': tag + ':view',
    '组件路径': 'system/user/index', '路由名称': tag, '路由参数': '{"tab":1}'})
  const query: Locator = input(dialog, '路由参数')
  const error: Locator = field(dialog, '路由参数').locator('.el-form-item__error')
  let unexpected: number = 0
  const add: string = '**' + tree.root + '/add'
  await page.route(add, (route: Route): Promise<void> => {
    unexpected++
    return route.fulfill({json: {code: 500, msg: '隔离测试'}})
  })
  for (const value of invalidMenuQueries) {
    await query.fill(value)
    await action(dialog, 'confirm').click()
    await error.waitFor({timeout: 3000})
    assert.match(await error.innerText(), /JSON 对象.*\{"tab":"1"\}/)
    assert.equal(await query.inputValue(), value)
  }
  await page.unroute(add)
  assert.equal(unexpected, 0, '不允许提交非法路由参数')
  for (const value of ['', '   ', '{}', '{"tab":"1","filters":{"raw":[1,2]}}']) {
    await query.fill(value)
    await query.blur()
    await error.waitFor({state: 'hidden', timeout: 3000})
  }
  await select('是否缓存', '不缓存')
  await select('是否外链', '是')
  await select('显示状态', '隐藏')
  const payloads: JsonRow[] = []
  for (const name of ['按钮', '目录'] as const) {
    await select('菜单类型', name)
    await visibility(name)
    await page.route('**' + tree.root + '/add', (route: Route): Promise<void> => route.fulfill({json: {code: 500, msg: '隔离测试'}}), {times: 1})
    if (name === '目录') await tree.fill({'路由地址': tag})
    await api(page, tree.root + '/add', (): Promise<void> => action(dialog, 'confirm').click(), {
      fail: true, inspect: (body: JsonRow): number => payloads.push(body)
    })
    assert.equal(await input(dialog, '菜单名称').inputValue(), tag)
  }
  await action(dialog, 'cancel').click()
  await confirmBox(page).getByText('放弃修改', {exact: true}).click()
  await dialog.waitFor({state: 'hidden'})
  const [button, directory]: typeof payloads = payloads
  assert.equal(button.menuType, 'F')
  assert.equal(button.perms, tag + ':view')
  assert.equal(directory.menuType, 'M')
  assert.equal(directory.path, tag)
  assert(!directory.perms && button.path !== tag && button.isFrame !== '0' && button.visible !== '1')
  assert(payloads.every((row: JsonRow): boolean => !row.component && !row.routeName && !row.query && row.isCache !== '1'))
  console.log('  菜单、按钮、目录切换与失败保留表单通过')
}

async function checkHasChildren(tree: Resource, name: string): Promise<void> {
  const current: JsonRow = await tree.edit(name)
  const button: Locator = field(tree.dialog, '菜单类型').locator('.el-radio').filter({hasText: '按钮'})
  assert(await button.locator('input').isDisabled(), '有下级的目录和页面不可转成按钮')
  if (current.menuType === 'M') {
    const page: Locator = field(tree.dialog, '菜单类型').locator('.el-radio').filter({hasText: '菜单'})
    assert(await page.locator('input').isDisabled(), '已有页面下级的目录不能改成菜单')
  }
  await action(tree.dialog, 'cancel').click()
  await tree.dialog.waitFor({state: 'hidden'})
}

async function saveSort(tree: Resource, name: string, id: string, version: number, value: number, conflict: boolean = false): Promise<void> {
  const order: Locator = tree.row(name).locator('.el-input-number input')
  await order.fill(String(value))
  await order.blur()
  const refreshed: JsonResult<JsonRow[]> = await api<JsonRow[]>(tree.page, tree.list, async (): Promise<void> => {
    const result: JsonResult = await api(tree.page, tree.root + '/updateSort', (): Promise<void> => tree.bar('saveOrder').click(), {
      fail: conflict,
      inspect: (body: JsonRow): void => {
        assert.deepEqual(body[tree.key + 's'], [id])
        assert.deepEqual(body.orderNums, [String(value)])
        assert.deepEqual(body.versions, [version])
      }
    })
    if (conflict) assert.equal(result.code, VERSION_CONFLICT_CODE)
  })
  const current: JsonRow | undefined = refreshed.data.find((row: Record<string, unknown>): boolean => row[tree.key] === id)
  assert(current)
  assert.equal(current.version, version + 1)
  assert.equal(current.orderNum, conflict ? 40 : value)
  await tree.row(name).locator('.el-input-number input:not(:disabled)').waitFor()
  assert.equal(await order.inputValue(), String(current.orderNum))
}

/**
 * 创建临时树节点并验证表单、行内排序、并发冲突与删除。
 *
 * @param page - 当前管理页面
 * @param name - 菜单或部门树标识
 * @returns 对应树管理场景的回归任务
 */
async function exercise(page: Page, name: 'menu' | 'dept'): Promise<void> {
  const tree: Resource = new Resource(page, name)
  const seed: JsonRow[] = await tree.open()
  const isMenu: boolean = name === 'menu'
  if (isMenu) await menuTypes(tree)
  const key: '菜单名称' | '部门名称' = isMenu ? '菜单名称' : '部门名称'
  const parent: string = tag + name
  const child: string = parent + 'child'
  const edited: string = parent + 'edit'
  const leaf: string = parent + 'button'
  await tree.bar('expand').click()
  await tree.bar('expand').click()
  await tree.add()
  await tree.fill({[key]: parent, '显示排序': '0'})
  if (isMenu) {
    await tree.fill({'路由地址': tag})
    await field(tree.dialog, '显示状态').getByText('隐藏', {exact: true}).click()
  } else {
    const root: JsonRow = seed.find((item: JsonRow): boolean => item.parentId === '0')!
    await field(tree.dialog, '上级部门').locator('.el-select__wrapper').click()
    assert(typeof root.deptName === 'string')
    await page.locator('.el-select-dropdown:visible').getByText(root.deptName, {exact: true}).first().click()
    await tree.fill({'负责人': tag, '邮箱': testEmail(tag)})
  }
  await tree.submit('add')
  const parentRows: JsonRow[] = await tree.search(key, parent)
  assert.equal(parentRows.length, 1)
  const first: JsonRow = await tree.detail(parent)
  assert.equal(typeof first[tree.key], 'string')
  assert.equal(first.orderNum, 0)
  await tree.command(parent, 'add', '新增')
  await tree.fill({[key]: child, '显示排序': String(maxSortOrder)})
  if (isMenu) {
    await field(tree.dialog, '菜单类型').getByText('菜单', {exact: true}).click()
    await tree.fill({'路由地址': tag + 'x', '组件路径': 'system/user/index', '权限字符': tag + ':view', '路由参数': '{"tab":"qa"}'})
  }
  await tree.submit('add')
  if (!await tree.row(child).isVisible()) await tree.bar('expand').click()
  await tree.row(child).waitFor()
  await tree.remove(parent, true)
  if (isMenu) await checkHasChildren(tree, parent)
  await tree.search(key, child)
  const before: JsonRow & {version: number} = await tree.edit(child)
  assert.equal(before.parentId, first[tree.key])
  assert.equal(before.orderNum, maxSortOrder)
  await tree.fill({[key]: edited})
  if (!isMenu) await tree.fill({'负责人': '负责人' + tag})
  await tree.submit('edit')
  const rows: (JsonRow & {version: number})[] = await tree.search(key, edited)
  assert.equal(rows.length, 1)
  const rowId: unknown = before[tree.key]
  assert(typeof rowId === 'string')
  assert.equal(rows[0][tree.key], rowId)
  assert.equal(rows[0].version, before.version + 1)
  const other: Page = await page.context().newPage()
  try {
    const editor: Resource = new Resource(other, name)
    await editor.open()
    await editor.search(key, edited)
    await saveSort(editor, edited, rowId, rows[0].version, 40)
  } finally {
    await other.close()
  }
  await saveSort(tree, edited, rowId, rows[0].version, 39, true)
  await saveSort(tree, edited, rowId, rows[0].version + 1, 41)
  await tree.search(key, edited)
  const sorted: JsonRow = await tree.detail(edited)
  assert.equal(sorted.orderNum, 41)
  assert.equal(sorted.version, rows[0].version + 2)
  console.log('  并发排序被拒绝，刷新后重新提交成功')
  if (isMenu) {
    assert.equal(sorted.query, '{"tab":"qa"}')
    await tree.command(edited, 'add', '新增')
    const kinds: Locator = field(tree.dialog, '菜单类型')
    assert(await kinds.locator('input[value="F"]').isChecked())
    assert(await kinds.locator('input[value="M"]').isDisabled())
    assert(await kinds.locator('input[value="C"]').isDisabled())
    await tree.fill({[key]: leaf, '显示排序': '11', '权限字符': tag + ':click'})
    await tree.submit('add')
    await tree.search(key, leaf)
    const button: JsonRow = await tree.detail(leaf)
    assert.equal(button.menuType, 'F')
    assert.equal(button.parentId, before[tree.key])
    assert.equal(await action(tree.row(leaf), 'add').count(), 0)
    assert.equal(await action(tree.row(leaf), 'more').count(), 0)
    await tree.search(key, edited)
    await checkHasChildren(tree, edited)
    await tree.search(key, leaf)
    await tree.remove(leaf)
    await tree.search(key, edited)
    await tree.edit(edited)
    await field(tree.dialog, '菜单类型').getByText('按钮', {exact: true}).click()
    await tree.submit('edit')
    const converted: JsonRow = await tree.detail(edited)
    assert.equal(converted.menuType, 'F')
    assert.equal(converted.perms, tag + ':view')
    assert(!converted.path && !converted.routeName && !converted.query && !converted.component)
    console.log('  有子项时禁选按钮，移除子项后转按钮并清理隐藏路由通过')
  }
  await tree.history(edited)
  await tree.search(key, edited)
  await tree.remove(edited)
  await tree.search(key, parent)
  // 另一标签删除后，当前标签仍显示旧行。编辑不能打开空白表单，详情可关闭、重试。
  const tab: Page = await page.context().newPage()
  try {
    const peer: Resource = new Resource(tab, name)
    await peer.open()
    await peer.search(key, parent)
    await peer.remove(parent)
  } finally {
    await tab.close()
  }
  for (const kind of ['edit', 'detail']) {
    const result: JsonResult = await api(page, tree.root + '/detail', (): Promise<void> => tree.command(parent, kind), {fail: true})
    assert.equal(result.code, VERSION_CONFLICT_CODE)
    if (kind === 'edit') {
      await tree.row(parent).locator('button[data-action="edit"]:enabled').waitFor()
      assert(!await tree.dialog.isVisible())
    } else {
      await api(page, tree.root + '/detail', (): Promise<void> => action(tree.dialog, 'retry').click(), {fail: true})
      await closeModal(page)
    }
  }
  assert.equal((await tree.search(key, parent)).length, 0)
  await tree.row(parent).waitFor({state: 'hidden'})
  await tree.reset()
  console.log('  其他标签页删除后旧行编辑被拒绝，详情重试和列表刷新通过')
}

await run(async (page: Page): Promise<void> => {
  for (const name of ['dept', 'menu'] as const) {
    if (process.env.CASE && name !== process.env.CASE) continue
    if (active(name)) await exercise(page, name)
  }
})
