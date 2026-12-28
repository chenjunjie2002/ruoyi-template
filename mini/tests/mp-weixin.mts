/**
 * Node 24 微信宿主模拟。默认只离线加载生产包。显式传入 --isolated 才转发请求到回环隔离服务。
 * 配置 H5_TEST_API、H5_TEST_USER、H5_TEST_PASSWORD，目标服务须使用隔离数据库和本地文件存储。
 * 本脚本独立执行，不属于 test:unit 或 Jenkins。
 */
import assert from 'node:assert/strict'
import {createRequire} from 'node:module'
import {readFileSync} from 'node:fs'
import {randomBytes} from 'node:crypto'
import {resolve} from 'node:path'
import {testId} from '../../shared/tests/fixtures.ts'
import type {FileApi} from '../../shared/api/system/file.ts'
import type {FileLink, FileResource} from '../../shared/types/system/file.ts'
import type {UploadFileResult} from '../../shared/types/upload.ts'

const root: string = resolve(process.env.MP_TEST_DIST || 'dist/build/prod/mp-weixin')
const compiled: NodeJS.Require = createRequire(resolve(root, 'app.js'))
const isolated: boolean = process.argv.includes('--isolated')
const backend: URL | undefined = isolated ? new URL(process.env.H5_TEST_API || '') : undefined
if (backend) assert(backend.protocol === 'http:' && backend.hostname === '127.0.0.1' && backend.port && backend.pathname === '/'
    && !backend.password && !backend.username && !backend.search && !backend.hash)
const payload: Uint8Array<ArrayBuffer> = new TextEncoder().encode('隔离小程序资源 ' + testId())
const files: Map<string, ArrayBuffer> = new Map<string, ArrayBuffer>([['wxfile://test', payload.buffer]])
const storage: Map<string, unknown> = new Map<string, unknown>()
const requests: string[] = []
const shares: string[] = []
const registered: Set<string> = new Set<string>()
let current: string = ''
let application: unknown
let api: string = ''

/** 模拟宿主提供的请求参数。 */
interface RequestOptions {
  /** 请求的完整地址。 */
  url: string
  /** HTTP 方法。 */
  method: string
  /** 请求头。 */
  header?: Record<string, string>
  /** 请求体。 */
  data?: unknown
  /** 二进制文件使用 arraybuffer。 */
  responseType?: string
  /** 成功回调。 */
  success?: (result: unknown) => void
  /** 异常回调。 */
  fail?: (error: unknown) => void
  /** 结束回调。 */
  complete?: () => void
}

/**
 * 保留包内构建的 API 路径，仅替换网络传输的目标。存储票据限定为同一回环服务。
 *
 * @param options - 微信网络请求
 * @returns 允许包内逻辑取消请求的句柄
 */
function request(options: RequestOptions): {abort: () => void} {
  assert.ok(backend, '离线注册阶段不允许发送网络请求')
  const storageRequest: boolean = options.url.startsWith(backend.origin + '/common/storage/')
  if (storageRequest) assert(!options.header?.Authorization)
  else assert(options.url.startsWith(api + '/'))
  const path: string = storageRequest ? new URL(options.url).pathname : options.url.slice(api.length)
  assert.match(path, /^\/[a-zA-Z0-9/]+$/)
  assert.equal(options.method, 'POST')
  requests.push(path)
  const controller: AbortController = new AbortController()
  void fetch(backend.origin + path, {
    method: 'POST', body: JSON.stringify(options.data ?? {}), redirect: 'error', signal: controller.signal,
    headers: {'Content-Type': 'application/json', ...options.header}
  }).then(async (response: Response): Promise<void> => {
    const data: unknown = options.responseType === 'arraybuffer' ? await response.arrayBuffer()
      : response.status === 204 ? '' : await response.json()
    options.success?.({statusCode: response.status, data, header: Object.fromEntries(response.headers), errMsg: 'request:ok'})
  }).catch((error: unknown): void => options.fail?.(error)).finally((): void => options.complete?.())
  return {abort: (): void => controller.abort()}
}

