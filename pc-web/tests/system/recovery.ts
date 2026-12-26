/** 列表与编辑失败、延迟响应、键盘定位和草稿保护。写入请求仅在浏览器内模拟。 */
import {strict as assert} from 'node:assert'
import type {Locator} from 'playwright-core'
import {action, active, api, closeModal, confirmBox, field, input, Resource, run, tag} from './support.ts'
import {maxSortOrder} from '../../../shared/ui-fields.ts'

const fields = {
  post: '岗位名称', config: '参数名称', dict: '字典名称', user: '用户昵称', role: '角色名称',
  menu: '菜单名称', dept: '部门名称', notice: '公告标题', region: '地区名称'
}

async function sortBoundaries(control: Locator) {
  const box = control.locator('xpath=ancestor::*[contains(@class, "field-item")][1]')
  for (const value of [maxSortOrder, maxSortOrder + 1, 1.7, -1, '9'.repeat(40), '', 0]) {
    await control.fill(String(value))
    await control.blur()
    const valid = value === 0 || value === maxSortOrder
    if (valid || value === maxSortOrder + 1 || value === -1) {
      assert.equal(await control.inputValue(), String(value), '排序值不应自动截断')
    }
    await box.locator('.el-form-item__error').waitFor({state: valid ? 'hidden' : 'visible', timeout: 3000})
  }
}

async function inlineSort(table: Resource) {
  const {main, page} = table
  const control = main.locator('.el-input-number input').first()
  let writes = 0
  const request = '**' + table.root + '/updateSort'
  await page.route(request, route => {
    writes++
    return route.fulfill({json: {code: 500, msg: '隔离测试'}})
  })
  await control.fill(String(maxSortOrder + 1))
  await control.blur()
  await table.bar('saveOrder').click()
  await page.getByText('排序必须为 0 到 ' + maxSortOrder + ' 的整数', {exact: true}).waitFor({timeout: 3000})
  assert.equal(writes, 0)
  assert.equal(await control.inputValue(), String(maxSortOrder + 1))
  await page.unroute(request)
}

async function parentOptions(table: Resource) {
  const {page, dialog} = table
  const isMenu = table.url === '/system/menu'
  const valid = tag + '正常'
  const invalid = tag + '不可选'
  const route = tag + '页面'
  const data = isMenu ? [
    {menuId: '9007199254740993', menuName: valid, parentId: '0', menuType: 'M'},
    {menuId: '9007199254740995', menuName: route, parentId: '0', menuType: 'C'},
    {menuId: '9007199254740994', menuName: invalid, parentId: '0', menuType: 'F'}
  ] : [
    {deptId: '9007199254740993', deptName: valid, parentId: '0', status: '0'},
    {deptId: '9007199254740994', deptName: invalid, parentId: '0', status: '1'}
  ]
  await page.route('**' + table.list, route => route.fulfill({json: {code: 200, data}}), {times: 1})
  await table.add()
  const options = page.locator('.el-select-dropdown:visible')
  await field(dialog, isMenu ? '上级菜单' : '上级部门').locator('.el-select__wrapper').click()
  if (isMenu && !await options.getByText(valid).isVisible()) {
    await options.locator('.el-tree-node__expand-icon:not(.is-leaf):not(.expanded)').first().click()
  }
  await options.getByText(valid, {exact: true}).waitFor()
  const selectable = options.locator('.el-select-dropdown__item:not(.is-disabled)')
  assert.equal(await selectable.filter({hasText: invalid}).count(), 0, '按钮或停用部门不应作为可选上级')
  if (isMenu) {
    assert.equal(await selectable.filter({hasText: route}).count(), 0)
    await dialog.locator('.el-dialog__header').click()
    const kinds = field(dialog, '菜单类型')
    await kinds.getByText('按钮', {exact: true}).click()
    await field(dialog, '上级菜单').locator('.el-select__wrapper').click()
    if (!await options.getByText(route).isVisible()) {
      await options.locator('.el-tree-node__expand-icon:not(.is-leaf):not(.expanded)').first().click()
    }
    await selectable.filter({hasText: route}).click()
    assert(await kinds.locator('input[value="M"]').isDisabled())
    assert(await kinds.locator('input[value="C"]').isDisabled())
    await field(dialog, '上级菜单').locator('.el-select__wrapper').click()
    await options.getByText('主类目', {exact: true}).click()
    assert(await kinds.locator('input[value="M"]').isEnabled())
    assert(await kinds.locator('input[value="C"]').isEnabled())
    await kinds.getByText('目录', {exact: true}).click()
  }
  await dialog.locator('.el-dialog__header').click()
  await action(dialog, 'cancel').click()
  await dialog.waitFor({state: 'hidden'})
  if (isMenu) {
    // 使用内置目录，首行可能正被另一个会话删除。
    await table.search('菜单名称', '系统管理')
    const result = await api(page, table.root + '/detail', () => table.command('系统管理', 'edit'))
    await field(dialog, '上级菜单').locator('.el-select__wrapper').click()
    await options.locator('.el-tree-node__expand-icon:not(.is-leaf):not(.expanded)').first().click()
    await options.locator('.el-tree-node__children .el-select-dropdown__item').first().waitFor()
    assert.equal(await options.getByText(result.data.menuName, {exact: true}).count(), 0, '菜单不能选择自身')
    await dialog.locator('.el-dialog__header').click()
    await action(dialog, 'cancel').click()
    await dialog.waitFor({state: 'hidden'})
  }
  console.log('  上级候选项检查通过')
}

