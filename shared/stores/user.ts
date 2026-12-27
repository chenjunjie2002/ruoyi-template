import type {LoginApi} from '../api/login'
import type {R} from '../types/common'
import type {Credentials, LoginInfoResult, UserInfoResult} from '../types/login'
import type {PermissionState} from '../hooks/usePermission'

interface UserProfile extends PermissionState {
    id: string
    name: string
    nickName: string
    avatar: string
}

export interface UserState<Token extends string | undefined = string | undefined> extends UserProfile {
    token: Token
}

export interface UserActions {
    login(credentials: Credentials): Promise<void>
    getInfo(): Promise<UserInfoResult>
    clearSession(): void
    logOut(): Promise<void>
}

interface SessionServices extends Pick<LoginApi, 'login' | 'getInfo'> {
    logout(): Promise<R<void> | void>
    getToken(): string | undefined
    setToken(token: string): void
    removeToken(): void
    clearCache(): void
    onInfo(data: UserInfoResult): void
    defaultAvatar: string
    defaultRole?: string
    loadInfoOnLogin: boolean
}

export function createUserState<Token extends string | undefined>(
    token: Token, cached: Partial<UserProfile> = {}
): UserState<Token> {
    return {
        token,
        id: cached.id ?? '',
        name: cached.name ?? '',
        nickName: cached.nickName ?? '',
        avatar: cached.avatar ?? '',
        roles: cached.roles ?? [],
        permissions: cached.permissions ?? []
    }
}

export function createUserActions(state: UserState, services: SessionServices): UserActions {
    // 同时核对本地状态和跨窗口共享的令牌，旧请求不得覆盖新会话。
    function checkOwner(owner: string | undefined, stored: string | undefined): void {
        if (state.token !== owner || services.getToken() !== stored) throw new Error('登录状态已改变，请重新操作')
    }

    async function login({username, password, code, uuid}: Credentials): Promise<void> {
        const owner: string | undefined = state.token
        const stored: string | undefined = services.getToken()
        const {data}: R<LoginInfoResult> = await services.login({username: username.trim(), password, code, uuid})
        checkOwner(owner, stored)
        services.clearCache()
        services.setToken(data.token)
        Object.assign(state, createUserState<string>(data.token))

        // PC 路由守卫负责拉取资料，移动端需在跳转前完成，失败时撤销本次登录。
        if (!services.loadInfoOnLogin) return
        try {
            await getInfo()
        } catch (error: unknown) {
            if (state.token === data.token) clearSession()
            throw error
        }
    }

    async function getInfo(): Promise<UserInfoResult> {
        const owner: string | undefined = state.token
        const {data}: R<UserInfoResult> = await services.getInfo()
        checkOwner(owner, owner)
        const {user, roles, permissions}: UserInfoResult = data
        if (state.id && state.id !== user.userId) services.clearCache()
        state.id = user.userId
        state.name = user.userName
        state.nickName = user.nickName || ''
        state.avatar = user.avatar || services.defaultAvatar
        if (services.defaultRole && !roles?.length) {
            state.roles = [services.defaultRole]
            state.permissions = []
        } else {
            state.roles = roles ?? []
            state.permissions = permissions ?? []
        }
        services.onInfo(data)
        return data
    }

    function clearSession(): void {
        services.clearCache()
        // 登录失败或退出请求返回前，别的窗口可能已经换号。只撤销本窗口所属的令牌。
        const current: string | undefined = services.getToken()
        if (!current || current === state.token) services.removeToken()
        Object.assign(state, createUserState<string>(''))
    }

    async function logOut(): Promise<void> {
        const owner: string | undefined = state.token
        try {
            await services.logout()
        } finally {
            if (state.token === owner) clearSession()
        }
    }

    return {login, getInfo, clearSession, logOut}
}
