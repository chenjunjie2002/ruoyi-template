/**
 * 两个独立 Chrome 会话接入同一套隔离服务。环境同 system/support.ts，另需
 * H5_TEST_DIST（/qa-api 构建）及 H5_TEST_API。node --experimental-strip-types tests/joint.ts
 */
import type {Cookie, Page, Locator, Route, Response, APIResponse} from 'playwright-core'
import type {JsonRow, JsonResult, TestUser} from './system/support.ts'
import assert from 'node:assert/strict'
import {testEmail, testPhone} from '../../shared/tests/fixtures.ts'
import {assertBusinessCode} from '../../shared/tests/assertions.ts'
import {accept, action, active, api, closeModal, confirmBox, generatedPassword, input, login, Resource, run, tag} from './system/support.ts'
import {controls, launch, required} from '../../mini/tests/h5-browser.mts'
import type {BrowserSession, Controls} from '../../mini/tests/h5-browser.mts'
import type {Detail, Workspace} from '../../mini/tests/h5-work.mts'
import type {WorkForm} from '../../mini/src/api/system/work.ts'
import {workspace} from '../../mini/tests/h5-work.mts'
import {maxSortOrder} from '../../shared/ui-fields.ts'
import {VERSION_CONFLICT_CODE} from '../../shared/error-code.ts'

type DetailRow = Detail['row']

async function posts(pc: Page, mobile: Page): Promise<void> {
  const h: Controls = controls(mobile)
  const work: Workspace = workspace(mobile, tag, generatedPassword())
  const post: Resource = new Resource(pc, 'post')
  await post.open()
  await post.search('岗位编码', tag)
  await post.add()
  await post.fill({'岗位编码': tag, '岗位名称': tag, '岗位顺序': String(maxSortOrder)})
  await post.submit('add')
  const first: JsonRow & {version: number} = await post.edit(tag)
  await post.fill({'岗位名称': tag + '旧稿'})

  await h.tab('工作台')
  await work.open('post')
  await work.search('post')
  const {row}: Detail = await work.detail('post')
  assert.equal(row.postId, first.postId)
  assert.equal(typeof row.postId, 'string')
  assert.equal(row.postSort, maxSortOrder)
  await h.response('/system/post/detail', (): Promise<void> => work.action('修改'))
  await h.fill('postName', tag + '移动')
  await h.fill('postSort', '0')
  const payload: WorkForm = await work.submit('post', 'edit')
  assert.equal(payload.version, first.version)
  const stale: JsonResult = await api(pc, post.root + '/edit', (): Promise<void> => action(post.dialog, 'confirm').click(), {fail: true})
  assert.equal(stale.code, VERSION_CONFLICT_CODE)
  assert.equal(await input(post.dialog, '岗位名称').inputValue(), tag + '旧稿')
  await action(post.dialog, 'cancel').click()
  await accept(pc)
  await post.dialog.waitFor({state: 'hidden'})
  await post.search('岗位编码', tag)
  const fresh: JsonRow = await post.edit(tag + '移动')
  assert.equal(fresh.postSort, 0)
  assert.equal(fresh.version, first.version + 1)
  await post.fill({'岗位名称': tag + '电脑'})
  await post.submit('edit')
  await work.search('post')
  const updated: DetailRow = (await work.detail('post')).row
  assert.equal(updated.postName, tag + '电脑')
  assert.equal(updated.version, fresh.version + 1)
  await work.remove('post')
  assert.equal((await post.search('岗位编码', tag)).length, 0)
  console.log('PC 建岗、H5 从排序上限改到零、拒绝旧稿、PC 回改、H5 删除及 PC 查空通过')
}

