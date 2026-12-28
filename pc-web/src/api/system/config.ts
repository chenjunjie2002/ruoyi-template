import {createConfigApi, type ConfigApi} from '@shared/api/system/config'
import {apiClient} from '@/utils/request'

export const {
    listConfig, getConfig, addConfig, updateConfig, delConfig, getConfigKey,
    refreshCache
}: ConfigApi = createConfigApi(apiClient())
