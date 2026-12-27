import Cookies from 'js-cookie'

/** PC 登录令牌的 Cookie 名。 */
const TokenKey: string = 'Admin-Token'

/**
 * 读取当前站点的登录令牌。
 *
 * @returns Cookie 中的令牌，未登录时为 undefined
 */
export function getToken(): string | undefined {
    return Cookies.get(TokenKey)
}

/**
 * 更新当前站点的登录令牌。
 *
 * @param token - 登录接口签发的令牌
 * @returns Cookie 写入结果
 */
export function setToken(token: string): string | undefined {
    return Cookies.set(TokenKey, token)
}

/**
 * 删除当前站点的登录令牌 Cookie。
 */
export function removeToken(): void {
    Cookies.remove(TokenKey)
}
