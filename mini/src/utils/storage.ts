import constant from './constant'

const storageKey: string = 'storage_data'

interface SessionData {
    [constant.avatar]: string
    [constant.id]: string
    [constant.name]: string
    [constant.roles]: string[]
    [constant.permissions]: string[]
}

export default {
    read(): Partial<SessionData> {
        return uni.getStorageSync<Partial<SessionData>>(storageKey) || {}
    },
    save(data: SessionData): void {
        uni.setStorageSync(storageKey, data)
    },
    clean(): void {
        uni.removeStorageSync(storageKey)
    }
}
