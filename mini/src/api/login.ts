import {createLoginApi, type LoginApi} from '@shared/api/login'
import {apiClient} from '@/utils/request'

export type {Credentials, CaptchaInfoResult as Captcha, UserInfoResult as LoginInfo, RouterVo as MenuRoute} from '@shared/types'

export const {login, register, getInfo, logout, getCodeImg, getRouters, unlockScreen}: LoginApi = createLoginApi(apiClient())
