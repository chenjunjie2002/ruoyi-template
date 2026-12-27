import type {HttpClient} from '../client'
import type {R} from '../../types'
import type {RegionOption} from '../../ui-fields'

export interface RegionApi {
    regionOptions(): Promise<R<RegionOption[]>>
}

export function createRegionApi(http: HttpClient): RegionApi {
    return {
        regionOptions(): Promise<R<RegionOption[]>> {
            return http.query<R<RegionOption[]>>('/system/region/options')
        }
    }
}