async function validationFocus(table: Resource) {
  const {dialog, page} = table
  const check = async (label: string) => {
    await action(dialog, 'confirm').click()
    const control = input(dialog, label)
    await field(dialog, label).locator('.el-form-item__error').waitFor({timeout: 3000})
    await page.waitForFunction(el => document.activeElement === el, await control.elementHandle(), {timeout: 3000})
  }
  await table.add()
  if (table.url === '/system/dept') {
    await check('上级部门')
    const select = input(dialog, '上级部门')
    await select.press('Enter')
    const popup = page.locator('.el-select-dropdown:visible')
    await popup.waitFor({timeout: 3000})
    await select.press('Escape')
    await popup.waitFor({state: 'hidden'})
    assert(await dialog.isVisible(), '下拉选择器的 Esc 不能关闭表单')
  } else {
    await check('菜单名称')
    await table.fill({'菜单名称': tag})
    await check('显示排序')
    const icon = input(dialog, '菜单图标')
    assert(!await icon.isEditable())
    await icon.press('Enter')
    assert.equal(await input(dialog, '菜单名称').inputValue(), tag)
    await field(dialog, '菜单类型').getByText('菜单', {exact: true}).click()
    await table.fill({'显示排序': '0', '路由地址': tag, '路由参数': '[]'})
    const query = field(dialog, '路由参数')
    const help = query.locator('.field-help')
    assert.equal(await help.getAttribute('tabindex'), '0')
    await help.focus()
    await page.getByRole('tooltip').filter({hasText: 'JSON 对象'}).first().waitFor({timeout: 3000})
    const viewport = page.viewportSize()!
    for (const [width, height] of [[390, 844], [320, 640], [1280, 720]]) {
      await page.setViewportSize({width, height})
      await check('路由参数')
      await page.waitForFunction(el => {
        const error = el.querySelector('.el-form-item__error')!.getBoundingClientRect()
        const frame = el.closest('.el-dialog__body')!.getBoundingClientRect()
        return error.top >= frame.top && error.bottom <= frame.bottom && error.left >= frame.left && error.right <= frame.right
      }, await query.elementHandle(), {timeout: 3000})
    }
    await page.setViewportSize(viewport)
  }
  await action(dialog, 'cancel').click()
  if (table.url === '/system/menu') await confirmBox(page).getByText('放弃修改', {exact: true}).click()
  await dialog.waitFor({state: 'hidden'})
  console.log('  表单错误定位与控件键盘交互通过')
}

