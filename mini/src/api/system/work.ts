import request, {requestPage, type BasePageDto, type R, type PageRes} from '@/utils/request'
import type {TreeRow} from '@shared/tree-branches'
import type {HolidayCalendar} from '@shared/holiday'
import {addType, delType, getType, listType, updateType} from './dict/type'
import {addData, delData, getData, listData, updateData} from './dict/data'

export type Filters = Record<string, string | number | boolean | undefined>
export type PageQuery = Filters & BasePageDto

export interface WorkForm {
    [key: string]: string | number | boolean | string[] | undefined
    version?: number
    postIds?: string[]
    roleIds?: string[]
    menuType?: string
    noticeContent?: string
}

export interface WorkEdit extends WorkForm {
    version: number
}

export interface WorkRow {
    [key: string]: unknown
    version?: number
    admin?: boolean
    dept?: {deptName: string}
    parentId?: string
    parentName?: string
    errorMsg?: string | null
    dictType?: string
    noticeContent?: string
    branch?: Pick<TreeRow<WorkRow>, 'lines' | 'open'>
}

export interface Department extends WorkRow {
    deptId: string
    deptName: string
    parentId: string
    status: string
}

export interface Menu extends WorkRow {
    menuId: string
    menuName: string
    parentId: string
    menuType: string
}

export interface TreeOption {
    id: string
    label: string
    disabled?: boolean
    children?: TreeOption[]
}

export interface UserDetail {
    user?: WorkRow
    roles: {roleId: string; roleName: string; status: string}[]
    posts: {postId: string; postName: string; status: string}[]
    postIds?: string[]
    roleIds?: string[]
}

export interface NoticeItem {
    noticeId: string
    noticeTitle: string
    createBy: string
    createTime: string
    isRead: boolean
}

export interface NoticeDetail extends WorkRow {
    noticeContent: string
}

export interface ChangeField {
    label: string
    beforeValue: string | null
    afterValue: string | null
    masked: boolean
}

export interface ChangeRow extends WorkRow {
    eventId: string
    recordCount: number
    actionName: string
    objectName: string
    objectType: string
    fields: ChangeField[]
}

