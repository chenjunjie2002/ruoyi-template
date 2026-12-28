/** 在 Node 内执行页面处理逻辑。每项测试独立提供权限、页面状态和请求替身。 */
import test from 'node:test'
import assert from 'node:assert/strict'
import {strFromU8, strToU8} from 'fflate'
import {capture, noop, unit, type Invoke, type Scope} from './page.mts'
import {adminRoleId, adminUserId, rootId, menuType, normalStatus, disabledStatus, yesNo,
  pageSelection, validSortOrder, menuPayload} from '../../shared/ui-fields.ts'
import {listedTreeRows, treeRows} from '../../shared/tree-branches.ts'
import {buttonActions, rowActionOrder} from '../../shared/button-actions.ts'
import {passwordPolicy, passwordRequired, newPasswordLength, fieldError} from '../../shared/utils/form.ts'
import {MAX_UPLOAD_BYTES} from '../../shared/constants/request.ts'

const id: string = '2136122167452725250'
const second: string = '2136122167452725251'
const list: string = 'pages/work/list.vue'
const edit: string = 'pages/work/edit.vue'
const monitor: string = 'pages/work/monitor.vue'
const access: string = 'pages/work/access.vue'
const home: string = 'pages/index.vue'
const sheet: string = 'api/system/sheet.ts'
const work: string = 'pages/work/index.vue'

/**
 * 模拟同步响应状态。
 *
 * @typeParam T - 参数值
 * @param value - 初始值
 * @returns 可读写的引用
 */
function ref<T>(value: T): {value: T} {
  return {value}
}

/**
 * 用普通对象按需读取计算属性。
 *
 * @typeParam T - 结果类型
 * @param compute - 页面计算函数
 * @returns 只读属性
 */
function computed<T>(compute: () => T): {readonly value: T} {
  return {get value(): T { return compute() }}
}

/**
 * 直接调用声明中的回调。
 *
 * @param message - 确认文案
 * @param send - 已确认的变更
 * @returns 变更回执
 */
async function execute(message: string, send: () => Promise<unknown>): Promise<unknown> {
  assert.ok(message)
  return send()
}

test('首页 · 单条已读失败不减数，全部已读仅提交未读项，防双击', async (): Promise<void> => {
  const first: {noticeId: string; isRead: boolean} = {noticeId: id, isRead: false}
  const calls: unknown[][] = []
  const unreadCount: {value: number} = ref(1)
  const run: Invoke = unit(home, 'openNotice markAll', {reading: ref(false), loading: ref(false), selectedId: ref(''),
    content: ref(''), unreadCount, notices: ref([first, {noticeId: second, isRead: true}]),
    workApi: {notice: {get: async (): Promise<unknown> => ({data: {noticeContent: '公告'}})}},
    markNoticeRead: async (): Promise<void> => { throw new Error('冲突') }, markNoticeReadAll: capture(calls)})
  await run('openNotice', first)
  assert.equal(unreadCount.value, 1)
  assert.equal(first.isRead, false)
  await Promise.all([run('markAll'), run('markAll')])
  assert.deepEqual(calls, [[[id]]])
  assert.equal(unreadCount.value, 0)
  assert.equal(first.isRead, true)
})

test('首页 · 批量标记失败保留徽标和记录', async (): Promise<void> => {
  const unread: {value: number} = ref(1)
  const item: {noticeId: string; isRead: boolean} = {noticeId: id, isRead: false}
  const run: Invoke = unit(home, 'markAll', {reading: ref(false), loading: ref(false), unreadCount: unread, notices: ref([item]),
    markNoticeReadAll: async (): Promise<void> => { throw new Error() }})
  await run('markAll')
  assert.equal(unread.value, 1)
  assert.equal(item.isRead, false)
})

