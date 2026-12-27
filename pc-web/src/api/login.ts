import {createLoginApi, type LoginApi} from '@shared/api/login'
import {apiClient, post} from '@/utils/request'
import type {R} from '@/types'

export const {login, register, getInfo, logout, getCodeImg, getRouters}: LoginApi = createLoginApi(apiClient())

/**
 * 解锁当前会话。 `POST /unlockscreen`
 * 校验已登录用户的密码，登录失效时需要重新登录。
 *
 * @param password - 当前账号的登录密码
 * @returns 解锁结果，data 为空
 */
export function unlockScreen(password: string): Promise<R<void>> {
    return post<R<void>>('/unlockscreen', {password})
}
