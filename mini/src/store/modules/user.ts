import type {R} from '@/utils/request'
import {defineStore, type SetupStoreDefinition} from 'pinia'
import {ref, type Ref} from 'vue'
import storage from '@/utils/storage'
import constant from '@/utils/constant'
import useDictStore from './dict'
import {type Credentials, type LoginInfo, getInfo, login, logout} from '@/api/login'
import {getToken, removeToken, setToken} from '@/utils/auth'
import defAva from '@/static/images/profile.jpg'

interface UserStore {
    token: Ref<string>
    id: Ref<string>
    name: Ref<string>
    avatar: Ref<string>
    roles: Ref<string[]>
    permissions: Ref<string[]>
    setAvatar(value: string): void
    clearSession(): void
    login(credentials: Credentials): Promise<void>
    getInfo(): Promise<LoginInfo>
    logOut(): Promise<void>
}

export const useUserStore: SetupStoreDefinition<'user', UserStore> = defineStore<'user', UserStore>('user', (): UserStore => {
    const cached: ReturnType<typeof storage.read> = storage.read()
    const token: Ref<string> = ref<string>(getToken())
    const id: Ref<string> = ref<string>(cached[constant.id] ?? '')
    const name: Ref<string> = ref<string>(cached[constant.name] ?? '')
    const avatar: Ref<string> = ref<string>(cached[constant.avatar] ?? '')
    const roles: Ref<string[]> = ref<string[]>(cached[constant.roles] ?? [])
    const permissions: Ref<string[]> = ref<string[]>(cached[constant.permissions] ?? [])

    function saveSession(): void {
        if (!token.value || token.value !== getToken()) return
        storage.save({
            [constant.id]: id.value,
            [constant.name]: name.value,
            [constant.avatar]: avatar.value,
            [constant.roles]: roles.value,
            [constant.permissions]: permissions.value
        })
    }

    function setAvatar(value: string): void {
        avatar.value = value
        saveSession()
    }

    async function loginAction({username, password, code, uuid}: Credentials): Promise<void> {
        const {data}: R<{ token: string }> = await login({username: username.trim(), password, code, uuid})
        setToken(data.token)
        token.value = data.token
        try {
            await getInfoAction()
        } catch (error: unknown) {
            if (token.value === data.token) clearSession()
            throw error
        }
    }

    async function getInfoAction(): Promise<LoginInfo> {
        const {data}: R<LoginInfo> = await getInfo()
        roles.value = data.roles ?? []
        permissions.value = data.permissions ?? []
        id.value = data.user.userId
        name.value = data.user.userName
        avatar.value = data.user.avatar || defAva
        saveSession()
        return data
    }

    function clearSession(): void {
        // 旧窗口的退出或登录失败只能清理自己持有的会话。
        if (token.value === getToken()) {
            removeToken()
            storage.clean()
        }
        token.value = ''
        roles.value = []
        permissions.value = []
        id.value = ''
        name.value = ''
        avatar.value = ''
        useDictStore().cleanDict()
    }

    async function logOutAction(): Promise<void> {
        const owner: string = token.value
        try {
            await logout()
        } finally {
            if (token.value === owner) clearSession()
        }
    }

    return {
        token, id, name, avatar, roles, permissions,
        setAvatar, clearSession,
        login: loginAction,
        getInfo: getInfoAction,
        logOut: logOutAction
    }
})
