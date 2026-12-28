import type {HttpClient} from '../client'
import type {R} from '../../types'
import type {RegionOption} from '../../ui-fields'

/** 行政区划管理记录，编辑时沿用原代码和版本号。 */
export interface Region extends RegionOption {
    /** 显示顺序，从 0 开始 */
    orderNum: number
    /** 读取记录时返回的版本号，更新时原样提交 */
    version: number
    /** 备注 */
    remark?: string
    /** 创建人账号 */
    createBy?: string
    /** 创建时间 */
    createTime?: string
    /** 最后修改人账号 */
    updateBy?: string
    /** 最后修改时间 */
    updateTime?: string
    /** 端内按 parentCode 组装的下级节点 */
    children?: Region[]
}

/** 行政区划管理接口的路径前缀。 */
const path: string = '/system/region'

/** 地区选项的跨端调用接口。 */
export interface RegionApi {
    /**
     * 获取地区选项。 `POST /system/region/options`
     * 返回停用地区供原值回显，选择时由客户端过滤不可用路径。
     *
     * @returns 未分页的地区选项列表
     */
    regionOptions(): Promise<R<RegionOption[]>>
    /**
     * 获取地区详情。 `POST /system/region/detail`
     * 使用六位行政区划代码定位地区。
     *
     * @param regionCode - 行政区划代码
     * @returns 地区配置及版本号
     */
    regionDetail(regionCode: string): Promise<R<Region>>
    /**
     * 按编辑状态新增或修改地区。 `POST /system/region/add` 或 `POST /system/region/edit`
     *
     * @param form - 地区表单，编辑时保留原区划代码并传入版本号，中心坐标成对填写或清空
     * @param editing - 为 true 时编辑，新增时另提交启停状态
     * @returns 地区保存回执
     */
    saveRegion(form: Region, editing: boolean): Promise<R<void>>
    /**
     * 启用或停用地区。 `POST /system/region/status`
     * 仅改变该节点的状态。
     *
     * @param region - 原地区记录，取区划代码和版本号
     * @param status - 目标状态，0 启用，1 停用
     * @returns 地区状态更新结果，data 为空
     */
    toggleRegion({regionCode, version}: Region, status: string): Promise<R<void>>
    /**
     * 查询行政区划列表。 `POST /system/region/list`
     * 返回地区管理页所需的全部节点，按上级代码组织层级。
     *
     * @returns 含版本号与维护信息的地区列表
     */
    listRegions(): Promise<R<Region[]>>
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
        },

        regionDetail(regionCode: string): Promise<R<Region>> {
            return http.query<R<Region>>(path + '/detail', {regionCode})
        },

        saveRegion(form: Region, editing: boolean): Promise<R<void>> {
            const {regionCode, parentCode, regionName, regionLevel, orderNum, remark, version, status}: typeof form = form
            const common: Pick<Region, 'parentCode' | 'regionName' | 'regionLevel' | 'orderNum' | 'remark'> & {
                regionAbbr: string | null
                postalCode: string | null
                centerLongitude: Region['centerLongitude'] | null
                centerLatitude: Region['centerLatitude'] | null
            } = {
                parentCode, regionName, regionLevel, orderNum, remark,
                regionAbbr: form.regionAbbr?.trim() || null,
                postalCode: form.postalCode?.trim() || null,
                centerLongitude: form.centerLongitude ?? null,
                centerLatitude: form.centerLatitude ?? null
            }
            return editing
                ? http.post<R<void>>(path + '/edit', {...common, regionCode, version})
                : http.post<R<void>>(path + '/add', {...common, regionCode, status})
        },

        toggleRegion({regionCode, version}: Region, status: string): Promise<R<void>> {
            return http.post<R<void>>(path + '/status', {regionCode, status, version})
        },

        listRegions(): Promise<R<Region[]>> {
            return http.query<R<Region[]>>(path + '/list')
        }
    }
}
