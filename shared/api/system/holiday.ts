import type {HttpClient} from '../client'
import type {R} from '../../types'
import type {HolidayCalendar} from '../../holiday'
import {HOLIDAY_TIMEOUT} from '../../constants/request'

export interface HolidayApi {
    getHolidayCalendar(year: number): Promise<R<HolidayCalendar>>
}

export function createHolidayApi(http: HttpClient): HolidayApi {
    return {
        // 日期选择器中的节假日是辅助信息，数据源不可用时仍须能选普通日期。
        getHolidayCalendar(year: number): Promise<R<HolidayCalendar>> {
            return http.query<R<HolidayCalendar>>('/system/holiday/detail', {year}, {silentError: true, timeout: HOLIDAY_TIMEOUT})
        }
    }
}
