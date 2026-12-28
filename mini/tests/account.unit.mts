/** H5 与微信小程序个人中心、认证和嵌入页的纯函数单测。 */
import {test} from 'node:test'
import assert from 'node:assert/strict'
import {
  captchaRequired, confirmationRequired, fieldError, newPasswordLength, passwordMismatch, passwordPolicy,
  passwordPrompt, registerAccountRules, registerPasswordRules, requiredRule, samePassword
} from '../../shared/utils/form.ts'
import {unit, source, capture, noop, type Invoke, type Scope} from './page.mts'

/** 个人中心锁屏页面。 */
const lockPage: string = '/pages/lock'
/** 本地模拟会话所属用户。 */
const owner: string = 'session-a'

test('锁屏本地恢复，换账号与退出清除旧锁，旧页不能解锁新会话', (): void => {
  const values: Map<string, unknown> = new Map<string, unknown>()
  const uni: object = {
    getStorageSync: (key: string): unknown => values.get(key),
    setStorageSync: (key: string, value: unknown): void => { values.set(key, value) },
    removeStorageSync: (key: string): void => { values.delete(key) }
  }
  const methods: string = 'TokenKey screenLockKey setToken getToken removeToken setScreenLock screenLocked'
  const auth: Invoke = unit('utils/auth.ts', methods, {uni})
  assert.equal(auth('setScreenLock', '', true), false)
  auth('setToken', owner)
  assert.equal(auth('setScreenLock', owner, true), true)
  const again: Invoke = unit('utils/auth.ts', methods, {uni})
  assert.equal(again('screenLocked'), true)
  again('setToken', 'second')
  assert.equal(auth('screenLocked'), false)
  again('setScreenLock', 'second', true)
  assert.equal(auth('setScreenLock', owner, false), false)
  assert.equal(again('screenLocked'), true)
  again('removeToken')
  assert.equal(values.size, 0)
})

test('访客、已登录和锁定时的首页、登录、锁屏、业务路由及直达链接', (): void => {
  let token: string = ''
  let locked: boolean = false
  const calls: unknown[][] = []
  const guard: Invoke = unit('permission.ts', 'loginPage lockPage publicPages loginRedirect checkLogin', {
    getToken: (): string => token, screenLocked: (): boolean => locked, uni: {reLaunch: capture(calls)}
  })
  assert.equal(guard('loginRedirect', '/pages/work/list?type=user'), '/pages/login')
  assert.equal(guard('loginRedirect', lockPage), '/pages/login')
  assert.equal(guard('loginRedirect', '/pages/common/webview/index?url=help'), undefined)
  token = owner
  assert.equal(guard('loginRedirect', '/pages/login'), '/pages/index')
  assert.equal(guard('loginRedirect', lockPage), '/pages/index')
  assert.equal(guard('loginRedirect', '/pages/mine/index'), undefined)
  locked = true
  for (const path of ['/', '/pages/login', '/pages/register', '/pages/index', '/pages/common/webview/index', '/pages/work/list?type=user']) {
    assert.equal(guard('loginRedirect', path), lockPage)
  }
  assert.equal(guard('checkLogin', '/pages/index'), false)
  assert.equal(guard('checkLogin', lockPage), true)
  assert.deepEqual(calls, [[{url: lockPage}]])
})

test('H5 跨标签页锁变更与返回前台只校验当前显示页', (): void => {
  const calls: unknown[][] = []
  const run: Invoke = unit('App.vue', 'syncScreenLock checkCurrentPage', {
    sessionCurrent: (): boolean => true, screenLockKey: 'App-Screen-Lock', checkLogin: capture(calls),
    getCurrentPages: (): object[] => [{route: 'pages/index'}, {route: 'pages/mine/index'}]
  })
  run('syncScreenLock', {key: 'ignored'})
  run('syncScreenLock', {key: 'App-Screen-Lock'})
  assert.deepEqual(calls, [['/pages/mine/index']])
})

