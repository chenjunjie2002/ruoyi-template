import type {HttpClient} from '../client'
import type {DeptSortParams, R, DeptQueryParams, SysDept, Department} from '../../types'

/** 部门的跨端调用接口。 */
export interface DeptApi {
    /**
     * 查询部门列表。 `POST /system/dept/list`
     * 在可见范围内筛选部门，客户端可按 parentId 组装树。
     *
     * @param filters - 可选的部门筛选条件
     * @returns 未分页的部门列表
     */
    listDept(filters?: DeptQueryParams): Promise<R<Department[]>>
    /**
     * 查询可选上级部门。 `POST /system/dept/list/exclude`
     * 从可见部门中排除当前部门及其全部下级，供编辑时选择上级。
     *
     * @param deptId - 当前部门编号
     * @returns 可作为上级的部门列表
     */
    listDeptExcludeChild(deptId: string): Promise<R<Department[]>>
    /**
     * 获取部门详情。 `POST /system/dept/detail`
     * 校验数据范围后读取部门资料。
     *
     * @param deptId - 部门编号
     * @returns 部门资料及版本号
     */
    getDept(deptId: string): Promise<R<Department>>
    /**
     * 新增部门。 `POST /system/dept/add`
     * 在指定上级下创建部门并设置显示顺序。
     *
     * @param data - 上级编号、部门名称、显示顺序及联系信息
     * @returns 部门创建结果，data 为空
     */
    addDept(data: SysDept): Promise<R<void>>
    /**
     * 修改部门。 `POST /system/dept/edit`
     * 按版本更新部门资料，调整上级时同步维护下级部门的祖级路径。
     *
     * @param data - 部门编号、版本号和部门资料
     * @returns 部门修改结果，data 为空
     */
    updateDept(data: SysDept): Promise<R<void>>
    /**
     * 删除部门。 `POST /system/dept/remove`
     * 存在下级部门、关联用户或角色数据权限时无法删除。
     *
     * @param deptId - 待删除的部门编号
     * @returns 部门删除结果，data 为空
     */
    delDept(deptId: string): Promise<R<void>>
    /**
     * 批量调整部门顺序。 `POST /system/dept/updateSort`
     * 部门编号、顺序和版本按数组下标对应，任一记录冲突时整批回滚。
     *
     * @param data - 等长的部门编号、显示顺序和版本号数组
     * @returns 排序保存结果，data 为空
     */
    updateDeptSort(data: DeptSortParams): Promise<R<void>>
}

/**
 * 将部门接口绑定到当前端的请求层。
 *
 * @param http - 负责认证、版本检测和错误处理的客户端
 * @returns 使用该客户端的部门接口
 */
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
        },

        updateDeptSort(data: DeptSortParams): Promise<R<void>> {
            return http.post<R<void>>('/system/dept/updateSort', data)
        }
    }
}
