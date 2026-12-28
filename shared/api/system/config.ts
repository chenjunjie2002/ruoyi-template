import type {HttpClient} from '../client'
import type {R, PageRes, ConfigQueryParams, SysConfig} from '../../types'

/** 系统参数的跨端调用接口。 */
export interface ConfigApi {
    /**
     * 分页查询系统参数。 `POST /system/config/list`
     * 按名称、键名、是否内置和创建时间等条件筛选。
     *
     * @param filters - 系统参数筛选条件和分页参数
     * @returns 系统参数列表及分页信息
     */
    listConfig(filters: ConfigQueryParams): Promise<PageRes<SysConfig>>
    /**
     * 获取系统参数详情。 `POST /system/config/detail`
     * 使用参数编号读取完整配置，按键名取值请调用 configKey 接口。
     *
     * @param configId - 系统参数编号
     * @returns 参数配置及版本号
     */
    getConfig(configId: string): Promise<R<SysConfig>>
    /**
     * 新增系统参数。 `POST /system/config/add`
     * 参数键名须唯一，保存后可按键名取值。
     *
     * @param data - 参数名称、键名、键值及内置标记
     * @returns 参数创建结果，data 为空
     */
    addConfig(data: SysConfig): Promise<R<void>>
    /**
     * 修改系统参数。 `POST /system/config/edit`
     * 按版本更新配置，改名后使用新键名读取。
     *
     * @param data - 参数编号、版本号及配置内容
     * @returns 参数修改结果，data 为空
     */
    updateConfig(data: SysConfig): Promise<R<void>>
    /**
     * 删除系统参数。 `POST /system/config/remove`
     * 只允许删除非内置参数，支持一次指定多个编号。
     *
     * @param configId - 单个参数编号或编号列表
     * @returns 参数删除结果，data 为空
     */
    delConfig(configId: string | string[]): Promise<R<void>>
    /**
     * 按键名读取参数值。 `POST /system/config/configKey`
     * 优先读取缓存，未命中时查询系统配置。
     *
     * @param configKey - 参数键名
     * @returns 参数值，未找到时返回空字符串
     */
    getConfigKey(configKey: string): Promise<R<string>>
    /**
     * 刷新系统参数缓存。 `POST /system/config/refreshCache`
     * 清除已有参数缓存并从数据库重新加载。
     *
     * @returns 参数缓存刷新结果，data 为空
     */
    refreshCache(): Promise<R<void>>
}

/**
 * 将系统参数接口绑定到当前端的请求层。
 *
 * @param http - 负责认证、版本检测和错误处理的客户端
 * @returns 使用该客户端的系统参数接口
 */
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
        },

        getConfigKey(configKey: string): Promise<R<string>> {
            return http.query<R<string>>('/system/config/configKey', {configKey})
        },

        refreshCache(): Promise<R<void>> {
            return http.post<R<void>>('/system/config/refreshCache')
        }
    }
}
