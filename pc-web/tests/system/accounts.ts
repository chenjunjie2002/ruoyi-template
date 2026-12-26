import {strict as assert} from 'node:assert'
import type {Page} from 'playwright-core'
import {VERSION_CONFLICT_CODE} from '../../../shared/error-code.ts'
import {maxSortOrder} from '../../../shared/ui-fields.ts'
import {run, active, hasRoute, tag, Resource, api, action, accept, confirmBox, field, findRow, choose, generatedPassword, login, xlsx} from './support.ts'

const roleName = tag + 'role', userName = tag + 'user', imported = tag + 'sheet'
async function changeStatus(table: Resource, name: string, label: '停用' | '正常', conflict = false) {
  await table.row(name).locator('.table-status').getByText(label, {exact: true}).click()
  const response = await api(table.page, table.list, async () => {
    const result = await api(table.page, table.root + '/changeStatus', () => accept(table.page), {
      fail: conflict,
      inspect: data => assert(Number.isInteger(data.version))
    })
    if (conflict) assert.equal(result.code, VERSION_CONFLICT_CODE)
  })
  assert.equal(response.data.find((row: Record<string, string>) => Object.values(row).includes(name))?.status, label === '正常' ? '0' : '1')
}

async function concurrentStatus(table: Resource, name: string) {
  const other = await table.page.context().newPage()
  try {
    const user = table.key === 'userId'
    const editor = new Resource(other, user ? 'user' : 'role')
    await editor.open()
    await editor.search(user ? '用户名称' : '角色名称', name)
    await changeStatus(editor, name, '停用')
  } finally {
    await other.close()
  }
  await changeStatus(table, name, '停用', true)
  await changeStatus(table, name, '正常')
  console.log('  并发停用、冲突刷新和恢复通过')
}

async function checkTree(role: Resource, keyword: string) {
  const dialog = role.dialog
  const tree = dialog.locator('.tree-border:visible')
  const selectAll = dialog.getByText('全选/全不选', {exact: true})
  const linkage = dialog.getByText('父子联动', {exact: true})
  const finder = dialog.locator('.tree-finder:visible input')
  await linkage.click()
  await selectAll.click()
  await finder.fill(keyword)
  await tree.locator('.is-current > .el-tree-node__content:visible').first().waitFor()
  const checked = tree.locator('.el-checkbox.is-checked')
  const count = await checked.count()
  assert.equal(await tree.locator('.el-checkbox:not(.is-disabled):not(.is-checked)').count(), 0,
      '关闭父子联动时，全选也必须包含子项')
  await finder.press('Enter')
  await finder.press('Shift+Enter')
  await finder.press('Escape')
  assert.equal(await finder.inputValue(), '')
  assert.equal(await checked.count(), count)
  await selectAll.click()
  assert.equal(await checked.count(), 0)
  await linkage.click()
  console.log('  关闭父子联动时全选、查找、取消全选通过')
}

