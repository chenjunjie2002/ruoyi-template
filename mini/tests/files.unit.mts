/** 离线验证资源、传输和筛选行为，所有宿主和请求都使用内存替身。 */
import test from 'node:test'
import assert from 'node:assert/strict'
import {setImmediate as tick} from 'node:timers/promises'
import {capture, noop, unit, type Invoke, type Scope} from './page.mts'
import {MAX_UPLOAD_BYTES, UPLOAD_TIMEOUT} from '../../shared/constants/request.ts'
import {parseTime} from '../../shared/ui-fields.ts'
import {Zip, ZipPassThrough, unzipSync} from 'fflate'
import type {FileApi} from '../../shared/api/system/file.ts'
import type {UploadTask} from '../../shared/types/system/file.ts'
import type {UploadFileResult} from '../../shared/types/upload.ts'
import type {SelectedFile} from '../src/utils/upload.ts'

const files: string = 'pages/work/files.vue'
const tasks: string = 'pages/work/uploads.vue'
const filter: string = 'pages/work/WorkFilters.vue'
const transfer: string = 'utils/upload.ts'
const queue: string = 'store/modules/uploads.ts'
const utils: string = 'utils/files.ts'
const id: string = '2200000000000000012'
const item: SelectedFile = {name: '报告.pdf', size: 3, path: 'device-private'}
const row: {fileId: string; fileName: string; extension: string; version: number; referenceCount: number; manageable: boolean; uploadTime: string} =
  {fileId: id, fileName: item.name, extension: 'pdf', version: 0, referenceCount: 0, manageable: true, uploadTime: '2026-01-01'}
const task: UploadTask = {id: 'a'.repeat(32), hash: '', name: item.name, size: item.size, modified: 0,
  source: 'resource', session: '', createdAt: Date.now(), updatedAt: Date.now(), loaded: 0, speed: 0, error: '', status: 'waiting'}
const shared: Invoke = unit('../../shared/utils/files.ts', 'allowedExtensions validateFile isUploading uploadPercent uploadTimeLeft', {MAX_UPLOAD_BYTES})

/**
 * 返回原始状态的模拟响应式引用。
 *
 * @typeParam T - 参数类型
 * @param value - 初始值
 * @returns 可读写的值引用
 */
function ref<T>(value: T): {value: T} {
  return {value}
}

/**
 * 为共享工厂绑定无网络的响应替身。
 *
 * @param client - 内存请求记录
 * @returns 绑定替身后的文件 API
 */
function api(client: Scope): FileApi {
  return unit('../../shared/api/system/file.ts', 'root requestOptions createFileApi')('createFileApi', client) as FileApi
}

test('同步以空游标开始，后续使用响应游标，遇到重复游标即停止', async (): Promise<void> => {
  const cursors: string[] = ['a', 'b', 'a']
  const visited: (string | null)[] = []
  const file: FileApi = api({post: (url: string, {continuationToken}: {continuationToken: string | null}): Scope => {
    assert.equal(url, '/system/file/sync')
    visited.push(continuationToken)
    return {data: {configured: true, continuationToken: cursors.shift()}}
  }})
  await assert.rejects(file.syncFiles(), /分页异常/)
  assert.deepEqual(visited, [null, 'a', 'b'])
  assert.equal(await api({post: (): Scope => ({data: {configured: false}})}).syncFiles(), false)
})

test('上传任务先查本人和回收站，按原名称和大小定位，已重命名也能命中', async (): Promise<void> => {
  const observed: string[] = []
  const file: FileApi = api({query: (url: string, params: Scope): Scope => {
    assert.equal(url, '/system/file/list')
    observed.push(String(params.scope))
    assert.equal(params.uploadId, task.id)
    assert.equal(params.uploadName, item.name)
    assert.equal(params.uploadSize, item.size)
    return {total: params.scope === 'mine' ? 0 : 1, data: [{fileId: id, fileName: 'renamed.pdf'}]}
  }})
  assert.equal((await file.findUploadedFile(task))?.fileId, id)
  assert.deepEqual(observed, ['mine', 'trash'])
})

