import {createHolidayApi, type HolidayApi} from '@shared/api/system/holiday'
import {apiClient, post} from '@/utils/request'
import type {R} from '@/types'
import {HOLIDAY_TIMEOUT} from '@shared/constants/request'
export type {HolidayEvent, HolidayDay, HolidayCalendar} from '@shared/holiday'

export const {getHolidayCalendar}: HolidayApi = createHolidayApi(apiClient())

/**
 * 同步年度节假日公告。 `POST /system/holiday/sync`
 * 拉取并校验指定年份的放假与调休安排，成功后可重新查询日历。
 *
 * @param year - 需要同步的公历年份，范围为 2007 年至下一年
 * @returns 公告同步结果，data 为空
 */
export function syncHolidayCalendar(year: number): Promise<R<void>> {
    return post<R<void>>('/system/holiday/sync', {year}, {timeout: HOLIDAY_TIMEOUT})
}
