import {uploadError} from '@shared/error-code'
import {MAX_UPLOAD_BYTES} from '@shared/constants/request'
import type {ComputedRef, ToRefs} from 'vue'
import type {SetupStoreDefinition} from 'pinia'
import Cookies from 'js-cookie'
import {defineStore} from 'pinia'
import axios from 'axios'
import {ElMessage} from 'element-plus'
import {sha256} from '@noble/hashes/sha2.js'
import {bytesToHex} from '@noble/hashes/utils.js'
import {transferFile} from '@/api/common'
import {getToken} from '@/utils/auth'
import type {UploadFileResult, UploadSource, UploadTask} from '@/types/api/common'

export {uploadSources, uploadStatuses} from '@shared/table-filters'
/** 单个上传文件的大小上限，单位为字节。 */
export const uploadLimit: number = MAX_UPLOAD_BYTES
/** 上传队列接受的文件扩展名，使用不带点的小写形式。 */
export const allowedExtensions: string[] = ['bmp', 'gif', 'jpg', 'jpeg', 'png', 'doc', 'docx', 'xls', 'xlsx', 'ppt', 'pptx',
    'txt', 'rar', 'zip', 'gz', 'bz2', 'mp4', 'avi', 'rmvb', 'pdf']
/** 浏览器上传队列可并行执行的最大任务数。 */
const concurrency: number = 3
/** 从最后更新起保留上传记录的时长，单位为毫秒。 */
const keepTime: number = 90 * 24 * 60 * 60 * 1000
/** 按应用部署路径、接口地址和名称隔离的本地上传记录及锁前缀。 */
const namespace: string = ['ruoyi-uploads', import.meta.env.BASE_URL, import.meta.env.VITE_APP_BASE_API, import.meta.env.VITE_APP_TITLE].join(':')
/** 当前标签页的上传会话标识，用于识别其他页面仍在执行的任务。 */
const session: string = bytesToHex(crypto.getRandomValues(new Uint8Array(16)))

/**
 * 判断上传任务是否仍在队列中。
 *
 * @param task - 上传任务
 * @returns 等待上传或正在上传时为 true
 */
export function isUploading(task: UploadTask): boolean {
    return task.status === 'waiting' || task.status === 'uploading'
}

/**
 * 计算文件上传进度，等待存储确认时最多显示 99%。
 *
 * @param task - 上传任务
 * @returns 整数百分比，已完成时为 100
 */
export function uploadPercent(task: UploadTask): number {
    return task.status === 'done' ? 100 : Math.min(99, Math.floor(100 * task.loaded / task.size))
}

import {fileSizeLabel} from '@shared/ui-fields'
export {fileSizeLabel}

/**
 * 根据传输速度估算剩余时间。
 *
 * @param task - 上传任务
 * @returns 剩余时间、等待确认提示或占位符
 */
export function uploadTimeLeft(task: UploadTask): string {
    if (task.status !== 'uploading' || !task.speed) return '—'
    if (task.loaded === task.size) return '等待确认'
    const seconds: number = Math.ceil((task.size - task.loaded) / task.speed)
    return seconds < 60 ? seconds + ' 秒' : Math.floor(seconds / 60) + ' 分 ' + seconds % 60 + ' 秒'
}

/** 当前标签页持有的上传任务运行状态，不持久化原文件和回调。 */
interface UploadJob {
    /** 待上传的原文件 */
    file: File
    /** 中止签名请求和文件传输的控制器 */
    controller: AbortController
    /** 是否已占用队列槽位 */
    started?: boolean
    /** 本次是否为重试 */
    retry: boolean
    /** 交付上传结果的回调 */
    resolve: (value: UploadFileResult) => void
    /** 通知调用方任务失败的回调 */
    reject: (error: Error) => void
}

/** 本标签页运行中的上传任务，原文件、控制器和回调仅存于内存。 */
const jobs: Map<string, UploadJob> = new Map<string, UploadJob>()
/** 为重试暂存的本地文件，按任务编号索引。 */
const retryFiles: Map<string, File> = new Map<string, File>()
/** 已占用的并发上传槽位编号。 */
const slots: Set<number> = new Set<number>()
let history: Promise<IDBDatabase | null> = Promise.resolve(null)
let releaseSession: (() => void) | undefined
let warned: boolean = false
let sessionToken: string | undefined

/**
 * 在当前页面首次无法保存上传记录时发出提示。
 */
