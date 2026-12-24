import request from '@/utils/request'
import type {R, RouterVo} from '@/types'

// 获取路由
export const getRouters = (): Promise<R<RouterVo[]>> => {
    return request({
        url: '/getRouters',
        method: 'get'
    })
}
