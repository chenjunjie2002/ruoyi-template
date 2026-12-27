import {post, query} from '@/utils/request'
import type {CacheInfo, R, SysCache} from '@/types'

// 查询缓存详细
export function getCache(): Promise<R<CacheInfo>> {
    return query<R<CacheInfo>>('/monitor/cache')
}

// 查询缓存名称列表
export function listCacheName(): Promise<R<SysCache[]>> {
    return query<R<SysCache[]>>('/monitor/cache/getNames')
}

// 查询缓存键名列表
export function listCacheKey(cacheName: string): Promise<R<string[]>> {
    return query<R<string[]>>('/monitor/cache/getKeys', {cacheName})
}

// 查询缓存内容
export function getCacheValue(cacheName: string, cacheKey: string): Promise<R<SysCache>> {
    return query<R<SysCache>>('/monitor/cache/getValue', {cacheName, cacheKey})
}

// 清理指定名称缓存
export function clearCacheName(cacheName: string): Promise<R<void>> {
    return post<R<void>>('/monitor/cache/clearCacheName', {cacheName})
}

// 清理指定键名缓存
export function clearCacheKey(cacheKey: string): Promise<R<void>> {
    return post<R<void>>('/monitor/cache/clearCacheKey', {cacheKey})
}

// 清理全部缓存
export function clearCacheAll(): Promise<R<void>> {
    return post<R<void>>('/monitor/cache/clearCacheAll')
}
