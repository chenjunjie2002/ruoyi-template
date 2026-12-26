import {defineStore} from 'pinia'
import {ref} from 'vue'
import storage from '@/utils/storage'
import constant from '@/utils/constant'
import useDictStore from './dict'
import {type Credentials, getInfo, login, logout} from '@/api/login'
import {getToken, removeToken, setToken} from '@/utils/auth'
import defAva from '@/static/images/profile.jpg'

export const useUserStore = defineStore('user', () => {
    const cached = storage.read()
    const token = ref(getToken())
    const id = ref(cached[constant.id] ?? '')
    const name = ref(cached[constant.name] ?? '')
    const avatar = ref(cached[constant.avatar] ?? '')
    const roles = ref(cached[constant.roles] ?? [])
    const permissions = ref(cached[constant.permissions] ?? [])

    function saveSession() {
        if (!token.value || token.value !== getToken()) return
        storage.save({
            [constant.id]: id.value,
            [constant.name]: name.value,
            [constant.avatar]: avatar.value,
            [constant.roles]: roles.value,
            [constant.permissions]: permissions.value
        })
    }

    function setAvatar(value: string) {
        avatar.value = value
        saveSession()
    }

    async function loginAction({username, password, code, uuid}: Credentials) {
        const {data} = await login({username: username.trim(), password, code, uuid})
        setToken(data.token)
        token.value = data.token
        try {
            await getInfoAction()
        } catch (error) {
            if (token.value === data.token) clearSession()
            throw error
        }
    }

    async function getInfoAction() {
        const {data} = await getInfo()
        roles.value = data.roles ?? []
        permissions.value = data.permissions ?? []
        id.value = data.user.userId
        name.value = data.user.userName
        avatar.value = data.user.avatar || defAva
        saveSession()
        return data
    }

    function clearSession() {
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

    async function logOutAction() {
        const owner = token.value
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