/** 模拟宿主设备基础信息。 */
const system: Record<string, unknown> = {platform: 'devtools', theme: 'light', language: 'zh_CN', SDKVersion: '3.9.0',
  system: 'iOS 18', screenWidth: 390, screenHeight: 844, windowWidth: 390, windowHeight: 810, statusBarHeight: 44,
  safeArea: {top: 44, left: 0, right: 390, bottom: 810, width: 390, height: 766}}

/**
 * 为设备信息接口提供独立副本。
 *
 * @returns 设备信息
 */
function device(): Record<string, unknown> { return {...system} }

/** 捕获应用注册，不模拟实际渲染和导航。 */
function register(): void { registered.add(current) }

/** 无需执行的宿主通知接口。 */
function noop(): void {}

const wx: Record<string, unknown> = {
  env: {USER_DATA_PATH: 'wxfile://user'},
  getWindowInfo: device, getSystemInfoSync: device, getDeviceInfo: device, getAppBaseInfo: device,
  getSystemSetting: device, getAppAuthorizeSetting: device,
  getAccountInfoSync: (): object => ({miniProgram: {appId: 'mock', envVersion: 'release'}}),
  getMenuButtonBoundingClientRect: (): object => ({top: 46, bottom: 80, left: 278, right: 364, height: 34, width: 86}),
  getStorageSync: (key: string): unknown => storage.get(key) ?? '',
  setStorageSync: (key: string, value: unknown): void => { storage.set(key, value) },
  removeStorageSync: (key: string): void => { storage.delete(key) },
  getRandomValues: async ({length}: {length: number}): Promise<{randomValues: ArrayBuffer}> =>
    ({randomValues: new Uint8Array(randomBytes(length)).buffer}),
  getFileSystemManager: (): object => ({
    readFileSync: (path: string): ArrayBuffer | undefined => files.get(path),
    writeFileSync: (path: string, bytes: ArrayBuffer): void => { files.set(path, bytes) },
    unlinkSync: (path: string): void => { files.delete(path) }
  }),
  arrayBufferToBase64: (value: ArrayBuffer): string => Buffer.from(value).toString('base64'),
  shareFileMessage: async ({filePath, fileName}: {filePath: string; fileName: string}): Promise<void> => {
    assert.ok(files.get(filePath)?.byteLength)
    shares.push(fileName)
  },
  canIUse: (): boolean => true, nextTick: queueMicrotask, onThemeChange: noop, onWindowResize: noop,
  onAppShow: noop, onAppHide: noop, onNetworkStatusChange: noop, setTabBarStyle: noop,
  setNavigationBarColor: noop, getLaunchOptionsSync: (): object => ({path: 'pages/login'}), request
}
Object.assign(globalThis, {
  wx, App: (app: unknown): void => { application = app },
  getApp: (): unknown => application, getCurrentPages: (): unknown[] => [],
  Page: register, Component: register, Behavior: (value: unknown): unknown => value
})

/** 加载实际主包与分包，验证脚本、模板及页面注册。 */
function loadPages(): void {
  const config: {pages: string[]; subPackages: {root: string; pages: string[]}[]} = compiled('./app.json')
  const pages: string[] = [...config.pages]
  for (const group of config.subPackages || []) pages.push(...group.pages.map((name: string): string => group.root + '/' + name))
  compiled('./app.js')
  assert.ok(application, '未注册小程序应用')
  api = compiled('./config.js').config.baseUrl
  for (const page of pages) {
    current = page
    assert.ok(readFileSync(resolve(root, page + '.wxml')).length)
    compiled('./' + page + '.js')
    assert(registered.has(page), '页面未注册 ' + page)
  }
  assert.equal(registered.size, pages.length)
  assert.equal(requests.length, 0)
  console.log('生产包注册成功', pages.length, '个页面，网络请求 0')
}

/**
 * 从真实打包的 Pinia、文件接口和下载逻辑验证本地对象的完整生命周期。
 *
 * @returns 仅清理本次任务创建的测试对象
 */
