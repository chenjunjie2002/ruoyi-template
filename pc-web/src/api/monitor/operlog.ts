import {createOperlogApi, type OperlogApi} from '@shared/api/monitor/operlog'
import {apiClient} from '@/utils/request'

export const {list, getOperlog, delOperlog, listChanges, changeOptions, getTrace, cleanOperlog}: OperlogApi = createOperlogApi(apiClient())