/** 工作台叶子菜单及实际权限。 */
const routes: [string, string, string][] = [
  ['user', 'system/user/index', 'system:user:list'], ['role', 'system/role/index', 'system:role:list'],
  ['menu', 'system/menu/index', 'system:menu:list'], ['dept', 'system/dept/index', 'system:dept:list'],
  ['post', 'system/post/index', 'system:post:list'], ['dict', 'system/dict/index', 'system:dict:list'],
  ['config', 'system/config/index', 'system:config:list'], ['notice', 'system/notice/index', 'system:notice:list'],
  ['changes', 'monitor/operlog/changes', 'monitor:changelog:list'], ['operlog', 'monitor/operlog/index', 'monitor:operlog:list'],
  ['logininfor', 'monitor/logininfor/index', 'monitor:logininfor:list'], ['online', 'monitor/online/index', 'monitor:online:list'],
  ['region', 'system/region', 'system:region:list'], ['calendar', 'tool/calendar', 'tool:calendar:list'],
  ['files', 'tool/files', 'system:file:list'], ['uploads', 'tool/uploads', 'system:upload:list'],
  ['cacheList', 'monitor/cache/list', 'monitor:cache:list'], ['cache', 'monitor/cache/index', 'monitor:cache:list'],
  ['server', 'monitor/server/index', 'monitor:server:list'],
  ['druid', 'monitor/druid/index', 'monitor:druid:list'], ['swagger', 'tool/swagger/index', 'tool:swagger:list']
]
/** 从实际配置提取页面类型，避免在单测中重复实现入口判断。 */
const constants: Invoke = unit('utils/constant.ts', 'workPages logPages changePages changePermissions workTools')
/**
 * 读取已编译常量。
 *
 * @param name - 常量名
 * @returns 原值
 */
function lookup(name: string): unknown {
  return constants(name)
}
for (const [type, component, permission] of routes) {
  test('工作台 · ' + type + ' 隐藏、授权、去重、可达和拒绝', async (): Promise<void> => {
    const entries: {value: {type: string}[]} = ref<{type: string}[]>([])
    const calls: unknown[][] = []
    let granted: boolean = true
    const route: Scope = {component, meta: {title: type}}
    const run: Invoke = unit(work, 'loadMenus openPage', {
      entries, opening: ref(''), loading: ref(false), failed: ref(false), keyword: ref(''),
      getToken: (): string => 'unit', getRouters: async (): Promise<Scope> => ({data: [
        {children: [route, route, {...route, hidden: true}]}, {...route, component: 'unknown'}]}),
      useUserStore: (): Scope => ({getInfo: noop}), colorIcon: noop, tab: {navigateTo: capture(calls)},
      workPages: lookup('workPages'), workTools: lookup('workTools'), logPages: lookup('logPages'),
      changePermissions: lookup('changePermissions'), loadFailure: (): string => 'failed',
      auth: {hasPermi: (key: string): boolean => granted && key === permission, hasPermiOr: (): boolean => true}
    })
    await run('loadMenus')
    assert.deepEqual(entries.value.map((item: {type: string}): string => item.type), [type])
    await run('openPage', type)
    assert.equal(calls.length, 1)
    if (type === 'druid' || type === 'swagger') assert.equal(calls[0][0], '/pages/common/webview/index?tool=' + type)
    else assert.match(String(calls[0][0]), /^\/pages\/work\/(list\?type=|monitor\?type=)?[a-zA-Z]+$/)
    granted = false
    await run('loadMenus')
    await run('openPage', type)
    assert.deepEqual(entries.value, [])
    assert.equal(calls.length, 1)
  })
}

