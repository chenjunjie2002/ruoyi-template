import {post, query} from '@/utils/request'
import type {PageRes, PostQueryParams, R, SysPost} from '@/types'

// 查询岗位列表
export function listPost(filters: PostQueryParams): Promise<PageRes<SysPost>> {
    return query('/system/post/list', filters)
}

// 查询岗位详细
export function getPost(postId: string): Promise<R<SysPost>> {
    return query('/system/post/detail', {postId})
}

// 新增岗位
export function addPost(data: SysPost): Promise<R> {
    const {postCode, postName, postSort, status, remark} = data
    return post('/system/post/add', {postCode, postName, postSort, status, remark})
}

// 修改岗位
export function updatePost(data: SysPost): Promise<R> {
    const {version, postId, postCode, postName, postSort, status, remark} = data
    return post('/system/post/edit', {version, postId, postCode, postName, postSort, status, remark})
}

// 删除岗位
export function delPost(postId: string | string[]): Promise<R> {
    return post('/system/post/remove', {postIds: Array.isArray(postId) ? postId : [postId]})
}
