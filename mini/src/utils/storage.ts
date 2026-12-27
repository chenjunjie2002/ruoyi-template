import constant from './constant'

/** 移动端缓存会话资料的本地存储键。 */
const storageKey: string = 'storage_data'

/** 移动端本地缓存的账号资料、角色和权限。 */
interface SessionData {
    /** 用户头像地址 */
    [constant.avatar]: string
    /** 用户编号 */
    [constant.id]: string
    /** 登录账号 */
    [constant.name]: string
    /** 当前账号的角色标识 */
    [constant.roles]: string[]
    /** 当前账号的操作权限标识 */
    [constant.permissions]: string[]
}

export default {
    /**
     * 从移动端存储读取当前账号的缓存资料。
     *
     * @returns 已有资料或空对象
     */
    read(): Partial<SessionData> {
        return uni.getStorageSync<Partial<SessionData>>(storageKey) || {}
    },
    /**
     * 覆盖移动端保存的会话资料。
     *
     * @param data - 账号、头像、角色及操作权限
     */
    save(data: SessionData): void {
        uni.setStorageSync(storageKey, data)
    },
    /**
     * 删除移动端的会话资料缓存。
     */
    clean(): void {
        uni.removeStorageSync(storageKey)
    }
}
