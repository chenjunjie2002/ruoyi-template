import {defineStore, type SetupStoreDefinition} from 'pinia'
import {reactive, ref, toRefs, type Ref, type ToRefs} from 'vue'
import storage from '@/utils/storage'
import constant from '@/utils/constant'
import useDictStore from './dict'
import {getInfo, login, logout, type LoginInfo} from '@/api/login'
import {getToken, removeToken, setToken} from '@/utils/auth'
import defAva from '@shared/assets/images/profile.jpg'
import {createUserActions, createUserState, type UserActions, type UserState} from '@shared/stores/user'

/** 移动端用户资料、会话及头像更新操作。 */
type UserStore = ToRefs<UserState<string>> & UserActions & {
    /** 登录时的初始密码或密码过期提示，不持久化。 */
    passwordNotice: Ref<string>
    /**
     * 更新移动端头像，在会话归属一致时同步本地资料。
     *
     * @param value - 新头像访问地址
     */
    setAvatar(value: string): void
}

/** 当前账号的会话信息及登录、退出操作。 */
export const useUserStore: SetupStoreDefinition<'user', UserStore> = defineStore<'user', UserStore>('user', (): UserStore => {
    const token: string = getToken()
    const passwordNotice: Ref<string> = ref<string>('')
    const cached: ReturnType<typeof storage.read> = token ? storage.read() : {}
    const state: UserState<string> = reactive<UserState<string>>(createUserState<string>(token, {
        id: cached[constant.id],
        name: cached[constant.name],
        avatar: cached[constant.avatar],
        roles: cached[constant.roles],
        permissions: cached[constant.permissions]
    }))

    function saveSession(): void {
        if (!state.token || state.token !== getToken()) return
        storage.save({
            [constant.id]: state.id,
            [constant.name]: state.name,
            [constant.avatar]: state.avatar,
            [constant.roles]: state.roles,
            [constant.permissions]: state.permissions
        })
    }

    function setAvatar(value: string): void {
        state.avatar = value
        saveSession()
    }

    const actions: UserActions = createUserActions(state, {
        login, getInfo, logout, getToken, setToken, removeToken,
        clearCache(): void {
            passwordNotice.value = ''
            if (state.token === getToken()) storage.clean()
            useDictStore().cleanDict()
        },
        onInfo(data: LoginInfo): void {
            passwordNotice.value = data.isDefaultModifyPwd ? '您的密码还是初始密码，请修改密码！'
                : data.isPasswordExpired ? '您的密码已过期，请尽快修改密码！' : ''
            saveSession()
        },
        defaultAvatar: defAva,
        loadInfoOnLogin: true
    })

    return {...toRefs<UserState<string>>(state), ...actions, setAvatar, passwordNotice}
})
