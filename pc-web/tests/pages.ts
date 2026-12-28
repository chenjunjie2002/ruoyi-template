/** Node 24 单元测试。只运行页面内指定的函数，网络、存储和 UI 依赖由各用例在内存中注入。 */
import assert from 'node:assert/strict'
import {readFileSync} from 'node:fs'
import {test} from 'node:test'
import {compileFunction} from 'node:vm'
import ts from 'typescript'
import {parse} from 'vue/compiler-sfc'
import {parseQuery, stringifyQuery} from 'vue-router'
import {adminRoleId, adminUserId, normalStatus, validSortOrder, yesNo, pageSelection} from '../../shared/ui-fields.ts'
import {FIRST_PAGE} from '../../shared/constants/pagination.ts'

/** 测试调用实际处理函数的入口。 */
type Invoke = (name: string, ...args: unknown[]) => unknown
/** 页面模拟依赖容器。 */
type Scope = Record<string, unknown>
/** 各测试复用的超出安全整数范围的字符串主键。 */
const id: string = '9007199254740993123'
const other: string = '9007199254740993124'
const scripts: Map<string, ts.SourceFile> = new Map<string, ts.SourceFile>()

/**
 * 读取源码，不加载页面入口和依赖。
 *
 * @param file - 相对 src 的路径
 * @returns 文件文本
 */
function source(file: string): string {
  return readFileSync(new URL('../src/' + file, import.meta.url), 'utf8')
}

/**
 * 用 TypeScript AST 提取指定顶层声明，保留原有闭包、异常和异步流程。
 * 不执行模块初始化、导入、挂载钩子或其他组件的代码。
 *
 * @param file - 页面或工具源码路径
 * @param names - 需要一起测试的声明（以空格分隔）
 * @param scope - 外部依赖与状态
 * @returns 仅允许调用指定函数的入口
 */
function unit(file: string, names: string, scope: Scope = {}): Invoke {
  let ast: ts.SourceFile | undefined = scripts.get(file)
  if (!ast) {
    const raw: string = source(file)
    const body: string | undefined = file.endsWith('.vue') ? parse(raw).descriptor.scriptSetup?.content : raw
    assert.ok(body, file)
    ast = ts.createSourceFile(file + '.ts', body, ts.ScriptTarget.Latest, true, ts.ScriptKind.TS)
    scripts.set(file, ast)
  }
  const selected: string[] = names.split(' ')
  const statements: string[] = []
  for (const node of ast.statements) {
    const key: string | undefined = ts.isFunctionDeclaration(node) ? node.name?.text :
      ts.isVariableStatement(node) ? node.declarationList.declarations[0]?.name.getText(ast) : undefined
    if (key && selected.includes(key)) statements.push(node.getText(ast).replace(/^export /, ''))
  }
  assert.equal(statements.length, selected.length, file + ' 缺少待测声明 ' + names)
  const body: string = ts.transpileModule(statements.join('\n'), {
    compilerOptions: {target: ts.ScriptTarget.ESNext, module: ts.ModuleKind.None}
  }).outputText
  const api: unknown = compileFunction('"use strict";\n' + body + '\nreturn {' + selected.join(',') + '}', Object.keys(scope), {filename: file})(...Object.values(scope))
  assert.ok(api && typeof api === 'object')
  return (name: string, ...args: unknown[]): unknown => {
    assert.ok(selected.includes(name), file + ' 未选择 ' + name)
    const run: unknown = Reflect.get(api, name)
    assert.equal(typeof run, 'function')
    if (typeof run !== 'function') throw new Error(name)
    return run(...args)
  }
}

/**
 * 从页面读取单个处理函数并传入内存依赖。
 *
 * @param file - views 下的页面路径（省略扩展名）
 * @param name - 函数名
 * @param scope - 外部依赖
 * @param args - 函数实参
 * @returns 实际函数返回值
 */
function call(file: string, name: string, scope: Scope, ...args: unknown[]): unknown {
  return unit('views/' + file + '.vue', name, scope)(name, ...args)
}

/**
 * 提供可观察的内存函数，依次记录各次调用的原始参数。
 *
 * @param calls - 实参记录
 * @returns 模拟异步方法
 */
function capture(calls: unknown[][]): (...args: unknown[]) => Promise<void> {
  return async (...args: unknown[]): Promise<void> => { calls.push(args) }
}

/** 模拟不产生副作用的消息通知。 */
function noop(): void {}

/**
 * 模拟表格查询容器的成功和失败分支，保留页面传入的真实回写逻辑。
 *
 * @typeParam T - 页面读取的响应结构
 * @param _params - 查询参数
 * @param fetch - 页面传入的查询
 * @param render - 页面处理成功结果
 * @param clear - 页面处理查询失败
 * @returns 页面状态写入完成
 */
async function loadTable<T>(_params: object, fetch: () => Promise<T>, render: (row: T) => void, clear: () => void): Promise<void> {
  let result: T
  try { result = await fetch() } catch { clear(); return }
  render(result)
}

for (const page of ['login', 'register']) {
  test(page + ' 验证码只请求一次，配置失败可重试，刷新作废旧答案和已停用标识', async (): Promise<void> => {
    const form: {code: string, uuid: string} = {code: '1111', uuid: 'old'}
    const configLoading: {value: boolean} = {value: false}
    const configFailed: {value: boolean} = {value: false}
    const codeUrl: {value: string} = {value: ''}
    const captchaEnabled: {value: boolean} = {value: false}
    let count: number = 0
    const submit: string = page === 'login' ? 'handleLogin' : 'handleRegister'
    const run: Invoke = unit('views/' + page + '.vue', 'getCode ' + submit, {
      configLoading, configFailed, codeUrl, captchaEnabled, [page + 'Form']: {value: form}, loading: {value: false},
      getCodeImg: async (): Promise<object> => {
        if (++count === 1) throw new Error('offline')
        return {data: {captchaEnabled: count === 2, img: 'png', uuid: 'new'}}
      }
    })
    const first: unknown = run('getCode')
    assert.ok(configLoading.value)
    await Promise.all([run('getCode'), run(submit), first])
    assert.equal(count, 1)
    assert.ok(configFailed.value)
    await run(submit)
    await run('getCode')
    assert.equal(configFailed.value, false)
    assert.deepEqual(form, {code: '', uuid: 'new'})
    assert.match(codeUrl.value, /base64,png$/)
    form.code = '2222'
    await run('getCode')
    assert.deepEqual(form, {code: '', uuid: ''})
    assert.equal(codeUrl.value, '')
  })
}