for (const type of ['user', 'role', 'dept', 'menu', 'post', 'dict', 'data', 'config', 'notice']) {
  test('编辑 · ' + type + ' 新增、修改、排序零值、版本和保存失败保留草稿', async (): Promise<void> => {
    const calls: unknown[][] = []
    const released: unknown[][] = []
    const key: {value: string} = ref('')
    const saving: {value: boolean} = ref(false)
    const form: Scope = {version: 0, orderNum: '0', menuType: menuType.page, roleIds: [id], postIds: [second]}
    const api: Scope = {add: capture(calls), update: capture(calls)}
    const run: Invoke = unit(edit, 'submit', {saving, uploading: ref(false), submitted: ref(false), fieldErrors: ref({}), type: ref(type),
      workApi: {[type]: api}, menuPayload, originalMenu: undefined, form: ref(form), visibleFields: ref([{key: 'orderNum', input: 'number'}]),
      selectedMenus: ref(new Set<string>([second])), uploadInlineImages: async (): Promise<boolean> => true,
      scopeMode: ref(false), id: key, editorGuard: {finish: capture(released)}, back: noop, modal: {msgSuccess: noop},
      useDictStore: (): Scope => ({cleanDict: noop}), activeTab: ref(0)})
    await Promise.all([run('submit'), run('submit')])
    key.value = id
    await run('submit')
    assert.equal(calls.length, 2)
    assert.equal(released.length, 2)
    assert.equal(Reflect.get(Object(calls[1][0]), 'version'), 0)
    assert.equal(Reflect.get(Object(calls[1][0]), 'orderNum'), 0)
    if (type === 'role') assert.deepEqual(Reflect.get(Object(calls[1][0]), 'menuIds'), [second])
    api.update = async (): Promise<void> => { throw new Error('版本冲突') }
    await run('submit')
    assert.equal(released.length, 2)
    assert.equal(saving.value, false)
    assert.deepEqual(form.roleIds, [id])
  })
}

for (const [type, protectedRow] of Object.entries({user: {userId: adminUserId}, role: {roleId: adminRoleId},
  dept: {parentId: rootId}, config: {configType: yesNo.yes}, operlog: {clearable: false}})) {
  test('删除 · ' + type + ' 受保护记录不可勾选', (): void => {
    const run: Invoke = unit(list, 'protectedRecord allowRemove', {type: ref(type), adminUserId, adminRoleId, rootId, yesNo,
      user: {id}, canRemove: ref(true), api: ref({remove: noop})})
    assert.equal(run('allowRemove', protectedRow), false)
    if (type === 'user') assert.equal(run('allowRemove', {userId: id}), false)
    assert.equal(run('allowRemove', {userId: second, clearable: true}), true)
  })
}

test('勾选 · 保留跨页记录、排除只读编号、单页反选和清空', (): void => {
  const selected: {value: string[]} = ref([second])
  const run: Invoke = unit(list, 'selectRows', {pageSelection, selected, available: ref([id]), busy: ref(false), loading: ref(false)})
  run('selectRows', 'all', [id, adminUserId])
  assert.deepEqual(selected.value, [second, id])
  run('selectRows', 'invert')
  assert.deepEqual(selected.value, [second])
  run('selectRows', 'all')
  run('selectRows', 'clear')
  assert.deepEqual(selected.value, [second])
})

for (const type of ['user', 'role', 'post', 'dict', 'data', 'config', 'notice', 'operlog', 'logininfor', 'allocated', 'unallocated']) {
  test('批量操作 · ' + type + ' 只提交授权范围内的去重编号', async (): Promise<void> => {
    const calls: unknown[][] = []
    const send: ReturnType<typeof capture> = capture(calls)
    const run: Invoke = unit(list, 'commitSelection', {execute, type: ref(type), selectable: ref(true), selected: ref([id]),
      available: ref([second]), selectionAction: ref({label: '操作'}), relationId: ref('12'),
      batchDelete: {[type]: send}, role: {authUserSelectAll: send, authUserCancelAll: send, authUserCancel: send}})
    await run('commitSelection', [id, adminUserId])
    assert.equal(calls.length, 0)
    await run('commitSelection', [id, second, id])
    assert.deepEqual(calls, [[type.endsWith('allocated') ? {roleId: '12', userIds: [id, second]} : [id, second]]])
    if (type === 'allocated') {
      await run('commitSelection', [second])
      assert.deepEqual(calls[1], [{roleId: '12', userId: second}])
    }
  })
}

