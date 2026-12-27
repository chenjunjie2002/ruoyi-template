import {query} from '@/utils/request'
import type {R, RouterVo} from '@/types'

// 获取路由
export const getRouters: () => Promise<R<RouterVo[]>> = (): Promise<R<RouterVo[]>> => {
    return query<R<RouterVo[]>>('/getRouters')
}