test('登录成功仅允许站内回跳，合并合法查询参数，登录动作防重', async (): Promise<void> => {
  for (const redirect of ['//bad', '/\\bad', '/user/profile']) {
    const calls: unknown[][] = []
    const run: Invoke = unit('views/login.vue', 'handleLogin', {
      loading: {value: false}, configLoading: {value: false}, configFailed: {value: false},
      loginRef: {}, loginForm: {value: {}}, validForm: (): boolean => true, Cookies: {remove: noop},
      userStore: {login: capture(calls)}, route: {query: {redirect, tab: 'list'}},
      router: {resolve: (path: string): object => ({path, query: {p: '2'}, hash: '#n'}), replace: capture(calls)}
    })
    await Promise.all([run('handleLogin'), run('handleLogin')])
    assert.deepEqual(calls, [[{}], [{path: redirect.startsWith('/user') ? redirect : '/', query: {p: '2', tab: 'list'}, hash: '#n'}]])
  }
})

test('注册校验未通过时不发送请求，成功确认后返回登录', async (): Promise<void> => {
  const calls: unknown[][] = []
  let valid: boolean = false
  const run: Invoke = unit('views/register.vue', 'handleRegister', {
    loading: {value: false}, configLoading: {value: false}, configFailed: {value: false},
    registerRef: {}, registerForm: {value: {username: 'unit'}}, validForm: (): boolean => valid,
    register: capture(calls), ElMessageBox: {alert: async (): Promise<void> => {}}, router: {push: capture(calls)}
  })
  await run('handleRegister')
  assert.deepEqual(calls, [])
  valid = true
  await Promise.all([run('handleRegister'), run('handleRegister')])
  assert.deepEqual(calls, [[{username: 'unit'}], ['/login']])
})

test('锁屏解锁失败清理密码，成功后恢复锁前地址', async (): Promise<void> => {
  const calls: unknown[][] = []
  const password: {value: string} = {value: 'bad'}
  const run: Invoke = unit('views/lock.vue', 'handleUnlock', {
    loading: {value: false}, password, errorMsg: {}, showError: capture(calls), nextTick: noop,
    unlockScreen: async (pass: string): Promise<void> => { if (pass === 'bad') throw Error('失败') },
    lockStore: {lockPath: '/system/menu', unlockScreen: capture(calls)}, router: {replace: capture(calls)}
  })
  await run('handleUnlock')
  assert.equal(password.value, '')
  password.value = 'ok'
  await run('handleUnlock')
  assert.deepEqual(calls, [['失败'], [], ['/system/menu']])
})

test('首页按菜单层级过滤隐藏节点与非法参数，保留超长 ID', (): void => {
  const leaf: object = {path: 'user', meta: {title: '用户'}}
  const result: unknown = call('index', 'menuEntries', {isExternal: (): boolean => false, getNormalPath: (p: string): string => p},
    {path: 'system', children: [{...leaf, hidden: true}, {...leaf, query: 'bad'}, {...leaf, query: JSON.stringify({id})}]})
  assert.deepEqual(result, [{path: '/system/user', title: '用户', icon: 'dashboard', to: {path: '/system/user', query: {id}}}])
})

test('401 按来源返回或回首页，404 首页入口及重定向参数绑定', (): void => {
  const calls: unknown[][] = []
  const router: object = {push: capture(calls), go: capture(calls)}
  for (const noGoBack of [true, false]) call('error/401', 'back', {router, route: {query: {noGoBack}}})
  assert.deepEqual(calls, [[{path: '/'}], [-1]])
  assert.match(source('views/error/404.vue'), /router-link to="\/index"/)
  assert.match(source('views/redirect/index.vue'), /router.replace\(\{path: '\/' \+ \(path as string\), query\}\)/)
})

test('内嵌页保留已有参数与片段，正确传递数组和特殊字符，监控与接口页具名', (): void => {
  const build: Invoke = unit('layout/components/IframeToggle/index.vue', 'iframeUrl', {stringifyQuery})
  const result: unknown = build('iframeUrl', '/page?existing=1#abc', {key: ['a&b', 'a +#'], flag: null})
  assert.ok(typeof result === 'string')
  assert.ok(result.endsWith('#abc'))
  assert.deepEqual(parseQuery(result.slice(result.indexOf('?'), -4)), {existing: '1', key: ['a&b', 'a +#'], flag: null})
  assert.equal(build('iframeUrl', '/page#abc', {key: undefined}), '/page#abc')
  for (const [path, target] of [['monitor/druid', '/druid/login.html'], ['tool/swagger', '/swagger-ui/index.html']]) {
    const page: string = source('views/' + path + '/index.vue')
    assert.ok(page.includes(target))
    assert.match(page, /i-frame :src="url" title="[^"]+"/)
  }
})

test('每页条数变化保留有效的非满末页，越界后事件带真实首页', (): void => {
  const calls: unknown[][] = []
  const currentPage: {value: number} = {value: 3}
  const run: Invoke = unit('components/Pagination/index.vue', 'handleSizeChange', {FIRST_PAGE, props: {total: 25}, currentPage, emit: capture(calls)})
  run('handleSizeChange', 10)
  assert.equal(currentPage.value, 3)
  run('handleSizeChange', 20)
  assert.deepEqual(calls, [['pagination', {page: 3, limit: 10}], ['pagination', {page: 1, limit: 20}]])
})