test('未找到任务时先同步再补查本人，禁止循环重试', async (): Promise<void> => {
  const calls: string[] = []
  const file: FileApi = api({
    query: (_url: string, params: Scope): Scope => { calls.push(String(params.scope)); return {total: 0, data: []} },
    post: (url: string): Scope => { calls.push(url); return {data: {configured: true}} }
  })
  assert.equal(await file.findUploadedFile(task), undefined)
  assert.deepEqual(calls, ['mine', 'trash', '/system/file/sync', 'mine'])
})

test('文件接口精确保留长编号、版本零及移入恢复的不同路径', async (): Promise<void> => {
  const calls: unknown[][] = []
  const file: FileApi = api({post: capture(calls), query: (url: string, body: Scope): Scope => {
    calls.push([url, body])
    return {data: [{fileId: id, ticket: 'short'}]}
  }})
  await file.renameFile({...row, fileSize: 0, sourceKey: 'resource', ownerId: id, trashTime: null}, '新名称.pdf')
  await file.changeFileTrash([id], false)
  await file.changeFileTrash([id], true)
  await file.purgeFile(id)
  await file.fileReferences(id)
  assert.equal((await file.fileLinks([id], true)).get(id)?.ticket, 'short')
  assert.deepEqual(calls, [
    ['/system/file/rename', {fileId: id, version: 0, fileName: '新名称.pdf'}],
    ['/system/file/trash', {fileIds: [id]}], ['/system/file/restore', {fileIds: [id]}],
    ['/system/file/remove', {fileId: id}], ['/system/file/reference/detail', {fileId: id}],
    ['/system/file/links', {fileIds: [id], preview: true}]
  ])
})

test('权限、归属和引用共同限制文件操作', (): void => {
  const trash: {value: boolean} = ref(false)
  const can: Set<string> = new Set<string>(['download', 'rename', 'remove', 'restore', 'purge'])
  const run: Invoke = unit(files, 'availableActions actions', {trash, authorized: ref(true), can: (key: string): boolean => can.has(key),
    previewKind: (): string => 'pdf'})
  assert.deepEqual(run('actions', row), ['detail', 'rename', 'preview', 'download', 'trash'])
  assert.deepEqual(run('actions', {...row, manageable: false}), ['detail', 'preview', 'download'])
  assert.deepEqual(run('availableActions', [row, {...row, referenceCount: 1}], true), ['download', 'archive'])
  can.clear()
  assert.deepEqual(run('actions', row), ['detail'])
  trash.value = true
  can.add('restore')
  can.add('purge')
  const removed: Scope = {...row, trashTime: 'today'}
  assert.deepEqual(run('actions', row), [])
  assert.deepEqual(run('actions', removed), ['detail', 'restore', 'purge'])
  assert.deepEqual(run('actions', {...removed, uploadTime: null}), ['detail', 'restore'])
  assert.deepEqual(run('availableActions', [removed, removed], true), ['restore'])
})

test('重命名拒绝换后缀，成功只提交裁剪后的文本，失败保留输入', async (): Promise<void> => {
  const calls: unknown[][] = []
  const newName: {value: string} = ref('report.exe')
  const renaming: {value: string} = ref(id)
  const nameError: {value: string} = ref('')
  const scope: Scope = {newName, renaming, nameError, busy: ref(false), actions: (): string[] => ['rename'], load: noop,
    isNotified: (): boolean => true}
  const run: Invoke = unit(files, 'saveName', {...scope, renameFile: capture(calls)})
  await run('saveName', row)
  assert.ok(nameError.value)
  assert.equal(calls.length, 0)
  newName.value = '  Report.PDF  '
  await unit(files, 'saveName', {...scope, renameFile: async (): Promise<never> => { throw new Error('版本冲突') }})('saveName', row)
  assert.equal(renaming.value, id)
  assert.equal(nameError.value, '')
  await run('saveName', row)
  assert.deepEqual(calls, [[row, 'Report.PDF']])
  assert.equal(renaming.value, '')
})

