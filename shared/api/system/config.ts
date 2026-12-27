import type {HttpClient} from '../client'
import type {R, PageRes, ConfigQueryParams, SysConfig} from '../../types'

export interface ConfigApi {
    listConfig(filters: ConfigQueryParams): Promise<PageRes<SysConfig>>
    getConfig(configId: string): Promise<R<SysConfig>>
    addConfig(data: SysConfig): Promise<R<void>>
    updateConfig(data: SysConfig): Promise<R<void>>
    delConfig(configId: string | string[]): Promise<R<void>>
}

export function createConfigApi(http: HttpClient): ConfigApi {
    return {
        // 查询参数列表
        listConfig(filters: ConfigQueryParams): Promise<PageRes<SysConfig>> {
            return http.query<PageRes<SysConfig>>('/system/config/list', filters)
        },

        // 查询参数详细
        getConfig(configId: string): Promise<R<SysConfig>> {
            return http.query<R<SysConfig>>('/system/config/detail', {configId})
        },

        // 新增参数配置
        addConfig(data: SysConfig): Promise<R<void>> {
            const {configName, configKey, configValue, configType, remark}: typeof data = data
            return http.post<R<void>>('/system/config/add', {configName, configKey, configValue, configType, remark})
        },

        // 修改参数配置
        updateConfig(data: SysConfig): Promise<R<void>> {
            const {version, configId, configName, configKey, configValue, configType, remark}: typeof data = data
            return http.post<R<void>>('/system/config/edit', {version, configId, configName, configKey, configValue, configType, remark})
        },

        // 删除参数配置
        delConfig(configId: string | string[]): Promise<R<void>> {
            return http.post<R<void>>('/system/config/remove', {configIds: Array.isArray(configId) ? configId : [configId]})
        }
    }
}
