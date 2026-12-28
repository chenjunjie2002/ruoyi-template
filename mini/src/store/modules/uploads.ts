import {defineStore, type SetupStoreDefinition} from 'pinia'
import {ref, watch, type Ref} from 'vue'
import {useUserStore} from './user'
import {getToken} from '@/utils/auth'
import {newUploadId, readUpload, transfer, type SelectedFile, type UploadControl} from '@/utils/upload'
import {toast} from '@/utils/common'
import {isUploading, validateFile} from '@shared/utils/files'
import {isNotified, uploadError} from '@shared/error-code'
import type {UploadTask} from '@shared/types/system/file'
import type {UploadSource, UploadFileResult} from '@shared/types/upload'

/** 保留最近 90 天有过更新的本机任务，不保存原文件或授权信息。 */
const historyWindow: number = 90 * 24 * 60 * 60 * 1000
/** 与 PC 相同，同时最多三个文件传输。 */
const concurrency: number = 3
/** 按移动端实际 API 地址隔离各环境的上传记录。 */
const uploadNamespace: string = 'ruoyi-uploads:' + import.meta.env.VITE_APP_BASE_API

/** 本次会话的上传任务，原文件和控制句柄不进入持久存储。 */
interface Job extends UploadControl {
    /** 当前待上传文件。 */
    item: SelectedFile
    /** 是否先探测原任务。 */
    retry: boolean
    /** 显示完成状态后交给使用方的文件结果。 */
    resolve: (result: UploadFileResult) => void
    /** 选择、签名、上传或取消失败时通知使用方。 */
    reject: (error: unknown) => void
}

/** 移动端文件上传状态及操作。 */
interface UploadQueue {
    /** 当前会话账号。 */
    owner: Ref<string>
    /** 上传完成后驱动资源目录同步的版本号。 */
    version: Ref<number>
    /** 本机当前账号的任务，按创建时间倒序。 */
    tasks: Ref<UploadTask[]>
    /**
     * 进入待上传队列。重选时校验原文件。
     *
     * @param item - 所选文件
     * @param source - 原始业务来源
     * @param account - 选择文件前的账号
     * @param previous - 需要重试的原任务
     * @returns 存储完成后的文件标识
     */
    enqueue(item: SelectedFile, source: UploadSource, account: string, previous?: UploadTask): Promise<UploadFileResult>
    /**
     * 取消在途或等待任务。
     *
     * @param task - 任务
     */
    cancel(task: UploadTask): void
    /**
     * 读取当次会话保留的重试文件。
     *
     * @param id - 任务编号
     * @returns 原文件或空
     */
    retryInput(id: string): SelectedFile | undefined
    /**
     * 清空已完成记录或移除单条不可恢复的头像任务。
     *
     * @param avatar - 待移除的头像任务
     */
    clear(avatar?: UploadTask): void
}

/**
 * 将重启后尚未完成的任务标为中断，待用户重选文件确认重试。
 *
 * @param history - 本账号的持久化记录
 * @param now - 本次进入的时间
 * @returns 有效的本地任务
 */
function restore(history: UploadTask[], now: number): UploadTask[] {
    if (!Array.isArray(history)) return []
    return history.filter((task: UploadTask): boolean => !!task && /^[a-f0-9]{32}$/.test(task.id)
        && typeof task.name === 'string' && task.size > 0 && now - task.updatedAt < historyWindow)
        .map((task: UploadTask): UploadTask => isUploading(task) ? {...task, status: 'interrupted', speed: 0} : task)
}

