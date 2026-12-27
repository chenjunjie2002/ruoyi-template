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
export const uploadLimit: number = MAX_UPLOAD_BYTES
export const allowedExtensions: string[] = ['bmp', 'gif', 'jpg', 'jpeg', 'png', 'doc', 'docx', 'xls', 'xlsx', 'ppt', 'pptx',
    'txt', 'rar', 'zip', 'gz', 'bz2', 'mp4', 'avi', 'rmvb', 'pdf']
const concurrency: number = 3
const keepTime: number = 90 * 24 * 60 * 60 * 1000
const namespace: string = ['ruoyi-uploads', import.meta.env.BASE_URL, import.meta.env.VITE_APP_BASE_API, import.meta.env.VITE_APP_TITLE].join(':')
const session: string = bytesToHex(crypto.getRandomValues(new Uint8Array(16)))

export function isUploading(task: UploadTask): boolean {
    return task.status === 'waiting' || task.status === 'uploading'
}

export function uploadPercent(task: UploadTask): number {
    return task.status === 'done' ? 100 : Math.min(99, Math.floor(100 * task.loaded / task.size))
}

import {fileSizeLabel} from '@shared/ui-fields'
export {fileSizeLabel}

export function uploadTimeLeft(task: UploadTask): string {
    if (task.status !== 'uploading' || !task.speed) return '—'
    if (task.loaded === task.size) return '等待确认'
    const seconds: number = Math.ceil((task.size - task.loaded) / task.speed)
    return seconds < 60 ? seconds + ' 秒' : Math.floor(seconds / 60) + ' 分 ' + seconds % 60 + ' 秒'
}

interface UploadJob {
    file: File
    controller: AbortController
    started?: boolean
    retry: boolean
    resolve: (value: UploadFileResult) => void
    reject: (error: Error) => void
}

// File、控制器、回调仅在发起上传的标签页中存活，不能进入 Pinia 持久化状态。
const jobs: Map<string, UploadJob> = new Map<string, UploadJob>()
const retryFiles: Map<string, File> = new Map<string, File>()
const slots: Set<number> = new Set<number>()
let history: Promise<IDBDatabase | null> = Promise.resolve(null)
let releaseSession: (() => void) | undefined
let warned: boolean = false
let sessionToken: string | undefined

function storageUnavailable(): void {
    if (!warned) ElMessage.warning('浏览器无法保存上传记录')
    warned = true
}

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

async function digest(file: File): Promise<string> {
    const buffer: ArrayBuffer = await file.arrayBuffer()
    return bytesToHex(crypto.subtle ? new Uint8Array(await crypto.subtle.digest('SHA-256', buffer)) : sha256(new Uint8Array(buffer)))
}

function validateFile(file: File): void {
    if (!file.size) throw new Error('不能上传空文件')
    if (file.size > uploadLimit) throw new Error('文件大小不能超过 10 MB')
    if (file.name.length > 255 || /[\/\\:*?"<>|\x00-\x1f]/.test(file.name)) throw new Error('文件名不正确')
    if (!file.name.includes('.') || !allowedExtensions.includes(file.name.split('.').pop()!.toLowerCase())) {
        throw new Error('文件格式不正确')
    }
}


export interface SidebarState {
    opened: boolean
    withoutAnimation: boolean
    hide: boolean
}

export type LayoutSize = 'large' | 'default' | 'small'

export function getLayoutSize(): LayoutSize {
    const size: string | undefined = Cookies.get('size')
    return size === 'large' || size === 'small' ? size : 'default'
}

interface AppState {
    uploadOwner: string
    uploadTasks: UploadTask[]
    uploadVersion: number
    sidebar: SidebarState
    device: string
    size: LayoutSize
}

type AppSetup = ToRefs<AppState> & {
    activeUploads: ComputedRef<UploadTask[]>
    switchUploadUser(owner: string): Promise<void>
    enqueueUpload(file: File, source: UploadSource, previous?: UploadTask): Promise<UploadFileResult>
    runUploadQueue(): void
    cancelUpload(task: UploadTask, interrupted?: boolean): void
    needsUploadFile(task: UploadTask): boolean
    needsAvatarCrop(task: UploadTask): boolean
    removeAvatarTask(task: UploadTask): Promise<void>
    retryUpload(task: UploadTask, selected?: File): Promise<UploadFileResult>
    clearCompletedUploads(): void
    toggleSideBar(withoutAnimation?: boolean): false | undefined
    closeSideBar(options: {withoutAnimation?: boolean}): void
    toggleDevice(device: string): void
    setSize(size: LayoutSize): void
    toggleSideBarHide(status: boolean): void
}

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
                    : error instanceof Error ? error.message : '上传失败'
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
