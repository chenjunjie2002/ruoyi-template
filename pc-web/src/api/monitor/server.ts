import {createServerApi, type ServerApi} from '@shared/api/monitor/server'
import {apiClient} from '@/utils/request'
export type {ServerInfo} from '@shared/api/monitor/server'

export const {getServer}: ServerApi = createServerApi(apiClient())