test('执行 · 取消、失败、重复确认和成功后清空选择', async (): Promise<void> => {
  const selected: {value: string[]} = ref([id])
  const calls: unknown[][] = []
  let confirm: boolean = false
  const run: Invoke = unit(list, 'execute', {busy: ref(false), loading: ref(false), removing: ref(false), selected,
    showConfirm: async (): Promise<Scope> => ({confirm}), type: ref('user'), orders: ref({}), sorting: ref(false),
    modal: {msgSuccess: noop, msgError: noop}, isNotified: (): boolean => true, loadRows: capture(calls)})
  const send: () => Promise<Scope> = async (): Promise<Scope> => ({data: 1})
  await run('execute', '删除', send)
  confirm = true
  await run('execute', '删除', async (): Promise<void> => { throw new Error() })
  assert.deepEqual(selected.value, [id])
  await Promise.all([run('execute', '删除', send), run('execute', '删除', send)])
  assert.equal(calls.length, 1)
  assert.deepEqual(selected.value, [])
})

for (const type of ['menu', 'dept']) {
  test('树排序 · ' + type + ' 拒绝小数，按行绑定编号、合法的零值和原版本', async (): Promise<void> => {
    const calls: unknown[][] = []
    const orders: Record<string, {value: string; version: number}> = {[id]: {value: '1.5', version: 0}}
    const run: Invoke = unit(list, 'runTool', {busy: ref(false), loading: ref(false), tools: ref([{key: 'saveOrder'}]),
      type: ref(type), execute, orders: ref(orders), validSortOrder, modal: {msgWarning: noop},
      rows: ref([{rowKey: second, version: 2, orderNum: 3}]),
      updateMenuSort: capture(calls), updateDeptSort: capture(calls)})
    await run('runTool', 'saveOrder')
    assert.equal(calls.length, 0)
    orders[id].value = '0'
    await run('runTool', 'saveOrder')
    assert.deepEqual(calls, [[{[type + 'Ids']: [id], versions: [0], orderNums: ['0']}]])
  })
}

for (const type of ['role', 'user']) {
  test('启停 · ' + type + ' 不修改原行，保留版本零，内置项拒绝', async (): Promise<void> => {
    const calls: unknown[][] = []
    const run: Invoke = unit(list, 'protectedRecord canToggle toggleStatus', {execute, type: ref(type),
      page: ref({permission: 'system:' + type}), primary: ref({key: 'name'}), normalStatus, disabledStatus, adminRoleId, adminUserId,
      auth: {hasPermi: (): boolean => true}, userApi: {changeUserStatus: capture(calls)}, role: {changeRoleStatus: capture(calls)}})
    const row: Scope = {rowKey: id, version: 0, status: normalStatus}
    await run('toggleStatus', {...row, admin: true})
    await run('toggleStatus', row)
    assert.deepEqual(calls, [[id, disabledStatus, 0]])
    assert.equal(row.status, normalStatus)
  })
}

test('变更日志 · 查询权限与列表权限分离，保留空值语义，拒绝未知入口', (): void => {
  const changeSource: {value: string} = ref('')
  const run: Invoke = unit(list, 'canOpen displayChange changeTone', {workPages: lookup('workPages'),
    changePermissions: lookup('changePermissions'), changeSource, auth: {hasPermi: (key: string): boolean => key === 'system:user:query',
      hasPermiOr: (): boolean => true}, changeOptions: ref({actions: [{label: '撤销', value: 'revoke'}]})})
  assert.equal(run('canOpen', 'changes'), false)
  assert.equal(run('canOpen', 'constructor'), false)
  changeSource.value = 'user'
  assert.equal(run('canOpen', 'changes'), true)
  assert.equal(run('displayChange', ''), '""')
  assert.equal(run('displayChange', null), '—')
  assert.equal(run('changeTone', '撤销'), 'audit-danger')
})

test('列表 · 操作日志详情按已授权编号读取请求和响应', async (): Promise<void> => {
  const detail: {value: unknown} = ref<unknown>(undefined)
  const log: Scope = {operId: id, jsonResult: '返回值', requestBody: '请求值'}
  const run: Invoke = unit(list, 'loadDetail', {type: ref('operlog'), FIRST_PAGE: 1, detail, detailPage: ref(1),
    detailQuery: {load: async (fetch: () => Promise<unknown>, render: (data: unknown) => void): Promise<void> => render(await fetch())},
    operlog: {getOperlog: async (key: string): Promise<Scope> => { assert.equal(key, id); return {data: log} }}})
  await run('loadDetail', {rowKey: id})
  assert.deepEqual(detail.value, log)
})

