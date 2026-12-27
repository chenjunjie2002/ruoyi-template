import {testEmail} from '../../../shared/tests/fixtures.ts'
import type {Download, Page, Locator, Request, Response} from 'playwright-core'
import type {WorkBook, WorkSheet} from '@e965/xlsx'
import type {JsonRow, JsonResult, TestUser, UserDetail, MenuRoute} from './support.ts'
import {strict as assert} from 'node:assert'
import {VERSION_CONFLICT_CODE} from '../../../shared/error-code.ts'
import {maxSortOrder} from '../../../shared/ui-fields.ts'
import {run, active, hasRoute, tag, Resource, api, action, accept, confirmBox, field, findRow, choose, generatedPassword, login, xlsx} from './support.ts'

type AssignedRoles = {user: TestUser, roles: {roleName: string, flag: boolean}[]}
type DeptTree = {depts: {label: string}[], checkedKeys: string[]}

const roleName: string = tag + 'role', userName: string = tag + 'user', imported: string = tag + 'sheet'
async function changeStatus(table: Resource, name: string, label: '停用' | '正常', conflict: boolean = false): Promise<void> {
  await table.row(name).locator('.table-status').getByText(label, {exact: true}).click()
  const response: JsonResult<Record<string, string>[]> = await api<Record<string, string>[]>(table.page, table.list, async (): Promise<void> => {
    const result: JsonResult = await api(table.page, table.root + '/changeStatus', (): Promise<void> => accept(table.page), {
      fail: conflict,
      inspect: (data: JsonRow): void => assert(Number.isInteger(data.version))
    })
    if (conflict) assert.equal(result.code, VERSION_CONFLICT_CODE)
  })
  assert.equal(response.data.find((row: Record<string, string>): boolean => Object.values(row).includes(name))?.status, label === '正常' ? '0' : '1')
}