async function regionParents(table: Resource) {
  const {page, dialog} = table
  const parent = {regionCode: '990998', regionName: tag + '省', regionLevel: 1, parentCode: '0', status: '1', orderNum: 0, version: 0}
  const city = {...parent, regionCode: '990999', regionName: tag + '市', regionLevel: 2, parentCode: parent.regionCode, status: '0'}
  await page.route('**' + table.list, route => route.fulfill({json: {code: 200, data: [parent, city]}}), {times: 1})
  await table.open()
  await table.search('地区名称', city.regionName, true)
  for (const row of [parent, city]) {
    assert(await action(table.row(row.regionName), 'add').isDisabled(), '不能向停用分支新增地区')
  }
  await page.route('**' + table.root + '/detail', route => route.fulfill({json: {code: 200, data: city}}), {times: 1})
  await table.edit(city.regionName)
  const area = field(dialog, '上级地区')
  assert((await area.innerText()).includes(parent.regionName))
  await input(dialog, '上级地区').click()
  await page.locator('.el-select-dropdown:visible .el-select-dropdown__item.is-disabled')
      .filter({hasText: parent.regionName}).waitFor()
  await dialog.locator('.el-dialog__header').click()
  await action(dialog, 'cancel').click()
  await dialog.waitFor({state: 'hidden'})
  console.log('  停用地区和下级禁选，历史上级名称正常回显')
}

async function regionCoordinates(table: Resource) {
  const {dialog, page} = table
  await table.add()
  // 留空必填编码，校验全过程不落库。
  for (const [label, other, limit] of [['中心经度', '中心纬度', 180], ['中心纬度', '中心经度', 90]] as const) {
    const control = input(dialog, label)
    const error = field(dialog, label).locator('.el-form-item__error')
    for (const value of [limit + '.00000001', '-' + limit + '.00000001', '1.000000001', String(-limit), String(limit)]) {
      await control.fill(value)
      await control.blur()
      await error.waitFor({state: Math.abs(Number(value)) === limit ? 'hidden' : 'visible', timeout: 3000})
    }
    await action(dialog, 'confirm').click()
    const counterpart = field(dialog, other).getByText('请同时填写经度和纬度', {exact: true})
    await counterpart.waitFor({timeout: 3000})
    await control.clear()
    await control.blur()
    await counterpart.waitFor({state: 'hidden', timeout: 3000})
    assert(await field(dialog, '行政区划代码').locator('.el-form-item__error').isVisible(), '不能清空其他字段错误')
  }
  await action(dialog, 'cancel').click()
  await dialog.waitFor({state: 'hidden'})
  console.log('  经纬度极值、精度、单项缺失与同时清空通过')
}

async function userOptions(table: Resource) {
  const {page, main, dialog} = table
  const sections = table.root + '/deptTree'
  const password = '/system/config/configKey'
  const panel = main.locator('.tree-sidebar')
  for (const url of [sections, password]) {
    await page.route('**' + url, route => route.fulfill({json: {code: 500, msg: '隔离测试选项失败'}}), {times: 1})
  }
  await api(page, sections, () => table.open(), {fail: true})
  await panel.getByText('部门加载失败', {exact: true}).waitFor()
  await api(page, password, () => table.add(), {fail: true})
  assert.equal(await input(dialog, '用户密码').inputValue(), '')
  await api(page, sections, () => action(field(dialog, '归属部门'), 'retry').click())
  await field(dialog, '归属部门').locator('.el-select__wrapper').waitFor()
  await action(dialog, 'cancel').click()
  await dialog.waitFor({state: 'hidden'})
  const refresh = panel.getByRole('button', {name: '刷新', exact: true})
  const dept = {id: '9007199254740993', label: tag + '停用部门', disabled: true, children: []}
  await page.route('**' + sections, route => route.fulfill({json: {code: 200, data: [dept]}}), {times: 1})
  await api(page, sections, () => refresh.click())
  await panel.getByText(dept.label, {exact: true}).waitFor()
  const detail = table.root + '/detail'
  await page.route('**' + detail, async route => {
    const response = await route.fetch()
    const json = await response.json()
    json.data.user.deptId = dept.id
    await route.fulfill({response, json})
  }, {times: 1})
  await api(page, detail, () => action(main, 'edit').first().click())
  const area = field(dialog, '归属部门')
  await area.locator('.el-select__wrapper').waitFor()
  await area.getByText(dept.label, {exact: true}).waitFor({timeout: 5000})
  await area.locator('.el-select__wrapper').click()
  const stopped = page.locator('.el-select-dropdown:visible .el-select-dropdown__item.is-disabled')
  await stopped.getByText(dept.label, {exact: true}).first().waitFor()
  await dialog.locator('.el-dialog__header').click()
  await action(dialog, 'cancel').click()
  await dialog.waitFor({state: 'hidden'})
  await api(page, sections, () => refresh.click())
  await api(page, password, () => table.add())
  await action(dialog, 'cancel').click()
  await dialog.waitFor({state: 'hidden'})
  console.log('  用户辅助请求失败重试与停用部门回显通过')
}