test('选择取消不移入回收站，确认只处理当前选择', async (): Promise<void> => {
  const calls: unknown[][] = []
  let confirm: boolean = false
  const run: Invoke = unit(files, 'execute', {busy: ref(false), loading: ref(false), progress: ref(''), load: noop,
    availableActions: (): string[] => ['trash'], ask: (): boolean => confirm, changeFileTrash: capture(calls)})
  await run('execute', 'trash', [row])
  assert.equal(calls.length, 0)
  confirm = true
  await run('execute', 'trash', [row])
  assert.deepEqual(calls, [[[id], false]])
})

test('引用快速切换只保留最新文件，用户和公告导航保留长编号', async (): Promise<void> => {
  const calls: unknown[][] = []
  const references: {value: string[]} = ref<string[]>([])
  const old: PromiseWithResolvers<Scope> = Promise.withResolvers<Scope>()
  const run: Invoke = unit(files, 'readReferences openReference', {references, referenceRequest: 0, referenceError: ref(false),
    authorized: ref(true), checking: ref(false), tab: {navigateTo: capture(calls)},
    fileReferences: (key: string): Promise<Scope> => key === id ? old.promise : Promise.resolve({data: ['最新']})})
  const pending: unknown = run('readReferences', {...row, referenceCount: 1})
  await run('readReferences', {...row, referenceCount: 1, fileId: '2'})
  old.resolve({data: ['旧']})
  await pending
  assert.deepEqual(references.value, ['最新'])
  run('openReference', {businessType: 'avatar', businessId: id})
  run('openReference', {businessType: 'notice', businessId: id})
  assert.deepEqual(calls, [['/pages/work/list?type=user&id=' + id], ['/pages/work/list?type=notice&id=' + id]])
})

test('本地读取仅提交票据，云端直接 GET，拒绝过期、大小不符和过量数据', async (): Promise<void> => {
  const requests: Scope[] = []
  const link: Scope = {url: '/storage', fileId: id, expiresAt: Date.now() + 20_000}
  const run: Invoke = unit(utils, 'readFile', {UPLOAD_TIMEOUT, getToken: (): string => 'session', sessionCurrent: (): boolean => true,
    uni: {request: (request: Scope): Scope => { requests.push(request); return {statusCode: 200, data: new ArrayBuffer(3)} }}})
  await run('readFile', row, {...link, ticket: 'short'})
  await run('readFile', row, link)
  assert.deepEqual(requests.map((request: Scope): unknown[] => [request.method, request.data, request.header]), [
    ['POST', {ticket: 'short'}, undefined], ['GET', undefined, undefined]
  ])
  await assert.rejects(async (): Promise<void> => { await run('readFile', row, {...link, expiresAt: 0}) })
  await assert.rejects(async (): Promise<void> => { await run('readFile', {...row, fileSize: 4}, link) })
  await assert.rejects(async (): Promise<void> => { await run('readFile', row, link, 2) })
})

test('ZIP 重名自动编号，缺失文件单独提示，禁止越界路径和超过 100 个文件', async (): Promise<void> => {
  let bytes: ArrayBuffer = new ArrayBuffer(0)
  const run: Invoke = unit(utils, 'uniqueName maxArchiveBytes maxFiles downloadFiles', {
    Zip, ZipPassThrough, getToken: (): string => 'session', sessionCurrent: (): boolean => true,
    fileLinks: (): Map<string, Scope> => new Map<string, Scope>([[id, {expiresAt: Date.now() + 20000}]]),
    readFile: (): ArrayBuffer => new Uint8Array([1, 2, 3]).buffer,
    saveFile: (_name: string, buffer: ArrayBuffer): void => { bytes = buffer }
  })
  const failed: unknown = await run('downloadFiles', [row, row, {...row, fileName: 'missing', fileId: '2'}], true, noop)
  assert.deepEqual(failed, ['missing'])
  assert.deepEqual(Object.keys(unzipSync(new Uint8Array(bytes))), ['报告.pdf', '报告 (2).pdf'])
  assert.throws((): unknown => run('uniqueName', '../outside', new Set<string>()))
  await assert.rejects(async (): Promise<void> => { await run('downloadFiles', Array(101).fill(row), true, noop) })
  await assert.rejects(async (): Promise<void> => { await run('downloadFiles', [{fileSize: 201 * 1024 * 1024}], true, noop) })
})