async function livePermissions(pc: Page, member: Page, name: string, password: string): Promise<void> {
  const h: Controls = controls(member)
  const work: Workspace = workspace(member, name, password)
  const post: Resource = new Resource(pc, 'post')
  await post.open()
  await post.search('岗位编码', name)
  await post.add()
  await post.fill({'岗位名称': name, '岗位编码': name})
  await post.submit('add')
  const [created]: (JsonRow & {version: number})[] = await post.search('岗位编码', name)
  const role: Resource = new Resource(pc, 'role')
  await role.open()
  await role.search('角色名称', name)
  async function toggle(label: '正常' | '停用'): Promise<void> {
    await role.row(name).locator('.table-status').getByText(label, {exact: true}).click()
    await api(pc, role.list, (): Promise<JsonResult> => api(pc, role.root + '/changeStatus', (): Promise<void> => accept(pc)))
  }
  async function openPosts(): Promise<string> {
    await h.show('.work-entry:has-text("岗位管理")').waitFor()
    assert.equal(await member.locator('.work-entry:visible').count(), 1)
    const list: Response = await h.response('/system/post/list', (): Promise<void> => h.click('.work-entry'))
    await h.loaded()
    return list.request().headers().authorization
  }
  try {
    await h.login(name, password)
    await h.tab('工作台')
    const current: string = await openPosts()
    assert(current)
    await work.search('post')
    await h.response('/system/post/detail', (): Promise<void> => work.action('修改'))
    const draft: string = name + '改'
    await h.fill('postName', draft)
    await toggle('停用')
    const refused: Response = await h.response('/system/post/edit', (): Promise<void> => h.click('.actions .primary'), false)
    const refusedResult: JsonResult = await refused.json()
    assert.equal(refusedResult.code, 403)
    assert.equal(await h.field('postName').inputValue(), draft)
    await toggle('正常')
    const saved: WorkForm = await work.submit('post', 'edit')
    assert.equal(saved.version, created.version)
    const updated: DetailRow = (await work.detail('post')).row
    assert.equal(updated.postId, created.postId)
    assert.equal(updated.version, created.version + 1)
    assert.equal(updated.postName, draft)
    console.log('编辑过程中停用角色，H5 被拒绝后保留草稿，恢复权限再提交仅写入一次')
    await toggle('停用')
    const denied: Response = await h.response('/system/post/list', (): Promise<void> => h.click('.action-search'), false)
    const deniedResult: JsonResult = await denied.json()
    assert.equal(deniedResult.code, 403)
    assert(denied.request().headers().authorization === current)
    await h.show('.work-list .list-status:has-text("当前操作没有权限")').waitFor()
    assert.equal(await member.locator('.work-list .record:visible').count(), 0)
    await h.response('/getRouters', h.back)
    await h.show('.work-page .page-state:has-text("暂无数据")').waitFor()
    assert.equal(await member.locator('.work-entry:visible').count(), 0)
    await toggle('正常')
    await h.tab('我的')
    await h.response('/getRouters', (): Promise<void> => h.tab('工作台'))
    assert(await openPosts() === current)
    await h.back()
    await h.show('.work-entry').waitFor()
    await h.logout()
    console.log('PC 停用和恢复角色，H5 同一登录的岗位请求 200、403、200，入口同步收回和恢复')
  } finally {
    await member.context().close()
    await post.open()
    await post.search('岗位编码', name)
    await post.remove(name)
  }
}