// 系统管理和监控各自使用独立的页面函数与接口替身。
for (const [page, api, rows, key] of [
  ['system/user/index', 'listUser', 'userList', 'userId'], ['system/role/index', 'listRole', 'roleList', 'roleId'],
  ['system/post/index', 'listPost', 'postList', 'postId'], ['system/config/index', 'listConfig', 'configList', 'configId'],
  ['system/dict/index', 'listType', 'typeList', 'dictId'], ['system/dict/data', 'listData', 'dataList', 'dictCode'],
  ['system/notice/index', 'listNotice', 'noticeList', 'noticeId'], ['monitor/online/index', 'initData', 'onlineList', 'tokenId'],
  ['monitor/operlog/index', 'list', 'operlogList', 'operId'], ['monitor/logininfor/index', 'list', 'logininforList', 'infoId']
]) {
  test(page + ' 按条件查询，回写列表与总数，失败清空，搜索回到第一页', async (): Promise<void> => {
    const total: {value: number} = {value: 0}
    const list: {value: object[]} = {value: []}
    const params: {pageNum: number, status: string} = {pageNum: 4, status: '0'}
    const records: object[] = [{[key]: id}]
    let failed: boolean = false
    const run: Invoke = unit('views/' + page + '.vue', 'getList', {
      [rows]: list, total, queryParams: {value: params}, loadTable, dictStore: {typeOptions: []},
      [api]: async (query: object): Promise<object> => {
        assert.deepEqual(query, {pageNum: 4, status: '0'})
        if (failed) throw Error('failed')
        return {data: records, total: 41}
      }
    })
    await run('getList')
    assert.deepEqual(list.value, records)
    assert.equal(total.value, 41)
    failed = true
    await run('getList')
    assert.deepEqual(list.value, [])
    assert.equal(total.value, 0)
    call(page, 'handleQuery', {queryParams: {value: params}, FIRST_PAGE, getList: noop})
    assert.deepEqual(params, {pageNum: 1, status: '0'})
  })

  if (key !== 'tokenId') test(page + ' 多选、单删与批删不混用；取消不写入，保留受保护日志', async (): Promise<void> => {
    const ids: {value: string[]} = {value: []}
    const multiple: {value: boolean} = {value: true}
    const calls: unknown[][] = []
    const method: string = 'del' + (api === 'list' ? (key === 'operId' ? 'Operlog' : 'Logininfor') : api.slice(4))
    let cancel: boolean = true
    const methods: string = 'handleSelectionChange handleDelete' + (key === 'operId' ? ' canDelete' : '')
    const run: Invoke = unit('views/' + page + '.vue', methods, {
      ids, multiple, getList: noop, reset: noop, useDictStore: (): object => ({refreshAll: noop}), noticeChanges: {emit: noop},
      dictStore: {refreshDict: noop}, queryParams: {value: {dictType: 'unit'}},
      modal: {confirm: async (): Promise<void> => { if (cancel) throw Error('cancel') }, msgSuccess: noop},
      [method]: async (values: string[]): Promise<object> => { calls.push(values); return {data: values.length} }
    })
    run('handleSelectionChange', [{[key]: id, clearable: true}, {[key]: other, clearable: true},
      ...(key === 'operId' ? [{[key]: 'kept', clearable: false}] : [])])
    assert.deepEqual(ids.value, [id, other])
    assert.equal(multiple.value, false)
    await run('handleDelete', ids.value)
    assert.equal(calls.length, 0)
    cancel = false
    await run('handleDelete', [other])
    await run('handleDelete', ids.value)
    assert.deepEqual(calls, [[other], [id, other]])
    run('handleSelectionChange', [])
    assert.ok(multiple.value)
  })

  if (key !== 'noticeId' && key !== 'tokenId') test(page + ' 导出沿用筛选条件及本模块路径', async (): Promise<void> => {
    const calls: unknown[][] = []
    await call(page, 'handleExport', {download: capture(calls), queryParams: {value: {status: '0', filterId: id}}})
    const target: string = page === 'system/dict/index' ? 'system/dict/type' : page.replace('/index', '')
    assert.equal(calls[0][0], target + '/export')
    assert.deepEqual(calls[0][1], {status: '0', filterId: id})
  })
}

