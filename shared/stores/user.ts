import type {LoginApi} from '../api/login'
import type {R} from '../types/common'
import type {Credentials, LoginInfoResult, UserInfoResult} from '../types/login'
import type {PermissionState} from '../hooks/usePermission'

/** 用户切换会话后拒绝旧请求结果的提示。 */
export const sessionChangedMessage: string = '登录状态已改变，请重新操作'

/** 从账号详情或本地缓存恢复的用户资料。 */
interface UserProfile extends PermissionState {
    /** 用户编号，未登录时为空字符串 */
    id: string
    /** 登录账号 */
    name: string
    /** 用户昵称 */
    nickName: string
    /** 头像地址，缺省时取各端的默认头像 */
    avatar: string
}

/** 当前会话的登录令牌、用户资料与权限。 */
export interface UserState<Token extends string | undefined = string | undefined> extends UserProfile {
    /** 当前会话令牌，未登录的表示方式由各端约定 */
    token: Token
}

/** 当前用户的登录、资料读取及退出操作。 */
export interface UserActions {
    /**
     * 使用账号密码及验证码登录，核对会话归属后保存令牌。
     *
     * @param credentials - 账号、密码和验证码凭据
     * @returns 登录及端内要求的用户资料加载完成后的任务
     */
    login(credentials: Credentials): Promise<void>
    /**
     * 按当前令牌读取用户资料，并同步角色、权限和端内缓存。
     *
     * @returns 服务端返回的用户资料、角色权限及密码提醒
     */
    getInfo(): Promise<UserInfoResult>
    /**
     * 清除当前账号的资料、权限和缓存，保留其他窗口新写入的令牌。
     */
    clearSession(): void
    /**
     * 调用退出接口，并在会话未切换时清理本地登录状态。
     *
     * @returns 退出流程完成后的任务，接口失败时仍清理当前会话
     */
    logOut(): Promise<void>
}

/** 由各端提供的登录接口、令牌存储、缓存清理与资料同步方法。 */
interface SessionServices extends Pick<LoginApi, 'login' | 'getInfo'> {
    /**
     * 通知服务端退出当前账号。
     *
     * @returns 退出回执或端内处理完成的任务
     */
    logout(): Promise<R<void> | void>
    /**
     * 读取当前端存储中的登录令牌。
     *
     * @returns 已保存的令牌，未登录时按端返回空字符串或 undefined
     */
    getToken(): string | undefined
    /**
     * 保存本次登录获取的令牌。
     *
     * @param token - 本次签发的令牌
     */
    setToken(token: string): void
    /**
     * 删除当前端保存的登录令牌。
     */
    removeToken(): void
    /**
     * 清理账号关联的字典及会话缓存。
     */
    clearCache(): void
    /**
     * 将已获取的用户资料同步到端内缓存或展示密码提醒。
     *
     * @param data - 本次获取的用户详情与权限
     */
    onInfo(data: UserInfoResult): void
    /** 用户未设置头像时展示的资源地址 */
    defaultAvatar: string
    /** 服务端未返回角色时使用的标识，不授予操作权限 */
    defaultRole?: string
    /** 是否在登录成功后立即获取用户资料 */
    loadInfoOnLogin: boolean
}

/**
 * 使用登录令牌及可选缓存初始化会话。
 *
 * @param token - 当前端读取的令牌
 * @param cached - 同一账号上次保存的资料
 * @returns 缺失字段已填充为空字符串或空列表的会话资料
 */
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

/**
 * 绑定用户会话操作，登录和资料请求返回后校验账号是否已切换。
 *
 * @param state - 需要同步的当前用户状态
 * @param services - 当前端的接口与会话存储适配方法
 * @returns 可直接绑定到当前用户状态的会话操作
 */
export function createUserActions(state: UserState, services: SessionServices): UserActions {
    // 同时核对本地状态和跨窗口共享的令牌，旧请求不得覆盖新会话。
    function checkOwner(owner: string | undefined, stored: string | undefined): void {
        if (state.token !== owner || services.getToken() !== stored) throw new Error(sessionChangedMessage)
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