test('调用拓扑 · 以前序优先，缺失父调用占位，乱序与自环不丢记录', (): void => {
  const run: Invoke = unit(monitor, 'topology', {listedTreeRows})
  const graph: unknown = run('topology', [{operId: 'c', previousOperId: 'b', parentOperId: 'a'}, {operId: 'b', parentOperId: 'a'},
    {operId: 'loop', parentOperId: 'loop'}, {}])
  assert.ok(Array.isArray(graph))
  assert.deepEqual(graph.map((item: {node: {id: string}}): string => item.node.id), ['a', 'b', 'c', 'loop'])
  assert.deepEqual(graph[2].parents, ['a', 'b'])
  assert.equal(graph[0].node.log, undefined)
})

test('缓存列表 · 按完整键清理，拦截跨组，取消清空与分组操作', async (): Promise<void> => {
  const keys: unknown[][] = []
  const groups: unknown[][] = []
  const all: unknown[][] = []
  const group: {value: string} = ref('dict:')
  const entries: {value: {id: string}[]} = ref([{id: 'dict:a'}, {id: 'other:a'}])
  let confirm: boolean = false
  const run: Invoke = unit(monitor, 'clear', {type: ref('cacheList'), authorized: ref(true), busy: ref(false), loading: ref(false),
    group, entries, showConfirm: async (): Promise<Scope> => ({confirm}), modal: {msgSuccess: noop}, load: noop,
    cache: {clearCacheAll: capture(all), clearCacheName: capture(groups), clearCacheKey: capture(keys)}})
  await run('clear', 'all')
  assert.deepEqual(all, [])
  confirm = true
  await run('clear', 'key', 'other:a')
  await run('clear', 'key', 'dict:a')
  await run('clear', 'group', 'dict:a')
  assert.deepEqual(keys, [['dict:a']])
  assert.deepEqual(groups, [])
  group.value = ''
  entries.value = [{id: 'dict:'}]
  await run('clear', 'group', 'dict:')
  assert.deepEqual(groups, [['dict:']])
  await run('clear', 'all')
  assert.deepEqual(all, [[]])
})

test('服务和缓存监控 · 数值零与缺失分开，未定义字段不展示', (): void => {
  const run: Invoke = unit(monitor, 'fields')
  assert.deepEqual(run('fields', {used: 0, other: 'ignore'}, {used: '已用', total: '总量'}), [
    {id: 'used', label: '已用', description: '0'}, {id: 'total', label: '总量', description: '—'}])
})

test('行操作 · 在线用户强退按会话，登录解锁按账号，阅读名单和权限跳转保留编号', async (): Promise<void> => {
  const calls: unknown[][] = []
  const jumps: unknown[][] = []
  const run: Invoke = unit(list, 'runRowAction', {menuId: ref(''), execute, tab: {navigateTo: capture(jumps)},
    online: {forceLogout: capture(calls)}, logininfor: {unlockLogininfor: capture(calls)}, type: ref('role')})
  for (const key of ['logout', 'unlock', 'readers', 'scope', 'assignUser', 'assignRole', 'topology']) {
    await run('runRowAction', {rowKey: id, userName: '测试', traceId: 'a/b'}, key)
  }
  assert.deepEqual(calls, [[id], ['测试']])
  assert.deepEqual(jumps, [['/pages/work/list?type=read&id=' + id], ['/pages/work/edit?type=role&scope=1&id=' + id],
    ['/pages/work/list?type=allocated&id=' + id], ['/pages/work/access?type=assignRole&id=' + id], ['/pages/work/monitor?type=trace&id=a%2Fb']])
})