async function roleFlow(page: Page, role: Resource) {
  await role.open()
  await role.search('角色名称', roleName)
  await role.add()
  await role.fill({'角色名称': roleName, '权限字符': tag, '备注': '新建角色'})
  if (hasRoute('/system/post')) {
    await checkTree(role, '岗位管理')
    await role.dialog.getByText('展开/折叠', {exact: true}).click()
    await role.dialog.locator('.el-tree-node__content:visible').filter({hasText: '岗位管理'}).first().locator('.el-checkbox').click()
  }
  await role.submit('add')
  const original = await role.detail(roleName)
  assert.equal(original.roleKey, tag)
  assert.equal(original.roleSort, 0)
  await role.edit(roleName)
  if (hasRoute('/system/post')) await role.dialog.locator('.el-tree .el-checkbox.is-checked').first().waitFor({state: 'attached'})
  await role.fill({'备注': '修改角色', '角色顺序': String(maxSortOrder)})
  await role.submit('edit')
  const edited = await role.detail(roleName)
  assert.equal(edited.remark, '修改角色')
  assert.equal(edited.roleSort, maxSortOrder)
  await concurrentStatus(role, roleName)
  const tree = await api(page, role.root + '/deptTree', () => role.command(roleName, 'scope', '数据权限'))
  await choose(page, '权限范围', '自定数据权限')
  await checkTree(role, tree.data.depts[0].label)
  const node = role.dialog.locator('.el-tree-node__content:visible .el-checkbox:not(.is-disabled)').last()
  await node.click()
  await api(page, role.list, () => api(page, role.root + '/dataScope', () => action(role.dialog, 'confirm').click(), {
    inspect: data => {
      assert(Number.isInteger(data.version) && data.deptIds.length && data.deptIds.every((id: unknown) => typeof id === 'string'))
    }
  }))
  assert(tree.data.depts.length)
  await role.dialog.waitFor({state: 'hidden'})
  assert.equal((await role.detail(roleName)).dataScope, '2')
  const marked = await api(page, role.root + '/deptTree', () => role.command(roleName, 'scope', '数据权限'))
  assert(marked.data.checkedKeys.length > 0)
  await role.dialog.locator('.el-tree .el-checkbox.is-checked').first().waitFor({state: 'attached'})
  await choose(page, '权限范围', '本部门数据权限')
  await api(page, role.list, () => api(page, role.root + '/dataScope', () => action(role.dialog, 'confirm').click(), {
    inspect: data => assert.deepEqual(data.deptIds, [])
  }))
  await role.dialog.waitFor({state: 'hidden'})
  await role.export(roleName)
  await role.history(roleName)
}

async function userFlow(page: Page, user: Resource) {
  const first = await user.open()
  const admin = first.find(item => item.userName === process.env.RUOYI_USER)
  if (admin && admin.admin) assert.equal(await action(user.row(admin.userName), 'remove').count(), 0)
  await user.search('用户名称', tag)
  await user.add()
  await user.fill({'用户名称': userName, '用户昵称': '测试用户' + tag, '用户密码': generatedPassword(), '邮箱': tag + '@example.org'})
  const dept = field(user.dialog, '归属部门')
  await dept.locator('.el-select__wrapper').click()
  await page.locator('.el-select-dropdown:visible .el-tree-node__content').first().click()
  await choose(page, '用户性别', '男')
  await field(user.dialog, '岗位').locator('.el-select__wrapper').click()
  const post = page.locator('.el-select-dropdown:visible .el-select-dropdown__item:not(.is-disabled)').first()
  const postName = (await post.innerText()).trim()
  await post.click()
  await user.dialog.locator('.el-dialog__header').click()
  await user.submit('add')
  const detail = await user.detail(userName)
  assert.equal(detail.user.userName, userName)
  assert(detail.postIds.length && detail.user.deptId)
  await user.command(userName, 'detail')
  await user.dialog.getByText(postName, {exact: true}).waitFor()
  await user.dialog.getByText('其他信息', {exact: true}).click()
  await action(user.dialog, 'close').click()
  await user.dialog.waitFor({state: 'hidden'})
  await user.edit(userName)
  await user.fill({'用户昵称': tag + 'edited', '备注': tag})
  await user.submit('edit')
  const after = await user.detail(userName)
  assert.equal(after.user.nickName, tag + 'edited')
  assert.deepEqual(after.postIds, detail.postIds)
  await concurrentStatus(user, userName)
  await user.command(userName, 'password', '重置密码')
  const pwd = generatedPassword()
  await confirmBox(page).locator('input').fill(pwd)
  await api(page, user.root + '/resetPwd', () => accept(page))
  await changeStatus(user, userName, '停用')
  await changeStatus(user, userName, '正常')
  const separate = await page.context().browser()!.newPage()
  try {await login(separate, userName, pwd)} finally {await separate.close()}
  console.log('  重置密码后新会话可登录')
  await user.export(userName)
  await user.history(userName)
  return {deptId: detail.user.deptId as string, pwd}
}

