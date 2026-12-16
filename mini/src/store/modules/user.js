import {defineStore} from 'pinia'
import {ref} from 'vue'
import storage from '@/utils/storage'
import constant from '@/utils/constant'
import useDictStore from './dict'
import {getInfo, login, logout} from '@/api/login'
import {getToken, removeToken, setToken} from '@/utils/auth'
import defAva from '@/static/images/profile.jpg'

export const useUserStore = defineStore('user', () => {
    const token = ref(getToken())
    const id = ref(storage.get(constant.id))
    const name = ref(storage.get(constant.name))
    const avatar = ref(storage.get(constant.avatar))
    const roles = ref(storage.get(constant.roles))
    const permissions = ref(storage.get(constant.permissions))

    const SET_TOKEN = (val) => {
        token.value = val
    }
    const SET_ID = (val) => {
        id.value = val
        storage.set(constant.id, val)
    }
    const SET_NAME = (val) => {
        name.value = val
        storage.set(constant.name, val)
    }
    const SET_AVATAR = (val) => {
        avatar.value = val
        storage.set(constant.avatar, val)
    }
    const SET_ROLES = (val) => {
        roles.value = val
        storage.set(constant.roles, val)
    }
    const SET_PERMISSIONS = (val) => {
        permissions.value = val
        storage.set(constant.permissions, val)
    }

    async function loginAction({username, password, code, uuid}) {
        const result = await login(username.trim(), password, code, uuid)
        setToken(result.token)
        SET_TOKEN(result.token)
        try {
            await getInfoAction()
        } catch (error) {
            clearSession()
            throw error
        }
    }

    async function getInfoAction() {
        const result = await getInfo()
        SET_ROLES(result.roles || [])
        SET_PERMISSIONS(result.permissions || [])
        SET_ID(result.user.userId)
        SET_NAME(result.user.userName)
        SET_AVATAR(result.user.avatar || defAva)
        return result
    }

    function clearSession() {
        SET_TOKEN('')
        roles.value = []
        permissions.value = []
        id.value = ''
        name.value = ''
        avatar.value = ''
        removeToken()
        storage.clean()
        useDictStore().cleanDict()
    }

    async function logOutAction() {
        try {
            await logout()
        } finally {
            clearSession()
        }
    }

    return {
        token,
        id,
        name,
        avatar,
        roles,
        permissions,
        SET_AVATAR,
        clearSession,
        login: loginAction,
        getInfo: getInfoAction,
        logOut: logOutAction
    }
})
