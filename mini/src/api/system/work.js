import request from '@/utils/request'
import {addType, delType, getType, listType, updateType} from './dict/type'
import {addData, delData, getData, listData, updateData} from './dict/data'

// 工作台只访问已注册的管理接口。
export const workApi = {
    user: {
        list: params => request({url: '/system/user/list', method: 'get', params}),
        get: id => request({url: '/system/user/' + id, method: 'get'}),
        add: data => request({url: '/system/user', method: 'post', data}),
        update: data => request({url: '/system/user', method: 'put', data}),
        remove: id => request({url: '/system/user/' + id, method: 'delete'})
    },
    role: {
        list: params => request({url: '/system/role/list', method: 'get', params}),
        get: id => request({url: '/system/role/' + id, method: 'get'}),
        add: data => request({url: '/system/role', method: 'post', data}),
        update: data => request({url: '/system/role', method: 'put', data}),
        remove: id => request({url: '/system/role/' + id, method: 'delete'})
    },
    menu: {
        list: params => request({url: '/system/menu/list', method: 'get', params}),
        get: id => request({url: '/system/menu/' + id, method: 'get'}),
        add: data => request({url: '/system/menu', method: 'post', data}),
        update: data => request({url: '/system/menu', method: 'put', data}),
        remove: id => request({url: '/system/menu/' + id, method: 'delete'})
    },
    dept: {
        list: params => request({url: '/system/dept/list', method: 'get', params}),
        get: id => request({url: '/system/dept/' + id, method: 'get'}),
        add: data => request({url: '/system/dept', method: 'post', data}),
        update: data => request({url: '/system/dept', method: 'put', data}),
        remove: id => request({url: '/system/dept/' + id, method: 'delete'})
    },
    post: {
        list: params => request({url: '/system/post/list', method: 'get', params}),
        get: id => request({url: '/system/post/' + id, method: 'get'}),
        add: data => request({url: '/system/post', method: 'post', data}),
        update: data => request({url: '/system/post', method: 'put', data}),
        remove: id => request({url: '/system/post/' + id, method: 'delete'})
    },
    dict: {
        list: listType, get: getType, add: addType, update: updateType, remove: delType
    },
    data: {
        list: listData, get: getData, add: addData, update: updateData, remove: delData
    },
    config: {
        list: params => request({url: '/system/config/list', method: 'get', params}),
        get: id => request({url: '/system/config/' + id, method: 'get'}),
        add: data => request({url: '/system/config', method: 'post', data}),
        update: data => request({url: '/system/config', method: 'put', data}),
        remove: id => request({url: '/system/config/' + id, method: 'delete'})
    },
    notice: {
        list: params => request({url: '/system/notice/list', method: 'get', params}),
        get: id => request({url: '/system/notice/' + id, method: 'get'}),
        add: data => request({url: '/system/notice', method: 'post', data}),
        update: data => request({url: '/system/notice', method: 'put', data}),
        remove: id => request({url: '/system/notice/' + id, method: 'delete'})
    },
    changes: {
        list: params => request({url: '/monitor/operlog/changes', method: 'get', params}),
        options: () => request({url: '/monitor/operlog/changes/options', method: 'get'})
    },
    operlog: {
        list: params => request({url: '/monitor/operlog/list', method: 'get', params}),
        detail: id => request({url: '/monitor/operlog/detail/' + id, method: 'get'}),
        remove: id => request({url: '/monitor/operlog/' + id, method: 'delete'})
    },
    logininfor: {
        list: params => request({url: '/monitor/logininfor/list', method: 'get', params}),
        remove: id => request({url: '/monitor/logininfor/' + id, method: 'delete'})
    }
}

export function getDeptTree() {
    return request({url: '/system/user/deptTree', method: 'get'})
}

export function getDeptParents(deptId) {
    return request({url: '/system/dept/list/exclude/' + deptId, method: 'get'})
}

export function getMenuTree() {
    return request({url: '/system/menu/treeselect', method: 'get'})
}

export function getRoleMenuTree(roleId) {
    return request({url: '/system/menu/roleMenuTreeselect/' + roleId, method: 'get'})
}

export function listNoticeTop() {
    return request({url: '/system/notice/listTop', method: 'get'})
}

export function markNoticeRead(noticeId) {
    return request({url: '/system/notice/markRead', method: 'post', params: {noticeId}})
}

export function getHolidayCalendar(year) {
    return request({url: '/system/holiday/' + year, silentError: true, timeout: 18000})
}
