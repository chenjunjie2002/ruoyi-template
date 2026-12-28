import {createDeptApi, type DeptApi} from '@shared/api/system/dept'
import {apiClient} from '@/utils/request'

export const {
    listDept, listDeptExcludeChild, getDept, addDept, updateDept, delDept,
    updateDeptSort
}: DeptApi = createDeptApi(apiClient())
