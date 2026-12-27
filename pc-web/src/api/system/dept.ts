import {createDeptApi, type DeptApi} from '@shared/api/system/dept'
import {apiClient, post} from '@/utils/request'
import type {R, DeptSortParams} from '@/types'

export const {listDept, listDeptExcludeChild, getDept, addDept, updateDept, delDept}: DeptApi = createDeptApi(apiClient())

/**
 * 批量调整部门顺序。 `POST /system/dept/updateSort`
 * 部门编号、顺序和版本按数组下标对应，任一记录冲突时整批回滚。
 *
 * @param data - 等长的部门编号、显示顺序和版本号数组
 * @returns 排序保存结果，data 为空
 */
export function updateDeptSort(data: DeptSortParams): Promise<R<void>> {
    return post<R<void>>('/system/dept/updateSort', data)
}