async function reload(table: Resource) {
  const {main, list, page} = table
  const refresh = action(main.locator('.table-tool-actions:visible').first(), 'refresh')
  const state = main.locator('.table-error:visible')
  for (const code of [403, 500]) {
    await page.route('**' + list, route => route.fulfill({json: {code, message: '隔离测试'}}), {times: 1})
    await api(page, list, () => refresh.click(), {fail: true})
    await state.getByText(code === 403 ? '无权限访问' : '加载失败', {exact: true}).waitFor()
    assert.equal(await action(state, 'refresh').count(), code === 403 ? 0 : 1)
    assert.equal(await action(main, 'edit').count(), 0)
  }
  await api(page, list, () => action(state, 'refresh').click())
  await state.waitFor({state: 'hidden'})

  const detail = table.root + '/detail'
  const edit = action(main, 'edit').first()
  await page.route('**' + detail, route => route.fulfill({json: {code: 500, msg: '隔离测试详情失败'}}), {times: 1})
  await api(page, detail, () => edit.click(), {fail: true})
  await page.waitForFunction(() => !document.querySelector('main [data-action="edit"].is-loading'))
  assert(await edit.isEnabled())
  assert(!await table.dialog.isVisible(), '编辑详情失败不能打开空表单')
}

async function delayedEdit(table: Resource, next: () => Promise<unknown>) {
  const {page, main} = table
  const edit = action(main, 'edit').first()
  await edit.waitFor()
  const path = '**' + table.root + '/detail'
  const release = Promise.withResolvers<void>()
  await page.route(path, async route => {
    const response = await route.fetch()
    await release.promise
    await route.fulfill({response})
  }, {times: 1})
  try {
    await Promise.all([page.waitForRequest(path), edit.click()])
    await next()
    const result = page.waitForResponse(path)
    release.resolve()
    await (await result).finished()
  } finally {
    release.resolve()
  }
}

async function pendingEdit(table: Resource, label: string) {
  const {page, dialog} = table
  await delayedEdit(table, async () => {
    await table.add()
    await table.fill({[label]: tag})
    await dialog.locator('.edit-indicator').waitFor()
  })
  await page.waitForFunction(() => !document.querySelector('main [data-action="edit"].is-loading'))
  const control = input(dialog, label)
  assert.equal(await control.inputValue(), tag, '迟到的编辑详情不能覆盖新增')
  await control.fill('   ')
  await control.blur()
  await field(dialog, label).locator('.el-form-item__error').waitFor({timeout: 5000})
  await control.fill(tag)
  const order = dialog.locator('.el-input-number input')
  if (await order.count()) await sortBoundaries(order)
  await action(dialog, 'cancel').click()
  await confirmBox(page).getByText('继续编辑', {exact: true}).click()
  assert.equal(await control.inputValue(), tag)
  await action(dialog, 'cancel').click()
  await confirmBox(page).getByText('放弃修改', {exact: true}).click()
  await dialog.waitFor({state: 'hidden'})
  console.log('  列表拒绝、失败重试、取消保护、保留新增草稿和拦截空白通过')
}

