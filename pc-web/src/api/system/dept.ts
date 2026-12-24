import request from '@/utils/request'
import type {R, DeptQueryParams, DeptSortParams, SysDept} from '@/types'

// 查询部门列表
export function listDept(query?: DeptQueryParams): Promise<R<SysDept[]>> {
    return request({
        url: '/system/dept/list',
        method: 'get',
        params: query
    })
}

// 查询部门列表（排除节点）
export function listDeptExcludeChild(deptId: string): Promise<R<SysDept[]>> {
    return request({
        url: '/system/dept/list/exclude/' + deptId,
        method: 'get'
    })
}

// 查询部门详细
export function getDept(deptId: string): Promise<R<SysDept>> {
    return request({
        url: '/system/dept/' + deptId,
        method: 'get'
    })
}

// 新增部门
export function addDept(data: SysDept): Promise<R> {
    const {parentId, deptName, orderNum, leader, phone, email, status} = data
    return request({
        url: '/system/dept',
        method: 'post',
        data: {parentId, deptName, orderNum, leader, phone, email, status}
    })
}

// 修改部门
export function updateDept(data: SysDept): Promise<R> {
    const {deptId, parentId, deptName, orderNum, leader, phone, email, status} = data
    return request({
        url: '/system/dept',
        method: 'put',
        data: {deptId, parentId, deptName, orderNum, leader, phone, email, status}
    })
}

// 保存部门排序
export function updateDeptSort(data: DeptSortParams): Promise<R> {
    return request({
        url: '/system/dept/updateSort',
        method: 'put',
        data: data
    })
}

// 删除部门
export function delDept(deptId: string): Promise<R> {
    return request({
        url: '/system/dept/' + deptId,
        method: 'delete'
    })
}
