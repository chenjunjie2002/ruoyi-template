import {createLoginApi, type LoginApi} from '@shared/api/login'
import {apiClient, post} from '@/utils/request'
import type {R} from '@/types'

export const {login, register, getInfo, logout, getCodeImg, getRouters}: LoginApi = createLoginApi(apiClient())

// 解锁屏幕
export function unlockScreen(password: string): Promise<R<void>> {
    return post<R<void>>('/unlockscreen', {password})
}