for (const [screen, entity, key, ref] of [
  ['post/index','Post','postId','postRef'], ['config/index','Config','configId','configRef'],
  ['dict/index','Type','dictId','dictRef'], ['dict/data','Data','dictCode','dataRef'],
  ['notice/index','Notice','noticeId','noticeRef'], ['user/index','User','userId','userRef'],
  ['role/index','Role','roleId','roleRef'], ['dept/index','Dept','deptId','deptRef'], ['menu/index','Menu','menuId','menuRef']
]) {
  const page: string = 'system/' + screen
  test(page + ' 校验失败保留草稿，新增和编辑分流，版本为零可提交', async (): Promise<void> => {
    const calls: unknown[][] = []
    const open: {value: boolean} = {value: true}
    const form: {value: Scope} = {value: {status: '0'}}
    let valid: boolean = false
    const run: Invoke = unit('views/' + page + '.vue', 'submitForm', {
      [ref]: {}, open, form, validForm: (): boolean => valid, getList: noop, modal: {msgSuccess: noop},
      dictStore: {refreshDict: noop}, useDictStore: (): object => ({refreshAll: noop}), queryParams: {value: {dictType: 'unit'}},
      noticeChanges: {emit: noop}, ...(key === 'roleId' ? {menuRef: {value: {}}, checkedKeys: (): string[] => [other]} : {}),
      menuPayload: (data: object): object => data, originalMenu: undefined,
      ['add' + entity]: async (item: object): Promise<void> => { calls.push(['add', item]) },
      ['update' + entity]: async (item: object): Promise<void> => { calls.push(['edit', item]) }
    })
    await run('submitForm')
    assert.deepEqual(calls, [])
    assert.ok(open.value)
    valid = true
    await run('submitForm')
    assert.equal(open.value, false)
    const role: object = key === 'roleId' ? {menuIds: [other]} : {}
    assert.deepEqual(calls, [['add', {status: '0', ...role}]])
    form.value = {[key]: id, version: 0}
    open.value = true
    await run('submitForm')
    assert.deepEqual(calls[1], ['edit', {[key]: id, version: 0, ...role}])
    assert.equal(open.value, false)
  })

  test(page + ' 晚到的编辑响应不能覆盖新草稿', async (): Promise<void> => {
    const pending: PromiseWithResolvers<object> = Promise.withResolvers<object>()
    const form: {value: object} = {value: {}}
    const open: {value: boolean} = {value: false}
    const run: Invoke = unit('views/' + page + '.vue', 'handleUpdate', {
      open, form, reset: noop, listMenu: async (): Promise<object> => ({data: []}),
      listDeptExcludeChild: async (): Promise<object> => ({data: []}), ['get' + entity]: (): Promise<object> => pending.promise
    })
    const waiting: unknown = run('handleUpdate', {[key]: id})
    form.value = {[key]: other}
    pending.resolve({data: {[key]: id}})
    await waiting
    assert.deepEqual(form.value, {[key]: other})
    assert.equal(open.value, false)
  })

  test(page + ' 无权操作时隐藏详情、编辑和删除，管理员或内置记录保护', (): void => {
    const scope: Scope = {
      checkPermi: (): boolean => false, canQuery: {value: false}, adminUserId, adminRoleId,
      rootId: '0', yesNo, userStore: {id: other}, menuType: {button: 'F'}
    }
    const guarded: boolean = ['userId', 'roleId', 'configId'].includes(key)
    const run: Invoke = unit('views/' + page + '.vue', guarded ? 'canDelete rowActions' : 'rowActions', scope)
    const actions: unknown = run('rowActions', {[key]: id})
    assert.ok(actions && typeof actions === 'object')
    for (const name of ['detail', 'edit', 'remove']) assert.equal(Reflect.get(actions, name), false)
    if (guarded) {
      assert.equal(run('canDelete', {[key]: id, configType: yesNo.no}), true)
      assert.equal(run('canDelete', {userId: adminUserId, roleId: adminRoleId, configType: yesNo.yes}), false)
      if (key === 'userId') assert.equal(run('canDelete', {userId: other}), false)
    }
  })
}

for (const kind of ['User', 'Role']) {
  const name: string = kind.toLowerCase()
  test(name + ' 启停受控，确认期间防重，取消和版本冲突均保持原值', async (): Promise<void> => {
    const row: object = {[name + 'Id']: id, status: '0', version: 0}
    const calls: unknown[][] = []
    const changingStatus: {value: boolean} = {value: false}
    let cancel: boolean = true
    let conflict: boolean = false
    const run: Invoke = unit('views/system/' + name + '/index.vue', 'handleStatusChange', {
      changingStatus, loading: {value: false}, adminUserId, adminRoleId, normalStatus, reset: noop,
      modal: {confirm: async (): Promise<void> => { if (cancel) throw Error('cancel') }, msgSuccess: noop},
      ['change' + kind + 'Status']: async (...args: unknown[]): Promise<void> => {
        calls.push(args)
        if (conflict) throw Error('conflict')
      },
      getList: capture(calls), isVersionConflict: (): boolean => conflict, isNotified: (): boolean => true
    })
    await run('handleStatusChange', row, '1')
    assert.deepEqual(calls, [])
    cancel = false
    await Promise.all([run('handleStatusChange', row, '1'), run('handleStatusChange', row, '1')])
    assert.deepEqual(calls, [[id, '1', 0], []])
    conflict = true
    await run('handleStatusChange', row, '1')
    assert.deepEqual(calls.slice(2), [[id, '1', 0], []])
    assert.equal(changingStatus.value, false)
    assert.deepEqual(row, {[name + 'Id']: id, status: '0', version: 0})
  })
}

for (const kind of ['Dept', 'Menu']) {
  const name: string = kind.toLowerCase()
  test(name + ' 树内只保存变化项，编号、排序、版本对应；无变更与非法排序跳过', async (): Promise<void> => {
    const key: string = name + 'Id'
    const child: {orderNum: number} = {orderNum: 2}
    Object.assign(child, {[key]: other, version: 0})
    const rows: object[] = [{[key]: id, orderNum: 0, children: [child]}]
    const calls: unknown[][] = []
    const run: Invoke = unit('views/system/' + name + '/index.vue', 'recordOriginalOrders handleSaveSort', {
      [name + 'List']: {value: rows}, originalOrders: {value: {}}, validSortOrder, sortOrderRule: {message: 'invalid'},
      modal: {msgSuccess: noop, msgWarning: noop}, ['update' + kind + 'Sort']: capture(calls), getList: noop
    })
    run('recordOriginalOrders', rows)
    await run('handleSaveSort')
    child.orderNum = -1
    await run('handleSaveSort')
    assert.deepEqual(calls, [])
    child.orderNum = 0
    await run('handleSaveSort')
    assert.deepEqual(calls, [[{[key + 's']: [other], orderNums: ['0'], versions: [0]}]])
  })
}


test('用户详情及授权，晚到的旧资料作废，只保存勾选角色和实际版本', async (): Promise<void> => {
  const info: {value: object} = {value: {}}
  const roles: object[] = [{roleId: id}]
  const getUser: () => Promise<object> = async (): Promise<object> => ({data: {user: {userId: id}, roleIds: [id], roles, postIds: [], posts: []}})
  const view: Invoke = unit('views/system/user/view.vue', 'open handleClose', {info, getUser, loading: {}, visible: {}, roleOptions: {}, postOptions: {}, requestId: 0})
  const pending: unknown = view('open', id)
  view('handleClose')
  await pending
  assert.deepEqual(info.value, {})
  await view('open', id)
  assert.deepEqual(info.value, {userId: id, roleIds: [id], postIds: []})
  const calls: unknown[][] = []
  const auth: Invoke = unit('views/system/user/authRole.vue', 'checkSelectable submitForm', {
    form: {value: {userId: id, version: 0}}, roleIds: {value: [other]}, updateAuthRole: capture(calls), loading: {}, failure: {},
    currentIds: (): string => other, original: '', modal: {msgSuccess: noop}, roleChanges: {emit: noop}, close: noop
  })
  assert.equal(auth('checkSelectable', {status: '1'}), false)
  await auth('submitForm')
  assert.deepEqual(calls, [[{userId: id, version: 0, roleIds: [other]}]])
})

