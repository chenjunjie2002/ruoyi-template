import {createConfigApi, type ConfigApi} from '@shared/api/system/config'
import {apiClient, query, post} from '@/utils/request'
import type {R} from '@/types'

export const {listConfig, getConfig, addConfig, updateConfig, delConfig}: ConfigApi = createConfigApi(apiClient())

// 根据参数键名查询参数值
export function getConfigKey(configKey: string): Promise<R<string>> {
    return query<R<string>>('/system/config/configKey', {configKey})
}

// 刷新参数缓存
export function refreshCache(): Promise<R<void>> {
    return post<R<void>>('/system/config/refreshCache')
}
