const TokenKey = 'App-Token'

export function getToken() {
    return String(uni.getStorageSync(TokenKey) || '')
}

export function setToken(token: string) {
    return uni.setStorageSync(TokenKey, token)
}

export function removeToken() {
    return uni.removeStorageSync(TokenKey)
}
