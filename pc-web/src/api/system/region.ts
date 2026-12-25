import request from '@/utils/request'
import type {R} from '@/types'

export interface RegionOption {
    regionCode: string
    parentCode: string
    regionName: string
    regionAbbr?: string | null
    postalCode?: string | null
    centerLongitude?: number | null
    centerLatitude?: number | null
    regionLevel: number
    status: string
}

export interface Region extends RegionOption {
    orderNum: number
    version: number
    remark?: string
    createBy?: string
    createTime?: string
    updateBy?: string
    updateTime?: string
    children?: Region[]
}

const path = '/system/region'

export function listRegions(): Promise<R<Region[]>> {
    return request.get(path + '/list')
}

export function regionOptions(): Promise<R<RegionOption[]>> {
    return request.get(path + '/options')
}

export function regionDetail(code: string): Promise<R<Region>> {
    return request.get(path + '/' + code)
}

export function saveRegion(form: Region, editing: boolean): Promise<R> {
    const {regionCode, parentCode, regionName, regionLevel, orderNum, remark, version, status} = form
    const common = {
        parentCode, regionName, regionLevel, orderNum, remark,
        regionAbbr: form.regionAbbr?.trim() || null,
        postalCode: form.postalCode?.trim() || null,
        centerLongitude: form.centerLongitude ?? null,
        centerLatitude: form.centerLatitude ?? null
    }
    return editing
        ? request.put(path + '/' + regionCode, {...common, version})
        : request.post(path, {...common, regionCode, status})
}

export function toggleRegion({regionCode, version}: Region, status: string): Promise<R> {
    return request.put(path + '/' + regionCode + '/status', {status, version})
}