test('日志排序、授权与公告阅读查询 · 固定上下文和已应用条件，隐藏非法排序', (): void => {
  const type: {value: string} = ref('operlog')
  const sortKey: {value: string} = ref('')
  const run: Invoke = unit(list, 'queryFields sortLog', {type, sortKey, membership: computed((): boolean => type.value === 'allocated'),
    sortFields: computed((): Scope[] => type.value === 'operlog' ? [{key: 'operTime'}] : []),
    ascending: ref(false), loading: ref(false), FIRST_PAGE: 1, changePage: noop, relationId: ref(id),
    applied: ref({status: '0'}), context: ref({}), dictType: ref('001')})
  run('sortLog', 'version')
  assert.deepEqual(run('queryFields'), {status: '0'})
  run('sortLog', 'operTime')
  run('sortLog', 'operTime')
  assert.deepEqual(run('queryFields'), {status: '0', orderByColumn: 'operTime', isAsc: 'descending'})
  type.value = 'allocated'
  assert.deepEqual(run('queryFields'), {status: '0', roleId: id})
  type.value = 'read'
  assert.deepEqual(run('queryFields'), {status: '0', noticeId: id})
  type.value = 'data'
  assert.deepEqual(run('queryFields'), {status: '0', dictType: '001'})
})

test('角色授权树 · 开启联动补祖先，取消子项移除半选，禁用节点不可切换', (): void => {
  const selected: {value: Set<string>} = ref(new Set<string>([id]))
  const nodes: Scope[] = [{value: second, parentIds: []}, {value: id, parentIds: [second]}, {value: 'd', parentIds: [second], disabled: true}]
  const run: Invoke = unit(edit, 'linked setLinked toggleMenu selectMenus', {selectedMenus: selected,
    menuNodes: ref(nodes), form: ref({}), saving: ref(false), scopeMode: ref(true), pageSelection, menuSearch: ref('')})
  run('setLinked', true)
  assert.deepEqual([...selected.value], [id, second])
  run('toggleMenu', nodes[1])
  run('toggleMenu', nodes[2])
  assert.equal(selected.value.size, 0)
  run('selectMenus', 'all')
  assert.deepEqual([...selected.value], [second, id])
  run('setLinked', false)
  run('toggleMenu', nodes[0])
  assert.deepEqual([...selected.value], [id])
})

test('权限树 · 搜索命中的祖先只做路径展示，清空搜索恢复完整选项', (): void => {
  const keyword: {value: string} = ref('下级')
  const run: Invoke = unit(edit, 'menuNodes visibleMenus flattenTree', {menuTree: ref([{id, label: '上级', children: [
    {id: second, label: '下级'}, {id: 'other', label: '其他'}]}]), treeRows, menuSearch: keyword, computed})
  const result: unknown = run('visibleMenus')
  assert.ok(result && typeof result === 'object' && 'value' in result && Array.isArray(result.value))
  assert.equal(result.value[0].disabled, true)
  assert.equal(result.value[1].value, second)
  keyword.value = ''
  assert.equal(result.value.length, 3)
  assert.equal(result.value[0].disabled, false)
})

test('数据权限 · 普通范围清除部门，自定义范围保留部门和原版本', async (): Promise<void> => {
  const calls: unknown[][] = []
  const scope: {value: string} = ref('2')
  const run: Invoke = unit(edit, 'submit validScope linked', {saving: ref(false), uploading: ref(false), submitted: ref(false),
    fieldErrors: ref({}), type: ref('role'), workApi: {role: {}}, form: ref({version: 0, deptCheckStrictly: true}),
    visibleFields: ref([]), selectedMenus: ref(new Set<string>([second])), customScope: '2', scopeMode: ref(true),
    id: ref(id), scopes: [{value: '1'}, {value: '2'}], scope, role: {dataScope: capture(calls)},
    editorGuard: {finish: noop}, back: noop, modal: {msgSuccess: noop}, activeTab: ref(0)})
  await run('submit')
  scope.value = '1'
  await run('submit')
  assert.deepEqual(calls, [[{roleId: id, version: 0, dataScope: '2', deptCheckStrictly: true, deptIds: [second]}],
    [{roleId: id, version: 0, dataScope: '1', deptCheckStrictly: true, deptIds: []}]])
})