function storageUnavailable(): void {
    if (!warned) ElMessage.warning('浏览器无法保存上传记录')
    warned = true
}

/**
 * 打开当前用户独立的 IndexedDB 上传记录库。
 *
 * @param owner - 上传任务所属用户编号
 * @returns 可用的数据库连接，打开失败时为 null
 */
function openHistory(owner: string): Promise<IDBDatabase | null> {
    return new Promise<IDBDatabase | null>((resolve: (value: IDBDatabase | PromiseLike<IDBDatabase | null> | null) => void, reject: (reason?: unknown) => void): void => {
        const open: IDBOpenDBRequest = indexedDB.open(namespace + ':' + owner, 1)
        open.onupgradeneeded = (): IDBObjectStore => open.result.createObjectStore('tasks', {keyPath: 'id'})
        open.onsuccess = (): void => resolve(open.result)
        open.onerror = (): void => reject(open.error)
        open.onblocked = (): void => reject()
    }).catch((): null => {
        storageUnavailable()
        return null
    })
}

/**
 * 仅持久化上传任务元数据，省略凭据和运行时文件。
 *
 * @param task - 需要持久化的上传任务
 * @param remove - 为 true 时删除该记录
 * @returns 记录处理结束后的任务，存储不可用时跳过
 */
async function saveHistory(task: UploadTask, remove: boolean = false): Promise<void> {
    // 快照限定元数据字段，传输速率属于本次会话。
    const {id, name, size, hash, modified, createdAt, updatedAt, source, status, loaded, error, session}: typeof task = task
    const record: UploadTask = {id, name, size, hash, modified, createdAt, updatedAt, source, status, loaded, error, session, speed: 0}
    const db: IDBDatabase | null = await history
    if (!db) return
    try {
        await new Promise<void>((resolve: (value: void | PromiseLike<void>) => void, reject: (reason?: unknown) => void): void => {
            const tx: IDBTransaction = db.transaction('tasks', 'readwrite')
            const table: IDBObjectStore = tx.objectStore('tasks')
            if (remove) table.delete(id)
            else table.put(record)
            tx.oncomplete = (): void => resolve()
            tx.onabort = (): void => reject(tx.error)
        })
    } catch {
        storageUnavailable()
    }
}

/**
 * 计算文件内容摘要，供重试时核对用户重选的文件。
 *
 * @param file - 待核对的文件
 * @returns 十六进制 SHA-256 摘要
 */
async function digest(file: File): Promise<string> {
    const buffer: ArrayBuffer = await file.arrayBuffer()
    return bytesToHex(crypto.subtle ? new Uint8Array(await crypto.subtle.digest('SHA-256', buffer)) : sha256(new Uint8Array(buffer)))
}

/**
 * 校验文件的字节数、文件名和允许的扩展名，不符合时抛出错误。
 *
 * @param file - 待入队文件
 */
