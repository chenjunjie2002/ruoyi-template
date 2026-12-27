/** 移动端登录令牌的本地存储键。 */
const TokenKey: string = 'App-Token'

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
    return uni.setStorageSync(TokenKey, token)
}

/**
 * 删除应用本地存储中的登录令牌。
 */
export function removeToken(): void {
    return uni.removeStorageSync(TokenKey)
}