test('分配角色 · 读取原版本，保护停用选项并完整提交', async (): Promise<void> => {
  const calls: unknown[][] = []
  const run: Invoke = unit(access, 'load select submit', {reset: ref(false), userId: ref(id), authorized: ref(true), title: ref('分配角色'),
    version: ref(undefined), options: ref([]), selected: ref([]), pageSelection, normalStatus, adminRoleId,
    loading: ref(false), busy: ref(false), failure: ref(undefined), account: ref(''), form: {}, guard: {begin: noop, finish: noop},
    showConfirm: async (): Promise<Scope> => ({confirm: true}), tab: {navigateBack: noop}, modal: {msgSuccess: noop},
    userApi: {getAuthRole: async (): Promise<Scope> => ({data: {user: {userId: id, version: 0}, roles: [
      {roleId: second, status: '0', flag: false}, {roleId: '22', status: '1', flag: true}, {roleId: adminRoleId, status: '0'}]}}),
      updateAuthRole: capture(calls)}})
  await run('load')
  run('select', 'all')
  await run('submit')
  assert.deepEqual(calls, [[{userId: id, version: 0, roleIds: ['22', second]}]])
})

test('密码重置 · 密码策略、取消、确认与成功清空', async (): Promise<void> => {
  const calls: unknown[][] = []
  const form: {password: string} = {password: 'short'}
  let confirm: boolean = true
  const run: Invoke = unit(access, 'submit', {form, fieldError, passwordRequired, newPasswordLength, passwordPolicy, policy: ref('3'),
    reset: ref(true), userId: ref(id), title: ref('重置密码'), account: ref(''), busy: ref(false), error: ref(''),
    authorized: ref(true), loading: ref(false), failure: ref(undefined), showConfirm: async (): Promise<Scope> => ({confirm}),
    guard: {finish: noop}, tab: {navigateBack: noop}, modal: {msgSuccess: noop}, userApi: {resetUserPwd: capture(calls)}})
  await run('submit')
  form.password = 'example123'
  confirm = false
  await run('submit')
  assert.deepEqual(calls, [])
  confirm = true
  await run('submit')
  assert.deepEqual(calls, [[id, 'example123']])
  assert.equal(form.password, '')
})

test('工作簿 · 仅接受 xls/xlsx、非空且不超过 10 MiB；仅开放八类导出', (): void => {
  const run: Invoke = unit(sheet, 'validSheet sheetPaths', {MAX_UPLOAD_BYTES})
  assert.equal(run('validSheet', '记录.XLSX', MAX_UPLOAD_BYTES), true)
  assert.equal(run('validSheet', '记录.xls', MAX_UPLOAD_BYTES + 1), false)
  assert.equal(run('validSheet', '记录.xls', 0), false)
  assert.equal(run('validSheet', '记录.xlsx.exe', 1), false)
  assert.deepEqual(Object.keys(Object(run('sheetPaths'))).sort(), ['config', 'data', 'dict', 'logininfor', 'operlog', 'post', 'role', 'user'])
})

test('工作簿 · 用户导入覆盖模式需再确认，部分失败后刷新并展示逐行回执', async (): Promise<void> => {
  const responses: boolean[] = [false, false, true, true, true]
  const messages: string[] = []
  const calls: unknown[][] = []
  const run: Invoke = unit(sheet, 'importUsers', {UPLOAD_TIMEOUT: 1, isNotified: (): boolean => false,
    selectSheet: async (): Promise<string> => 'encoded',
    ask: async (message: string): Promise<boolean> => { messages.push(message); return responses.shift() ?? false },
    apiClient: (): Scope => ({post: async (...args: unknown[]): Promise<void> => { calls.push(args); throw new Error('部分失败<br/>第2行') }})})
  assert.equal(await run('importUsers'), false)
  assert.equal(await run('importUsers'), true)
  assert.equal(calls.length, 1)
  assert.deepEqual(calls[0][1], {file: 'encoded', updateSupport: true})
  assert.equal(messages.at(-1), '部分失败\n第2行')
})

