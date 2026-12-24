import router from '@/router'
import cache from '@/plugins/cache'
import {ElMessageBox} from 'element-plus'
import {getInfo, login, logout} from '@/api/login'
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

const useUserStore = defineStore(
    'user',
    {
        state: (): UserState => ({
            token: getToken(),
            id: '',
            name: '',
            nickName: '',
            avatar: '',
            roles: [],
            permissions: []
        }),
        actions: {
            // 登录
            login(userInfo: { username: string; password: string; code: string; uuid: string }) {
                const username = userInfo.username.trim()
                const password = userInfo.password
                const code = userInfo.code
                const uuid = userInfo.uuid
                return new Promise<void>((resolve, reject) => {
                    login(username, password, code, uuid).then(({data}) => {
                        setToken(data.token)
                        this.token = data.token
                        useLockStore().unlockScreen()
                        resolve()
                    }).catch(error => {
                        reject(error)
                    })
                })
            },
            // 获取用户信息
            getInfo() {
                return new Promise((resolve, reject) => {
                    getInfo().then(({data}) => {
                        const user = data.user
                        const avatar = user.avatar || defAva
                        if (data.roles && data.roles.length > 0) { // 验证返回的roles是否是一个非空数组
                            this.roles = data.roles
                            this.permissions = data.permissions
                        } else {
                            this.roles = ['ROLE_DEFAULT']
                        }
                        this.id = user.userId || ''
                        this.name = user.userName || ''
                        this.nickName = user.nickName || ''
                        this.avatar = avatar
                        cache.session.set('pwrChrtype', data.pwdChrtype)
                        /* 初始密码提示 */
                        if (data.isDefaultModifyPwd) {
                            ElMessageBox.confirm('您的密码还是初始密码，请修改密码！', '安全提示', {
                                confirmButtonText: '确定',
                                cancelButtonText: '取消',
                                type: 'warning'
                            }).then(() => {
                                router.push({name: 'Profile', params: {activeTab: 'resetPwd'}})
                            }).catch(() => {
                            })
                        }
                        /* 过期密码提示 */
                        if (!data.isDefaultModifyPwd && data.isPasswordExpired) {
                            ElMessageBox.confirm('您的密码已过期，请尽快修改密码！', '安全提示', {
                                confirmButtonText: '确定',
                                cancelButtonText: '取消',
                                type: 'warning'
                            }).then(() => {
                                router.push({name: 'Profile', params: {activeTab: 'resetPwd'}})
                            }).catch(() => {
                            })
                        }
                        resolve(data)
                    }).catch(error => {
                        reject(error)
                    })
                })
            },
            // 退出系统
            logOut() {
                return new Promise<void>((resolve, reject) => {
                    logout().then(() => {
                        this.id = ''
                        this.token = ''
                        this.roles = []
                        this.permissions = []
                        removeToken()
                        resolve()
                    }).catch((error: any) => {
                        reject(error)
                    })
                })
            }
        }
    })

export default useUserStore
