import {post, query} from '@/utils/request'
import type {R} from '@/types'
export type {HolidayEvent, HolidayDay, HolidayCalendar} from '@shared/holiday'
import type {HolidayCalendar} from '@shared/holiday'

// 日期选择器中的节假日是辅助信息，数据源不可用时仍须能选普通日期。
export function getHolidayCalendar(year: number): Promise<R<HolidayCalendar>> {
    return query<R<HolidayCalendar>>('/system/holiday/detail', {year}, {silentError: true, timeout: 18000})
}

export function syncHolidayCalendar(year: number): Promise<R> {
    return post<R>('/system/holiday/sync', {year}, {timeout: 18000})
}