async function handoff(pc: Page, mobile: Page, open: Awaited<ReturnType<typeof launch>>['open']): Promise<void> {
  const h: Controls = controls(mobile)
  const id: string = tag + 'link'
  const password: string = generatedPassword()
  const work: Workspace = workspace(mobile, id, password)

  // 每类记录先由 H5 创建，再由 PC 编辑。H5 重新查详情，确认同一主键和一次版本递增。
  async function exchange(key: 'role' | 'user' | 'dept' | 'menu' | 'config', label: string,
                          field: string, prop: string, value: string | number): Promise<void> {
    await work.open(key)
    await work.search(key)
    await work.add(key)
    const record: Resource = new Resource(pc, key)
    await record.open()
    const rows: JsonRow[] = await record.search(label, id)
    const row: JsonRow | undefined = rows.find((item: JsonRow): boolean => item[key + 'Name'] === id)
    assert(row, key)
    const result: JsonRow & {user: TestUser, roleIds: string[], version: number} = await record.edit(id)
    const before: JsonRow & {version: number} = key === 'user' ? result.user : result
    const idKey: string = key + 'Id'
    assert.equal(before[idKey], row[idKey])
    assert.equal(typeof before[idKey], 'string')
    if (key === 'role') {
      await record.dialog.getByText('展开/折叠', {exact: true}).click()
      const selected: Locator = record.dialog.locator('.el-tree-node__content:visible').filter({hasText: '岗位管理'})
      await selected.locator('.el-checkbox.is-checked').waitFor()
    }
    if (key === 'user') assert.equal(result.roleIds.length, 1)
    await record.fill({[field]: String(value)})
    await record.submit('edit')
    await work.search(key)
    const after: DetailRow = (await work.detail(key)).row
    assert.equal(after[idKey], before[idKey])
    assert.equal(after.version, before.version + 1)
    assert.equal(after[prop], value)
    if (key === 'role') {
      await h.back()
      await h.show('.work-entry').waitFor()
    } else {
      if (key === 'user') {
        await livePermissions(pc, await open(390, 844), id, password)
        await record.open()
      }
      await work.remove(key)
      assert.equal((await record.search(label, id)).length, 0)
    }
    console.log('跨端创建、编辑、回读通过', key)
  }

  if (active('role') && active('user') && active('post')) {
    await exchange('role', '角色名称', '角色顺序', 'roleSort', maxSortOrder)
    await exchange('user', '用户名称', '用户昵称', 'nickName', '联测' + id)
    await work.cleanup('role')
  }
  if (active('dept')) await exchange('dept', '部门名称', '负责人', 'leader', '主管' + id)
  if (active('menu')) await exchange('menu', '菜单名称', '路由地址', 'path', id + 'pc')
  if (active('config')) await exchange('config', '参数名称', '参数键值', 'configValue', '值' + id)

  if (active('dict')) {
    await work.open('dict')
    await work.add('dict')
    const type: Resource = new Resource(pc, 'dict/type', '/system/dict', 'dictId')
    await type.open()
    const [dictionary]: JsonRow[] = await type.search('字典名称', id)
    assert.equal(dictionary.dictType, id)
    const data: Resource = new Resource(pc, 'dict/data', '/system/dict-data/index/' + dictionary.dictId, 'dictCode')
    await api(pc, data.list, (): Promise<void> => type.command(id, 'dictData', '字典数据'))
    await data.add()
    await data.fill({'数据标签': id, '数据键值': 'A'})
    await data.submit('add')
    await work.open('data')
    await work.search('data')
    const item: DetailRow = (await work.detail('data')).row
    assert.equal(item.dictValue, 'A')
    await h.response('/system/dict/data/detail', (): Promise<void> => work.action('修改'))
    await h.fill('dictValue', 'B')
    await work.submit('data', 'edit')
    const [updated]: JsonRow[] = await data.search('字典标签', id)
    assert.equal(updated.dictCode, item.dictCode)
    assert.equal(updated.dictValue, 'B')
    assert.equal(updated.version, item.version + 1)
    await work.remove('data')
    assert.equal((await data.search('字典标签', id)).length, 0)
    await work.search('dict')
    await work.remove('dict')
    console.log('H5 建字典、PC 建键值、H5 修改与删除、PC 读回通过')
  }

  if (active('notice')) {
    const notice: Resource = new Resource(pc, 'notice')
    await work.open('notice')
    await work.add('notice')
    await notice.open()
    await notice.search('公告标题', id)
    const first: JsonRow & {noticeContent: string} = await notice.edit(id)
    assert.match(first.noticeContent, /<img/)
    const editor: Locator = notice.dialog.locator('.ql-editor')
    await editor.locator('img').waitFor()
    await editor.press('End')
    await editor.pressSequentially(' cross-read')
    await notice.submit('edit')
    await h.back()
    await h.tab('首页')
    const item: Locator = h.show('.notice:has-text("' + id + '")')
    await item.locator('.unread').waitFor()
    await h.response('/system/notice/markRead', (): Promise<void> => item.locator('.notice-row').click())
    await item.locator('.notice-body').filter({hasText: 'cross-read'}).waitFor()
    const readers: JsonResult<{userName: string}[]> = await api<{userName: string}[]>(pc, '/system/notice/readUsers/list', (): Promise<void> => notice.command(id, 'readers', '阅读用户'))
    assert(readers.data.some((reader: {userName: string}): boolean => reader.userName === process.env.RUOYI_USER))
    await closeModal(pc)
    await notice.remove(id)
    console.log('H5 图文公告、PC 编辑、H5 已读与 PC 阅读名单通过')
  }
}

