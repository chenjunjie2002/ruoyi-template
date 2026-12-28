import {createLoginApi, type LoginApi} from '@shared/api/login'
import {apiClient} from '@/utils/request'

export const {login, register, getInfo, logout, getCodeImg, getRouters, unlockScreen}: LoginApi = createLoginApi(apiClient())
