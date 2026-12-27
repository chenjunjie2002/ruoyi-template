import {createConfigApi, type ConfigApi} from '@shared/api/system/config'
import {apiClient, query, post} from '@/utils/request'
import type {R} from '@/types'

export const {listConfig, getConfig, addConfig, updateConfig, delConfig}: ConfigApi = createConfigApi(apiClient())

/**
 * 按键名读取参数值。 `POST /system/config/configKey`
 * 优先读取缓存，未命中时查询系统配置。
 *
 * @param configKey - 参数键名
 * @returns 参数值，未找到时返回空字符串
 */
export function getConfigKey(configKey: string): Promise<R<string>> {
    return query<R<string>>('/system/config/configKey', {configKey})
}

/**
 * 刷新系统参数缓存。 `POST /system/config/refreshCache`
 * 清除已有参数缓存并从数据库重新加载。
 *
 * @returns 参数缓存刷新结果，data 为空
 */
export function refreshCache(): Promise<R<void>> {
    return post<R<void>>('/system/config/refreshCache')
}