function validateFile(file: File): void {
    if (!file.size) throw new Error('不能上传空文件')
    if (file.size > uploadLimit) throw new Error('文件大小不能超过 10 MB')
    if (file.name.length > 255 || /[\/\\:*?"<>|\x00-\x1f]/.test(file.name)) throw new Error('文件名不正确')
    if (!file.name.includes('.') || !allowedExtensions.includes(file.name.split('.').pop()!.toLowerCase())) {
        throw new Error('文件格式不正确')
    }
}


/** 侧栏展开、动画及可见性状态。 */
export interface SidebarState {
    /** 侧栏是否展开 */
    opened: boolean
    /** 是否跳过切换动画 */
    withoutAnimation: boolean
    /** 是否隐藏整个侧栏 */
    hide: boolean
}

/**
 * PC 布局尺寸选项。
 *
 * @see {@link getLayoutSize}
 */
export type LayoutSize = 'large' | 'default' | 'small'

/**
 * 读取 PC 端布局尺寸偏好。
 *
 * @returns 已保存的尺寸值，缺省时为 default
 */
export function getLayoutSize(): LayoutSize {
    const size: string | undefined = Cookies.get('size')
    return size === 'large' || size === 'small' ? size : 'default'
}

/** 当前用户的上传记录和 PC 布局状态。 */
interface AppState {
    /** 上传记录所属用户编号 */
    uploadOwner: string
    /** 当前账号的上传任务列表 */
    uploadTasks: UploadTask[]
    /** 成功上传资源后供文件列表检测变化的计数 */
    uploadVersion: number
    /** 侧栏状态 */
    sidebar: SidebarState
    /** 当前设备布局 */
    device: string
    /**
     * 组件尺寸偏好
     *
     * @see {@link LayoutSize}
     */
    size: LayoutSize
}

/** 应用状态及上传队列、布局操作。 */
type AppSetup = ToRefs<AppState> & {
    /** 处于排队或传输状态的任务 */
    activeUploads: ComputedRef<UploadTask[]>
    /**
     * 切换用户时中断旧任务，按新账号恢复未过期的上传记录。
     *
     * @param owner - 当前用户编号，退出登录时传空字符串
     * @returns 账号切换和历史任务恢复流程完成后的任务
     */
    switchUploadUser(owner: string): Promise<void>
    /**
     * 校验文件并排队传输，重试时复用原任务编号。
     *
     * @param file - 待上传文件
     * @param source - 业务来源
     * @param previous - 需要重试的原任务
     * @returns 上传成功后的对象键和访问地址
     */
    enqueueUpload(file: File, source: UploadSource, previous?: UploadTask): Promise<UploadFileResult>
    /**
     * 按并发上限调度等待中的任务。
     */
    runUploadQueue(): void
    /**
     * 中止等待或传输中的任务。
     *
     * @param task - 待中止的任务
     * @param interrupted - 是否将任务记为中断，默认标为主动取消
     */
    cancelUpload(task: UploadTask, interrupted?: boolean): void
    /**
     * 判断重试时是否需要用户重新选择文件。
     *
     * @param task - 待重试的任务
     * @returns 是否缺少可复用的原始文件
     */
    needsUploadFile(task: UploadTask): boolean
    /**
     * 判断重试头像时是否需要重新裁剪。
     *
     * @param task - 待重试的任务
     * @returns 是否需要重新提供头像文件
     */
    needsAvatarCrop(task: UploadTask): boolean
    /**
     * 移除原头像上传任务。
     *
     * @param task - 准备重新上传的头像任务
     * @returns 原任务移除完毕后的操作
     */
    removeAvatarTask(task: UploadTask): Promise<void>
    /**
     * 校验重试文件并重新发起传输。
     *
     * @param task - 待重试的历史任务
     * @param selected - 重新选择的原文件
     * @returns 本次上传结果
     */
    retryUpload(task: UploadTask, selected?: File): Promise<UploadFileResult>
    /**
     * 清除已完成的上传历史记录。
     */
    clearCompletedUploads(): void
    /**
     * 切换侧栏展开状态。
     *
     * @param withoutAnimation - 是否跳过切换动画
     * @returns 存在隐藏限制时返回 false
     */
    toggleSideBar(withoutAnimation?: boolean): false | undefined
    /**
     * 收起侧栏。
     *
     * @param options - 包含是否跳过动画的配置
     */
    closeSideBar(options: {withoutAnimation?: boolean}): void
    /**
     * 切换当前布局设备类型。
     *
     * @param device - 目标设备类型
     */
    toggleDevice(device: string): void
    /**
     * 更新布局组件尺寸。
     *
     * @param size - 目标尺寸
     */
    setSize(size: LayoutSize): void
    /**
     * 更新侧栏整体隐藏状态。
     *
     * @param status - 是否隐藏侧栏
     */
    toggleSideBarHide(status: boolean): void
}

/** 管理上传队列、用户切换与侧栏布局的 PC 应用状态。 */
const useAppStore: SetupStoreDefinition<'app', AppSetup> = defineStore<'app', AppSetup>('app', (): AppSetup => {
    const state: AppState = reactive<AppState>({
        uploadOwner: '',
        uploadTasks: [],
        uploadVersion: 0,
        sidebar: {
            opened: Cookies.get('sidebarStatus') ? !!+Cookies.get('sidebarStatus')! : true,
            withoutAnimation: false,
            hide: false
        },
        device: 'desktop',
        size: getLayoutSize()
    })
    const activeUploads: ComputedRef<UploadTask[]> = computed<UploadTask[]>((): UploadTask[] => state.uploadTasks.filter(isUploading))

    async function switchUploadUser(owner: string): Promise<void> {
        if (owner === state.uploadOwner) return
        for (const task of state.uploadTasks.filter(isUploading)) cancelUpload(task, true)
        retryFiles.clear()
        releaseSession?.()
        releaseSession = undefined
        void history.then((db: IDBDatabase | null): void => db?.close())
        history = Promise.resolve(null)
        sessionToken = owner ? getToken() : undefined
        state.uploadOwner = owner
        state.uploadTasks = []
        state.uploadVersion = 0
        if (!owner) return
        const opening: Promise<IDBDatabase | null> = history = openHistory(owner)
        const db: IDBDatabase | null = await opening
        if (!db || opening !== history) return
        try {
            // 同一账号其他标签页仍在运行的任务不标成中断，也不抢占其上传。
            const locks: LockManager = navigator.locks
            if (locks) {
                void locks.request(namespace + ':active:' + session, (): Promise<void> => new Promise<void>((resolve: (value: void | PromiseLike<void>) => void): void => {
                    if (opening !== history) return resolve()
                    releaseSession = resolve
                }))
            }
            const items: UploadTask[] = await new Promise<UploadTask[]>((resolve: (value: UploadTask[] | PromiseLike<UploadTask[]>) => void, reject: (reason?: unknown) => void): void => {
                const read: IDBRequest<UploadTask[]> = db.transaction('tasks').objectStore('tasks').getAll()
                read.onsuccess = (): void => resolve(read.result)
                read.onerror = (): void => reject(read.error)
            })
            const held: LockInfo[] = (await locks?.query())?.held || []
            if (opening !== history || owner !== state.uploadOwner) return
            const known: Set<string> = new Set<string>(state.uploadTasks.map((t: UploadTask): string => t.id))
            for (const item of items) {
                if (known.has(item.id)) continue
                if (Date.now() - item.updatedAt > keepTime) {
                    void saveHistory(item, true)
                    continue
                }
                if (isUploading(item)) {
                    if (held.some((lock: LockInfo): boolean => lock.name === namespace + ':active:' + item.session)) continue
                    item.status = 'interrupted'
                    void saveHistory(item)
                }
                state.uploadTasks.push(item)
            }
            state.uploadTasks.sort((a: UploadTask, b: UploadTask): number => b.createdAt - a.createdAt)
        } catch {
            if (owner === state.uploadOwner) storageUnavailable()
        }
    }

    async function enqueueUpload(file: File, source: UploadSource, previous?: UploadTask): Promise<UploadFileResult> {
        validateFile(file)
        if (!state.uploadOwner || !sessionToken || sessionToken !== getToken()) throw new Error('请重新登录')
        const id: string = previous?.id || bytesToHex(crypto.getRandomValues(new Uint8Array(16)))
        if (previous && (previous.status === 'done' || jobs.has(id) || !state.uploadTasks.includes(previous))) {
            throw new Error('任务状态已变更')
        }
        if (!previous) {
            state.uploadTasks.unshift({
                id, session, source, name: file.name, size: file.size, modified: file.lastModified,
                hash: '', status: 'waiting', speed: 0, loaded: 0, error: '',
                createdAt: Date.now(), updatedAt: Date.now()
            })
        }
        const task: UploadTask = previous || state.uploadTasks[0]
        Object.assign(task, {session, status: 'waiting', updatedAt: Date.now(), error: '', speed: 0, loaded: 0})
        retryFiles.delete(id)
        void saveHistory(task)
        return new Promise<UploadFileResult>((resolve: (value: UploadFileResult | PromiseLike<UploadFileResult>) => void, reject: (reason?: unknown) => void): void => {
            jobs.set(id, {file, controller: new AbortController(), retry: !!previous, resolve, reject})
            runUploadQueue()
        })
    }

    function runUploadQueue(): void {
        for (let slot: number = 0; slot < concurrency; slot++) {
            if (slots.has(slot)) continue
            const task: UploadTask | undefined = [...state.uploadTasks].reverse().find((t: UploadTask): boolean => t.status === 'waiting' && jobs.has(t.id) && !jobs.get(t.id)!.started)
            if (!task) break
            const job: UploadJob = jobs.get(task.id)!
            job.started = true
            slots.add(slot)
            const {signal}: typeof job.controller = job.controller
            const execute: () => Promise<UploadFileResult> = async (): Promise<UploadFileResult> => {
                signal.throwIfAborted()
                task.status = 'uploading'
                if (!task.hash) task.hash = await digest(job.file)
                signal.throwIfAborted()
                await saveHistory(task)
                signal.throwIfAborted()
                if (sessionToken !== getToken()) throw new Error('请重新登录')
                const start: number = performance.now()
                return transferFile(task, job.file, job.retry, signal, (loaded: number): void => {
                    if (signal.aborted || task.status !== 'uploading') return
                    task.loaded = loaded
                    task.speed = Math.round(loaded * 1000 / Math.max(1, performance.now() - start))
                })
            }
            const run: Promise<UploadFileResult> | Promise<Promise<UploadFileResult>> = navigator.locks
                ? navigator.locks.request(namespace + ':slot:' + slot, {signal}, execute)
                : execute()
            void run.then(async (result: UploadFileResult | Promise<UploadFileResult>): Promise<void> => {
                if (signal.aborted) return
                task.loaded = task.size
                task.status = 'done'
                if (task.source === 'resource') state.uploadVersion++
                job.resolve(await result)
            }).catch((error: unknown): void => {
                if (signal.aborted) return
                task.status = 'failed'
                task.error = axios.isAxiosError(error)
                    ? (error.response ? '文件存储请求失败 (' + error.response.status + ')' : '网络异常')
                    : error instanceof Error ? error.message : uploadError
                retryFiles.set(task.id, job.file)
                job.reject(new Error(task.error))
            }).finally((): void => {
                if (jobs.get(task.id) === job) {
                    jobs.delete(task.id)
                    task.updatedAt = Date.now()
                    task.speed = 0
                    void saveHistory(task)
                }
                slots.delete(slot)
                runUploadQueue()
            })
        }
    }

    function cancelUpload(task: UploadTask, interrupted: boolean = false): void {
        const job: UploadJob | undefined = jobs.get(task.id)
        if (!job || !isUploading(task)) return
        jobs.delete(task.id)
        job.controller.abort()
        task.status = interrupted ? 'interrupted' : 'cancelled'
        task.speed = 0
        task.updatedAt = Date.now()
        if (!interrupted) retryFiles.set(task.id, job.file)
        void saveHistory(task)
        job.reject(new axios.CanceledError('上传已取消'))
    }

    function needsUploadFile(task: UploadTask): boolean {
        return !retryFiles.has(task.id)
    }

    // 头像仅在本次会话持有裁剪后的 PNG，刷新后无法用原图重建同一文件。
    function needsAvatarCrop(task: UploadTask): boolean {
        return task.source === 'avatar' && !isUploading(task) && task.status !== 'done' && needsUploadFile(task)
    }

    async function removeAvatarTask(task: UploadTask): Promise<void> {
        if (!needsAvatarCrop(task) || !state.uploadTasks.includes(task)) return
        await saveHistory(task, true)
        const index: number = state.uploadTasks.indexOf(task)
        if (index >= 0) state.uploadTasks.splice(index, 1)
    }

    async function retryUpload(task: UploadTask, selected?: File): Promise<UploadFileResult> {
        const file: File | undefined = selected || retryFiles.get(task.id)
        if (!file || task.name !== file.name || task.size !== file.size
                || (task.hash ? task.hash !== await digest(file) : task.modified !== file.lastModified)) {
            throw new Error('请选择原文件')
        }
        return enqueueUpload(file, task.source, task)
    }

    function clearCompletedUploads(): void {
        for (const task of state.uploadTasks.filter((t: UploadTask): boolean => t.status === 'done')) void saveHistory(task, true)
        state.uploadTasks = state.uploadTasks.filter((t: UploadTask): boolean => t.status !== 'done')
    }

    function toggleSideBar(withoutAnimation?: boolean): false | undefined {
        if (state.sidebar.hide) {
            return false
        }
        state.sidebar.opened = !state.sidebar.opened
        state.sidebar.withoutAnimation = withoutAnimation || false
        if (state.sidebar.opened) {
            Cookies.set('sidebarStatus', '1')
        } else {
            Cookies.set('sidebarStatus', '0')
        }
    }

    function closeSideBar({withoutAnimation}: { withoutAnimation?: boolean }): void {
        Cookies.set('sidebarStatus', '0')
        state.sidebar.opened = false
        state.sidebar.withoutAnimation = withoutAnimation || false
    }

    function toggleDevice(device: string): void {
        state.device = device
    }

    function setSize(size: LayoutSize): void {
        state.size = size
        Cookies.set('size', size)
    }

    function toggleSideBarHide(status: boolean): void {
        state.sidebar.hide = status
    }

    return {
        ...toRefs(state), activeUploads, switchUploadUser, enqueueUpload, runUploadQueue, cancelUpload,
        needsUploadFile, needsAvatarCrop, removeAvatarTask, retryUpload, clearCompletedUploads, toggleSideBar, closeSideBar, toggleDevice,
        setSize, toggleSideBarHide
    }
})

export default useAppStore
