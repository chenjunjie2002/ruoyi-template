/** 移动端登录令牌的本地存储键。 */
const TokenKey: string = 'App-Token'
/** 当前设备的锁屏标识，不在锁屏记录中重复保存令牌或密码。 */
export const screenLockKey: string = 'App-Screen-Lock'

/**
 * 读取移动端锁屏状态，关闭应用或刷新后仍需验证。
 *
 * @returns 本地会话已锁定时为 true
 */
export function screenLocked(): boolean {
    return uni.getStorageSync<boolean>(screenLockKey) === true
}

/**
 * 切换当前会话的锁屏状态，拒绝旧页面更改其他账号的锁。
 *
 * @param owner - 操作开始时的登录令牌
 * @param locked - 是否锁定
 * @returns 会话仍归当前操作所有且已完成切换
 */
export function setScreenLock(owner: string, locked: boolean): boolean {
    if (!owner || owner !== getToken()) return false
    if (locked) uni.setStorageSync(screenLockKey, true)
    else uni.removeStorageSync(screenLockKey)
    return true
}

/**
 * 读取应用本地存储中的登录令牌。
 *
 * @returns 令牌字符串，无令牌时返回空字符串
 */
export function getToken(): string {
    return String(uni.getStorageSync<string>(TokenKey) || '')
}

/**
 * 将登录令牌保存在应用本地存储中。
 *
 * @param token - 登录接口签发的令牌
 */
export function setToken(token: string): void {
    uni.setStorageSync(TokenKey, token)
    uni.removeStorageSync(screenLockKey)
}

/**
 * 删除应用本地存储中的登录令牌。
 */
export function removeToken(): void {
    uni.removeStorageSync(TokenKey)
    uni.removeStorageSync(screenLockKey)
}
