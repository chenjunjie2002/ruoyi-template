import type {HttpClient} from '../client'
import type {R, DeptQueryParams, SysDept, Department} from '../../types'

export interface DeptApi {
    listDept(filters?: DeptQueryParams): Promise<R<Department[]>>
    listDeptExcludeChild(deptId: string): Promise<R<Department[]>>
    getDept(deptId: string): Promise<R<Department>>
    addDept(data: SysDept): Promise<R<void>>
    updateDept(data: SysDept): Promise<R<void>>
    delDept(deptId: string): Promise<R<void>>
}

export function createDeptApi(http: HttpClient): DeptApi {
    return {
        // 查询部门列表
        listDept(filters?: DeptQueryParams): Promise<R<Department[]>> {
            return http.query<R<Department[]>>('/system/dept/list', filters)
        },

        // 查询部门列表（排除节点）
        listDeptExcludeChild(deptId: string): Promise<R<Department[]>> {
            return http.query<R<Department[]>>('/system/dept/list/exclude', {deptId})
        },

        // 查询部门详细
        getDept(deptId: string): Promise<R<Department>> {
            return http.query<R<Department>>('/system/dept/detail', {deptId})
        },

        // 新增部门
        addDept(data: SysDept): Promise<R<void>> {
            const {parentId, deptName, orderNum, leader, phone, email, status}: typeof data = data
            return http.post<R<void>>('/system/dept/add', {parentId, deptName, orderNum, leader, phone, email, status})
        },

        // 修改部门
        updateDept(data: SysDept): Promise<R<void>> {
            const {version, deptId, parentId, deptName, orderNum, leader, phone, email, status}: typeof data = data
            return http.post<R<void>>('/system/dept/edit', {version, deptId, parentId, deptName, orderNum, leader, phone, email, status})
        },

        // 删除部门
        delDept(deptId: string): Promise<R<void>> {
            return http.post<R<void>>('/system/dept/remove', {deptId})
        }
    }
}
