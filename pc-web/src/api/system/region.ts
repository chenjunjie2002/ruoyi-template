import request from '@/utils/request'
import type {AjaxResult} from '@/types'

export interface RegionOption {
    regionCode: string
    parentCode: string
    regionName: string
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

export function listRegions(): Promise<AjaxResult<Region[]>> {
    return request.get(path + '/list')
}

export function regionOptions(): Promise<AjaxResult<RegionOption[]>> {
    return request.get(path + '/options')
}

export function regionDetail(code: string): Promise<AjaxResult<Region>> {
    return request.get(path + '/' + code)
}

export function saveRegion(form: Region, editing: boolean) {
    const {regionCode, parentCode, regionName, regionLevel, orderNum, remark, version, status} = form
    const common = {parentCode, regionName, regionLevel, orderNum, remark}
    return editing
        ? request.put(path + '/' + regionCode, {...common, version})
        : request.post(path, {...common, regionCode, status})
}

export function toggleRegion({regionCode, version}: Region, status: string) {
    return request.put(path + '/' + regionCode + '/status', {status, version})
}
