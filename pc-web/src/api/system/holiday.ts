import {createHolidayApi, type HolidayApi} from '@shared/api/system/holiday'
import {apiClient, post} from '@/utils/request'
import type {R} from '@/types'
import {HOLIDAY_TIMEOUT} from '@shared/constants/request'
export type {HolidayEvent, HolidayDay, HolidayCalendar} from '@shared/holiday'

export const {getHolidayCalendar}: HolidayApi = createHolidayApi(apiClient())

export function syncHolidayCalendar(year: number): Promise<R<void>> {
    return post<R<void>>('/system/holiday/sync', {year}, {timeout: HOLIDAY_TIMEOUT})
}
