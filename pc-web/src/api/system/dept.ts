import {createDeptApi, type DeptApi} from '@shared/api/system/dept'
import {apiClient, post} from '@/utils/request'
import type {R, DeptSortParams} from '@/types'

export const {listDept, listDeptExcludeChild, getDept, addDept, updateDept, delDept}: DeptApi = createDeptApi(apiClient())

// 保存部门排序
export function updateDeptSort(data: DeptSortParams): Promise<R<void>> {
    return post<R<void>>('/system/dept/updateSort', data)
}
