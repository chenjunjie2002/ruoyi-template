import {defineStore, type SetupStoreDefinition} from 'pinia'
import {reactive, toRefs, type ToRefs} from 'vue'
import storage from '@/utils/storage'
import constant from '@/utils/constant'
import useDictStore from './dict'
import {getInfo, login, logout} from '@/api/login'
import {getToken, removeToken, setToken} from '@/utils/auth'
import defAva from '@/static/images/profile.jpg'
import {createUserActions, createUserState, type UserActions, type UserState} from '@shared/stores/user'

type UserStore = ToRefs<UserState<string>> & UserActions & {
    setAvatar(value: string): void
}

export const useUserStore: SetupStoreDefinition<'user', UserStore> = defineStore<'user', UserStore>('user', (): UserStore => {
    const token: string = getToken()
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
            if (state.token === getToken()) storage.clean()
            useDictStore().cleanDict()
        },
        onInfo: saveSession,
        defaultAvatar: defAva,
        loadInfoOnLogin: true
    })

    return {...toRefs<UserState<string>>(state), ...actions, setAvatar}
})