async function pendingDetail(table: Resource) {
  const {main, dialog, page} = table
  const details = action(main, 'detail')
  await delayedEdit(table, async () => {
    await details.nth(await details.count() > 1 ? 1 : 0).click()
    await action(dialog, 'close').waitFor()
  })
  await page.waitForFunction(() => !document.querySelector('main [data-action="edit"].is-loading'))
  assert.equal(await page.locator('.el-dialog:visible').count(), 1, '编辑迟到不能叠加到详情页上')
  await closeModal(page)
}

async function repeatedSubmit(table: Resource) {
  const {dialog, page} = table
  await table.add()
  await table.fill({'岗位名称': tag, '岗位编码': tag})
  const path = '**' + table.root + '/add'
  const release = Promise.withResolvers<void>()
  let requests = 0
  await page.route(path, async route => {
    requests++
    await release.promise
    await route.fulfill({json: {code: 500, msg: '隔离测试提交失败'}})
  })
  try {
    await Promise.all([page.waitForRequest(path), input(dialog, '岗位名称').press('Enter')])
    assert(await action(dialog, 'confirm').isDisabled())
    assert(await action(dialog, 'cancel').isDisabled())
    await page.keyboard.press('Enter')
    await page.keyboard.press('Escape')
    assert(await dialog.isVisible())
    const completed = page.waitForResponse(path)
    release.resolve()
    await completed
    await dialog.locator('button[data-action="confirm"]:enabled').waitFor()
    assert.equal(requests, 1)
    assert.equal(await input(dialog, '岗位编码').inputValue(), tag)
  } finally {
    release.resolve()
    await page.unroute(path)
  }
  await action(dialog, 'cancel').click()
  await confirmBox(page).getByText('放弃修改', {exact: true}).click()
  await dialog.waitFor({state: 'hidden'})
  console.log('  连续回车只提交一次，提交中不能关闭，失败后保留草稿')
}

await run(async page => {
  const check = async (table: Resource, label: string) => {
    const rows = await table.open()
    await reload(table)
    await pendingEdit(table, label)
    await pendingDetail(table)
    if (['/system/dept', '/system/menu'].includes(table.url)) {
      await inlineSort(table)
      await parentOptions(table)
      await validationFocus(table)
    }
    return rows
  }
  for (const [name, label] of Object.entries(fields)) {
    if ((process.env.CASE && name !== process.env.CASE) || !active(name)) continue
    if (name === 'dict') {
      const rows = await check(new Resource(page, 'dict/type', '/system/dict'), label)
      const type = rows.find(row => row.dictType === 'sys_user_sex') ?? rows[0]
      await check(new Resource(page, 'dict/data', '/system/dict-data/index/' + type.dictId), '数据标签')
    } else {
      const table = new Resource(page, name)
      await check(table, label)
      if (name === 'user') await userOptions(table)
      if (name === 'region') {
        await regionParents(table)
        await regionCoordinates(table)
      }
      if (name === 'post') await repeatedSubmit(table)
      if (name === 'post' && active('config')) {
        const nav = (title: string) => page.locator('.sidebar-container:visible').getByText(title, {exact: true}).first().click()
        await delayedEdit(table, () => api(page, '/system/config/list', () => nav('参数设置')))
        await page.evaluate(() => new Promise(done => requestAnimationFrame(() => requestAnimationFrame(done))))
        assert(!await table.dialog.isVisible(), '切到其他页后不应弹出修改岗位')
        await nav('岗位管理')
        await page.waitForURL('**/system/post')
        await table.bar('add').waitFor()
        assert(!await table.dialog.isVisible(), '返回缓存页后不应弹出旧详情')
        console.log('  离开和返回缓存页时均忽略迟到的编辑请求')
      }
    }
  }
})