async function verifyFiles(): Promise<void> {
  const service: FileApi = compiled('./api/system/file.js')
  const {useUploads}: typeof import('../src/store/modules/uploads.ts') = compiled('./store/modules/uploads.js')
  const {downloadFiles, readFile}: typeof import('../src/utils/files.ts') = compiled('./utils/files.js')
  const uploads: ReturnType<typeof useUploads> = useUploads()
  const name: string = 'mini-' + testId() + '.txt'
  const input: {name: string; size: number; path: string} = {name, size: payload.length, path: 'wxfile://test'}
  const result: UploadFileResult = await uploads.enqueue(input, 'resource', uploads.owner)
  assert.ok(result.key && !result.url)
  assert.equal(uploads.tasks[0].status, 'done')
  const entry: FileResource | undefined = await service.findUploadedFile(uploads.tasks[0])
  assert(entry?.fileName === name && entry.manageable && !entry.referenceCount)
  const id: string = entry.fileId
  try {
    const link: FileLink | undefined = (await service.fileLinks([id], false)).get(id)
    assert(link?.ticket)
    assert.deepEqual(new Uint8Array(await readFile(entry, link)), payload)
    assert.deepEqual(await downloadFiles([entry], false, noop), [])
    assert.deepEqual(await downloadFiles([entry], true, noop), [])
    assert.equal(shares[0], name)
    assert.match(shares[1], /\.zip$/)
    assert.equal(files.size, 1)
    await service.renameFile(entry, 'renamed-' + name)
    assert.equal((await service.findUploadedFile(uploads.tasks[0]))?.fileName, 'renamed-' + name)
    await service.changeFileTrash([id], false)
    assert.ok((await service.findUploadedFile(uploads.tasks[0]))?.trashTime)
    await service.changeFileTrash([id], true)
    assert.equal((await service.findUploadedFile(uploads.tasks[0]))?.trashTime, null)
  } finally {
    const existing: FileResource | undefined = await service.findUploadedFile(uploads.tasks[0])
    assert.equal(existing?.fileId, id)
    if (!existing?.trashTime) await service.changeFileTrash([id], false)
    await service.purgeFile(id)
    uploads.clear()
    assert.equal(uploads.tasks.length, 0)
  }
  console.log('微信宿主模拟上传、定位、原件读取、转存、ZIP、重命名、回收、恢复和清理通过')
}

/**
 * 验证登录、菜单、分页、字典合并和会话释放。
 *
 * @returns 隔离测试结果
 */
async function verifySession(): Promise<void> {
  const {useUserStore}: typeof import('../src/store/modules/user.ts') = compiled('./store/modules/user.js')
  const {getCodeImg, getRouters}: typeof import('../src/api/login.ts') = compiled('./api/login.js')
  const {workApi}: typeof import('../src/api/system/work.ts') = compiled('./api/system/work.js')
  const {useDictStore}: {useDictStore: typeof import('../src/store/modules/dict.ts').default} = compiled('./store/modules/dict.js')
  const user: ReturnType<typeof useUserStore> = useUserStore()
  const username: string = process.env.H5_TEST_USER || ''
  const password: string = process.env.H5_TEST_PASSWORD || ''
  delete process.env.H5_TEST_PASSWORD
  assert(username && password)
  assert.equal((await getCodeImg()).data.captchaEnabled, false)
  await user.login({username, password, code: '', uuid: ''})
  try {
    assert(user.token && user.id && user.name === username)
    assert.ok((await getRouters()).data.length)
    assert.ok((await workApi.user.list({pageNum: 1, pageSize: 10})).total)
    const dict: ReturnType<typeof useDictStore> = useDictStore()
    const count: number = requests.length
    await Promise.all([dict.load('sys_normal_disable'), dict.load('sys_normal_disable')])
    assert.equal(requests.length - count, 1)
    assert(dict.getDict('sys_normal_disable')?.length)
    await verifyFiles()
  } finally {
    await user.logOut()
  }
  assert(!user.token && !storage.has('App-Token'))
  console.log('微信宿主模拟登录、用户信息、菜单、分页、字典合并和退出通过，请求数', requests.length)
}

loadPages()
if (isolated) await verifySession()
