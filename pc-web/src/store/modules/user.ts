import type {UserInfoResult} from '@/types'
import type {ToRefs} from 'vue'
import type {SetupStoreDefinition} from 'pinia'
import router from '@/router'
import cache from '@/plugins/cache'
import {ElMessageBox} from 'element-plus'
import {getInfo, login, logout as signOut} from '@/api/login'
import {getToken, removeToken as deleteToken, setToken as saveToken} from '@/utils/auth'
import useDictStore from '@/store/modules/dict'
import useLockStore from '@/store/modules/lock'
import defAva from '@shared/assets/images/profile.jpg'
import {createUserActions, createUserState, type UserActions, type UserState} from '@shared/stores/user'
import {DEFAULT_ROLE} from '@shared/constants/auth'

/** PC 用户状态与登录、退出和资料同步操作。 */
type UserSetup = ToRefs<UserState> & UserActions

/** 当前账号的会话信息及登录、退出操作。 */
const useUserStore: SetupStoreDefinition<'user', UserSetup> = defineStore<'user', UserSetup>('user', (): UserSetup => {
    const state: UserState = reactive<UserState>(createUserState<string | undefined>(getToken()))

    function onInfo(data: UserInfoResult): void {
        cache.session.set('pwrChrtype', data.pwdChrtype)
        if (data.isDefaultModifyPwd || data.isPasswordExpired) {
            const message: string = data.isDefaultModifyPwd ? '您的密码还是初始密码，请修改密码！' : '您的密码已过期，请尽快修改密码！'
            ElMessageBox.confirm(message, '安全提示', {
                confirmButtonText: '确定',
                cancelButtonText: '取消',
                type: 'warning'
            }).then((): void => {
                router.push({name: 'Profile', params: {activeTab: 'resetPwd'}})
            }).catch((): void => {})
        }
    }

    const actions: UserActions = createUserActions(state, {
        login, getInfo,
        async logout(): Promise<void> {
            if (state.token && state.token === getToken()) await signOut()
        },
        getToken,
        setToken(token: string): void {
            saveToken(token)
            useLockStore().unlockScreen()
        },
        removeToken(): void {
            deleteToken()
            useLockStore().unlockScreen()
        },
        clearCache(): void {
            cache.session.remove('pwrChrtype')
            useDictStore().cleanDict()
        },
        onInfo,
        defaultAvatar: defAva,
        defaultRole: DEFAULT_ROLE,
        loadInfoOnLogin: false
    })

    return {...toRefs<UserState>(state), ...actions}
})

export default useUserStore