test('文件预览类型和大小、格式校验', (): void => {
  const run: Invoke = unit(utils, 'previewKind')
  for (const ext of ['bmp', 'png', 'jpg']) assert.equal(run('previewKind', ext), 'image')
  assert.equal(run('previewKind', 'mp4'), 'video')
  assert.equal(run('previewKind', 'xlsx'), 'excel')
  assert.equal(run('previewKind', 'pdf'), 'pdf')
  assert.equal(run('previewKind', 'zip'), '')
  shared('validateFile', {name: 'a.PDF', size: MAX_UPLOAD_BYTES})
  for (const bad of [{size: 0}, {size: -1}, {size: MAX_UPLOAD_BYTES + 1}, {name: 'x.exe'}, {name: '../a.pdf'}]) {
    assert.throws((): unknown => shared('validateFile', {...item, ...bad}))
  }
})

test('上传进度上限、传输剩余时间和筛选首尾', (): void => {
  const run: Invoke = unit(utils, 'matchesUpload', {parseTime})
  const created: string = parseTime(task.createdAt) || ''
  assert.equal(run('matchesUpload', task, {name: 'PDF', size: '3', beginCreatedAt: created, endCreatedAt: created}), true)
  for (const bad of [{size: '0'}, {status: 'failed'}, {source: 'notice'}, {beginCreatedAt: '2999'}]) {
    assert.equal(run('matchesUpload', task, bad), false)
  }
  assert.equal(shared('uploadPercent', {...task, loaded: 3}), 99)
  assert.equal(shared('uploadPercent', {...task, size: 0}), 0)
  assert.equal(shared('uploadTimeLeft', {...task, loaded: 3, speed: 1, status: 'uploading'}), '等待确认')
  assert.equal(shared('uploadPercent', {...task, status: 'done'}), 100)
})

test('重启后只恢复近 90 天任务，等待和上传均标为中断', (): void => {
  const run: Invoke = unit(queue, 'historyWindow restore', {isUploading: (value: UploadTask): unknown => shared('isUploading', value)})
  assert.deepEqual(run('restore', [task, {...task, status: 'done'}, {...task, updatedAt: 1}], Date.now()), [
    {...task, status: 'interrupted'}, {...task, status: 'done'}
  ])
})

test('批量取消只作用于本页勾选且在途的任务', (): void => {
  const calls: UploadTask[] = []
  const selected: {value: string[]} = ref([task.id, '2', '3'])
  unit(tasks, 'cancelSelected', {selected, result: ref({data: [task, {...task, status: 'done', id: '2'}, {...task, id: '4'}]}),
    isUploading: (value: UploadTask): unknown => shared('isUploading', value),
    queue: {cancel: (value: UploadTask): void => { calls.push(value) }}})('cancelSelected')
  assert.deepEqual(calls, [task])
  assert.deepEqual(selected.value, [])
})

test('查看任务恢复回收站上下文，拒绝非资源任务或越权查看', async (): Promise<void> => {
  const calls: unknown[][] = []
  const canView: {value: boolean} = ref(false)
  const done: UploadTask = {...task, status: 'done'}
  const run: Invoke = unit(tasks, 'showFile', {canView, locating: ref(''), findUploadedFile: (): Scope => ({fileId: id, trashTime: 'today'}),
    tab: {navigateTo: capture(calls)}})
  await run('showFile', done)
  canView.value = true
  await run('showFile', {...done, source: 'avatar'})
  await run('showFile', done)
  assert.deepEqual(calls, [['/pages/work/files?fileId=' + id + '&scope=trash']])
})

