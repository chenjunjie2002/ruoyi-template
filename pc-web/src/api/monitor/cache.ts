import {createCacheApi, type CacheApi} from '@shared/api/monitor/cache'
import {apiClient} from '@/utils/request'

export const {
    listCacheKey, getCacheValue, clearCacheName, clearCacheKey, getCache, listCacheName,
    clearCacheAll
}: CacheApi = createCacheApi(apiClient())
