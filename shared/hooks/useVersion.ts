import {SUCCESS_CODE} from '../error-code'

export interface VersionInfo {
    code?: number
    data?: {serverVersion?: string}
    version?: string
}

type Probe = () => Promise<VersionInfo | undefined>

interface VersionOptions {
    version: string
    visible: () => boolean
    server: Probe
    resource?: Probe
    lockedError: () => Error
    update: (resourcesChanged: boolean) => Promise<void>
}

export interface VersionWatch {
    readonly locked: boolean
    guardRequest<T>(send: () => Promise<T>, write?: boolean): Promise<T>
    check(): Promise<void>
    lock(): void
    waitForWrites(): Promise<void>
    reset(): void
}

// 两个来源独立探测。部署期间一端不可达，另一端仍可触发更新。
async function read(probe?: Probe): Promise<VersionInfo | undefined> {
    try {
        return await probe?.()
    } catch {
        return undefined
    }
}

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

// 由浏览器端创建 URL，保留当前路由、查询条件和锚点。
export function reloadUrl(url: {href: string, searchParams: {set(key: string, value: string): void}}): string {
    url.searchParams.set('_reload', String(Date.now()))
    return url.href
}
