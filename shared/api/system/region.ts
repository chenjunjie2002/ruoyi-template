import type {HttpClient} from '../client'
import type {R} from '../../types'
import type {RegionOption} from '../../ui-fields'

/** 地区选项的跨端调用接口。 */
export interface RegionApi {
    /**
     * 获取地区选项。 `POST /system/region/options`
     * 返回停用地区供原值回显，选择时由客户端过滤不可用路径。
     *
     * @returns 未分页的地区选项列表
     */
    regionOptions(): Promise<R<RegionOption[]>>
}

/**
 * 将地区选项接口绑定到当前端的请求层。
 *
 * @param http - 负责认证、版本检测和错误处理的客户端
 * @returns 使用该客户端的地区选项接口
 */
export function createRegionApi(http: HttpClient): RegionApi {
    return {
        regionOptions(): Promise<R<RegionOption[]>> {
            return http.query<R<RegionOption[]>>('/system/region/options')
        }
    }
}