async function concurrentStatus(table: Resource, name: string): Promise<void> {
  const other: Page = await table.page.context().newPage()
  try {
    const user: boolean = table.key === 'userId'
    const editor: Resource = new Resource(other, user ? 'user' : 'role')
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

async function checkTree(role: Resource, keyword: string): Promise<void> {
  const dialog: Locator = role.dialog
  const tree: Locator = dialog.locator('.tree-border:visible')
  const selectAll: Locator = dialog.getByText('全选/全不选', {exact: true})
  const linkage: Locator = dialog.getByText('父子联动', {exact: true})
  const finder: Locator = dialog.locator('.tree-finder:visible input')
  await linkage.click()
  await selectAll.click()
  await finder.fill(keyword)
  await tree.locator('.is-current > .el-tree-node__content:visible').first().waitFor()
  const checked: Locator = tree.locator('.el-checkbox.is-checked')
  const count: number = await checked.count()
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

async function roleFlow(page: Page, role: Resource): Promise<void> {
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
  const original: JsonRow = await role.detail(roleName)
  assert.equal(original.roleKey, tag)
  assert.equal(original.roleSort, 0)
  await role.edit(roleName)
  if (hasRoute('/system/post')) await role.dialog.locator('.el-tree .el-checkbox.is-checked').first().waitFor({state: 'attached'})
  await role.fill({'备注': '修改角色', '角色顺序': String(maxSortOrder)})
  await role.submit('edit')
  const edited: JsonRow = await role.detail(roleName)
  assert.equal(edited.remark, '修改角色')
  assert.equal(edited.roleSort, maxSortOrder)
  await concurrentStatus(role, roleName)
  const tree: JsonResult<DeptTree> = await api<DeptTree>(page, role.root + '/deptTree', (): Promise<void> => role.command(roleName, 'scope', '数据权限'))
  await choose(page, '权限范围', '自定数据权限')
  await checkTree(role, tree.data.depts[0].label)
  const node: Locator = role.dialog.locator('.el-tree-node__content:visible .el-checkbox:not(.is-disabled)').last()
  await node.click()
  await api(page, role.list, (): Promise<JsonResult> => api(page, role.root + '/dataScope', (): Promise<void> => action(role.dialog, 'confirm').click(), {
    inspect: (data: JsonRow): void => {
      assert(Number.isInteger(data.version) && Array.isArray(data.deptIds) && data.deptIds.length && data.deptIds.every((id: unknown): id is string => typeof id === 'string'))
    }
  }))
  assert(tree.data.depts.length)
  await role.dialog.waitFor({state: 'hidden'})
  assert.equal((await role.detail(roleName)).dataScope, '2')
  const marked: JsonResult<DeptTree> = await api<DeptTree>(page, role.root + '/deptTree', (): Promise<void> => role.command(roleName, 'scope', '数据权限'))
  assert(marked.data.checkedKeys.length > 0)
  await role.dialog.locator('.el-tree .el-checkbox.is-checked').first().waitFor({state: 'attached'})
  await choose(page, '权限范围', '本部门数据权限')
  await api(page, role.list, (): Promise<JsonResult> => api(page, role.root + '/dataScope', (): Promise<void> => action(role.dialog, 'confirm').click(), {
    inspect: (data: JsonRow): void => assert.deepEqual(data.deptIds, [])
  }))
  await role.dialog.waitFor({state: 'hidden'})
  await role.export(roleName)
  await role.history(roleName)
}

/**
 * 创建隔离用户并检查用户资料、状态与密码操作。
 *
 * @param page - 当前管理页面
 * @param user - 用户管理列表测试对象
 * @returns 临时用户所属部门编号和测试密码
 */
async function userFlow(page: Page, user: Resource): Promise<{ deptId: string; pwd: string }> {
  const first: (TestUser & {admin: boolean})[] = await user.open()
  const admin: TestUser & {admin: boolean} | undefined = first.find((item: JsonRow): boolean => item.userName === process.env.RUOYI_USER)
  if (admin && admin.admin) assert.equal(await action(user.row(admin.userName), 'remove').count(), 0)
  await user.search('用户名称', tag)
  await user.add()
  await user.fill({'用户名称': userName, '用户昵称': '测试用户' + tag, '用户密码': generatedPassword(), '邮箱': testEmail(tag)})
  const dept: Locator = field(user.dialog, '归属部门')
  await dept.locator('.el-select__wrapper').click()
  await page.locator('.el-select-dropdown:visible .el-tree-node__content').first().click()
  await choose(page, '用户性别', '男')
  await field(user.dialog, '岗位').locator('.el-select__wrapper').click()
  const post: Locator = page.locator('.el-select-dropdown:visible .el-select-dropdown__item:not(.is-disabled)').first()
  const postName: string = (await post.innerText()).trim()
  await post.click()
  await user.dialog.locator('.el-dialog__header').click()
  await user.submit('add')
  const detail: UserDetail = await user.detail(userName)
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
  const after: UserDetail = await user.detail(userName)
  assert.equal(after.user.nickName, tag + 'edited')
  assert.deepEqual(after.postIds, detail.postIds)
  await concurrentStatus(user, userName)
  await user.command(userName, 'password', '重置密码')
  const pwd: string = generatedPassword()
  await confirmBox(page).locator('input').fill(pwd)
  await api(page, user.root + '/resetPwd', (): Promise<void> => accept(page))
  await changeStatus(user, userName, '停用')
  await changeStatus(user, userName, '正常')
  const separate: Page = await page.context().browser()!.newPage()
  try {await login(separate, userName, pwd)} finally {await separate.close()}
  console.log('  重置密码后新会话可登录')
  await user.export(userName)
  await user.history(userName)
  return {deptId: detail.user.deptId, pwd}
}

/**
 * 使用隔离账号和不可投递邮箱检查用户表格导入及分页结果。
 *
 * @param page - 当前管理页面
 * @param user - 用户管理列表测试对象
 * @param deptId - 导入记录所属部门编号
 * @returns 表格导入与回读任务
 */
async function excel(page: Page, user: Resource, deptId: string): Promise<void> {
  await user.open()
  await user.search('用户名称', tag)
  const upload: Locator = user.dialog.locator('input[type=file]')
  for (const size of [0, 10 * 1024 * 1024 + 1]) {
    await user.bar('import').click()
    await upload.setInputFiles({name: tag + '.xlsx', mimeType: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet', buffer: Buffer.alloc(size)})
    await action(user.dialog, 'confirm').click()
    await page.getByText('导入文件不能为空，且不能超过 10 MB', {exact: true}).first().waitFor()
    await action(user.dialog, 'cancel').click()
    await user.dialog.waitFor({state: 'hidden'})
  }
  await user.bar('import').click()
  const [response, download]: [Response, Download, void] = await Promise.all([
    page.waitForResponse((r: Response): boolean => r.url().endsWith('/system/user/importTemplate')),
    page.waitForEvent('download'),
    user.dialog.getByText('下载模板').click()
  ])
  const book: WorkBook = xlsx.read(await response.body())
  await download.delete()
  const sheet: WorkSheet = book.Sheets[book.SheetNames[0]]
  const rows: string[][] = xlsx.utils.sheet_to_json<string[]>(sheet, {header: 1})
  assert.deepEqual(rows[0], ['部门编号', '登录名称', '用户名称', '用户邮箱', '手机号码', '用户性别', '账号状态'])
  const paginationNames: string[] = Array.from({length: 9}, (_: unknown, i: number): string => tag + 'page' + i)
  for (const mode of ['add', 'duplicate', 'update', 'mixed', 'batch']) {
    if (mode !== 'add') await user.bar('import').click()
    const update: boolean = mode === 'update' || mode === 'mixed'
    const fail: boolean = mode === 'duplicate' || mode === 'mixed'
    const names: string[] = mode === 'batch' ? paginationNames : [imported]
    const data: string[][] = names.map((name: string): string[] => [deptId, name, tag + mode, testEmail(name), '', '男', '正常'])
    if (mode === 'mixed') {
      data.unshift([deptId, tag + 'badSex', '错误性别', '', '', '填错', '正常'])
      data.push([deptId, tag + 'badStatus', '错误状态', '', '', '女', '填错'])
    }
    xlsx.utils.sheet_add_aoa(sheet, data, {origin: 'A2'})
    const buffer: Buffer = xlsx.write(book, {bookType: 'xlsx', type: 'buffer'})
    await user.dialog.locator('input[type=file]').setInputFiles({
      name: tag + '.xlsx', mimeType: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet', buffer
    })
    if (update) await user.dialog.getByText('是', {exact: true}).click()
    await api(page, user.list, (): Promise<JsonResult> => api(page, user.root + '/importData', (): Promise<void> => action(user.dialog, 'confirm').click(), {
      fail, inspect: (data: JsonRow): void => {
        assert.equal(data.updateSupport, update)
        assert(typeof data.file === 'string')
        assert.equal(Buffer.from(data.file, 'base64').length, buffer.length)
      }
    }))
    if (mode === 'mixed') {
      const report: string = await confirmBox(page).innerText()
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
    const result: UserDetail = await user.detail(imported)
    assert.equal(result.user.nickName, tag + (update ? mode : 'add'))
    assert.equal(result.user.deptId, deptId)
    console.log('  Excel', mode)
  }
  const pager: Locator = user.main.locator('.el-pagination:visible')
  const second: JsonResult<TestUser[]> = await api<TestUser[]>(page, user.list, (): Promise<void> => pager.locator('.btn-next').click())
  assert.equal(second.pageNum, 2)
  assert.equal(second.total, 11)
  assert.equal(second.data.length, 1)
  await user.row(second.data[0].userName).waitFor()
  const first: JsonResult<TestUser[]> = await api<TestUser[]>(page, user.list, (): Promise<void> => pager.locator('.btn-prev').click())
  assert.equal(first.pageNum, 1)
  assert.equal(first.data.length, 10)
  const records: string[] = [...first.data, ...second.data].map((row: TestUser): string => row.userName)
  assert.deepEqual(records.sort(), [userName, imported, ...paginationNames].sort())
  console.log('  11 名用户分页核验通过')
  assert.equal((await user.search('用户名称', tag + 'page')).length, paginationNames.length)
  await user.batchRemove(paginationNames)
  await user.search('用户名称', tag)
}

async function verifyAccountSwitch(page: Page, user: Resource, pwd: string): Promise<void> {
  await user.open()
  await user.search('用户名称', userName)
  await user.row(userName).locator('.table-status').getByText('停用', {exact: true}).click()
  await confirmBox(page).waitFor()
  const other: Page = await page.context().newPage()
  let statusRequests: number = 0
  page.on('request', (req: Request): void => {
    if (req.url().endsWith(user.root + '/changeStatus')) statusRequests++
  })
  try {
    await page.context().clearCookies({name: 'Admin-Token'})
    await login(other, userName, pwd)
    const info: JsonResult<{user: TestUser}> = await api<{user: TestUser}>(page, '/getInfo', (): Promise<void> => accept(page))
    assert.equal(info.data.user.userName, userName)
    assert.equal(statusRequests, 0, '旧页面不应使用新账号发送状态变更')
    console.log('  跨账号切换后阻止旧窗口提交通过')
  } finally {
    await other.close()
    await page.context().clearCookies({name: 'Admin-Token'})
    await login(page)
  }
}

async function verifyPermission(page: Page, pwd: string, expected: boolean): Promise<void> {
  if (!hasRoute('/system/post')) return
  const test: Page = await page.context().browser()!.newPage()
  try {
    const menus: JsonResult<MenuRoute[]> = await api<MenuRoute[]>(test, '/getRouters', (): Promise<void> => login(test, userName, pwd))
    const allowed: boolean = menus.data.some((menu: {children?: {path: string}[]}): boolean | undefined => menu.children?.some((child: { path: string }): boolean => child.path === 'post'))
    assert.equal(allowed, expected)
    const sidebar: Locator = test.locator('.sidebar-container:visible')
    const post: Locator = sidebar.getByText('岗位管理', {exact: true}).first()
    if (expected) {
      const system: Locator = sidebar.getByText('系统管理', {exact: true}).first()
      if (!await post.isVisible() && await system.isVisible()) await system.click()
      await api(test, '/system/post/list', (): Promise<void> => post.click())
      await test.waitForURL('**/system/post')
    } else {
      assert.equal(await post.count(), 0)
    }
    console.log('  授权账号独立会话', expected ? '可访问岗位管理' : '已移除岗位管理')
  } finally {
    await test.close()
  }
}

async function revokeWithOpenEditors(role: Resource, listed: string, cancel: string): Promise<void> {
  const first: Page = await role.page.context().newPage()
  const second: Page = await role.page.context().newPage()
  try {
    const editor: Resource = new Resource(first, 'user')
    const assignment: Resource = new Resource(second, 'user')
    await editor.open()
    await editor.search('用户名称', userName)
    const detail: UserDetail = await editor.edit(userName)
    assert.equal(detail.roleIds.length, 1)
    await editor.fill({'用户昵称': tag + 'stale'})
    await assignment.open()
    await assignment.search('用户名称', userName)
    const options: string = assignment.root + '/authRole'
    const previous: JsonResult<AssignedRoles> = await api<AssignedRoles>(second, options, (): Promise<void> => assignment.command(userName, 'assignRole', '分配角色'))
    assert.equal(previous.data.user.version, detail.user.version)
    await assignment.row(roleName).locator('.el-checkbox.is-checked').waitFor()

    await role.command(userName, 'revoke')
    await api(role.page, listed, (): Promise<JsonResult> => api(role.page, cancel, (): Promise<void> => accept(role.page)))
    await role.row(userName).waitFor({state: 'hidden'})
    const rejected: JsonResult = await api(first, editor.root + '/edit', (): Promise<void> => action(editor.dialog, 'confirm').click(), {
      fail: true, inspect: (body: JsonRow): void => assert.deepEqual(body.roleIds, detail.roleIds)
    })
    assert.equal(rejected.code, VERSION_CONFLICT_CODE)
    const refreshed: JsonResult<AssignedRoles> = await api<AssignedRoles>(second, options, async (): Promise<void> => {
      const result: JsonResult = await api(second, assignment.root + '/assignRole', (): Promise<void> => action(assignment.main, 'confirm').first().click(), {
        fail: true, inspect: (body: JsonRow): void => assert.equal(body.version, detail.user.version)
      })
      assert.equal(result.code, VERSION_CONFLICT_CODE)
    })
    assert.equal(refreshed.data.user.version, detail.user.version + 1)
    assert.equal(refreshed.data.user.nickName, detail.user.nickName)
    assert.equal(refreshed.data.roles.find((row: {roleName: string}): boolean => row.roleName === roleName)?.flag, false)
    await assignment.row(roleName).locator('.el-checkbox:not(.is-checked)').waitFor()
    console.log('  撤权后旧用户资料和授权表单均被拒绝，角色选择已刷新')
  } finally {
    await first.close()
    await second.close()
  }
}

async function auth(page: Page, role: Resource, user: Resource, pwd: string): Promise<void> {
  await user.search('用户名称', userName)
  const initial: JsonResult<AssignedRoles> = await api<AssignedRoles>(page, user.root + '/authRole', (): Promise<void> => user.command(userName, 'assignRole', '分配角色'))
  await user.row(roleName).locator('.el-checkbox').click()
  await api(page, user.root + '/assignRole', (): Promise<void> => action(user.main, 'confirm').first().click(), {
    inspect: (data: JsonRow): void => {
      assert(Array.isArray(data.roleIds))
      assert.equal(data.roleIds.length, 1)
      assert(Number.isInteger(data.version))
      assert.equal(data.version, initial.data.user.version)
    }
  })
  await page.waitForURL('**/system/user')
  await verifyPermission(page, pwd, true)
  await role.open()
  await role.search('角色名称', roleName)
  const authRoot: string = role.root + '/authUser'
  const listed: string = authRoot + '/allocatedList'
  const result: JsonResult<Record<string, string>[]> = await api<Record<string, string>[]>(page, listed, (): Promise<void> => role.command(roleName, 'assignUser', '分配用户'))
  assert(result.data.some((item: Record<string, string>): boolean => item.userName === userName))
  await revokeWithOpenEditors(role, listed, authRoot + '/cancel')
  await api(page, authRoot + '/unallocatedList', (): Promise<void> => role.bar('add').click())
  const filters: Locator = role.dialog.locator('.table-filters')
  await filters.getByPlaceholder('请输入用户名称').fill(tag)
  await api(page, authRoot + '/unallocatedList', (): Promise<void> => action(filters, 'search').click())
  for (const name of [userName, imported]) await findRow(role.dialog, name).locator('.el-checkbox').click()
  await api(page, listed, (): Promise<JsonResult> => api(page, authRoot + '/selectAll', (): Promise<void> => action(role.dialog, 'confirm').click(), {
    inspect: (data: JsonRow): void => { assert(Array.isArray(data.userIds)); assert.equal(data.userIds.length, 2) }
  }))
  await role.dialog.waitFor({state: 'hidden'})
  for (const name of [userName, imported]) await role.row(name).locator('.el-checkbox').click()
  await role.bar('revoke').click()
  const empty: JsonResult = await api(page, listed, (): Promise<JsonResult> => api(page, authRoot + '/cancelAll', (): Promise<void> => accept(page)))
  assert.equal(empty.total, 0)
  await verifyPermission(page, pwd, false)
  console.log('  分配角色、分配用户、单独与批量取消授权通过')
}

await run(async (page: Page): Promise<void> => {
  const user: Resource = new Resource(page, 'user')
  const role: Resource = new Resource(page, 'role')
  const testRole: boolean = active('role') && process.env.CASE !== 'user'
  const testUser: boolean = active('user') && process.env.CASE !== 'role'
  if (testRole) await roleFlow(page, role)
  if (testUser) {
    const {deptId, pwd}: { deptId: string; pwd: string } = await userFlow(page, user)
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
