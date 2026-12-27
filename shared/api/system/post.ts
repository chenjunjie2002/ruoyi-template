import type {HttpClient} from '../client'
import type {R, PageRes, PostQueryParams, SysPost} from '../../types'

/** 岗位的跨端调用接口。 */
export interface PostApi {
    /**
     * 分页查询岗位。 `POST /system/post/list`
     * 按岗位编码、名称、状态等条件筛选。
     *
     * @param filters - 岗位筛选条件和分页参数
     * @returns 岗位列表及分页信息
     */
    listPost(filters: PostQueryParams): Promise<PageRes<SysPost>>
    /**
     * 获取岗位详情。 `POST /system/post/detail`
     * 按岗位编号加载编辑所需的资料。
     *
     * @param postId - 岗位编号
     * @returns 岗位资料及版本号
     */
    getPost(postId: string): Promise<R<SysPost>>
    /**
     * 新增岗位。 `POST /system/post/add`
     * 校验岗位名称和编码的唯一性后创建岗位。
     *
     * @param data - 岗位名称、编码、排序及状态
     * @returns 岗位创建结果，data 为空
     */
    addPost(data: SysPost): Promise<R<void>>
    /**
     * 修改岗位。 `POST /system/post/edit`
     * 按版本校验并保存岗位信息。
     *
     * @param data - 岗位编号、版本号及可编辑的岗位资料
     * @returns 岗位修改结果，data 为空
     */
    updatePost(data: SysPost): Promise<R<void>>
    /**
     * 删除岗位。 `POST /system/post/remove`
     * 已分配给用户的岗位需先解除关联。
     *
     * @param postId - 单个岗位编号或编号列表
     * @returns 岗位删除结果，data 为空
     */
    delPost(postId: string | string[]): Promise<R<void>>
}

/**
 * 将岗位接口绑定到当前端的请求层。
 *
 * @param http - 负责认证、版本检测和错误处理的客户端
 * @returns 使用该客户端的岗位接口
 */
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