export type ChangeOptions = Record<string, {label: string; value: string}[]>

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
export const workApi: WorkApi = {
    user: {
        list: (data: PageQuery): Promise<PageRes<WorkRow>> => requestPage<WorkRow>('/system/user/list', data),
        get: (userId: string): Promise<R<UserDetail>> => request<UserDetail>({url: '/system/user/detail', data: userId ? {userId} : {}}),
        add: (data: WorkForm): Promise<R<void>> => request<void>({url: '/system/user/add', data}),
        update: (data: WorkEdit): Promise<R<void>> => request<void>({url: '/system/user/edit', data}),
        remove: (userId: string): Promise<R<void>> => request<void>({url: '/system/user/remove', data: {userIds: [userId]}})
    },
    role: {
        list: (data: PageQuery): Promise<PageRes<WorkRow>> => requestPage<WorkRow>('/system/role/list', data),
        get: (roleId: string): Promise<R<WorkRow>> => request<WorkRow>({url: '/system/role/detail', data: {roleId}}),
        add: (data: WorkForm): Promise<R<void>> => request<void>({url: '/system/role/add', data}),
        update: (data: WorkEdit): Promise<R<void>> => request<void>({url: '/system/role/edit', data}),
        remove: (roleId: string): Promise<R<void>> => request<void>({url: '/system/role/remove', data: {roleIds: [roleId]}})
    },
    menu: {
        list: (data: Filters = {}): Promise<R<Menu[]>> => request<Menu[]>({url: '/system/menu/list', data}),
        get: (menuId: string): Promise<R<Menu>> => request<Menu>({url: '/system/menu/detail', data: {menuId}}),
        add: (data: WorkForm): Promise<R<void>> => request<void>({url: '/system/menu/add', data}),
        update: (data: WorkEdit): Promise<R<void>> => request<void>({url: '/system/menu/edit', data}),
        remove: (menuId: string): Promise<R<void>> => request<void>({url: '/system/menu/remove', data: {menuId}})
    },
    dept: {
        list: (data: Filters = {}): Promise<R<Department[]>> => request<Department[]>({url: '/system/dept/list', data}),
        get: (deptId: string): Promise<R<Department>> => request<Department>({url: '/system/dept/detail', data: {deptId}}),
        add: (data: WorkForm): Promise<R<void>> => request<void>({url: '/system/dept/add', data}),
        update: (data: WorkEdit): Promise<R<void>> => request<void>({url: '/system/dept/edit', data}),
        remove: (deptId: string): Promise<R<void>> => request<void>({url: '/system/dept/remove', data: {deptId}})
    },
    post: {
        list: (data: PageQuery): Promise<PageRes<WorkRow>> => requestPage<WorkRow>('/system/post/list', data),
        get: (postId: string): Promise<R<WorkRow>> => request<WorkRow>({url: '/system/post/detail', data: {postId}}),
        add: (data: WorkForm): Promise<R<void>> => request<void>({url: '/system/post/add', data}),
        update: (data: WorkEdit): Promise<R<void>> => request<void>({url: '/system/post/edit', data}),
        remove: (postId: string): Promise<R<void>> => request<void>({url: '/system/post/remove', data: {postIds: [postId]}})
    },
    config: {
        list: (data: PageQuery): Promise<PageRes<WorkRow>> => requestPage<WorkRow>('/system/config/list', data),
        get: (configId: string): Promise<R<WorkRow>> => request<WorkRow>({url: '/system/config/detail', data: {configId}}),
        add: (data: WorkForm): Promise<R<void>> => request<void>({url: '/system/config/add', data}),
        update: (data: WorkEdit): Promise<R<void>> => request<void>({url: '/system/config/edit', data}),
        remove: (configId: string): Promise<R<void>> => request<void>({url: '/system/config/remove', data: {configIds: [configId]}})
    },
    notice: {
        list: (data: PageQuery): Promise<PageRes<WorkRow>> => requestPage<WorkRow>('/system/notice/list', data),
        get: (noticeId: string): Promise<R<NoticeDetail>> => request<NoticeDetail>({url: '/system/notice/detail', data: {noticeId}}),
        add: (data: WorkForm): Promise<R<void>> => request<void>({url: '/system/notice/add', data}),
        update: (data: WorkEdit): Promise<R<void>> => request<void>({url: '/system/notice/edit', data}),
        remove: (noticeId: string): Promise<R<void>> => request<void>({url: '/system/notice/remove', data: {noticeIds: [noticeId]}})
    },
    operlog: {
        list: (data: PageQuery): Promise<PageRes<WorkRow>> => requestPage<WorkRow>('/monitor/operlog/list', data),
        detail: (operId: string): Promise<R<{ errorMsg?: string }>> => request<{errorMsg?: string}>({url: '/monitor/operlog/detail', data: {operId}}),
        remove: (operId: string): Promise<R<number>> => request<number>({url: '/monitor/operlog/remove', data: {operIds: [operId]}})
    },
    logininfor: {
        list: (data: PageQuery): Promise<PageRes<WorkRow>> => requestPage<WorkRow>('/monitor/logininfor/list', data),
        remove: (infoId: string): Promise<R<void>> => request<void>({url: '/monitor/logininfor/remove', data: {infoIds: [infoId]}})
    },
    dict: {
        list: listType, get: getType, add: addType, update: updateType, remove: delType
    },
    data: {
        list: listData, get: getData, add: addData, update: updateData, remove: delData
    },
    changes: {
        list: (data: PageQuery): Promise<PageRes<ChangeRow>> => requestPage<ChangeRow>('/monitor/operlog/changes', data),
        options: (): Promise<R<ChangeOptions>> => request<ChangeOptions>({url: '/monitor/operlog/changes/options'})
    }
}

export function getDeptTree(): Promise<R<TreeOption[]>> {
    return request<TreeOption[]>({url: '/system/user/deptTree'})
}

export function getDeptParents(deptId: string): Promise<R<Department[]>> {
    return request<Department[]>({url: '/system/dept/list/exclude', data: {deptId}})
}

export function getMenuTree(): Promise<R<TreeOption[]>> {
    return request<TreeOption[]>({url: '/system/menu/treeselect'})
}

export function getRoleMenuTree(roleId: string): Promise<R<{ menus: TreeOption[]; checkedKeys: string[] }>> {
    return request<{menus: TreeOption[]; checkedKeys: string[]}>({url: '/system/menu/roleMenuTreeselect', data: {roleId}})
}

export function listNoticeTop(): Promise<R<{ notices: NoticeItem[]; unreadCount: number }>> {
    return request<{notices: NoticeItem[]; unreadCount: number}>({url: '/system/notice/listTop'})
}

export function markNoticeRead(noticeId: string): Promise<R<void>> {
    return request<void>({url: '/system/notice/markRead', data: {noticeId}})
}

export function getHolidayCalendar(year: number): Promise<R<HolidayCalendar>> {
    return request<HolidayCalendar>({url: '/system/holiday/detail', data: {year}, silentError: true, timeout: 18000})
}
