import request from '@/utils/request'
import type {AjaxResult, RouterVo} from '@/types'

// 获取路由
export const getRouters = (): Promise<AjaxResult<RouterVo>> => {
    return request({
        url: '/getRouters',
        method: 'get'
    })
}
