import {post, query} from '@/utils/request'
import type {R, PostQueryParams, SysPost, PageRes} from '@/types'

// 查询岗位列表
export function listPost(filters: PostQueryParams): Promise<PageRes<SysPost>> {
    return query<PageRes<SysPost>>('/system/post/list', filters)
}

// 查询岗位详细
export function getPost(postId: string): Promise<R<SysPost>> {
    return query<R<SysPost>>('/system/post/detail', {postId})
}

// 新增岗位
export function addPost(data: SysPost): Promise<R> {
    const {postCode, postName, postSort, status, remark}: typeof data = data
    return post<R>('/system/post/add', {postCode, postName, postSort, status, remark})
}

// 修改岗位
export function updatePost(data: SysPost): Promise<R> {
    const {version, postId, postCode, postName, postSort, status, remark}: typeof data = data
    return post<R>('/system/post/edit', {version, postId, postCode, postName, postSort, status, remark})
}

// 删除岗位
export function delPost(postId: string | string[]): Promise<R> {
    return post<R>('/system/post/remove', {postIds: Array.isArray(postId) ? postId : [postId]})
}
