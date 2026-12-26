/** 使用本次创建的受限管理员和在线成员验证授权变更，环境见 support.ts。 */
import {strict as assert} from 'node:assert'
import {accept, action, active, api, findRow, generatedPassword, login, Resource, run, tag} from './support.ts'

const managerMenus = ['1', '101', '1007', '1009']
const postMenus = ['1', '104']
const userListMenu = '100'
const scope = {all: '1', self: '5'}
const postPermission = 'system:post:list'
const roleRoot = '/system/role/authUser'

await run(async page => {
    if (!active('role') || !active('user') || !active('post')) return
    const origin = new URL(page.url()).origin
    const endpoint = await page.evaluate(() => performance.getEntriesByType('resource')
        .map(e => e.name).find(s => s.endsWith('/getInfo'))?.replace(/\/getInfo$/, ''))
    assert.ok(endpoint && endpoint.startsWith(origin + '/'))
    const token = (await page.context().cookies(origin)).find(c => c.name === 'Admin-Token')?.value
    assert.ok(token)
    const request = (session: string) => async (path: string, data: object = {}, expected = 200) => {
        const response = await page.request.post(endpoint + path, {
            data, headers: session ? {Authorization: 'Bearer ' + session} : {}
        })
        const result = await response.json()
        assert.equal(result.code, expected, path + ' ' + result.msg)
        return result.data
    }
    const admin = request(token)
    const roleIds: string[] = [], userIds: string[] = []

    async function createRole(suffix: string, menuIds: string[], dataScope = scope.all) {
        const name = tag + suffix
        await admin('/system/role/add', {
            roleKey: name, roleName: name, roleSort: 12, status: '0',
            dataScope, menuCheckStrictly: true, deptCheckStrictly: true, menuIds
        })
        const [role] = await admin('/system/role/list', {roleName: name})
        assert.equal(role.roleName, name)
        roleIds.push(role.roleId)
        return role
    }

    async function createUser(suffix: string, roles: string[], password = generatedPassword()) {
        const name = tag + suffix
        await admin('/system/user/add', {
            userName: name, nickName: name, status: '0', password,
            deptId: '105', roleIds: roles, postIds: []
        })
        const [user] = await admin('/system/user/list', {userName: name})
        assert.equal(user.userName, name)
        userIds.push(user.userId)
        return user
    }

    const test = await page.context().browser()!.newPage({viewport: {width: 1600, height: 980}})
    let logoutMember: (() => Promise<unknown>) | undefined
    try {
        const manager = await createRole('manager', managerMenus)
        const target = await createRole('target', postMenus)
        const pwd = generatedPassword(), memberPwd = generatedPassword()
        const editor = await createUser('editor', [manager.roleId], pwd)
        const assigned = await createUser('member', [target.roleId], memberPwd)
        const fresh = await createUser('fresh', [])
        const {roleId} = target, {userId} = assigned
        const session = await request('')('/login', {username: assigned.userName, password: memberPwd})
        const member = request(session.token)
        logoutMember = () => member('/logout')
        const verifyMember = async (allowed: boolean) => {
            // 先访问业务接口，确保不能依靠前端先请求 getInfo 才撤销旧权限。
            await member('/system/post/list', {postName: tag}, allowed ? 200 : 403)
            const info = await member('/getInfo')
            assert.equal(info.permissions.includes(postPermission), allowed)
            assert.equal(info.roles.includes(target.roleKey), allowed)
            const menus = await member('/getRouters')
            assert.equal(menus.some((menu: { children?: { path: string }[] }) =>
                menu.children?.some(child => child.path === 'post')), allowed)
        }
        await verifyMember(true)
        const info = await api(test, '/getInfo', () => login(test, editor.userName, pwd))
        const granted = info.data.permissions.filter((s: string) => s.startsWith('system:role:')).sort()
        assert.deepEqual(granted, ['system:role:edit', 'system:role:list', 'system:role:query'])
        const roles = new Resource(test, 'role')
        await roles.open()
        if (info.data.isDefaultModifyPwd || info.data.isPasswordExpired) {
            const box = test.locator('.el-message-box:visible')
            await box.getByText('取消', {exact: true}).click()
            await box.waitFor({state: 'hidden'})
        }
        await roles.search('角色名称', target.roleName)
        const listed = roleRoot + '/allocatedList'
        const result = await api(test, listed, () => roles.command(target.roleName, 'assignUser', '分配用户'))
        assert.equal(result.total, 1)
        await roles.row(assigned.userName).waitFor()
        assert(await roles.bar('add').isVisible())
        assert(await roles.bar('revoke').isVisible())
        assert(await action(roles.row(assigned.userName), 'revoke').isVisible())
        await api(test, roleRoot + '/unallocatedList', () => roles.bar('add').click())
        const filters = roles.dialog.locator('.table-filters')
        await filters.getByPlaceholder('请输入用户名称').fill(fresh.userName)
        await api(test, roleRoot + '/unallocatedList', () => action(filters, 'search').click())
        await findRow(roles.dialog, fresh.userName).locator('.el-checkbox').click()
        const added = await api(test, listed, () => api(test, roleRoot + '/selectAll', () => action(roles.dialog, 'confirm').click()))
        assert.equal(added.total, 2)
        await roles.dialog.waitFor({state: 'hidden'})
        await roles.command(assigned.userName, 'revoke')
        const single = await api(test, listed, () => api(test, roleRoot + '/cancel', () => accept(test)))
        assert.equal(single.total, 1)
        await verifyMember(false)
        await roles.row(fresh.userName).locator('.el-checkbox').click()
        await roles.bar('revoke').click()
        const empty = await api(test, listed, () => api(test, roleRoot + '/cancelAll', () => accept(test)))
        assert.equal(empty.total, 0)
        console.log('仅有角色修改、查询、列表权限的账号可添加、单撤与批撤成员')
        await admin(roleRoot + '/selectAll', {userIds: [userId], roleId})
        await verifyMember(true)
        const current = async () => (await admin('/system/user/detail', {userId})).user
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
        const noMenus = await member('/getInfo')
        assert(noMenus.roles.includes(target.roleKey))
        assert(!noMenus.permissions.includes(postPermission))
        await admin('/system/role/edit', {...target, version: target.version + 3, menuIds: postMenus})
        await verifyMember(true)
        const self = await createRole('self', ['1', userListMenu], scope.self)
        await admin(roleRoot + '/selectAll', {userIds: [userId], roleId: self.roleId})
        const visibleUsers = async () => {
            const rows: { userId: string }[] = await member('/system/user/list', {userName: tag})
            return rows.map(row => row.userId).sort()
        }
        assert.deepEqual(await visibleUsers(), [userId])
        await admin('/system/role/edit', {
            ...target,
            version: target.version + 4,
            menuIds: [...postMenus, userListMenu]
        })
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