async function profiles(pc: Page, mobile: Page, password: string): Promise<void> {
  const h: Controls = controls(mobile)
  const panel: Locator = pc.locator('.profile-tabs [role=tabpanel]:visible')
  const nick: Locator = input(panel, '用户昵称')
  const save: Locator = action(panel, 'save')
  const reload: Locator = action(panel, 'refresh')
  const detail: string = '/system/user/profile/detail'
  const edit: string = '/system/user/profile/edit'
  await Promise.all([login(pc, tag, password), h.login(tag, password)])
  await pc.getByRole('dialog', {name: '安全提示'}).getByText('取消').click()
  await h.tab('我的')
  const primary: JsonResult<{user: TestUser}> = await api<{user: TestUser}>(pc, detail, (): Promise<Response | null> => pc.goto(new URL('/user/profile', pc.url()).href))
  const warning: Locator = pc.getByRole('dialog', {name: '安全提示'})
  await warning.getByText('取消').click()
  const secondary: Response = await h.response(detail, (): Promise<void> => h.text('编辑资料').click())
  const version: number = primary.data.user.version
  const secondaryResult: JsonResult<{user: TestUser}> = await secondary.json()
  assert.equal(secondaryResult.data.user.version, version)
  assert(Number.isInteger(version))
  const draft: string = '电脑' + tag
  const remote: string = '手机' + tag
  await nick.fill(draft)
  await h.fill('nickName', remote)
  const saved: Response = await h.response(edit, (): Promise<void> => h.click('.mobile-panel .primary'))
  const payload: {version: number} = saved.request().postDataJSON()
  assert.equal(payload.version, version)
  const rejected: JsonResult = await api(pc, edit, (): Promise<void> => save.click(), {fail: true})
  assert.equal(rejected.code, VERSION_CONFLICT_CODE)
  await reload.click()
  await confirmBox(pc).getByText('继续编辑').click()
  assert.equal(await nick.inputValue(), draft)
  await pc.route('**' + detail, (route: Route): Promise<void> => route.fulfill({json: {code: 500, msg: '模拟重读失败'}}), {times: 1})
  await reload.click()
  await api(pc, detail, (): Promise<void> => accept(pc), {fail: true})
  await reload.click()
  assert.equal(await nick.inputValue(), draft)
  const refreshed: JsonResult<{user: TestUser}> = await api<{user: TestUser}>(pc, detail, (): Promise<void> => accept(pc))
  assert.equal(refreshed.data.user.nickName, remote)
  await save.waitFor()
  assert.equal(await nick.inputValue(), remote)
  await h.response(detail, (): Promise<void> => h.text('编辑资料').click())
  await h.fill('nickName', '移动草稿' + tag)
  await nick.fill(draft)
  await api(pc, edit, (): Promise<void> => save.click(), {inspect: (body: JsonRow): void => assert.equal(body.version, version + 1)})
  await nick.fill(draft + '新')
  await api(pc, edit, (): Promise<void> => save.click(), {inspect: (body: JsonRow): void => assert.equal(body.version, version + 2)})
  const old: Response = await h.response(edit, (): Promise<void> => h.click('.mobile-panel .primary'), false)
  const conflict: JsonResult = await old.json()
  assert.equal(conflict.code, VERSION_CONFLICT_CODE)
  await h.response(detail, h.confirm)
  await h.show('#field-nickName input').waitFor()
  await mobile.waitForFunction((value: string): boolean => document.querySelector<HTMLInputElement>('#field-nickName input')?.value === value, draft + '新')
  await h.fill('nickName', remote + '新')
  await h.response(edit, (): Promise<void> => h.click('.mobile-panel .primary'))
  const last: JsonResult<{user: TestUser}> = await api<{user: TestUser}>(pc, detail, (): Promise<Response | null> => pc.reload())
  await warning.getByText('取消').click()
  assert.equal(last.data.user.nickName, remote + '新')
  assert.equal(last.data.user.version, version + 4)
  assert.equal((await pc.locator('.avatar-wrapper').innerText()).trim(), remote + '新')
  await h.logout()
  console.log('两端同时编辑资料、双向冲突、重读失败保留草稿、连续保存、导航昵称通过')
}

await run(async (pc: Page): Promise<void> => {
  const app: BrowserSession = await launch()
  try {
    if (active('post')) {
      const mobile: Page = await app.open(360, 800)
      const h: Controls = controls(mobile)
      await h.login(required('RUOYI_USER'), required('RUOYI_PASS'))
      await posts(pc, mobile)
      await handoff(pc, mobile, app.open)
      await h.logout()
    }
    if (active('user')) {
      const root: string | undefined = await pc.evaluate((): string | undefined => performance.getEntriesByType('resource')
        .map((r: PerformanceEntry): string => r.name).find((s: string): boolean => s.endsWith('/getInfo'))?.replace(/\/getInfo$/, ''))
      assert(root)
      const token: string | undefined = (await pc.context().cookies(pc.url())).find((c: Cookie): boolean => c.name === 'Admin-Token')?.value
      assert(token)
      async function admin<T = void>(path: string, data: object): Promise<T> {
        const res: APIResponse<JsonResult<T>> = await pc.request.post(root + path, {headers: {Authorization: 'Bearer ' + token}, data})
        const result: JsonResult<T> = await res.json()
        assertBusinessCode(path, result.code)
        return result.data
      }
      const password: string = generatedPassword()
      await admin('/system/user/add', {userName: tag, nickName: tag, password, status: '0', sex: '1',
        deptId: '105', roleIds: ['2'], postIds: ['1'], email: testEmail(tag),
        phonenumber: testPhone()})
      const [user]: TestUser[] = await admin<TestUser[]>('/system/user/list', {userName: tag})
      assert.equal(user.userName, tag)
      try {
        await pc.context().clearCookies()
        await profiles(pc, await app.open(390, 844), password)
      } finally {
        await admin('/system/user/remove', {userIds: [user.userId]})
        await admin('/logout', {})
      }
    }
    assert.deepEqual(app.errors, [])
  } finally {
    await app.close()
  }
})
