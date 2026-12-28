import {createLogininforApi, type LogininforApi} from '@shared/api/monitor/logininfor'
import {apiClient} from '@/utils/request'

export const {list, delLogininfor, unlockLogininfor, cleanLogininfor}: LogininforApi = createLogininforApi(apiClient())
