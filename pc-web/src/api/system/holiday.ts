import request from '@/utils/request'
import type {R} from '@/types'

export const dayType = {workday: 0, weekend: 1, rest: 2, makeup: 3} as const
export const eventType = {
    holiday: 0, traditional: 1, solar: 2, term: 3, memorial: 4, custom: 5, makeup: 6
} as const

export interface HolidayEvent {
    type: (typeof eventType)[keyof typeof eventType]
    name: string
}

export interface HolidayDay {
    date: string
    dayType: (typeof dayType)[keyof typeof dayType]
    weekend: boolean
    events: HolidayEvent[]
}

export interface HolidayCalendar {
    year: number
    days: HolidayDay[]
    syncedAt: string | null
}

// 日期选择器中的节假日是辅助信息，数据源不可用时仍须能选普通日期。
export function getHolidayCalendar(year: number): Promise<R<HolidayCalendar>> {
    return request.get('/system/holiday/' + year, {silentError: true, timeout: 18000})
}

export function syncHolidayCalendar(year: number): Promise<R> {
    return request.post('/system/holiday/sync/' + year, null, {timeout: 18000})
}
