import router from '@/router'
import cache from '@/plugins/cache'
import {ElMessageBox} from 'element-plus'
import type {LoginForm} from '@/types/api/login'
import {getInfo as fetchUserInfo, login as signIn, logout} from '@/api/login'
import {getToken, removeToken, setToken} from '@/utils/auth'
import useLockStore from '@/store/modules/lock'
import defAva from '@/assets/images/profile.jpg'

interface UserState {
    token: string | undefined
    id: string
    name: string
    nickName: string
    avatar: string
    roles: string[]
    permissions: string[]
}

const useUserStore = defineStore('user', () => {
    const state = reactive<UserState>({
        token: getToken(),
        id: '',
        name: '',
        nickName: '',
        avatar: '',
        roles: [],
        permissions: []
    })

    async function login({username, password, code, uuid}: LoginForm) {
        const {data} = await signIn(username.trim(), password, code, uuid)
        setToken(data.token)
        state.token = data.token
        useLockStore().unlockScreen()
    }

    async function getInfo() {
        const {data} = await fetchUserInfo()
        const {user, roles, permissions} = data
        state.roles = roles.length ? roles : ['ROLE_DEFAULT']
        state.permissions = roles.length ? permissions : []
        state.id = user.userId || ''
        state.name = user.userName || ''
        state.nickName = user.nickName || ''
        state.avatar = user.avatar || defAva
        cache.session.set('pwrChrtype', data.pwdChrtype)
        if (data.isDefaultModifyPwd || data.isPasswordExpired) {
            const message = data.isDefaultModifyPwd ? '您的密码还是初始密码，请修改密码！' : '您的密码已过期，请尽快修改密码！'
            ElMessageBox.confirm(message, '安全提示', {
                confirmButtonText: '确定',
                cancelButtonText: '取消',
                type: 'warning'
            }).then(() => {
                router.push({name: 'Profile', params: {activeTab: 'resetPwd'}})
            }).catch(() => {
            })
        }
        return data
    }

    // Cookie 和锁屏信息由所有窗口共享，旧窗口只能结束自己的会话。
    function clearSession() {
        const current = getToken()
        if (!current || current === state.token) {
            removeToken()
            useLockStore().unlockScreen()
        }
        cache.session.remove('pwrChrtype')
        state.id = ''
        state.name = ''
        state.nickName = ''
        state.avatar = ''
        state.token = ''
        state.roles = []
        state.permissions = []
    }

    async function logOut() {
        try {
            if (state.token && state.token === getToken()) await logout()
        } finally {
            clearSession()
        }
    }

    return {...toRefs(state), login, getInfo, clearSession, logOut}
})

export default useUserStore
