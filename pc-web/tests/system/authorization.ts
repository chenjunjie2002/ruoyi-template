/** 使用本次创建的受限管理员和在线成员验证授权变更，环境见 support.ts。 */
import type {Cookie, Page, Locator, APIResponse} from 'playwright-core'
import type {JsonResult, TestUser, UserDetail, MenuRoute} from './support.ts'
import {strict as assert} from 'node:assert'
import {run, login, api, action, accept, findRow, Resource, generatedPassword, tag, active} from './support.ts'

type TestRole = {roleId: string, roleName: string, roleKey: string, version: number}
type AccessInfo = {permissions: string[], roles: string[], isDefaultModifyPwd: boolean, isPasswordExpired: boolean}
type RequestData = <T = void>(path: string, data?: object, expected?: number) => Promise<T>

const managerMenus: string[] = ['1', '101', '1007', '1009']
const postMenus: string[] = ['1', '104']
const userListMenu: string = '100'
const scope: { all: string; self: string } = {all: '1', self: '5'}
const postPermission: string = 'system:post:list'
const roleRoot: string = '/system/role/authUser'

await run(async (page: Page): Promise<void> => {
  if (!active('role') || !active('user') || !active('post')) return
  const origin: string = new URL(page.url()).origin
  const endpoint: string | undefined = await page.evaluate((): string | undefined => performance.getEntriesByType('resource')
    .map((e: PerformanceEntry): string => e.name).find((s: string): boolean => s.endsWith('/getInfo'))?.replace(/\/getInfo$/, ''))
  assert.ok(endpoint && endpoint.startsWith(origin + '/'))
  const token: string | undefined = (await page.context().cookies(origin)).find((c: Cookie): boolean => c.name === 'Admin-Token')?.value
  assert.ok(token)
  const request: (session: string) => RequestData = (session: string): RequestData => async <T = void>(path: string, data: object = {}, expected: number = 200): Promise<T> => {
    const response: APIResponse<JsonResult<T>> = await page.request.post(endpoint + path, {
      data, headers: session ? {Authorization: 'Bearer ' + session} : {}
    })
    const result: JsonResult<T> = await response.json()
    assert.equal(result.code, expected, path + ' ' + result.msg)
    return result.data
  }
  const admin: RequestData = request(token)
  const roleIds: string[] = [], userIds: string[] = []
  async function createRole(suffix: string, menuIds: string[], dataScope: string = scope.all): Promise<TestRole> {
    const name: string = tag + suffix
    await admin('/system/role/add', {roleKey: name, roleName: name, roleSort: 12, status: '0',
      dataScope, menuCheckStrictly: true, deptCheckStrictly: true, menuIds})
    const [role]: TestRole[] = await admin<TestRole[]>('/system/role/list', {roleName: name})
    assert.equal(role.roleName, name)
    roleIds.push(role.roleId)
    return role
  }
  async function createUser(suffix: string, roles: string[], password: string = generatedPassword()): Promise<TestUser> {
    const name: string = tag + suffix
    await admin('/system/user/add', {userName: name, nickName: name, status: '0', password,
      deptId: '105', roleIds: roles, postIds: []})
    const [user]: TestUser[] = await admin<TestUser[]>('/system/user/list', {userName: name})
    assert.equal(user.userName, name)
    userIds.push(user.userId)
    return user
  }
  const test: Page = await page.context().browser()!.newPage({viewport: {width: 1600, height: 980}})
  let logoutMember: (() => Promise<unknown>) | undefined
  try {
    const manager: TestRole = await createRole('manager', managerMenus)
    const target: TestRole = await createRole('target', postMenus)
    const pwd: string = generatedPassword(), memberPwd: string = generatedPassword()
    const editor: TestUser = await createUser('editor', [manager.roleId], pwd)
    const assigned: TestUser = await createUser('member', [target.roleId], memberPwd)
    const fresh: TestUser = await createUser('fresh', [])
    const {roleId}: typeof target = target, {userId}: typeof assigned = assigned
    const session: {token: string} = await request('')<{token: string}>('/login', {username: assigned.userName, password: memberPwd})
    const member: RequestData = request(session.token)
    logoutMember = (): Promise<void> => member('/logout')
    const verifyMember: (allowed: boolean) => Promise<void> = async (allowed: boolean): Promise<void> => {
      // 先访问业务接口，确保不能依靠前端先请求 getInfo 才撤销旧权限。
      await member('/system/post/list', {postName: tag}, allowed ? 200 : 403)
      const info: AccessInfo = await member<AccessInfo>('/getInfo')
      assert.equal(info.permissions.includes(postPermission), allowed)
      assert.equal(info.roles.includes(target.roleKey), allowed)
      const menus: MenuRoute[] = await member<MenuRoute[]>('/getRouters')
      assert.equal(menus.some((menu: {children?: {path: string}[]}): boolean | undefined =>
        menu.children?.some((child: { path: string }): boolean => child.path === 'post')), allowed)
    }
    await verifyMember(true)
    const info: JsonResult<AccessInfo> = await api<AccessInfo>(test, '/getInfo', (): Promise<void> => login(test, editor.userName, pwd))
    const granted: string[] = info.data.permissions.filter((s: string): boolean => s.startsWith('system:role:')).sort()
    assert.deepEqual(granted, ['system:role:edit', 'system:role:list', 'system:role:query'])
    const roles: Resource = new Resource(test, 'role')
    await roles.open()
    if (info.data.isDefaultModifyPwd || info.data.isPasswordExpired) {
      const box: Locator = test.locator('.el-message-box:visible')
      await box.getByText('取消', {exact: true}).click()
      await box.waitFor({state: 'hidden'})
    }
    await roles.search('角色名称', target.roleName)
    const listed: string = roleRoot + '/allocatedList'
    const result: JsonResult = await api(test, listed, (): Promise<void> => roles.command(target.roleName, 'assignUser', '分配用户'))
    assert.equal(result.total, 1)
    await roles.row(assigned.userName).waitFor()
    assert(await roles.bar('add').isVisible())
    assert(await roles.bar('revoke').isVisible())
    assert(await action(roles.row(assigned.userName), 'revoke').isVisible())
    await api(test, roleRoot + '/unallocatedList', (): Promise<void> => roles.bar('add').click())
    const filters: Locator = roles.dialog.locator('.table-filters')
    await filters.getByPlaceholder('请输入用户名称').fill(fresh.userName)
    await api(test, roleRoot + '/unallocatedList', (): Promise<void> => action(filters, 'search').click())
    await findRow(roles.dialog, fresh.userName).locator('.el-checkbox').click()
    const added: JsonResult = await api(test, listed, (): Promise<JsonResult> => api(test, roleRoot + '/selectAll', (): Promise<void> => action(roles.dialog, 'confirm').click()))
    assert.equal(added.total, 2)
    await roles.dialog.waitFor({state: 'hidden'})
    await roles.command(assigned.userName, 'revoke')
    const single: JsonResult = await api(test, listed, (): Promise<JsonResult> => api(test, roleRoot + '/cancel', (): Promise<void> => accept(test)))
    assert.equal(single.total, 1)
    await verifyMember(false)
    await roles.row(fresh.userName).locator('.el-checkbox').click()
    await roles.bar('revoke').click()
    const empty: JsonResult = await api(test, listed, (): Promise<JsonResult> => api(test, roleRoot + '/cancelAll', (): Promise<void> => accept(test)))
    assert.equal(empty.total, 0)
    console.log('仅有角色修改、查询、列表权限的账号可添加、单撤与批撤成员')
    await admin(roleRoot + '/selectAll', {userIds: [userId], roleId})
    await verifyMember(true)
    const current: () => Promise<TestUser> = async (): Promise<TestUser> => (await admin<UserDetail>('/system/user/detail', {userId})).user
    await admin('/system/user/assignRole', {userId, version: (await current()).version, roleIds: []})
    await verifyMember(false)
    await admin('/system/user/edit', {...await current(), postIds: [], roleIds: [roleId]})
    await verifyMember(true)
    await admin('/system/role/changeStatus', {roleId, status: '1', version: target.version})
    await verifyMember(false)
    await admin('/system/role/changeStatus', {roleId, status: '0', version: target.version + 1})
    await verifyMember(true)
    await admin('/system/role/edit', {...target, version: target.version + 2, menuIds: []})
    await member('/system/post/list', {}, 403)
    const noMenus: AccessInfo = await member<AccessInfo>('/getInfo')
    assert(noMenus.roles.includes(target.roleKey))
    assert(!noMenus.permissions.includes(postPermission))
    await admin('/system/role/edit', {...target, version: target.version + 3, menuIds: postMenus})
    await verifyMember(true)
    const self: TestRole = await createRole('self', ['1', userListMenu], scope.self)
    await admin(roleRoot + '/selectAll', {userIds: [userId], roleId: self.roleId})
    const visibleUsers: () => Promise<string[]> = async (): Promise<string[]> => {
      const rows: {userId: string}[] = await member('/system/user/list', {userName: tag})
      return rows.map((row: { userId: string }): string => row.userId).sort()
    }
    assert.deepEqual(await visibleUsers(), [userId])
    await admin('/system/role/edit', {...target, version: target.version + 4, menuIds: [...postMenus, userListMenu]})
    assert.deepEqual(await visibleUsers(), [...userIds].sort())
    await admin('/system/role/edit', {...target, version: target.version + 5, menuIds: postMenus})
    assert.deepEqual(await visibleUsers(), [userId])
    await verifyMember(true)
    console.log('多角色数据范围按各自拥有的权限生效')
    await admin('/system/user/changeStatus', {userId, status: '1', version: (await current()).version})
    await member('/system/post/list', {}, 401)
    logoutMember = undefined
    console.log('同一会话中授权、撤权、停用与恢复的菜单、角色和接口权限一致，停用账号后会话失效')
  } finally {
    await test.close()
    await logoutMember?.()
    if (userIds.length) await admin('/system/user/remove', {userIds})
    if (roleIds.length) await admin('/system/role/remove', {roleIds})
    await admin('/logout')
  }
})
