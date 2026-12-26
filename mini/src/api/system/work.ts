import request, {type BasePageDto, requestPage} from '@/utils/request'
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
    noticeContent?: string
}

export interface WorkEdit extends WorkForm {
    version: number
}

export interface WorkRow {
    [key: string]: unknown

    version?: number
    admin?: boolean
    dept?: { deptName: string }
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
    roles: { roleId: string; roleName: string; status: string }[]
    posts: { postId: string; postName: string; status: string }[]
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

interface NoticeDetail extends WorkRow {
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

export type ChangeOptions = Record<string, { label: string; value: string }[]>

// 工作台只访问已注册的管理接口。菜单、部门保留完整树，其余列表服务端分页。
export const workApi = {
    user: {
        list: (data: PageQuery) => requestPage<WorkRow>('/system/user/list', data),
        get: (userId: string) => request<UserDetail>({url: '/system/user/detail', data: userId ? {userId} : {}}),
        add: (data: WorkForm) => request({url: '/system/user/add', data}),
        update: (data: WorkEdit) => request({url: '/system/user/edit', data}),
        remove: (userId: string) => request({url: '/system/user/remove', data: {userIds: [userId]}})
    },
    role: {
        list: (data: PageQuery) => requestPage<WorkRow>('/system/role/list', data),
        get: (roleId: string) => request<WorkRow>({url: '/system/role/detail', data: {roleId}}),
        add: (data: WorkForm) => request({url: '/system/role/add', data}),
        update: (data: WorkEdit) => request({url: '/system/role/edit', data}),
        remove: (roleId: string) => request({url: '/system/role/remove', data: {roleIds: [roleId]}})
    },
    menu: {
        list: (data: Filters = {}) => request<Menu[]>({url: '/system/menu/list', data}),
        get: (menuId: string) => request<Menu>({url: '/system/menu/detail', data: {menuId}}),
        add: (data: WorkForm) => request({url: '/system/menu/add', data}),
        update: (data: WorkEdit) => request({url: '/system/menu/edit', data}),
        remove: (menuId: string) => request({url: '/system/menu/remove', data: {menuId}})
    },
    dept: {
        list: (data: Filters = {}) => request<Department[]>({url: '/system/dept/list', data}),
        get: (deptId: string) => request<Department>({url: '/system/dept/detail', data: {deptId}}),
        add: (data: WorkForm) => request({url: '/system/dept/add', data}),
        update: (data: WorkEdit) => request({url: '/system/dept/edit', data}),
        remove: (deptId: string) => request({url: '/system/dept/remove', data: {deptId}})
    },
    post: {
        list: (data: PageQuery) => requestPage<WorkRow>('/system/post/list', data),
        get: (postId: string) => request<WorkRow>({url: '/system/post/detail', data: {postId}}),
        add: (data: WorkForm) => request({url: '/system/post/add', data}),
        update: (data: WorkEdit) => request({url: '/system/post/edit', data}),
        remove: (postId: string) => request({url: '/system/post/remove', data: {postIds: [postId]}})
    },
    config: {
        list: (data: PageQuery) => requestPage<WorkRow>('/system/config/list', data),
        get: (configId: string) => request<WorkRow>({url: '/system/config/detail', data: {configId}}),
        add: (data: WorkForm) => request({url: '/system/config/add', data}),
        update: (data: WorkEdit) => request({url: '/system/config/edit', data}),
        remove: (configId: string) => request({url: '/system/config/remove', data: {configIds: [configId]}})
    },
    notice: {
        list: (data: PageQuery) => requestPage<WorkRow>('/system/notice/list', data),
        get: (noticeId: string) => request<NoticeDetail>({url: '/system/notice/detail', data: {noticeId}}),
        add: (data: WorkForm) => request({url: '/system/notice/add', data}),
        update: (data: WorkEdit) => request({url: '/system/notice/edit', data}),
        remove: (noticeId: string) => request({url: '/system/notice/remove', data: {noticeIds: [noticeId]}})
    },
    operlog: {
        list: (data: PageQuery) => requestPage<WorkRow>('/monitor/operlog/list', data),
        detail: (operId: string) => request<{ errorMsg?: string }>({url: '/monitor/operlog/detail', data: {operId}}),
        remove: (operId: string) => request<number>({url: '/monitor/operlog/remove', data: {operIds: [operId]}})
    },
    logininfor: {
        list: (data: PageQuery) => requestPage<WorkRow>('/monitor/logininfor/list', data),
        remove: (infoId: string) => request({url: '/monitor/logininfor/remove', data: {infoIds: [infoId]}})
    },
    dict: {
        list: listType, get: getType, add: addType, update: updateType, remove: delType
    },
    data: {
        list: listData, get: getData, add: addData, update: updateData, remove: delData
    },
    changes: {
        list: (data: PageQuery) => requestPage<ChangeRow>('/monitor/operlog/changes', data),
        options: () => request<ChangeOptions>({url: '/monitor/operlog/changes/options'})
    }
}

export function getDeptTree() {
    return request<TreeOption[]>({url: '/system/user/deptTree'})
}

export function getDeptParents(deptId: string) {
    return request<Department[]>({url: '/system/dept/list/exclude', data: {deptId}})
}

export function getMenuTree() {
    return request<TreeOption[]>({url: '/system/menu/treeselect'})
}

export function getRoleMenuTree(roleId: string) {
    return request<{ menus: TreeOption[]; checkedKeys: string[] }>({
        url: '/system/menu/roleMenuTreeselect',
        data: {roleId}
    })
}

export function listNoticeTop() {
    return request<{ notices: NoticeItem[]; unreadCount: number }>({url: '/system/notice/listTop'})
}

export function markNoticeRead(noticeId: string) {
    return request({url: '/system/notice/markRead', data: {noticeId}})
}

export function getHolidayCalendar(year: number) {
    return request<HolidayCalendar>({url: '/system/holiday/detail', data: {year}, silentError: true, timeout: 18000})
}