test('工作台日期区间保留首尾全天，删除单个摘要不清除未提交草稿', (): void => {
  const draft: {value: Scope} = ref<Scope>({name: 'draft'})
  const calls: unknown[][] = []
  const run: Invoke = unit(filter, 'setRange same remove', {draft, props: {applied: {name: 'old'}},
    calendarOpen: ref(''), emit: capture(calls),
    clearFilters: (state: Scope, fields: {param: string}[]): void => { delete state[fields[0].param] }})
  run('setRange', {param: 'beginUploadTime', end: 'endUploadTime'}, ['2026-01-01', '2026-02-01'])
  assert.equal(draft.value.beginUploadTime, '2026-01-01 00:00:00')
  assert.equal(draft.value.endUploadTime, '2026-02-01 23:59:59')
  run('remove', {param: 'name'})
  assert.equal(draft.value.name, 'draft')
  assert.deepEqual(calls, [['search', {}, false]])
})

test('重试先按临时票据 POST 或 HEAD 探测，拒绝大小不符与存储异常', async (): Promise<void> => {
  const calls: Scope[] = []
  let statusCode: number = 200
  const run: Invoke = unit(transfer, 'uploaded', {UPLOAD_TIMEOUT, uni: {request: (request: Scope): Scope => {
    calls.push(request)
    return {statusCode, data: {data: 3}, header: {'Content-Length': '3'}}
  }}})
  assert.equal(await run('uploaded', {probeTicket: 'ticket'}, 3), true)
  assert.equal(await run('uploaded', {}, 3), true)
  assert.deepEqual(calls.map((call: Scope): unknown => call.method), ['POST', 'HEAD'])
  await assert.rejects(async (): Promise<void> => { await run('uploaded', {}, 6) })
  statusCode = 404
  assert.equal(await run('uploaded', {}, 3), false)
  statusCode = 500
  await assert.rejects(async (): Promise<void> => { await run('uploaded', {}, 3) })
})

test('申请任务凭据，H5 使用 files 数组，微信使用 filePath，409 探测已传对象', async (): Promise<void> => {
  const calls: Scope[] = []
  let exists: boolean = false
  const run: Invoke = unit(transfer, 'transfer', {apiClient: noop, guardRequest: (fn: () => Promise<unknown>): Promise<unknown> => fn(),
    UPLOAD_TIMEOUT, getUploadToken: (_client: unknown, params: Scope): Scope => {
      assert.deepEqual(params, {fileName: item.name, fileSize: item.size, sourceKey: task.source, uploadId: task.id})
      return {data: {host: '/storage', fields: [{name: 'key', value: 'k'}], key: 'k', successActionStatus: 204}}
    }, uploaded: (): boolean => exists, uni: {
      uploadFile: (params: Scope & {success: (value: Scope) => void}): Scope => {
        calls.push(params)
        params.success({statusCode: exists ? 409 : 204})
        return {onProgressUpdate: noop}
      }
    }})
  const bytes: ArrayBuffer = new ArrayBuffer(3)
  await run('transfer', task, item, bytes, {check: noop}, false)
  exists = true
  const input: File = new File([bytes], item.name)
  await run('transfer', task, {file: input}, bytes, {check: noop}, false)
  await run('transfer', task, item, bytes, {check: noop}, true)
  assert.equal(calls.length, 2)
  assert.equal(calls[0].filePath, item.path)
  assert.deepEqual(calls[1].files, [{name: 'file', file: input}])
  assert.deepEqual(calls[1].formData, {key: 'k'})
  assert.equal(calls[1].header, undefined)
})

