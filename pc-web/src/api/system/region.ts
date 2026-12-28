import {createRegionApi, type RegionApi} from '@shared/api/system/region'
import {apiClient} from '@/utils/request'
export type {RegionOption} from '@shared/ui-fields'

export const {regionOptions, regionDetail, saveRegion, toggleRegion, listRegions}: RegionApi = createRegionApi(apiClient())
export type {Region} from '@shared/api/system/region'
