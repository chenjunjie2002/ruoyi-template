import request from '@/utils/request'
import type {R, PostQueryParams, SysPost, TableDataInfo} from '@/types'

// 查询岗位列表
export function listPost(query: PostQueryParams): Promise<TableDataInfo<SysPost>> {
    return request({
        url: '/system/post/list',
        method: 'get',
        params: query
    })
}

// 查询岗位详细
export function getPost(postId: string): Promise<R<SysPost>> {
    return request({
        url: '/system/post/' + postId,
        method: 'get'
    })
}

// 新增岗位
export function addPost(data: SysPost): Promise<R> {
    const {postCode, postName, postSort, status, remark} = data
    return request({
        url: '/system/post',
        method: 'post',
        data: {postCode, postName, postSort, status, remark}
    })
}

// 修改岗位
export function updatePost(data: SysPost): Promise<R> {
    const {postId, postCode, postName, postSort, status, remark} = data
    return request({
        url: '/system/post',
        method: 'put',
        data: {postId, postCode, postName, postSort, status, remark}
    })
}

// 删除岗位
export function delPost(postId: string | string[]): Promise<R> {
    return request({
        url: '/system/post/' + postId,
        method: 'delete'
    })
}
