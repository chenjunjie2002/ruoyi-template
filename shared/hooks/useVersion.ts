import {SUCCESS_CODE} from '../error-code'

/** 后端版本接口和前端资源清单各自返回的版本信息。 */
export interface VersionInfo {
    /** 后端版本接口的业务码 */
    code?: number
    /** 后端版本接口的响应数据 */
    data?: {
        /** 当前服务的版本标识，客户端以首次成功读取的值为基准 */
        serverVersion?: string
    }
    /** 前端资源清单 version.json 中的构建版本 */
    version?: string
}

/** 独立读取一个版本来源，无法探测时允许返回 undefined。 */
type Probe = () => Promise<VersionInfo | undefined>

/** 版本检测所需的本地版本、可见性判断、远程探测及刷新回调。 */
interface VersionOptions {
    /** 当前运行的前端资源版本 */
    version: string
    /** 是否允许在前台发起探测 */
    visible: () => boolean
    /** 匿名请求后端版本接口 */
    server: Probe
    /** 在 H5 或 PC 读取前端资源清单 */
    resource?: Probe
    /** 更新锁生效后拒绝新请求时使用的错误 */
    lockedError: () => Error
    /** 检测到版本变化时调用，参数表示前端资源是否有变化 */
    update: (resourcesChanged: boolean) => Promise<void>
}

/** 控制版本探测和更新期间的请求准入。 */
export interface VersionWatch {
    /** 是否正在阻止新请求 */
    readonly locked: boolean
    /**
     * 拒绝锁定后的新请求，并跟踪更新前需要等待的任务。
     *
     * @param send - 发起异步请求的函数
     * @param write - 是否将该请求计入更新前等待的任务，默认计入
     * @returns 请求回执，锁定时抛出端内指定的错误
     */
    guardRequest<T>(send: () => Promise<T>, write?: boolean): Promise<T>
    /**
     * 并行探测版本，同一时刻只执行一次。
     *
     * @returns 本轮版本检查及可能触发的更新回调完成后的任务
     */
    check(): Promise<void>
    /**
     * 阻止后续请求，已发出的请求继续执行。
     */
    lock(): void
    /**
     * 等待已登记的在途请求结束。
     *
     * @returns 全部请求成功或失败后完成
     */
    waitForWrites(): Promise<void>
    /**
     * 清除服务端版本基准并重新允许请求。
     */
    reset(): void
}

/**
 * 独立探测一个版本来源，避免单个来源失败影响另一来源。
 *
 * @param probe - 可选的版本读取函数
 * @returns 版本响应，未指定或探测失败时为 undefined
 */
async function read(probe?: Probe): Promise<VersionInfo | undefined> {
    try {
        return await probe?.()
    } catch {
        return undefined
    }
}

/**
 * 创建当前端的版本检测器，以首次成功读取的后端版本和当前前端构建版本为基准。
 *
 * @param options - 版本来源、前台状态与更新处理逻辑
 * @returns 版本检查、更新锁及在途请求管理方法
 */
export function useVersion(options: VersionOptions): VersionWatch {
    const writes: Set<Promise<unknown>> = new Set<Promise<unknown>>()
    let baseline: string = ''
    let locked: boolean = false
    let checking: boolean = false

    async function guardRequest<T>(send: () => Promise<T>, write: boolean = true): Promise<T> {
        if (locked) throw options.lockedError()
        const pending: Promise<T> = send()
        if (!write) return pending
        writes.add(pending)
        try {
            return await pending
        } finally {
            writes.delete(pending)
        }
    }

    async function check(): Promise<void> {
        if (checking || locked || !options.visible()) return
        checking = true
        const [server, resource]: [VersionInfo | undefined, VersionInfo | undefined] =
            await Promise.all([read(options.server), read(options.resource)])
        checking = false
        const current: string = server?.code === SUCCESS_CODE && typeof server.data?.serverVersion === 'string'
            ? server.data.serverVersion : ''
        if (current && !baseline) baseline = current
        const changed: boolean = typeof resource?.version === 'string' && resource.version.length > 0
            && resource.version !== options.version
        if (changed || (current && baseline !== current)) await options.update(changed)
    }

    function lock(): void {
        locked = true
    }

    async function waitForWrites(): Promise<void> {
        await Promise.allSettled(writes)
    }

    function reset(): void {
        baseline = ''
        locked = false
    }

    return {get locked(): boolean {return locked}, guardRequest, check, lock, waitForWrites, reset}
}

/**
 * 设置刷新时间戳并保留原路径、其他查询条件和锚点。
 *
 * @param url - 将被更新 _reload 参数的 URL 对象
 * @returns 更新后的完整 URL
 */
export function reloadUrl(url: {href: string, searchParams: {set(key: string, value: string): void}}): string {
    url.searchParams.set('_reload', String(Date.now()))
    return url.href
}