test('我的入口与锁屏，重复点击只重启一次页面栈', async (): Promise<void> => {
  const calls: unknown[][] = []
  const run: Invoke = unit('pages/mine/index.vue', 'open lock items', {
    locking: {value: false}, colorIcon: (): string => '', user: {token: owner}, lockPage,
    tab: {reLaunch: capture(calls), navigateTo: capture(calls)}, setScreenLock: (token: string, locked: boolean): boolean => token === owner && locked
  })
  const items: unknown = run('items')
  assert.ok(Array.isArray(items))
  for (const item of items) {
    const path: unknown = Reflect.get(item, 'path')
    assert.ok(typeof path === 'string')
    assert.match(source('pages/mine/' + path + '.vue'), /mobile-navigation/)
  }
  run('open', 'info/index')
  await Promise.all([run('lock'), run('lock')])
  assert.deepEqual(calls, [['/pages/mine/info/index'], [lockPage]])
})

test('锁屏空密码、验密失败、换号和成功，刷新资料完成前不解锁', async (): Promise<void> => {
  const calls: unknown[][] = []
  const password: {value: string} = {value: ''}
  const busy: {value: boolean} = {value: false}
  const user: {token: string, getInfo: () => Promise<void>} = {token: owner, getInfo: async (): Promise<void> => { calls.push(['info']) }}
  const run: Invoke = unit('pages/lock.vue', 'unlock finishInput confirmInput', {
    user, busy, password, passwordPrompt, focused: {}, modal: {msgWarning: capture(calls), msgError: assert.fail},
    isNotified: (): boolean => true, setScreenLock: (token: string, locked: boolean): boolean => {
      calls.push([token, locked])
      return true
    }, tab: {reLaunch: capture(calls)},
    unlockScreen: async (value: string): Promise<void> => {
      calls.push([value])
      if (value === 'bad') throw new Error('拒绝')
      if (value === 'stale') user.token = 'other'
    }
  })
  await run('unlock')
  await run('confirmInput', {detail: {value: 'bad'}})
  assert.equal(password.value, '')
  await run('confirmInput', {detail: {value: 'stale'}})
  assert.deepEqual(calls, [[passwordPrompt], ['bad'], ['stale']])
  user.token = owner
  password.value = 'ok'
  await Promise.all([run('unlock'), run('unlock')])
  assert.deepEqual(calls.slice(3), [['ok'], ['info'], [owner, false], ['/pages/mine/index']])
  assert.equal(busy.value, false)
  assert.equal(password.value, '')
})

test('锁屏退出，网络失败后已清空的会话仍回到登录', async (): Promise<void> => {
  const calls: unknown[][] = []
  const user: {token: string, logOut: () => Promise<void>} = {token: owner, logOut: async (): Promise<void> => {
    user.token = ''
    throw Error('offline')
  }}
  const run: Invoke = unit('pages/lock.vue', 'logout', {
    user, password: {}, busy: {}, tab: {reLaunch: capture(calls)}, isNotified: (): boolean => true
  })
  await run('logout')
  assert.deepEqual(calls, [['/pages/login']])
})

test('验证码配置单飞、失败作废、重试、关闭，刷新同步清空旧答案与标识', async (): Promise<void> => {
  const form: {value: {code: string, uuid: string}} = {value: {code: 'old', uuid: 'old'}}
  let count: number = 0
  const run: Invoke = unit('utils/captcha.ts', 'useCaptcha', {
    ref: (value: unknown): object => ({value}), getCodeImg: async (): Promise<object> => {
      if (++count === 1) throw Error('offline')
      return {data: {captchaEnabled: count === 2, uuid: 'uuid', img: 'test'}}
    }
  })
  const state: unknown = run('useCaptcha', form)
  assert.ok(state && typeof state === 'object' && 'getCode' in state && typeof state.getCode === 'function')
  const first: unknown = state.getCode()
  assert.deepEqual(form.value, {code: '', uuid: ''})
  await Promise.all([first, state.getCode()])
  assert.equal(count, 1)
  assert.deepEqual(Reflect.get(state, 'codeFailed'), {value: true})
  await state.getCode()
  assert.deepEqual(Reflect.get(state, 'codeUrl'), {value: 'data:image/gif;base64,test'})
  assert.equal(form.value.uuid, 'uuid')
  form.value.code = '1234'
  await state.getCode()
  assert.deepEqual(form.value, {code: '', uuid: ''})
  assert.deepEqual(Reflect.get(state, 'captchaEnabled'), {value: false})
  assert.deepEqual(Reflect.get(state, 'codeFailed'), {value: false})
})