/** 每个 Pinia 实例独立持有任务、队列和缓存，换号立即停止旧账号上传。 */
export const useUploads: SetupStoreDefinition<'uploads', UploadQueue> = defineStore<'uploads', UploadQueue>('uploads', (): UploadQueue => {
    const user: ReturnType<typeof useUserStore> = useUserStore()
    const tasks: Ref<UploadTask[]> = ref<UploadTask[]>([])
    const owner: Ref<string> = ref<string>('')
    const version: Ref<number> = ref<number>(0)
    const jobs: Map<string, Job> = new Map<string, Job>()
    const retryFiles: Map<string, SelectedFile> = new Map<string, SelectedFile>()
    let historyKey: string = ''
    let running: number = 0
    let warned: boolean = false

    /** 按环境和账号保存任务元数据，存储失败不改变上传结果。 */
    function save(): void {
        if (!historyKey) return
        try {
            uni.setStorageSync(historyKey, JSON.stringify(tasks.value))
        } catch {
            if (!warned) toast('本机无法保存上传记录')
            warned = true
        }
    }

    /**
     * 更新单个任务状态并释放传输占用。
     *
     * @param task - 当前任务
     * @param interrupted - 换号中断时清除内存中的文件
     */
    function cancel(task: UploadTask, interrupted: boolean = false): void {
        const job: Job | undefined = jobs.get(task.id)
        if (!job || !isUploading(task)) return
        jobs.delete(task.id)
        task.status = interrupted ? 'interrupted' : 'cancelled'
        task.speed = 0
        task.updatedAt = Date.now()
        if (!interrupted) retryFiles.set(task.id, job.item)
        job.reject(Object.assign(new Error('上传已取消'), {notified: true}))
        job.abort?.()
        save()
    }

    watch((): [string, string] => [user.id, user.token], ([id, token]: [string, string]): void => {
        for (const task of tasks.value) cancel(task, true)
        retryFiles.clear()
        owner.value = token && id ? id : ''
        historyKey = owner.value ? uploadNamespace + ':' + owner.value : ''
        tasks.value = []
        if (!historyKey) return
        try {
            tasks.value = restore(JSON.parse(uni.getStorageSync<string>(historyKey) || '[]'), Date.now())
        } catch {
            toast('本机上传记录读取失败')
        }
    }, {immediate: true, flush: 'sync'})

    /**
     * 核对原文件、申请签名并上传，过期任务不会覆盖重试后的状态。
     *
     * @param task - 当前任务
     * @param job - 仅在内存保留的传输对象
     * @returns 释放当前并发名额后的任务
     */
    async function run(task: UploadTask, job: Job): Promise<void> {
        running++
        task.status = 'uploading'
        let verified: boolean = false
        try {
            job.check()
            const {bytes, hash}: Awaited<ReturnType<typeof readUpload>> = await readUpload(job.item)
            job.check()
            if (task.hash && task.hash !== hash) throw new Error('请选择原文件')
            verified = true
            task.hash = hash
            save()
            const result: UploadFileResult = await transfer(task, job.item, bytes, job, job.retry)
            job.check()
            task.status = 'done'
            task.loaded = task.size
            if (task.source === 'resource') version.value++
            job.resolve(result)
        } catch (error: unknown) {
            if (jobs.get(task.id) !== job) return
            task.status = 'failed'
            task.error = error instanceof Error ? error.message : uploadError
            if (verified) retryFiles.set(task.id, job.item)
            job.reject(isNotified(error) ? error : new Error(task.error))
        } finally {
            if (jobs.get(task.id) === job) {
                jobs.delete(task.id)
                task.speed = 0
                task.updatedAt = Date.now()
                save()
            }
            running--
            pump()
        }
    }

    /** 按入队时间先后分派，等待中的任务也能单独取消。 */
    function pump(): void {
        for (const task of [...tasks.value].reverse()) {
            if (running >= concurrency) return
            const job: Job | undefined = jobs.get(task.id)
            if (job && task.status === 'waiting') void run(task, job)
        }
    }

    async function enqueue(item: SelectedFile, source: UploadSource, account: string, previous?: UploadTask): Promise<UploadFileResult> {
        validateFile(item)
        const token: string = user.token
        const id: string = previous?.id || await newUploadId()
        if (!account || account !== owner.value || !token || token !== user.token || getToken() !== token) throw new Error('请重新登录')
        if (previous) {
            if (!tasks.value.includes(previous) || jobs.has(id) || previous.status === 'done') throw new Error('任务状态已变更')
            // 排队时尚未计算摘要。H5 可用原文件修改时间再核对一次，微信选取结果不含此字段。
            if (source !== previous.source || item.name !== previous.name || item.size !== previous.size
                || (!previous.hash && previous.modified && item.file?.lastModified !== previous.modified)) {
                throw new Error('请选择原文件')
            }
            Object.assign(previous, {status: 'waiting', speed: 0, loaded: 0, error: '', updatedAt: Date.now()})
        } else {
            tasks.value.unshift({
                id, session: '', source, name: item.name, size: item.size, hash: '', modified: item.file?.lastModified || 0,
                status: 'waiting', speed: 0, loaded: 0, error: '', createdAt: Date.now(), updatedAt: Date.now()
            })
        }
        const task: UploadTask = previous ?? tasks.value[0]
        retryFiles.delete(id)
        save()
        return new Promise<UploadFileResult>((resolve: Job['resolve'], reject: Job['reject']): void => {
            const job: Job = {
                item, retry: !!previous, resolve, reject,
                check(): void {
                    if (jobs.get(id) !== job || token !== getToken() || owner.value !== account) throw new Error('上传已中止')
                }
            }
            jobs.set(id, job)
            pump()
        })
    }

    function clear(avatar?: UploadTask): void {
        if (avatar && (avatar.source !== 'avatar' || isUploading(avatar) || avatar.status === 'done')) return
        tasks.value = tasks.value.filter((task: UploadTask): boolean => avatar ? task.id !== avatar.id : task.status !== 'done')
        if (avatar) retryFiles.delete(avatar.id)
        save()
    }

    return {owner, version, tasks, enqueue, cancel, clear, retryInput: (id: string): SelectedFile | undefined => retryFiles.get(id)}
})
