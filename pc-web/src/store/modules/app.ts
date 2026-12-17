import Cookies from 'js-cookie'
import {defineStore} from 'pinia'
import axios from 'axios'
import {ElMessage} from 'element-plus'
import {sha256} from '@noble/hashes/sha2.js'
import {bytesToHex} from '@noble/hashes/utils.js'
import {transferFile} from '@/api/common'
import {getToken} from '@/utils/auth'
import type {UploadFileResult, UploadSource, UploadTask} from '@/types/api/common'

export {uploadSources, uploadStatuses} from '../../../../table-filters.js'
export const uploadLimit = 10 * 1024 * 1024
export const allowedExtensions = ['bmp', 'gif', 'jpg', 'jpeg', 'png', 'doc', 'docx', 'xls', 'xlsx', 'ppt', 'pptx',
    'txt', 'rar', 'zip', 'gz', 'bz2', 'mp4', 'avi', 'rmvb', 'pdf']
const concurrency = 3
const keepTime = 90 * 24 * 60 * 60 * 1000
const namespace = ['ruoyi-uploads', import.meta.env.BASE_URL, import.meta.env.VITE_APP_BASE_API, import.meta.env.VITE_APP_TITLE].join(':')
const session = bytesToHex(crypto.getRandomValues(new Uint8Array(16)))

export function isUploading(task: UploadTask) {
    return task.status === 'waiting' || task.status === 'uploading'
}

export function uploadPercent(task: UploadTask) {
    return task.status === 'done' ? 100 : Math.min(99, Math.floor(100 * task.loaded / task.size))
}

export function fileSizeLabel(value: number | null) {
    if (value == null) return '—'
    if (value < 1024) return value + ' B'
    if (value < 1024 * 1024) return (value / 1024).toFixed(1) + ' KB'
    return (value / 1024 / 1024).toFixed(2) + ' MB'
}