for (const page of ['login', 'register']) {
  test(page + ' 提交保护、失焦最终值、验证码空白与校验、重复提交', async (): Promise<void> => {
    const method: string = page === 'login' ? 'handleLogin' : 'handleRegister'
    const calls: unknown[][] = []
    const errors: unknown[][] = []
    const codeLoading: {value: boolean} = {value: true}
    const codeFailed: {value: boolean} = {value: false}
    const value: Scope = {username: ' tester ', password: 'test1234', confirmPassword: 'test1234', uuid: 'one', code: '  '}
    const run: Invoke = unit('pages/' + page + '.vue', 'finishInput ' + method, {
      [page + 'Form']: {value}, submitting: {value: false}, codeLoading, codeFailed, captchaEnabled: {value: true},
      confirmationRequired, captchaRequired, passwordPrompt, fieldError, registerAccountRules, registerPasswordRules,
      passwordMismatch, samePassword, invalid: capture(errors), focusedField: {}, register: capture(calls),
      modal: {confirm: async (): Promise<boolean> => true}, handleUserLogin: capture(calls),
      useUserStore: (): object => ({passwordNotice: '已过期', login: capture(calls)}),
      ask: async (): Promise<boolean> => true, tab: {reLaunch: capture(calls)}
    })
    await run(method)
    codeLoading.value = false
    codeFailed.value = true
    await run(method)
    assert.deepEqual(errors, [])
    codeFailed.value = false
    await run(method)
    assert.deepEqual(errors, [['code', captchaRequired.message]])
    run('finishInput', 'code', {detail: {value: '1234'}})
    if (page === 'register') {
      value.confirmPassword = 'different'
      await run(method)
      assert.deepEqual(errors[1], ['confirmPassword', passwordMismatch])
      run('finishInput', 'confirmPassword', {detail: {value: value.password}})
    }
    assert.deepEqual(calls, [])
    await Promise.all([run(method), run(method)])
    assert.deepEqual(calls, page === 'login' ? [[value], ['/pages/mine/pwd/index']] :
      [[{username: 'tester', password: 'test1234', code: '1234', uuid: 'one'}], []])
  })
}

test('资料读取防重、角色与岗位回显，含账号和所属部门', async (): Promise<void> => {
  let count: number = 0
  const run: Invoke = unit('pages/mine/info/index.vue', 'getUser fields', {
    user: {value: {}}, roleGroup: {}, postGroup: {}, loading: {}, failed: {},
    getUserProfile: async (): Promise<object> => {
      ++count
      return {data: {user: {userName: 'u', dept: {deptName: 'D'}}, roleGroup: 'R', postGroup: 'P'}}
    }, computed: (read: () => unknown): object => ({get value(): unknown { return read() }}), formatPhone: noop, parseTime: noop
  })
  await Promise.all([run('getUser'), run('getUser')])
  assert.equal(count, 1)
  const fields: unknown = run('fields')
  assert.ok(fields && typeof fields === 'object' && 'value' in fields && Array.isArray(fields.value))
  assert.deepEqual(fields.value.map((item: {value: string}): string => item.value).filter(Boolean), ['u', 'D', 'P', 'R'])
})

