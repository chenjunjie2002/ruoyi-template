import axios from 'axios'
import {ElMessageBox} from 'element-plus'

const version = import.meta.env.VITE_RESOURCE_VERSION
const interval = 60_000
const client = axios.create({timeout: 10000})
const writes = new Set<Promise<unknown>>()
let baseline = ''
let locked = false
let checking = false
let uploading = () => false
let timer: number | undefined

export async function guardRequest<T>(send: () => Promise<T>, write = true) {
    if (locked) throw new axios.CanceledError('强制更新')
    const pending = send()
    if (!write) return pending
    writes.add(pending)
    try {
        return await pending
    } finally {
        writes.delete(pending)
    }
}

async function checkVersion() {
    if (checking || locked || document.hidden) return
    checking = true
    const [server, resource] = await Promise.all([
        client.post('/system/version', {}, {baseURL: import.meta.env.VITE_APP_BASE_API})
            .then(({data}: {
                data: { code: number, data?: { serverVersion?: string } }
            }) => data?.code === 200 && data.data?.serverVersion).catch(() => null),
        client.get(import.meta.env.BASE_URL + 'version.json', {params: {t: Date.now()}})
            .then(({data}: { data: { version?: string } }) => data?.version).catch(() => null)
    ])
    checking = false
    const valid = typeof server === 'string' && server
    if (valid && !baseline) baseline = server
    const changed = typeof resource === 'string' && resource && resource !== version
    if (!changed && !(valid && baseline !== server)) return

    // 等待整个上传队列结束，防止版本锁打断后续签名或业务保存。
    if (uploading()) return
    locked = true
    window.clearInterval(timer)
    await Promise.allSettled(writes)
    await ElMessageBox.alert(changed ? '更新资源' : '强制更新', '系统提示', {
        customClass: 'version-prompt', confirmButtonText: '重新加载', showClose: false, closeOnClickModal: false,
        closeOnPressEscape: false, closeOnHashChange: false
    })
    // 每次重新加载均需要确认，CDN 未同步时也不会自动循环。
    const url = new URL(location.href)
    url.searchParams.set('_reload', String(Date.now()))
    location.replace(url.href)
}

export function watchVersion(hasUploads = () => false) {
    uploading = hasUploads
    if (!version) return () => {
    }
    const resume = () => {
        window.clearInterval(timer)
        if (document.hidden || locked) return
        void checkVersion()
        timer = window.setInterval(checkVersion, interval)
    }
    document.addEventListener('visibilitychange', resume)
    window.addEventListener('online', resume)
    window.addEventListener('pageshow', resume)
    resume()
    return () => {
        window.clearInterval(timer)
        document.removeEventListener('visibilitychange', resume)
        window.removeEventListener('online', resume)
        window.removeEventListener('pageshow', resume)
    }
}
