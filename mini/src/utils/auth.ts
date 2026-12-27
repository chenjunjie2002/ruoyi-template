const TokenKey: string = 'App-Token'

export function getToken(): string {
    return String(uni.getStorageSync<string>(TokenKey) || '')
}

export function setToken(token: string): void {
    return uni.setStorageSync(TokenKey, token)
}

export function removeToken(): void {
    return uni.removeStorageSync(TokenKey)
}
