import {createRegionApi, type RegionApi} from '@shared/api/system/region'
import {apiClient, query, post} from '@/utils/request'
import type {R} from '@/types'
import type {RegionOption} from '@shared/ui-fields'
export type {RegionOption} from '@shared/ui-fields'

export const {regionOptions}: RegionApi = createRegionApi(apiClient())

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

/**
 * 查询行政区划列表。 `POST /system/region/list`
 * 返回地区管理页所需的全部节点，按上级代码组织层级。
 *
 * @returns 含版本号与维护信息的地区列表
 */
export function listRegions(): Promise<R<Region[]>> {
    return query<R<Region[]>>(path + '/list')
}

/**
 * 获取地区详情。 `POST /system/region/detail`
 * 使用六位行政区划代码定位地区。
 *
 * @param regionCode - 行政区划代码
 * @returns 地区配置及版本号
 */
export function regionDetail(regionCode: string): Promise<R<Region>> {
    return query<R<Region>>(path + '/detail', {regionCode})
}

/**
 * 按编辑状态新增或修改地区。 `POST /system/region/add` 或 `POST /system/region/edit`
 *
 * @param form - 地区表单，编辑时保留原区划代码并传入版本号，中心坐标成对填写或清空
 * @param editing - 为 true 时编辑，新增时另提交启停状态
 * @returns 地区保存回执
 */
export function saveRegion(form: Region, editing: boolean): Promise<R<void>> {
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
        ? post<R<void>>(path + '/edit', {...common, regionCode, version})
        : post<R<void>>(path + '/add', {...common, regionCode, status})
}

/**
 * 启用或停用地区。 `POST /system/region/status`
 * 仅改变该节点的状态。
 *
 * @param region - 原地区记录，取区划代码和版本号
 * @param status - 目标状态，0 启用，1 停用
 * @returns 地区状态更新结果，data 为空
 */
export function toggleRegion({regionCode, version}: Region, status: string): Promise<R<void>> {
    return post<R<void>>(path + '/status', {regionCode, status, version})
}
