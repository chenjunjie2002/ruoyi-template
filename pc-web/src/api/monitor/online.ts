import {createOnlineApi, type OnlineApi} from '@shared/api/monitor/online'
import {apiClient} from '@/utils/request'

export const {list, forceLogout}: OnlineApi = createOnlineApi(apiClient())