/** 用于在内存中观察所选队列的接口。 */
interface TestQueue {
  /** 任务列表。 */
  tasks: {value: UploadTask[]}
  /** 队列创建和重试。 */
  enqueue: (selected: SelectedFile, source: string, owner: string, previous?: UploadTask) => Promise<UploadFileResult>
  /** 取消传输。 */
  cancel: (value: UploadTask) => void
}

test('队列并发上限、换号中断、重选原文件及本地元数据最小化', async (): Promise<void> => {
  const user: {id: string; token: string} = {id, token: 'fake-login-token'}
  const metadata: Map<string, string> = new Map<string, string>()
  let session: () => void = noop
  let sequence: number = 0
  const pending: PromiseWithResolvers<UploadFileResult>[] = []
  const setup: Invoke = unit(queue, 'useUploads concurrency historyWindow restore', {
    defineStore: (_key: string, create: () => TestQueue): (() => TestQueue) => create,
    useUserStore: (): typeof user => user, ref, uploadNamespace: 'test',
    watch: (state: () => unknown, listener: (value: unknown) => void): void => {
      session = (): void => listener(state())
      session()
    },
    newUploadId: (): string => String(++sequence).padStart(32, '0'),
    getToken: (): string => user.token,
    uni: {getStorageSync: (key: string): string | undefined => metadata.get(key),
      setStorageSync: (key: string, value: string): void => { metadata.set(key, value) }},
    validateFile: noop, toast: noop, isNotified: (): boolean => false,
    isUploading: (value: UploadTask): unknown => shared('isUploading', value),
    readUpload: (file: SelectedFile): Scope => ({hash: file.path, bytes: new ArrayBuffer(3)}),
    transfer: (): Promise<UploadFileResult> => {
      const value: PromiseWithResolvers<UploadFileResult> = Promise.withResolvers<UploadFileResult>()
      pending.push(value)
      return value.promise
    }
  })
  const store: TestQueue = setup('useUploads') as TestQueue
  const results: Promise<PromiseSettledResult<UploadFileResult>[]> = Promise.allSettled(Array.from({length: 4},
    (): Promise<UploadFileResult> => store.enqueue(item, 'resource', id)))
  await tick()
  assert.equal(pending.length, 3)
  assert.equal(store.tasks.value[0].status, 'waiting')
  const queued: UploadTask = store.tasks.value[0]
  const first: UploadTask = store.tasks.value[3]
  queued.modified = Date.now()
  store.cancel(queued)
  const other: File = new File(['abc'], item.name, {lastModified: queued.modified + 1})
  await assert.rejects(store.enqueue({...item, file: other}, 'resource', id, queued), /原文件/)
  const source: File = new File(['abc'], item.name, {lastModified: queued.modified})
  const resumed: Promise<UploadFileResult> = store.enqueue({...item, file: source}, 'resource', id, queued)
  const cancelled: Promise<void> = assert.rejects(resumed, /取消/)
  store.cancel(first)
  pending[0].resolve({key: 'ignored', url: ''})
  await tick()
  assert.equal(first.status, 'cancelled')
  assert.equal(pending.length, 4)
  await assert.rejects(store.enqueue({...item, name: 'other.pdf'}, 'resource', id, first), /原文件/)
  const retry: Promise<UploadFileResult> = store.enqueue({...item, path: 'mismatch'}, 'resource', id, first)
  pending[1].resolve({key: 'result', url: ''})
  await assert.rejects(retry, /原文件/)
  user.id = '2'
  user.token = 'another-login-token'
  session()
  assert.equal(store.tasks.value.length, 0)
  await cancelled
  assert.equal((await results).filter((result: PromiseSettledResult<UploadFileResult>): boolean => result.status === 'fulfilled').length, 1)
  const saved: string = metadata.get('test:' + id) || ''
  assert.match(saved, /interrupted/)
  assert.doesNotMatch(saved, /login-token|"path"|"file"|"ticket"/)
  for (const request of pending) request.resolve({key: '', url: ''})
  await tick()
  assert.equal(store.tasks.value.length, 0)
})
