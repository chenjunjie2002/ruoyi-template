import {createLogininforApi, type LogininforApi} from '@shared/api/monitor/logininfor'
import {apiClient, post} from '@/utils/request'
import type {R} from '@/types'

export const {list, delLogininfor}: LogininforApi = createLogininforApi(apiClient())

/**
 * 解除账号登录锁定。 `POST /monitor/logininfor/unlock`
 * 清除该账号的密码错误计数，允许重新尝试登录。
 *
 * @param userName - 需要解锁的用户账号
 * @returns 登录锁定解除结果，data 为空
 */
export function unlockLogininfor(userName: string): Promise<R<void>> {
    return post<R<void>>('/monitor/logininfor/unlock', {userName})
}

/**
 * 清空登录日志。 `POST /monitor/logininfor/clean`
 * 清除全部登录记录，不受当前列表筛选条件限制。
 *
 * @returns 登录日志清空结果，data 为空
 */
export function cleanLogininfor(): Promise<R<void>> {
    return post<R<void>>('/monitor/logininfor/clean')
}
