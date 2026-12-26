import {post, query} from '@/utils/request'
import type {R} from '@/types'

import type {RegionOption} from '@shared/ui-fields'

export type {RegionOption} from '@shared/ui-fields'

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
    return query(path + '/list')
}

export function regionOptions(): Promise<R<RegionOption[]>> {
    return query(path + '/options')
}

export function regionDetail(regionCode: string): Promise<R<Region>> {
    return query(path + '/detail', {regionCode})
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
        ? post(path + '/edit', {...common, regionCode, version})
        : post(path + '/add', {...common, regionCode, status})
}

export function toggleRegion({regionCode, version}: Region, status: string): Promise<R> {
    return post(path + '/status', {regionCode, status, version})
}
