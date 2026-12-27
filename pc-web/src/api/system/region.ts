import {createRegionApi, type RegionApi} from '@shared/api/system/region'
import {apiClient, query, post} from '@/utils/request'
import type {R} from '@/types'
import type {RegionOption} from '@shared/ui-fields'
export type {RegionOption} from '@shared/ui-fields'

export const {regionOptions}: RegionApi = createRegionApi(apiClient())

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

export function regionDetail(regionCode: string): Promise<R<Region>> {
    return query<R<Region>>(path + '/detail', {regionCode})
}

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

export function toggleRegion({regionCode, version}: Region, status: string): Promise<R<void>> {
    return post<R<void>>(path + '/status', {regionCode, status, version})
}
