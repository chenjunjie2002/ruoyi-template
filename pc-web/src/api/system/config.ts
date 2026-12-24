import request from '@/utils/request'
import type {R, ConfigQueryParams, SysConfig, TableDataInfo} from '@/types'

// 查询参数列表
export function listConfig(query: ConfigQueryParams): Promise<TableDataInfo<SysConfig>> {
    return request({
        url: '/system/config/list',
        method: 'get',
        params: query
    })
}

// 查询参数详细
export function getConfig(configId: string): Promise<R<SysConfig>> {
    return request({
        url: '/system/config/' + configId,
        method: 'get'
    })
}

// 根据参数键名查询参数值
export function getConfigKey(configKey: string): Promise<R<string>> {
    return request({
        url: '/system/config/configKey/' + configKey,
        method: 'get'
    })
}

// 新增参数配置
export function addConfig(data: SysConfig): Promise<R> {
    const {configName, configKey, configValue, configType, remark} = data
    return request({
        url: '/system/config',
        method: 'post',
        data: {configName, configKey, configValue, configType, remark}
    })
}

// 修改参数配置
export function updateConfig(data: SysConfig): Promise<R> {
    const {configId, configName, configKey, configValue, configType, remark} = data
    return request({
        url: '/system/config',
        method: 'put',
        data: {configId, configName, configKey, configValue, configType, remark}
    })
}

// 删除参数配置
export function delConfig(configId: string | string[]): Promise<R> {
    return request({
        url: '/system/config/' + configId,
        method: 'delete'
    })
}

// 刷新参数缓存
export function refreshCache(): Promise<R> {
    return request({
        url: '/system/config/refreshCache',
        method: 'delete'
    })
}