test('下载 · 工作簿字节与认证失败 JSON 分流，错误文件不落盘', async (): Promise<void> => {
  let bytes: ArrayBufferLike = strToU8('{"code":401,"msg":"失效"}').buffer
  const calls: unknown[][] = []
  const run: Invoke = unit('utils/request.ts', 'requestSheet checkResponse', {strFromU8, UPLOAD_TIMEOUT: 2,
    SUCCESS_CODE: 200, UNAUTHORIZED_CODE: 401, session: {token: 'unit', clearSession: capture(calls)},
    wx: {}, uni: {reLaunch: noop}, toast: noop, errorMessage: (): string => '失效',
    guardRequest: (send: () => Promise<unknown>): Promise<unknown> => send(),
    transport: async (): Promise<Scope> => ({statusCode: 200, data: bytes})})
  await assert.rejects(async (): Promise<unknown> => run('requestSheet', '/unit', {}), /失效/)
  assert.equal(calls.length, 1)
  bytes = new Uint8Array([80, 75, 3, 4, 7]).buffer
  assert.equal(await run('requestSheet', '/unit', {}), bytes)
})

test('行按钮 · 仅授权用户可见独立操作，内置管理员不显示敏感动作', (): void => {
  const run: Invoke = unit(list, 'rowButtons protectedRecord', {adminUserId, adminRoleId, buttonActions, rowActionOrder, computed,
    type: ref('user'), rows: ref([{userId: adminUserId}, {userId: id}]), canEdit: ref(true), canQuery: ref(true), canAdd: ref(false),
    auth: {hasPermi: (): boolean => true}, canViewChanges: ref(false), allowRemove: (): boolean => false, membership: ref(false)})
  const result: unknown = run('rowButtons')
  assert.ok(result && typeof result === 'object' && 'value' in result && Array.isArray(result.value))
  assert.deepEqual(result.value[0].visible.map((item: Scope): unknown => item.key), ['detail'])
  assert.deepEqual(result.value[1].menu.map((item: Scope): unknown => item.key), ['password', 'assignRole'])
})

test('树排序 · 翻页刷新后保持最初的版本，还原数值取消修改', (): void => {
  const orders: Record<string, unknown> = {}
  const run: Invoke = unit(list, 'updateOrder', {sorting: ref(true), busy: ref(false), orders: ref(orders)})
  run('updateOrder', {rowKey: id, orderNum: 1, version: 0}, '2')
  run('updateOrder', {rowKey: second, orderNum: 2, version: 1}, '3')
  run('updateOrder', {rowKey: id, orderNum: 4, version: 2}, '0')
  run('updateOrder', {rowKey: second, orderNum: 2, version: 1}, '2')
  assert.deepEqual(orders, {[id]: {value: '0', original: '1', version: 0}})
})

test('树形分页 · 父节点折叠时所有后代隐藏，恢复后保留子树状态', (): void => {
  const hierarchy: unknown[] = listedTreeRows([{menuId: id}, {menuId: second, parentId: id},
    {menuId: 'nested', parentId: second}, {menuId: 'peer'}], 'menuId')
  const rows: {value: Scope[]} = ref<Scope[]>([])
  const total: {value: number} = ref(0)
  const paginate: Invoke = unit('../../shared/utils/pagination.ts', 'localPage', {FIRST_PAGE: 1})
  const localPage: (...params: unknown[]) => unknown = (...params: unknown[]): unknown => paginate('localPage', ...params)
  const run: Invoke = unit(list, 'toggleBranches showBranches branchKey', {rows, total, hierarchy, localPage,
    current: ref(1), pageSize: 2, FIRST_PAGE: 1, parents: new Map<string, string>(), folded: ref(new Set<string>()),
    branchKeys: ref([id, second]), loading: ref(false), busy: ref(false), menuId: ref(''), expanded: ref(''),
    detailQuery: {cancel: noop}})
  run('toggleBranches', second)
  assert.equal(total.value, 3)
  run('toggleBranches', id)
  assert.deepEqual(rows.value.map((row: Scope): unknown => row.rowKey), [id, 'peer'])
  run('toggleBranches', id)
  assert.equal(total.value, 3)
  run('toggleBranches')
  assert.equal(total.value, 4)
  run('toggleBranches')
  assert.equal(total.value, 2)
})
