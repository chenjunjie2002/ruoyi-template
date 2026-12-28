import type {HttpClient} from '../client'
import type {R, OnlineQueryParams, SysUserOnline, PageRes} from '../../types'

/** 在线会话的跨端调用接口。 */
export interface OnlineApi {
    /**
     * 分页查询在线会话。 `POST /monitor/online/list`
     * 按账号、部门、IP 和时间等筛选，按登录时间倒序返回。
     *
     * @param filters - 会话筛选条件和分页参数
     * @returns 在线会话及分页信息
     */
    list(filters: OnlineQueryParams): Promise<PageRes<SysUserOnline>>
    /**
     * 强制退出指定会话。 `POST /monitor/online/remove`
     * 删除指定会话的登录缓存，同一账号的其他会话不受影响。
     *
     * @param tokenId - 在线列表返回的会话编号
     * @returns 会话撤销结果，data 为空
     */
    forceLogout(tokenId: string): Promise<R<void>>
}

/**
 * 将在线会话接口绑定到当前端的请求层。
 *
 * @param http - 负责认证、版本检测和错误处理的客户端
 * @returns 使用该客户端的在线会话接口
 */
export function createOnlineApi(http: HttpClient): OnlineApi {
    return {
        list(filters: OnlineQueryParams): Promise<PageRes<SysUserOnline>> {
            return http.query<PageRes<SysUserOnline>>('/monitor/online/list', filters)
        },

        forceLogout(tokenId: string): Promise<R<void>> {
            return http.post<R<void>>('/monitor/online/remove', {tokenId})
        }
    }
}