test('资料编辑缺版本禁止提交，版本零与性别零保留，冲突取消不清草稿', async (): Promise<void> => {
  const calls: unknown[][] = []
  const user: {value: Scope} = {value: {}}
  const data: Scope = {nickName: 'old', sex: '0', email: 'test@example.invalid', phonenumber: '13000000000'}
  const failed: {value: string | boolean} = {value: false}
  let conflict: boolean = true
  const run: Invoke = unit('pages/mine/info/edit.vue', 'getUser submit version', {
    user, failed, submitting: {}, loading: {}, sexs: {}, nextTick: noop, loadFailure: (): string => 'failed',
    missingVersionError: 'version', isVersionConflict: (): boolean => true, ask: async (): Promise<boolean> => false,
    getUserProfile: async (): Promise<object> => ({data: {user: data}}), useDict: async (): Promise<object> => ({sys_user_sex: []}),
    form: {value: {validate: noop}}, guard: {begin: noop, finish: capture(calls)}, modal: {msgSuccess: noop}, tab: {navigateBack: noop},
    updateUserProfile: async (item: object): Promise<void> => { if (conflict) throw Error('conflict'); calls.push([item]) }
  })
  await run('getUser')
  assert.equal(failed.value, 'failed')
  await run('submit')
  data.version = 0
  await run('getUser')
  user.value.nickName = 'new'
  await run('submit')
  assert.equal(user.value.nickName, 'new')
  assert.deepEqual(calls, [])
  conflict = false
  await run('submit')
  assert.deepEqual(calls, [[{...data, nickName: 'new'}], []])
})

test('密码页策略加载失败不能写入，重试后按会话规则校验并仅携带旧、新密码', async (): Promise<void> => {
  let offline: boolean = true
  const calls: unknown[][] = []
  const rules: {newPassword: {rules: unknown[]}} = {newPassword: {rules: []}}
  const run: Invoke = unit('pages/mine/pwd/index.vue', 'loadPolicy submit', {
    loading: {}, failed: {}, submitting: {}, rules, requiredRule, newPasswordLength, passwordPolicy,
    getInfo: async (): Promise<object> => { if (offline) throw Error('offline'); return {data: {pwdChrtype: '1'}} },
    uniRules: (value: object): object => value, form: {value: {setRules: noop, validate: noop}}, nextTick: noop,
    updateUserPwd: capture(calls), user: {oldPassword: 'old', newPassword: '123456', confirmPassword: '123456'},
    guard: {finish: capture(calls)}, modal: {msgSuccess: noop}, tab: {navigateBack: noop}
  })
  await run('loadPolicy')
  await run('submit')
  assert.deepEqual(calls, [])
  offline = false
  await run('loadPolicy')
  assert.deepEqual(rules.newPassword.rules[2], passwordPolicy('1'))
  await run('submit')
  assert.deepEqual(calls, [['old', '123456'], []])
})

test('头像裁剪加载失败重置，换账号后丢弃旧裁剪结果，成功后同步并解除保护', async (): Promise<void> => {
  const calls: unknown[][] = []
  const ready: {value: boolean} = {value: false}
  const user: {token: string, setAvatar: (url: string) => Promise<void>} = {token: owner, setAvatar: capture(calls)}
  const run: Invoke = unit('pages/mine/avatar/index.vue', 'load submit', {
    user, ready, busy: {}, selected: {}, selection: {}, imageReadError: 'invalid',
    modal: {msgError: noop, msgSuccess: noop}, guard: {begin: noop, finish: capture(calls)}, tab: {navigateBack: noop},
    cropper: {value: {load: async (src: string): Promise<void> => { if (src === 'bad') throw Error('invalid') }, cropImage: async (): Promise<string> => 'crop'}},
    uploadAvatar: async (value: string): Promise<object> => { calls.push([value]); return {data: {url: 'avatar'}} }
  })
  await run('load', 'bad')
  assert.equal(ready.value, false)
  await run('load', 'ok')
  const saving: unknown = run('submit')
  user.token = 'new'
  await saving
  assert.deepEqual(calls, [])
  await run('submit')
  assert.deepEqual(calls, [['crop'], ['avatar'], []])
})

test('应用设置清的是字典缓存；注销确认防重、取消保留会话、失败不重复提示', async (): Promise<void> => {
  const calls: unknown[][] = []
  let allow: boolean = false
  const user: {token: string, logOut: () => Promise<void>} = {token: owner, logOut: async (): Promise<void> => { user.token = ''; throw Error('offline') }}
  const run: Invoke = unit('pages/mine/setting/index.vue', 'cleanCache handleLogout', {
    loggingOut: {}, useDictStore: (): object => ({cleanDict: capture(calls)}), useUserStore: (): object => user,
    showConfirm: async (): Promise<object> => { calls.push(['confirm']); return {confirm: allow} },
    modal: {msgSuccess: noop, msgError: assert.fail}, isNotified: (): boolean => true, tab: {reLaunch: capture(calls)}
  })
  run('cleanCache')
  await Promise.all([run('handleLogout'), run('handleLogout')])
  assert.deepEqual(calls, [[], ['confirm']])
  allow = true
  await run('handleLogout')
  assert.deepEqual(calls.slice(2), [['confirm'], ['/pages/login']])
})

