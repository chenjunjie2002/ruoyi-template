import constant from './constant'

const storageKey = 'storage_data'

interface SessionData {
    [constant.avatar]: string
    [constant.id]: string
    [constant.name]: string
    [constant.roles]: string[]
    [constant.permissions]: string[]
}

export default {
    read(): Partial<SessionData> {
        return uni.getStorageSync(storageKey) || {}
    },
    save(data: SessionData) {
        uni.setStorageSync(storageKey, data)
    },
    clean() {
        uni.removeStorageSync(storageKey)
    }
}