test('角色菜单及数据权限树，半选仅随联动提交；查找循环定位', async (): Promise<void> => {
  const tree: object = {getCheckedKeys: (): string[] => [id], getHalfCheckedKeys: (): string[] => [other]}
  const calls: unknown[][] = []
  const roles: Invoke = unit('views/system/role/index.vue', 'checkedKeys submitDataScope', {
    form: {value: {roleId: id, deptCheckStrictly: true}}, deptRef: {value: tree}, dataScope: capture(calls),
    modal: {msgSuccess: noop}, openDataScope: {}, getList: noop
  })
  assert.deepEqual(roles('checkedKeys', tree, false), [id])
  assert.deepEqual(roles('checkedKeys', tree, true), [other, id])
  await roles('submitDataScope')
  assert.deepEqual(calls, [[{roleId: id, deptCheckStrictly: true, deptIds: [other, id]}]])
  const index: {value: number} = {value: 0}
  const find: Invoke = unit('views/system/role/TreeFinder.vue', 'advance', {index, matches: {value: [id, other]}})
  find('advance', -1)
  assert.equal(index.value, 1)
  find('advance', 1)
  assert.equal(index.value, 0)
})

test('角色分配用户、单人撤销和批量撤销，空选择不可提交', async (): Promise<void> => {
  const calls: unknown[][] = []
  const queryParams: object = {roleId: id}
  const userIds: {value: string[]} = {value: []}
  const modal: object = {msgError: noop, msgSuccess: noop, confirm: async (): Promise<boolean> => true}
  const grant: Invoke = unit('views/system/role/selectUser.vue', 'handleSelectUser', {
    queryParams, userIds, modal, visible: {}, emit: noop,
    authUserSelectAll: async (data: object): Promise<object> => { calls.push([data]); return {} }
  })
  await grant('handleSelectUser')
  assert.deepEqual(calls, [])
  userIds.value = [other]
  await grant('handleSelectUser')
  const revoke: Invoke = unit('views/system/role/authUser.vue', 'cancelAuthUser cancelAuthUserAll', {
    queryParams, userIds, modal, handleRevoked: noop, handleRevokeError: assert.fail,
    authUserCancel: capture(calls), authUserCancelAll: capture(calls)
  })
  await revoke('cancelAuthUser', {userId: other})
  await revoke('cancelAuthUserAll')
  assert.deepEqual(calls, [[{roleId: id, userIds: [other]}], [{roleId: id, userId: other}], [{roleId: id, userIds: [other]}]])
})

test('字典数据重置恢复所属类型，预览分页读取全部数据', async (): Promise<void> => {
  const queryParams: {value: {dictType: string}} = {value: {dictType: 'changed'}}
  call('system/dict/data', 'resetQuery', {queryParams, queryRef: {}, defaultDictType: {value: 'original'}, handleQuery: noop})
  assert.equal(queryParams.value.dictType, 'original')
  const dataList: {value: number[]} = {value: []}
  await call('system/dict/detail', 'loadData', {
    loadTable, props: {visible: true, row: queryParams.value}, previewPageSize: 100, dataList,
    listData: async ({pageNum}: {pageNum: number}): Promise<object> => ({data: [pageNum], pages: 3})
  })
  assert.deepEqual(dataList.value, [1, 2, 3])
})

test('公告阅读明细打开切回第一页，关闭作废查询；顶部仅读取未读条目', async (): Promise<void> => {
  const calls: unknown[][] = []
  const queryParams: Scope = {pageNum: 6}
  const run: Invoke = unit('views/system/notice/ReadUsers.vue', 'open handleClose', {
    queryParams, FIRST_PAGE, queryRef: {}, noticeTitle: {}, userList: {}, visible: {}, total: {}, getList: noop, cancelQuery: capture(calls)
  })
  run('open', {noticeId: id})
  assert.deepEqual(queryParams, {noticeId: id, pageNum: 1})
  run('handleClose')
  const notices: object[] = [{noticeId: id}, {noticeId: other, isRead: true}]
  const notice: Invoke = unit('layout/components/HeaderNotice/index.vue', 'markAllRead previewNotice', {
    noticeList: {value: notices}, noticePopover: {}, markRead: capture(calls), noticeViewRef: {value: {open: async (): Promise<boolean> => true}}
  })
  notice('markAllRead')
  await notice('previewNotice', notices[0])
  await notice('previewNotice', notices[1])
  assert.deepEqual(calls, [[], [[id], true], [[id], false]])
})

test('地区停用祖先禁止新增，坐标零值不丢失，保存时清空坐标传 null', async (): Promise<void> => {
  const calls: unknown[][] = []
  const record: object = {regionCode: '110000', version: 0}
  const run: Invoke = unit('views/system/region.vue', 'parentDisabled coordinateText centerValue save', {
    normalStatus, index: {value: {path: (): object[] => [{status: '1'}, {status: normalStatus}]}},
    validForm: (): boolean => true, editor: {}, form: {value: record}, open: {}, editing: {value: true}, getList: noop,
    longitude: {value: ''}, latitude: {value: ''}, saveRegion: capture(calls), modal: {msgSuccess: noop}
  })
  assert.equal(run('parentDisabled', record), true)
  assert.equal(run('centerValue', {centerLongitude: 0, centerLatitude: -3.21}), '0, -3.21')
  await run('save')
  assert.deepEqual(calls, [[{...record, centerLongitude: null, centerLatitude: null}, true]])
})

