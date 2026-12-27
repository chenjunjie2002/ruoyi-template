import type {HttpClient} from '../client'
import type {R, PageRes, PostQueryParams, SysPost} from '../../types'

export interface PostApi {
    listPost(filters: PostQueryParams): Promise<PageRes<SysPost>>
    getPost(postId: string): Promise<R<SysPost>>
    addPost(data: SysPost): Promise<R<void>>
    updatePost(data: SysPost): Promise<R<void>>
    delPost(postId: string | string[]): Promise<R<void>>
}

export function createPostApi(http: HttpClient): PostApi {
    return {
        // 查询岗位列表
        listPost(filters: PostQueryParams): Promise<PageRes<SysPost>> {
            return http.query<PageRes<SysPost>>('/system/post/list', filters)
        },

        // 查询岗位详细
        getPost(postId: string): Promise<R<SysPost>> {
            return http.query<R<SysPost>>('/system/post/detail', {postId})
        },

        // 新增岗位
        addPost(data: SysPost): Promise<R<void>> {
            const {postCode, postName, postSort, status, remark}: typeof data = data
            return http.post<R<void>>('/system/post/add', {postCode, postName, postSort, status, remark})
        },

        // 修改岗位
        updatePost(data: SysPost): Promise<R<void>> {
            const {version, postId, postCode, postName, postSort, status, remark}: typeof data = data
            return http.post<R<void>>('/system/post/edit', {version, postId, postCode, postName, postSort, status, remark})
        },

        // 删除岗位
        delPost(postId: string | string[]): Promise<R<void>> {
            return http.post<R<void>>('/system/post/remove', {postIds: Array.isArray(postId) ? postId : [postId]})
        }
    }
}
