import type {HttpClient} from '../client'
import type {CacheInfo, R, SysCache} from '../../types'

/** 缓存管理的跨端调用接口。 */
export interface CacheApi {
    /**
     * 查询分组下的缓存键。 `POST /monitor/cache/getKeys`
     * 按缓存分组前缀匹配，并按键名排序。
     *
     * @param cacheName - 从分组列表取得的缓存键前缀
     * @returns 含分组前缀的完整键名集合
     */
    listCacheKey(cacheName: string): Promise<R<string[]>>
    /**
     * 查询单个缓存值。 `POST /monitor/cache/getValue`
     * 使用完整键名读取字符串值，响应中的展示键名已去掉分组前缀。
     *
     * @param cacheName - 从分组列表获取的键名前缀
     * @param cacheKey - 带分组前缀的完整缓存键
     * @returns 分组名、展示键名和缓存内容
     */
    getCacheValue(cacheName: string, cacheKey: string): Promise<R<SysCache>>
    /**
     * 清空缓存分组。 `POST /monitor/cache/clearCacheName`
     * 删除当前 Redis 数据库中匹配该前缀的全部缓存。
     *
     * @param cacheName - 待清理的缓存键前缀
     * @returns 分组清理结果，data 为空
     */
    clearCacheName(cacheName: string): Promise<R<void>>
    /**
     * 删除单个缓存键。 `POST /monitor/cache/clearCacheKey`
     * 使用 getKeys 返回的完整键名删除一条缓存。
     *
     * @param cacheKey - 含分组前缀的完整键名
     * @returns 缓存删除结果，data 为空
     */
    clearCacheKey(cacheKey: string): Promise<R<void>>
    /**
     * 获取 Redis 运行概况。 `POST /monitor/cache`
     * 读取当前 Redis 数据库的键数、实例信息和命令统计。
     *
     * @returns 键总数、运行指标和命令调用次数
     */
    getCache(): Promise<R<CacheInfo>>
    /**
     * 获取缓存分组。 `POST /monitor/cache/getNames`
     * 列出系统预设的缓存键前缀及其用途。
     *
     * @returns 缓存分组列表
     */
    listCacheName(): Promise<R<SysCache[]>>
    /**
     * 清空当前 Redis 数据库的缓存。 `POST /monitor/cache/clearCacheAll`
     * 删除当前库中的全部键，包括登录会话和验证码，可能导致用户退出登录。
     *
     * @returns 全部缓存清理结果，data 为空
     */
    clearCacheAll(): Promise<R<void>>
}

/**
 * 将缓存管理接口绑定到当前端的请求层。
 *
 * @param http - 负责认证、版本检测和错误处理的客户端
 * @returns 使用该客户端的缓存管理接口
 */
export function createCacheApi(http: HttpClient): CacheApi {
    return {
        listCacheKey(cacheName: string): Promise<R<string[]>> {
            return http.query<R<string[]>>('/monitor/cache/getKeys', {cacheName})
        },

        getCacheValue(cacheName: string, cacheKey: string): Promise<R<SysCache>> {
            return http.query<R<SysCache>>('/monitor/cache/getValue', {cacheName, cacheKey})
        },

        clearCacheName(cacheName: string): Promise<R<void>> {
            return http.post<R<void>>('/monitor/cache/clearCacheName', {cacheName})
        },

        clearCacheKey(cacheKey: string): Promise<R<void>> {
            return http.post<R<void>>('/monitor/cache/clearCacheKey', {cacheKey})
        },

        getCache(): Promise<R<CacheInfo>> {
            return http.query<R<CacheInfo>>('/monitor/cache')
        },

        listCacheName(): Promise<R<SysCache[]>> {
            return http.query<R<SysCache[]>>('/monitor/cache/getNames')
        },

        clearCacheAll(): Promise<R<void>> {
            return http.post<R<void>>('/monitor/cache/clearCacheAll')
        }
    }
}
