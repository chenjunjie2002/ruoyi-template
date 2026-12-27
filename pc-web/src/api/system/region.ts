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

const path: string = '/system/region'

export function listRegions(): Promise<R<Region[]>> {
    return query<R<Region[]>>(path + '/list')
}

export function regionOptions(): Promise<R<RegionOption[]>> {
    return query<R<RegionOption[]>>(path + '/options')
}

export function regionDetail(regionCode: string): Promise<R<Region>> {
    return query<R<Region>>(path + '/detail', {regionCode})
}

export function saveRegion(form: Region, editing: boolean): Promise<R> {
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
        ? post<R>(path + '/edit', {...common, regionCode, version})
        : post<R>(path + '/add', {...common, regionCode, status})
}

export function toggleRegion({regionCode, version}: Region, status: string): Promise<R> {
    return post<R>(path + '/status', {regionCode, status, version})
}