test('个人资料版本回退丢弃，修改缺版本阻止提交；密码修改后清理表单与通知', async (): Promise<void> => {
  const current: object = {userId: id, version: 1}
  const state: {user: object} = {user: current}
  await call('system/user/profile/index', 'getUser', {
    state, account: {id}, failure: {}, loading: {}, getUserProfile: async (): Promise<object> => ({data: {user: {userId: id, version: 0}}})
  })
  assert.equal(state.user, current)
  const conflict: {value: boolean} = {value: false}
  const calls: unknown[][] = []
  const data: Scope = {props: {user: {}}, conflict, form: {value: {nickName: 'abc'}}, userRef: {}, validForm: (): boolean => true,
    user: {}, original: '', modal: {msgError: noop, msgSuccess: noop}, updateUserProfile: capture(calls)}
  await call('system/user/profile/userInfo', 'submit', data)
  assert.ok(conflict.value)
  conflict.value = false
  await call('system/user/profile/userInfo', 'submit', {...data, props: {user: {version: 0}}})
  await call('system/user/profile/resetPwd', 'submit', {
    ...data, pwdRef: {}, user: {oldPassword: 'old', newPassword: 'new'}, updateUserPwd: capture(calls), reset: capture(calls), emit: capture(calls)
  })
  assert.deepEqual(calls, [[{nickName: 'abc', version: 0}], ['old', 'new'], [], ['saved']])
})

test('头像裁剪拒绝无效格式，账号切换后不写入旧上传结果', async (): Promise<void> => {
  const userStore: {id: string, avatar: string} = {id, avatar: 'old'}
  const uploading: {value: boolean} = {value: false}
  const run: Invoke = unit('views/system/user/profile/userAvatar.vue', 'beforeUpload uploadImg', {
    uploading, userStore, ready: {value: true}, cropper: {value: {getCropBlob: async (): Promise<object> => ({})}},
    modal: {msgError: noop}, uploadAvatar: async (): Promise<object> => ({data: {url: 'new'}})
  })
  assert.equal(run('beforeUpload', {type: 'text/plain'}), false)
  const saving: unknown = run('uploadImg')
  userStore.id = other
  await saving
  assert.equal(userStore.avatar, 'old')
  assert.equal(uploading.value, false)
})

test('用户导入校验格式、空文件、大小、重复提交，部分导入失败仍刷新', (): void => {
  const calls: unknown[][] = []
  const selectedFile: {value: object} = {value: {}}
  const run: Invoke = unit('components/ExcelImportDialog/index.vue', 'handleSubmit handleError', {
    selectedFile, isUploading: {value: false}, uploadLimit: 10, uploadRef: {value: {submit: capture(calls)}},
    modal: {msgError: noop}, isNotified: (): boolean => true, emit: capture(calls)
  })
  for (const file of [{name: 'x.txt', size: 1}, {name: 'x.xls', size: 0}, {name: 'x.xlsx', size: 11}, {name: 'x.XLSX', size: 10}]) {
    selectedFile.value = file
    run('handleSubmit')
  }
  run('handleSubmit')
  run('handleError', {code: 'ERR_CANCELED'})
  run('handleError', {notified: true})
  assert.deepEqual(calls, [[], ['complete']])
})

test('在线强退、登录解锁、两类清理须确认；操作日志反馈实际数量', async (): Promise<void> => {
  const calls: unknown[][] = []
  let allow: boolean = false
  const scope: Scope = {
    modal: {confirm: async (): Promise<boolean> => { if (!allow) throw Error('cancel'); return true }, msgSuccess: noop},
    getList: noop, forceLogout: capture(calls), unlockLogininfor: capture(calls), cleanLogininfor: capture(calls),
    cleanOperlog: async (): Promise<object> => { calls.push(['oper']); return {data: 2} }
  }
  for (const value of [false, true]) {
    allow = value
    await call('monitor/online/index', 'handleForceLogout', scope, {tokenId: id})
    await call('monitor/logininfor/index', 'handleUnlock', scope, 'tester')
    await call('monitor/logininfor/index', 'handleClean', scope)
    await call('monitor/operlog/index', 'handleClean', scope)
    if (!allow) assert.deepEqual(calls, [])
  }
  assert.deepEqual(calls, [[id], ['tester'], [], ['oper']])
})

test('变更记录锁定对象条件，区分空值、空字符串、零；日志拓扑选择忽略缺失节点', (): void => {
  const applied: {value: object} = {value: {}}
  const run: Invoke = unit('views/monitor/operlog/changes.vue', 'display search', {
    query: {pageNum: 4, objectId: other}, context: {objectId: id}, FIRST_PAGE, getList: noop, applied
  })
  run('search')
  assert.deepEqual(applied.value, {pageNum: 1, objectId: id})
  assert.deepEqual([null, '', '0'].map((value: string | null): unknown => run('display', value)), ['—', '""', '0'])
  const selectedId: {value: string} = {value: ''}
  const tab: {value: string} = {value: 'topology'}
  const detail: Invoke = unit('views/monitor/operlog/detail.vue', 'choose', {selectedId, tab})
  detail('choose', {id})
  assert.equal(tab.value, 'topology')
  detail('choose', {id, log: {}})
  assert.deepEqual([tab.value, selectedId.value], ['overview', id])
})

for (const kind of ['server', 'cache']) {
  test(kind + ' 监控拒绝访问单独标记，重试恢复数据并关闭加载层', async (): Promise<void> => {
    const calls: unknown[][] = []
    const model: {value?: object} = {}
    const failure: {value?: string} = {}
    let denied: boolean = true
    const run: Invoke = unit('views/monitor/' + kind + '/index.vue', 'getList', {
      failure, [kind]: model, commandstats: {}, modal: {loading: noop, closeLoading: capture(calls)},
      queryFailure: (): string => 'forbidden', [kind === 'cache' ? 'getCache' : 'getServer']: async (): Promise<object> => {
        if (denied) throw Error('denied')
        return {data: {ok: true}}
      }
    })
    await run('getList')
    assert.equal(failure.value, 'forbidden')
    denied = false
    await run('getList')
    assert.equal(failure.value, undefined)
    assert.deepEqual(model.value, {ok: true})
    assert.equal(calls.length, 2)
  })
}