test('帮助与文本页保留中文、保留符及错误转义；关于页绑定版本、图标和官网', (): void => {
  const calls: unknown[][] = []
  const help: Invoke = unit('pages/mine/help/index.vue', 'handleText', {tab: {navigateTo: capture(calls)}})
  const item: {title: string, content: string} = {title: '问&答', content: '示例 + 50% #x'}
  help('handleText', item)
  assert.deepEqual(calls, [['/pages/common/textview/index?title=' + encodeURIComponent(item.title) + '&content=' + encodeURIComponent(item.content)]])
  const text: Invoke = unit('pages/common/textview/index.vue', 'textValue')
  assert.equal(text('textValue', encodeURIComponent(item.content)), item.content)
  assert.equal(text('textValue', '%invalid'), '%invalid')
  const about: string = source('pages/mine/about/index.vue')
  for (const key of ['version', 'logo', 'site_url']) assert.ok(about.includes('appInfo.' + key))
})

test('登录协议 URL 全量编码，访客只能打开配置中的地址', (): void => {
  const agreement: object = {title: '协议 A', url: 'https://unit.invalid/path?a=1&x=2#section'}
  const config: object = {appInfo: {agreements: [agreement]}}
  const calls: unknown[][] = []
  const login: Invoke = unit('pages/login.vue', 'handlePrivacy', {globalConfig: config, tab: {navigateTo: capture(calls)}})
  login('handlePrivacy')
  assert.match(String(calls[0][0]), /%3Fa%3D1%26x%3D2%23section/)
  const failure: {value?: string} = {}
  const params: {value?: object} = {}
  const web: Invoke = unit('pages/common/webview/index.vue', 'showAgreement', {config, failure, params, uni: {setNavigationBarTitle: noop}})
  web('showAgreement', {url: 'https://other.invalid'})
  assert.equal(failure.value, 'forbidden')
  assert.equal(params.value, undefined)
  web('showAgreement', agreement)
  assert.deepEqual(params.value, agreement)
})

for (const [tool, component, permission, path] of [
  ['druid', 'monitor/druid/index', 'monitor:druid:list', '/druid/login.html'],
  ['swagger', 'tool/swagger/index', 'tool:swagger:list', '/swagger-ui/index.html']
]) {
  test(tool + ' 未登录、锁屏、隐藏菜单与缺权限拒绝访问，仅按本服务路径加载', async (): Promise<void> => {
    const failure: {value?: string} = {}
    const params: {value?: object} = {}
    let token: string = ''
    let locked: boolean = false
    let allowed: boolean = false
    let hidden: boolean = true
    const workTools: unknown = unit('utils/constant.ts', 'workTools')('workTools')
    const run: Invoke = unit('pages/common/webview/index.vue', 'loadTool toolTitle', {
      failure, params, workTools, loading: {}, tool: {value: tool}, config: {baseUrl: 'https://unit.invalid/api/'},
      getToken: (): string => token, screenLocked: (): boolean => locked, uni: {setNavigationBarTitle: noop},
      getRouters: async (): Promise<object> => ({data: [{hidden, children: [{component, meta: {title: tool}}]}]}),
      useUserStore: (): object => ({getInfo: noop}), auth: {hasPermi: (key: string): boolean => allowed && key === permission}
    })
    await run('loadTool')
    assert.equal(failure.value, 'forbidden')
    token = owner
    locked = true
    await run('loadTool')
    assert.deepEqual(params.value, {})
    locked = false
    allowed = true
    await run('loadTool')
    assert.equal(failure.value, 'forbidden')
    hidden = false
    allowed = false
    await run('loadTool')
    assert.equal(failure.value, 'forbidden')
    allowed = true
    await run('loadTool')
    assert.deepEqual(params.value, {title: tool, url: 'https://unit.invalid/api' + path})
  })
}
