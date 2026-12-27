import type {
    BasePageDto, ChangeRow, ChangeOptions, Menu, Department, NoticeDetail, PageRes, R,
    UserFormDataResult as UserDetail
} from '@shared/types'
import {apiClient} from '@/utils/request'
import type {HttpClient} from '@shared/api/client'
import {userApi as user} from './user'
import type {TreeRow} from '@shared/tree-branches'
import {createRoleApi, type RoleApi} from '@shared/api/system/role'
import {createMenuApi, type MenuApi} from '@shared/api/system/menu'
import {createDeptApi, type DeptApi} from '@shared/api/system/dept'
import {createPostApi, type PostApi} from '@shared/api/system/post'
import {createConfigApi, type ConfigApi} from '@shared/api/system/config'
import {createNoticeApi, type NoticeApi} from '@shared/api/system/notice'
import {createOperlogApi, type OperlogApi} from '@shared/api/monitor/operlog'
import {createLogininforApi, type LogininforApi} from '@shared/api/monitor/logininfor'
import {createHolidayApi, type HolidayApi} from '@shared/api/system/holiday'
import {addType, delType, getType, listType, updateType} from './dict/type'
import {addData, delData, getData, listData, updateData} from './dict/data'

export type {
    ChangeField, ChangeRow, ChangeOptions, Menu, Department, TreeSelect as TreeOption,
    NoticeDetail, NoticeItem, UserFormDataResult as UserDetail
} from '@shared/types'

// 工作台由字段配置驱动，保留动态表单和树形列表的显示状态。
export type Filters = Record<string, string | number | boolean | undefined>
export type PageQuery = Filters & BasePageDto

export interface WorkForm {
    [key: string]: string | number | boolean | string[] | undefined
    version?: number
    postIds?: string[]
    roleIds?: string[]
    menuType?: Menu['menuType']
    noticeContent?: string
}

export interface WorkEdit extends WorkForm {
    version: number
}

export interface WorkRow {
    [key: string]: unknown
    version?: number
    admin?: boolean
    dept?: {deptName?: string}
    parentId?: string
    parentName?: string
    errorMsg?: string | null
    dictType?: string
    noticeContent?: string
    branch?: Pick<TreeRow<WorkRow>, 'lines' | 'open'>
}

interface EditApi<T = WorkRow> {
    get(id: string): Promise<R<T>>
    add(data: WorkForm): Promise<R<void>>
    update(data: WorkEdit): Promise<R<void>>
    remove(id: string): Promise<R<void>>
}

interface PageApi<T = WorkRow> {
    list(data: PageQuery): Promise<PageRes<T>>
}

interface TreeApi<T> extends EditApi<T> {
    list(data?: Filters): Promise<R<T[]>>
}

interface WorkApi {
    user: PageApi & EditApi<UserDetail>
    role: PageApi & EditApi
    menu: TreeApi<Menu>
    dept: TreeApi<Department>
    post: PageApi & EditApi
    config: PageApi & EditApi
    notice: PageApi & EditApi<NoticeDetail>
    dict: PageApi & EditApi
    data: PageApi & EditApi
    operlog: PageApi & {
        detail(operId: string): Promise<R<{errorMsg?: string}>>
        remove(operId: string): Promise<R<number>>
    }
    logininfor: PageApi & Pick<EditApi, 'remove'>
    changes: PageApi<ChangeRow> & {options(): Promise<R<ChangeOptions>>}
}

// 工作台只访问已注册的管理接口。菜单、部门保留完整树，其余列表服务端分页。
const http: HttpClient = apiClient()
const role: RoleApi = createRoleApi(http)
const menu: MenuApi = createMenuApi(http)
const dept: DeptApi = createDeptApi(http)
const post: PostApi = createPostApi(http)
const config: ConfigApi = createConfigApi(http)
const notice: NoticeApi = createNoticeApi(http)
const operlog: OperlogApi = createOperlogApi(http)
const logininfor: LogininforApi = createLogininforApi(http)
const holiday: HolidayApi = createHolidayApi(http)

export const workApi: WorkApi = {
    user: {
        list: user.listUser, get: user.getUser, add: user.addUser,
        update: user.updateUser, remove: user.delUser
    },
    role: {
        list: role.listRole, get: role.getRole, add: role.addRole,
        update: role.updateRole, remove: role.delRole
    },
    menu: {
        list: menu.listMenu, get: menu.getMenu, add: menu.addMenu,
        update: menu.updateMenu, remove: menu.delMenu
    },
    dept: {
        list: dept.listDept, get: dept.getDept, add: dept.addDept,
        update: dept.updateDept, remove: dept.delDept
    },
    post: {
        list: post.listPost, get: post.getPost, add: post.addPost,
        update: post.updatePost, remove: post.delPost
    },
    config: {
        list: config.listConfig, get: config.getConfig, add: config.addConfig,
        update: config.updateConfig, remove: config.delConfig
    },
    notice: {
        list: notice.listNotice, get: notice.getNotice, add: notice.addNotice,
        update: notice.updateNotice, remove: notice.delNotice
    },
    dict: {
        list: listType, get: getType, add: addType,
        update: updateType, remove: delType
    },
    data: {
        list: listData, get: getData, add: addData,
        update: updateData, remove: delData
    },
    operlog: {list: operlog.list, detail: operlog.getOperlog, remove: operlog.delOperlog},
    logininfor: {list: logininfor.list, remove: logininfor.delLogininfor},
    changes: {list: operlog.listChanges, options: operlog.changeOptions}
}

export const {deptTreeSelect: getDeptTree}: typeof user = user
export const {listDeptExcludeChild: getDeptParents}: DeptApi = dept
export const {treeselect: getMenuTree, roleMenuTreeselect: getRoleMenuTree}: MenuApi = menu
export const {listNoticeTop, markNoticeRead}: NoticeApi = notice
export const {getHolidayCalendar}: HolidayApi = holiday