test('缓存键名按分组展示，迟到详情不回写，清理全部先警示并可取消', async (): Promise<void> => {
  const cacheForm: {value: object} = {value: {}}
  const activeTab: {value: string} = {value: 'keys'}
  const calls: unknown[][] = []
  let allowed: boolean = false
  const run: Invoke = unit('views/monitor/cache/list.vue', 'keyFormatter handleCacheValue resetValue handleClearCacheAll', {
    cacheForm, activeTab, cacheKeys: {}, nowCacheName: {value: 'sys:'}, detailRequest: 0, clearCacheAll: capture(calls),
    getCacheValue: async (): Promise<object> => ({data: {cacheKey: 'name'}}),
    modal: {confirm: async (): Promise<boolean> => allowed, msgSuccess: noop}
  })
  assert.equal(run('keyFormatter', 'sys:id:42'), 'id:42')
  const pending: unknown = run('handleCacheValue', 'sys:name')
  run('resetValue')
  await pending
  assert.deepEqual(cacheForm.value, {})
  await run('handleClearCacheAll')
  assert.deepEqual(calls, [])
  allowed = true
  await run('handleClearCacheAll')
  assert.deepEqual(calls, [[]])
  assert.equal(activeTab.value, 'names')
})


test('日历闰月末、键盘跨月、年度同步，假期选择不隐式同步', async (): Promise<void> => {
  const selected: {value: Date} = {value: new Date()}
  const calls: unknown[][] = []
  const run: Invoke = unit('views/tool/calendar.vue', 'go choose moveDay synchronize', {
    date: {value: new Date(2024, 0, 31)}, selected, nextTick: noop, monthCard: {}, year: {value: 2024},
    syncHolidays: capture(calls), calendarErrors: new Set<number>(), modal: {msgSuccess: noop}
  })
  run('go', 2024, 1)
  assert.equal(selected.value.getDate(), 29)
  await run('moveDay', {key: 'ArrowRight', preventDefault: noop}, selected.value)
  assert.equal(selected.value.getMonth(), 2)
  run('choose', '2024-05-01')
  assert.equal(selected.value.getMonth(), 4)
  assert.deepEqual(calls, [])
  await run('synchronize')
  assert.deepEqual(calls, [[2024]])
})

test('文件末页缩减只补查更小页，空结果归首页，禁止不一致分页导致无限重试', async (): Promise<void> => {
  const page: {value: number} = {value: 4}
  const calls: number[] = []
  const run: Invoke = unit('views/tool/files.vue', 'getFiles', {
    revision: 0, selection: {}, loading: {}, failure: {}, applied: {}, scope: {}, page, limit: {value: 10},
    sortBy: {value: {}}, rows: {}, total: {},
    listFiles: async ({pageNum}: {pageNum: number}): Promise<object> => {
      calls.push(pageNum)
      return {data: [], total: calls.length <= 2 ? 15 : 0}
    }
  })
  await run('getFiles')
  assert.deepEqual(calls, [4, 2])
  assert.equal(page.value, 2)
  await run('getFiles')
  assert.equal(page.value, 1)
  assert.deepEqual(calls, [4, 2, 2])
})

test('文件预览类型、重命名扩展名、回收/恢复/彻删确认、打包下载大小上限', async (): Promise<void> => {
  const file: object = {fileId: id, extension: 'pdf', fileSize: 5}
  const calls: unknown[][] = []
  const newName: {value: string} = {value: 'x.xls'}
  let allow: boolean = false
  const run: Invoke = unit('views/tool/files.vue', 'rename move purge previewKind download', {
    selectedFile: {value: file}, newName, renameOpen: {}, ElMessage: {warning: noop}, renameFile: capture(calls), getFiles: noop,
    changeFileTrash: capture(calls), purgeFile: capture(calls), confirmAction: async (): Promise<boolean> => allow,
    downloading: {value: false}, maxFiles: 10, packLimit: 4
  })
  assert.deepEqual(['jpg', 'mp4', 'xlsx', 'pdf', 'abc'].map((extension: string): unknown => run('previewKind', {extension})),
    ['image', 'video', 'excel', 'pdf', ''])
  await run('rename')
  await run('move', [file])
  await run('purge', file)
  await run('download', [file], true)
  assert.deepEqual(calls, [])
  newName.value = ' y.pdf '
  allow = true
  await run('rename')
  await run('move', [file])
  await run('move', [file], true)
  await run('purge', file)
  assert.deepEqual(calls, [[file, 'y.pdf'], [[id], false], [[id], true], [id]])
})

test('上传任务筛选清勾选，取消按勾选内容执行，缺原文件先重选，完成记录清理需确认', async (): Promise<void> => {
  const calls: unknown[][] = []
  const selected: {value: string[]} = {value: [id, other]}
  const page: {value: number} = {value: 3}
  const run: Invoke = unit('views/tool/uploads.vue', 'search retry cancelSelected clearCompleted', {
    selected, page, query: {status: 'failed'}, applied: {}, picker: {value: {click: capture(calls)}},
    retryTask: undefined, app: {needsUploadFile: (): boolean => true, cancelUpload: capture(calls), clearCompletedUploads: capture(calls)},
    confirmAction: async (): Promise<boolean> => false
  })
  run('cancelSelected')
  assert.deepEqual(selected.value, [])
  selected.value = [id]
  run('search')
  assert.equal(page.value, 1)
  assert.deepEqual(selected.value, [])
  run('retry', {id})
  await run('clearCompleted')
  assert.deepEqual(calls, [[id], [other], []])
})