export function uploadTimeLeft(task: UploadTask) {
    if (task.status !== 'uploading' || !task.speed) return '—'
    if (task.loaded === task.size) return '等待确认'
    const seconds = Math.ceil((task.size - task.loaded) / task.speed)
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
const jobs = new Map<string, UploadJob>()
const retryFiles = new Map<string, File>()
const slots = new Set<number>()
let history: Promise<IDBDatabase | null> = Promise.resolve(null)
let releaseSession: (() => void) | undefined
let warned = false
let sessionToken: string | undefined

function storageUnavailable() {
    if (!warned) ElMessage.warning('浏览器无法保存上传记录')
    warned = true
}

function openHistory(owner: string) {
    return new Promise<IDBDatabase | null>((resolve, reject) => {
        const open = indexedDB.open(namespace + ':' + owner, 1)
        open.onupgradeneeded = () => open.result.createObjectStore('tasks', {keyPath: 'id'})
        open.onsuccess = () => resolve(open.result)
        open.onerror = () => reject(open.error)
        open.onblocked = () => reject()
    }).catch(() => {
        storageUnavailable()
        return null
    })
}

async function saveHistory(task: UploadTask, remove = false) {
    // 快照限定元数据字段，传输速率属于本次会话。
    const {id, name, size, hash, modified, createdAt, updatedAt, source, status, loaded, error, session} = task
    const record: UploadTask = {id, name, size, hash, modified, createdAt, updatedAt, source, status, loaded, error, session, speed: 0}
    const db = await history
    if (!db) return
    try {
        await new Promise<void>((resolve, reject) => {
            const tx = db.transaction('tasks', 'readwrite')
            const table = tx.objectStore('tasks')
            if (remove) table.delete(id)
            else table.put(record)
            tx.oncomplete = () => resolve()
            tx.onabort = () => reject(tx.error)
        })
    } catch {
        storageUnavailable()
    }
}

async function digest(file: File) {
    const buffer = await file.arrayBuffer()
    return bytesToHex(crypto.subtle ? new Uint8Array(await crypto.subtle.digest('SHA-256', buffer)) : sha256(new Uint8Array(buffer)))
}

function validateFile(file: File) {
    if (!file.size) throw new Error('不能上传空文件')
    if (file.size > uploadLimit) throw new Error('文件大小不能超过 10 MB')
    if (file.name.length > 255 || /[\/\\:*?"<>|\x00-\x1f]/.test(file.name)) throw new Error('文件名不正确')
    if (!file.name.includes('.') || !allowedExtensions.includes(file.name.split('.').pop()!.toLowerCase())) {
        throw new Error('文件格式不正确')
    }
}


interface SidebarState {
    opened: boolean
    withoutAnimation: boolean
    hide: boolean
}

interface AppState {
    uploadOwner: string
    uploadTasks: UploadTask[]
    uploadVersion: number
    sidebar: SidebarState
    device: string
    size: string
}

const useAppStore = defineStore(
    'app',
    {
        state: (): AppState => ({
            uploadOwner: '',
            uploadTasks: [],
            uploadVersion: 0,
            sidebar: {
                opened: Cookies.get('sidebarStatus') ? !!+Cookies.get('sidebarStatus')! : true,
                withoutAnimation: false,
                hide: false
            },
            device: 'desktop',
            size: Cookies.get('size') || 'default'
        }),
        getters: {
            activeUploads: state => state.uploadTasks.filter(isUploading)
        },
        actions: {
            async switchUploadUser(owner: string) {
                if (owner === this.uploadOwner) return
                for (const task of this.uploadTasks.filter(isUploading)) this.cancelUpload(task, true)
                retryFiles.clear()
                releaseSession?.()
                releaseSession = undefined
                void history.then(db => db?.close())
                history = Promise.resolve(null)
                sessionToken = owner ? getToken() : undefined
                this.uploadOwner = owner
                this.uploadTasks = []
                this.uploadVersion = 0
                if (!owner) return
                const opening = history = openHistory(owner)
                const db = await opening
                if (!db || opening !== history) return
                try {
                    // 同一账号其他标签页仍在运行的任务不标成中断，也不抢占其上传。
                    const locks = navigator.locks
                    if (locks) {
                        void locks.request(namespace + ':active:' + session, () => new Promise<void>(resolve => {
                            if (opening !== history) return resolve()
                            releaseSession = resolve
                        }))
                    }
                    const items = await new Promise<UploadTask[]>((resolve, reject) => {
                        const read = db.transaction('tasks').objectStore('tasks').getAll()
                        read.onsuccess = () => resolve(read.result)
                        read.onerror = () => reject(read.error)
                    })
                    const held = (await locks?.query())?.held || []
                    if (opening !== history || owner !== this.uploadOwner) return
                    const known = new Set(this.uploadTasks.map((t: UploadTask) => t.id))
                    for (const item of items) {
                        if (known.has(item.id)) continue
                        if (Date.now() - item.updatedAt > keepTime) {
                            void saveHistory(item, true)
                            continue
                        }
                        if (isUploading(item)) {
                            if (held.some(lock => lock.name === namespace + ':active:' + item.session)) continue
                            item.status = 'interrupted'
                            void saveHistory(item)
                        }
                        this.uploadTasks.push(item)
                    }
                    this.uploadTasks.sort((a: UploadTask, b: UploadTask) => b.createdAt - a.createdAt)
                } catch {
                    if (owner === this.uploadOwner) storageUnavailable()
                }
            },
            async enqueueUpload(file: File, source: UploadSource, previous?: UploadTask): Promise<UploadFileResult> {
                validateFile(file)
                if (!this.uploadOwner || !sessionToken || sessionToken !== getToken()) throw new Error('请重新登录')
                const id = previous?.id || bytesToHex(crypto.getRandomValues(new Uint8Array(16)))
                if (previous && (previous.status === 'done' || jobs.has(id) || !this.uploadTasks.includes(previous))) {
                    throw new Error('任务状态已变更')
                }
                if (!previous) {
                    this.uploadTasks.unshift({
                        id, session, source, name: file.name, size: file.size, modified: file.lastModified,
                        hash: '', status: 'waiting', speed: 0, loaded: 0, error: '',
                        createdAt: Date.now(), updatedAt: Date.now()
                    })
                }
                const task = previous || this.uploadTasks[0]
                Object.assign(task, {session, status: 'waiting', updatedAt: Date.now(), error: '', speed: 0, loaded: 0})
                retryFiles.delete(id)
                void saveHistory(task)
                return new Promise<UploadFileResult>((resolve, reject) => {
                    jobs.set(id, {file, controller: new AbortController(), retry: !!previous, resolve, reject})
                    this.runUploadQueue()
                })
            },
            runUploadQueue() {
                for (let slot = 0; slot < concurrency; slot++) {
                    if (slots.has(slot)) continue
                    const task = [...this.uploadTasks].reverse().find(t => t.status === 'waiting' && jobs.has(t.id) && !jobs.get(t.id)!.started)
                    if (!task) break
                    const job = jobs.get(task.id)!
                    job.started = true
                    slots.add(slot)
                    const {signal} = job.controller
                    const execute = async () => {
                        signal.throwIfAborted()
                        task.status = 'uploading'
                        if (!task.hash) task.hash = await digest(job.file)
                        signal.throwIfAborted()
                        await saveHistory(task)
                        signal.throwIfAborted()
                        if (sessionToken !== getToken()) throw new Error('请重新登录')
                        const start = performance.now()
                        return transferFile(task, job.file, job.retry, signal, loaded => {
                            if (signal.aborted || task.status !== 'uploading') return
                            task.loaded = loaded
                            task.speed = Math.round(loaded * 1000 / Math.max(1, performance.now() - start))
                        })
                    }
                    const run = navigator.locks
                        ? navigator.locks.request(namespace + ':slot:' + slot, {signal}, execute)
                        : execute()
                    void run.then(async result => {
                        if (signal.aborted) return
                        task.loaded = task.size
                        task.status = 'done'
                        if (task.source === 'resource') this.uploadVersion++
                        job.resolve(await result)
                    }).catch(error => {
                        if (signal.aborted) return
                        task.status = 'failed'
                        task.error = axios.isAxiosError(error)
                            ? (error.response ? 'OSS 请求失败 (' + error.response.status + ')' : '网络异常')
                            : error instanceof Error ? error.message : '上传失败'
                        retryFiles.set(task.id, job.file)
                        job.reject(new Error(task.error))
                    }).finally(() => {
                        if (jobs.get(task.id) === job) {
                            jobs.delete(task.id)
                            task.updatedAt = Date.now()
                            task.speed = 0
                            void saveHistory(task)
                        }
                        slots.delete(slot)
                        this.runUploadQueue()
                    })
                }
            },
            cancelUpload(task: UploadTask, interrupted = false) {
                const job = jobs.get(task.id)
                if (!job || !isUploading(task)) return
                jobs.delete(task.id)
                job.controller.abort()
                task.status = interrupted ? 'interrupted' : 'cancelled'
                task.speed = 0
                task.updatedAt = Date.now()
                if (!interrupted) retryFiles.set(task.id, job.file)
                void saveHistory(task)
                job.reject(new axios.CanceledError('上传已取消'))
            },
            needsUploadFile(task: UploadTask) {
                return !retryFiles.has(task.id)
            },
            async retryUpload(task: UploadTask, selected?: File) {
                const file = selected || retryFiles.get(task.id)
                if (!file || task.name !== file.name || task.size !== file.size
                        || (task.hash ? task.hash !== await digest(file) : task.modified !== file.lastModified)) {
                    throw new Error('请选择原文件')
                }
                return this.enqueueUpload(file, task.source, task)
            },
            clearCompletedUploads() {
                for (const task of this.uploadTasks.filter((t: UploadTask) => t.status === 'done')) void saveHistory(task, true)
                this.uploadTasks = this.uploadTasks.filter((t: UploadTask) => t.status !== 'done')
            },
            toggleSideBar(withoutAnimation?: boolean) {
                if (this.sidebar.hide) {
                    return false
                }
                this.sidebar.opened = !this.sidebar.opened
                this.sidebar.withoutAnimation = withoutAnimation || false
                if (this.sidebar.opened) {
                    Cookies.set('sidebarStatus', '1')
                } else {
                    Cookies.set('sidebarStatus', '0')
                }
            },
            closeSideBar({withoutAnimation}: { withoutAnimation?: boolean }) {
                Cookies.set('sidebarStatus', '0')
                this.sidebar.opened = false
                this.sidebar.withoutAnimation = withoutAnimation || false
            },
            toggleDevice(device: string) {
                this.device = device
            },
            setSize(size: string) {
                this.size = size
                Cookies.set('size', size)
            },
            toggleSideBarHide(status: boolean) {
                this.sidebar.hide = status
            }
        }
    })

export default useAppStore
