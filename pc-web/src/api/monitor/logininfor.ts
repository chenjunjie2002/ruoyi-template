import {createLogininforApi, type LogininforApi} from '@shared/api/monitor/logininfor'
import {apiClient, post} from '@/utils/request'
import type {R} from '@/types'

export const {list, delLogininfor}: LogininforApi = createLogininforApi(apiClient())

// 解锁用户登录状态
export function unlockLogininfor(userName: string): Promise<R<void>> {
    return post<R<void>>('/monitor/logininfor/unlock', {userName})
}

// 清空登录日志
export function cleanLogininfor(): Promise<R<void>> {
    return post<R<void>>('/monitor/logininfor/clean')
}