test('表单设计拖动复制、子字段递归编号、图标选择、输出与树节点确认回调', (): void => {
  const calls: unknown[][] = []
  const list: object[] = []
  const item: object = {layout: 'rowFormItem', children: [{layout: 'colFormItem'}]}
  call('tool/build/DraggableItem', 'copyItem', {emits: capture(calls), props: {drawingList: list}}, item)
  assert.deepEqual(calls, [['copyItem', item, list]])
  const run: Invoke = unit('views/tool/build/index.vue', 'drawingItemCopy createIdAndKey', {idGlobal: {value: 10}, activeFormItem: noop})
  run('drawingItemCopy', item, list)
  assert.match(JSON.stringify(list[0]), /field12/)
  assert.match(JSON.stringify(list[0]), /row11/)
  assert.doesNotMatch(JSON.stringify(item), /field12/)
  const modal: {value: boolean} = {value: true}
  call('tool/build/IconsDialog', 'onSelect', {value: modal, active: {}, emit: capture(calls)}, 'user')
  assert.equal(modal.value, false)
  const form: object = {value: {validate: (cb: (valid: boolean) => void): void => cb(true)}}
  const data: object = {treeNodeForm: form, codeTypeForm: form, onClose: noop, emit: capture(calls)}
  call('tool/build/TreeNodeDialog', 'handelConfirm', {...data, id: {value: 10}, dataType: {value: 'string'}, formData: {value: {label: 'A', value: id}}})
  call('tool/build/CodeTypeDialog', 'handelConfirm', {...data, formData: {value: {type: 'file'}}})
  assert.deepEqual(calls.slice(1), [['select', 'user'], ['commit', {id: 10, label: 'A', value: id}], ['confirm', {type: 'file'}]])
})

test('表单设计保留长编号和前导零，空默认值及数组正确清除', (): void => {
  const valid: Invoke = unit('utils/index.ts', 'isNumberStr')
  const activeData: {defaultValue: unknown[]} = {defaultValue: []}
  const run: Invoke = unit('views/tool/build/RightPanel.vue', 'setOptionValue setDefaultValue onDefaultValueInput', {
    props: {activeData}, isNumberStr: (s: string): unknown => valid('isNumberStr', s)
  })
  const item: object = {}
  run('setOptionValue', item, id)
  assert.deepEqual(item, {value: id})
  run('onDefaultValueInput', '001,' + id + ',0')
  assert.deepEqual(activeData.defaultValue, ['001', id, 0])
  run('onDefaultValueInput', '')
  assert.deepEqual(activeData.defaultValue, [])
  assert.equal(run('setDefaultValue', null), '')
  assert.equal(run('setDefaultValue', undefined), '')
  assert.equal(run('setDefaultValue', false), 'false')
})

test('表格跨页全选与清除保留其他页，禁止勾选受保护记录，过滤输入法回车', (): void => {
  const selection: {value: object[]} = {value: [{id}]}
  const checked: {value: Set<string>} = {value: new Set<string>([id])}
  const run: Invoke = unit('components/VirtualTable.vue', 'keyOf canSelect toggleRow selectPage', {
    selection, checked, props: {rowKey: 'id', selectable: ({disabled}: {disabled: boolean}): boolean => !disabled},
    pageSelection, selectableRows: {value: [{id: other}]}
  })
  run('toggleRow', {disabled: true})
  assert.deepEqual(selection.value, [{id}])
  run('selectPage', 'all')
  assert.deepEqual(selection.value, [{id}, {id: other}])
  checked.value.add(other)
  run('selectPage', 'clear')
  assert.deepEqual(selection.value, [{id}])
  const calls: unknown[][] = []
  const enter: Invoke = unit('components/TableFilters.vue', 'onEnter', {
    window: {clearTimeout: noop, setTimeout: capture(calls)}, enterTimer: undefined, search: noop
  })
  for (const event of [{isComposing: true}, {keyCode: 229}, {repeat: true}, {target: {closest: (): boolean => true}}, {target: {closest: (): boolean => false}}]) {
    enter('onEnter', event)
  }
  assert.equal(calls.length, 1)
})

test('导航搜索过滤隐藏与非法菜单，标签页键盘循环定位，外观过滤无效设置', (): void => {
  const search: Invoke = unit('components/HeaderSearch/index.vue', 'generateRoutes', {
    isExternal: (): boolean => false, getNormalPath: (p: string): string => p
  })
  const leaf: object = {path: 'dept', meta: {title: '部门'}}
  assert.deepEqual(search('generateRoutes', [leaf, {...leaf, hidden: true}, {...leaf, query: 'bad'}]),
    [{path: '/dept', title: '部门', icon: 'dashboard', subtitle: '/dept'}])
  const calls: unknown[][] = []
  const tags: Invoke = unit('layout/components/TagsView/index.vue', 'moveFocus')
  tags('moveFocus', [{focus: assert.fail}, {focus: capture(calls)}], 0, {key: 'Left', preventDefault: noop}, 'Left', 'Right')
  const settings: Invoke = unit('layout/components/Settings/index.vue', 'changeAppearance', {
    isAppearanceMode: (mode: string): boolean => mode === 'dark', settingsStore: {setAppearance: capture(calls)}
  })
  settings('changeAppearance', 'invalid')
  settings('changeAppearance', 'dark')
  assert.deepEqual(calls, [[], ['dark']])
})

test('异步按钮等待期间防重，取消释放；版本切换等待上传与在途写入', async (): Promise<void> => {
  const calls: string[] = []
  const busy: {value: boolean} = {value: false}
  const button: Invoke = unit('components/AsyncButton.vue', 'run', {
    busy, pending: false, isNotified: (): boolean => false, props: {action: async (): Promise<void> => { calls.push('action'); throw 'cancel' }}
  })
  await Promise.all([button('run'), button('run')])
  assert.equal(busy.value, false)
  let uploading: boolean = true
  const version: Invoke = unit('utils/version.ts', 'requireUpdate', {
    uploading: (): boolean => uploading, monitor: {lock: (): void => { calls.push('lock') }, waitForWrites: async (): Promise<void> => { calls.push('writes') }},
    window: {clearInterval: noop}, timer: 0, FORCE_UPDATE: 'force', RESOURCE_UPDATE: 'resource', RELOAD_LABEL: 'reload',
    ElMessageBox: {alert: async (text: string): Promise<void> => { calls.push(text) }},
    location: {href: 'https://unit.invalid', replace: (): void => { calls.push('reload') }}, reloadUrl: noop
  })
  await version('requireUpdate', false)
  assert.deepEqual(calls, ['action'])
  uploading = false
  await version('requireUpdate', true)
  assert.deepEqual(calls, ['action', 'lock', 'writes', 'resource', 'reload'])
})

