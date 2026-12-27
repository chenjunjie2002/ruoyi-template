import {post, query} from '@/utils/request'
import type {R, ConfigQueryParams, SysConfig, PageRes} from '@/types'

// 查询参数列表
export function listConfig(filters: ConfigQueryParams): Promise<PageRes<SysConfig>> {
    return query<PageRes<SysConfig>>('/system/config/list', filters)
}

// 查询参数详细
export function getConfig(configId: string): Promise<R<SysConfig>> {
    return query<R<SysConfig>>('/system/config/detail', {configId})
}

// 根据参数键名查询参数值
export function getConfigKey(configKey: string): Promise<R<string>> {
    return query<R<string>>('/system/config/configKey', {configKey})
}

// 新增参数配置
export function addConfig(data: SysConfig): Promise<R> {
    const {configName, configKey, configValue, configType, remark}: typeof data = data
    return post<R>('/system/config/add', {configName, configKey, configValue, configType, remark})
}

// 修改参数配置
export function updateConfig(data: SysConfig): Promise<R> {
    const {version, configId, configName, configKey, configValue, configType, remark}: typeof data = data
    return post<R>('/system/config/edit', {version, configId, configName, configKey, configValue, configType, remark})
}

// 删除参数配置
export function delConfig(configId: string | string[]): Promise<R> {
    return post<R>('/system/config/remove', {configIds: Array.isArray(configId) ? configId : [configId]})
}

// 刷新参数缓存
export function refreshCache(): Promise<R> {
    return post<R>('/system/config/refreshCache')
}