async function excel(page: Page, user: Resource, deptId: string) {
  await user.open()
  await user.search('用户名称', tag)
  const upload = user.dialog.locator('input[type=file]')
  for (const size of [0, 10 * 1024 * 1024 + 1]) {
    await user.bar('import').click()
    await upload.setInputFiles({name: tag + '.xlsx', mimeType: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet', buffer: Buffer.alloc(size)})
    await action(user.dialog, 'confirm').click()
    await page.getByText('导入文件不能为空，且不能超过 10 MB', {exact: true}).first().waitFor()
    await action(user.dialog, 'cancel').click()
    await user.dialog.waitFor({state: 'hidden'})
  }
  await user.bar('import').click()
  const [response, download] = await Promise.all([
    page.waitForResponse(r => r.url().endsWith('/system/user/importTemplate')),
    page.waitForEvent('download'),
    user.dialog.getByText('下载模板').click()
  ])
  const book = xlsx.read(await response.body())
  await download.delete()
  const sheet = book.Sheets[book.SheetNames[0]]
  const rows = xlsx.utils.sheet_to_json<string[]>(sheet, {header: 1})
  assert.deepEqual(rows[0], ['部门编号', '登录名称', '用户名称', '用户邮箱', '手机号码', '用户性别', '账号状态'])
  const paginationNames = Array.from({length: 9}, (_, i) => tag + 'page' + i)
  for (const mode of ['add', 'duplicate', 'update', 'mixed', 'batch']) {
    if (mode !== 'add') await user.bar('import').click()
    const update = mode === 'update' || mode === 'mixed'
    const fail = mode === 'duplicate' || mode === 'mixed'
    const names = mode === 'batch' ? paginationNames : [imported]
    const data = names.map(name => [deptId, name, tag + mode, name + '@example.org', '', '男', '正常'])
    if (mode === 'mixed') {
      data.unshift([deptId, tag + 'badSex', '错误性别', '', '', '填错', '正常'])
      data.push([deptId, tag + 'badStatus', '错误状态', '', '', '女', '填错'])
    }
    xlsx.utils.sheet_add_aoa(sheet, data, {origin: 'A2'})
    const buffer = xlsx.write(book, {bookType: 'xlsx', type: 'buffer'})
    await user.dialog.locator('input[type=file]').setInputFiles({
      name: tag + '.xlsx', mimeType: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet', buffer
    })
    if (update) await user.dialog.getByText('是', {exact: true}).click()
    await api(page, user.list, () => api(page, user.root + '/importData', () => action(user.dialog, 'confirm').click(), {
      fail, inspect: data => {
        assert.equal(data.updateSupport, update)
        assert.equal(Buffer.from(data.file, 'base64').length, buffer.length)
      }
    }))
    if (mode === 'mixed') {
      const report = await confirmBox(page).innerText()
      for (const text of ['成功 1 条，失败 2 条', tag + 'badSex', '用户性别', tag + 'badStatus', '账号状态']) {
        assert(report.includes(text), '导入结果缺少' + text)
      }
    } else {
      await confirmBox(page).getByText(names[0], {exact: false}).first().waitFor()
    }
    await accept(page)
    if (fail) await action(user.dialog, 'cancel').click()
    await user.dialog.waitFor({state: 'hidden'})
    if (mode === 'batch') break
    const result = await user.detail(imported)
    assert.equal(result.user.nickName, tag + (update ? mode : 'add'))
    assert.equal(result.user.deptId, deptId)
    console.log('  Excel', mode)
  }
  const pager = user.main.locator('.el-pagination:visible')
  const second = await api(page, user.list, () => pager.locator('.btn-next').click())
  assert.equal(second.pageNum, 2)
  assert.equal(second.total, 11)
  assert.equal(second.data.length, 1)
  await user.row(second.data[0].userName).waitFor()
  const first = await api(page, user.list, () => pager.locator('.btn-prev').click())
  assert.equal(first.pageNum, 1)
  assert.equal(first.data.length, 10)
  const records = [...first.data, ...second.data].map(row => row.userName)
  assert.deepEqual(records.sort(), [userName, imported, ...paginationNames].sort())
  console.log('  11 名用户分页核验通过')
  assert.equal((await user.search('用户名称', tag + 'page')).length, paginationNames.length)
  await user.batchRemove(paginationNames)
  await user.search('用户名称', tag)
}

async function verifyAccountSwitch(page: Page, user: Resource, pwd: string) {
  await user.open()
  await user.search('用户名称', userName)
  await user.row(userName).locator('.table-status').getByText('停用', {exact: true}).click()
  await confirmBox(page).waitFor()
  const other = await page.context().newPage()
  let statusRequests = 0
  page.on('request', req => {
    if (req.url().endsWith(user.root + '/changeStatus')) statusRequests++
  })
  try {
    await page.context().clearCookies({name: 'Admin-Token'})
    await login(other, userName, pwd)
    const info = await api(page, '/getInfo', () => accept(page))
    assert.equal(info.data.user.userName, userName)
    assert.equal(statusRequests, 0, '旧页面不应使用新账号发送状态变更')
    console.log('  跨账号切换后阻止旧窗口提交通过')
  } finally {
    await other.close()
    await page.context().clearCookies({name: 'Admin-Token'})
    await login(page)
  }
}

async function verifyPermission(page: Page, pwd: string, expected: boolean) {
  if (!hasRoute('/system/post')) return
  const test = await page.context().browser()!.newPage()
  try {
    const menus = await api(test, '/getRouters', () => login(test, userName, pwd))
    const allowed = menus.data.some((menu: {children?: {path: string}[]}) => menu.children?.some(child => child.path === 'post'))
    assert.equal(allowed, expected)
    const sidebar = test.locator('.sidebar-container:visible')
    const post = sidebar.getByText('岗位管理', {exact: true}).first()
    if (expected) {
      const system = sidebar.getByText('系统管理', {exact: true}).first()
      if (!await post.isVisible() && await system.isVisible()) await system.click()
      await api(test, '/system/post/list', () => post.click())
      await test.waitForURL('**/system/post')
    } else {
      assert.equal(await post.count(), 0)
    }
    console.log('  授权账号独立会话', expected ? '可访问岗位管理' : '已移除岗位管理')
  } finally {
    await test.close()
  }
}

async function revokeWithOpenEditors(role: Resource, listed: string, cancel: string) {
  const first = await role.page.context().newPage()
  const second = await role.page.context().newPage()
  try {
    const editor = new Resource(first, 'user')
    const assignment = new Resource(second, 'user')
    await editor.open()
    await editor.search('用户名称', userName)
    const detail = await editor.edit(userName)
    assert.equal(detail.roleIds.length, 1)
    await editor.fill({'用户昵称': tag + 'stale'})
    await assignment.open()
    await assignment.search('用户名称', userName)
    const options = assignment.root + '/authRole'
    const previous = await api(second, options, () => assignment.command(userName, 'assignRole', '分配角色'))
    assert.equal(previous.data.user.version, detail.user.version)
    await assignment.row(roleName).locator('.el-checkbox.is-checked').waitFor()

    await role.command(userName, 'revoke')
    await api(role.page, listed, () => api(role.page, cancel, () => accept(role.page)))
    await role.row(userName).waitFor({state: 'hidden'})
    const rejected = await api(first, editor.root + '/edit', () => action(editor.dialog, 'confirm').click(), {
      fail: true, inspect: body => assert.deepEqual(body.roleIds, detail.roleIds)
    })
    assert.equal(rejected.code, VERSION_CONFLICT_CODE)
    const refreshed = await api(second, options, async () => {
      const result = await api(second, assignment.root + '/assignRole', () => action(assignment.main, 'confirm').first().click(), {
        fail: true, inspect: body => assert.equal(body.version, detail.user.version)
      })
      assert.equal(result.code, VERSION_CONFLICT_CODE)
    })
    assert.equal(refreshed.data.user.version, detail.user.version + 1)
    assert.equal(refreshed.data.user.nickName, detail.user.nickName)
    assert.equal(refreshed.data.roles.find((row: {roleName: string}) => row.roleName === roleName).flag, false)
    await assignment.row(roleName).locator('.el-checkbox:not(.is-checked)').waitFor()
    console.log('  撤权后旧用户资料和授权表单均被拒绝，角色选择已刷新')
  } finally {
    await first.close()
    await second.close()
  }
}

async function auth(page: Page, role: Resource, user: Resource, pwd: string) {
  await user.search('用户名称', userName)
  const initial = await api(page, user.root + '/authRole', () => user.command(userName, 'assignRole', '分配角色'))
  await user.row(roleName).locator('.el-checkbox').click()
  await api(page, user.root + '/assignRole', () => action(user.main, 'confirm').first().click(), {
    inspect: data => {
      assert.equal(data.roleIds.length, 1)
      assert(Number.isInteger(data.version))
      assert.equal(data.version, initial.data.user.version)
    }
  })
  await page.waitForURL('**/system/user')
  await verifyPermission(page, pwd, true)
  await role.open()
  await role.search('角色名称', roleName)
  const authRoot = role.root + '/authUser'
  const listed = authRoot + '/allocatedList'
  const result = await api(page, listed, () => role.command(roleName, 'assignUser', '分配用户'))
  assert(result.data.some((item: Record<string, string>) => item.userName === userName))
  await revokeWithOpenEditors(role, listed, authRoot + '/cancel')
  await api(page, authRoot + '/unallocatedList', () => role.bar('add').click())
  const filters = role.dialog.locator('.table-filters')
  await filters.getByPlaceholder('请输入用户名称').fill(tag)
  await api(page, authRoot + '/unallocatedList', () => action(filters, 'search').click())
  for (const name of [userName, imported]) await findRow(role.dialog, name).locator('.el-checkbox').click()
  await api(page, listed, () => api(page, authRoot + '/selectAll', () => action(role.dialog, 'confirm').click(), {
    inspect: data => assert.equal(data.userIds.length, 2)
  }))
  await role.dialog.waitFor({state: 'hidden'})
  for (const name of [userName, imported]) await role.row(name).locator('.el-checkbox').click()
  await role.bar('revoke').click()
  const empty = await api(page, listed, () => api(page, authRoot + '/cancelAll', () => accept(page)))
  assert.equal(empty.total, 0)
  await verifyPermission(page, pwd, false)
  console.log('  分配角色、分配用户、单独与批量取消授权通过')
}

await run(async page => {
  const user = new Resource(page, 'user')
  const role = new Resource(page, 'role')
  const testRole = active('role') && process.env.CASE !== 'user'
  const testUser = active('user') && process.env.CASE !== 'role'
  if (testRole) await roleFlow(page, role)
  if (testUser) {
    const {deptId, pwd} = await userFlow(page, user)
    await excel(page, user, deptId)
    if (testRole) await auth(page, role, user, pwd)
    await verifyAccountSwitch(page, user, pwd)
    await user.open()
    await user.search('用户名称', tag)
    await user.batchRemove([userName, imported])
    assert.equal((await user.search('用户名称', tag)).length, 0)
  }
  if (testRole) {
    await role.open()
    await role.search('角色名称', roleName)
    await role.remove(roleName)
    assert.equal((await role.search('角色名称', roleName)).length, 0)
  }
})
