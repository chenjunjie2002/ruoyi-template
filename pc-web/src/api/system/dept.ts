import {post, query} from '@/utils/request'
import type {R, DeptQueryParams, DeptSortParams, SysDept} from '@/types'

// 查询部门列表
export function listDept(filters?: DeptQueryParams): Promise<R<SysDept[]>> {
    return query<R<SysDept[]>>('/system/dept/list', filters)
}

// 查询部门列表（排除节点）
export function listDeptExcludeChild(deptId: string): Promise<R<SysDept[]>> {
    return query<R<SysDept[]>>('/system/dept/list/exclude', {deptId})
}

// 查询部门详细
export function getDept(deptId: string): Promise<R<SysDept>> {
    return query<R<SysDept>>('/system/dept/detail', {deptId})
}

// 新增部门
export function addDept(data: SysDept): Promise<R> {
    const {parentId, deptName, orderNum, leader, phone, email, status}: typeof data = data
    return post<R>('/system/dept/add', {parentId, deptName, orderNum, leader, phone, email, status})
}

// 修改部门
export function updateDept(data: SysDept): Promise<R> {
    const {version, deptId, parentId, deptName, orderNum, leader, phone, email, status}: typeof data = data
    return post<R>('/system/dept/edit', {version, deptId, parentId, deptName, orderNum, leader, phone, email, status})
}

// 保存部门排序
export function updateDeptSort(data: DeptSortParams): Promise<R> {
    return post<R>('/system/dept/updateSort', data)
}

// 删除部门
export function delDept(deptId: string): Promise<R> {
    return post<R>('/system/dept/remove', {deptId})
}
