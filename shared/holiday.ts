// 三端只使用年度接口给出的出勤状态。节日、节气与休班相互独立。
/**
 * 接口出勤代码，0 工作日，1 周末休息，2 公告放假，3 调休上班。
 *
 * @see [HolidayDayType.value](../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/HolidayDayType.java)
 */
export const dayType: Readonly<{ workday: 0; weekend: 1; rest: 2; makeup: 3 }> = Object.freeze({workday: 0, weekend: 1, rest: 2, makeup: 3})
/**
 * 日历事件代码，0 法定放假，1 传统节日，2 公历节日，3 节气，4 纪念日，5 自定义节日，6 补班。
 *
 * @see [HolidayEventType.value](../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/HolidayEventType.java)
 */
export const eventType: Readonly<{ holiday: 0; traditional: 1; solar: 2; term: 3; memorial: 4; custom: 5; makeup: 6 }> = Object.freeze({
    holiday: 0, traditional: 1, solar: 2, term: 3, memorial: 4, custom: 5, makeup: 6
})
/** 年度日历接口支持的起始公历年份。 */
export const firstHolidayYear: 2007 = 2007
/** 当前可读取的最晚公历年份，为系统当前年份的下一年。 */
export const lastHolidayYear: number = new Date().getFullYear() + 1

/** 公历日期关联的公告、节日或节气事件。 */
export interface HolidayEvent {
    /**
     * 日历事件代码，0 法定放假，1 传统节日，2 公历节日，3 节气，4 纪念日，5 自定义节日，6 补班。
     *
     * @see {@link eventType}
     * @see [HolidayEventType.value](../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/HolidayEventType.java)
     */
    type: (typeof eventType)[keyof typeof eventType]
    /** 节日、节气或调休安排名称 */
    name: string
}

/** 年度日历中的单个自然日。工作和休息按 dayType 判断。 */
export interface HolidayDay {
    /** 本地公历日期，格式为 yyyy-MM-dd */
    date: string
    /**
     * 出勤类型，0 工作日，1 周末休息，2 公告放假，3 调休上班
     *
     * @see {@link dayType}
     * @see [HolidayDayType.value](../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/HolidayDayType.java)
     */
    dayType: (typeof dayType)[keyof typeof dayType]
    /** 是否为周六或周日，遇调休时仍按 dayType 判定出勤 */
    weekend: boolean
    /** 当日事件列表，同一天可有多项 */
    events: HolidayEvent[]
}

/** 单个公历年的逐日日历及公告同步状态。 */
export interface HolidayCalendar {
    /** 公历年份 */
    year: number
    /** 按日期排列的全年逐日记录 */
    days: HolidayDay[]
    /** 最近一次公告同步时间，尚未同步时为 null */
    syncedAt: string | null
}

/** 连续、同名且出勤类型一致的放假或补班日期段。 */
export interface HolidayPeriod {
    /** 区间首日 */
    date: string,
    /** 区间末日 */
    end: string,
    /** 包含首尾的自然日天数 */
    count: number,
    /** 为 true 表示放假，否则表示补班 */
    isOffDay: boolean,
    /** 连续公告的名称 */
    name: string
}

/** 日期选择器的休班及节日显示信息。 */
export interface CalendarDay {
    /**
     * 日历样式，rest 放假，work 补班，weekend 周末，festival 节日，普通日期为空
     *
     * @see {@link presentDay}
     */
    kind: 'rest' | 'work' | 'weekend' | 'festival' | ''
    /**
     * 日期角标，休表示休息，班表示补班，节表示节日，普通日期为空
     *
     * @see {@link presentDay}
     */
    mark: '' | '休' | '班' | '节'
    /** 合并同名后的节日与节气文本 */
    festival: string
    /** 去重后的节日与节气数量 */
    festivalCount: number
    /** 单行简写，多项时在首项后附加加号 */
    caption: string
    /** 优先显示节日与节气的名称文本 */
    label: string
    /** 多项事件的紧凑标签 */
    compact: string[]
    /** 包含出勤状态的日期说明 */
    description: string
}

/** 含首尾的区间统计，公告或日期不完整时仅提供自然日数。 */
export type RangeStats =
    | {
        /** 自然日数 */
        total: number,
        /** 区间内所有日期和公告是否齐全 */
        complete: false,
        /** 休息天数，包含普通周末和公告放假 */
        rest?: undefined,
        /** 工作天数，包含补班 */
        work?: undefined,
        /** 工作天数中的补班天数 */
        makeup?: undefined
    }
    | {
        /** 自然日数 */
        total: number,
        /** 区间内所有日期和公告是否齐全 */
        complete: true,
        /** 休息天数，包含普通周末和公告放假 */
        rest: number,
        /** 工作天数，包含补班 */
        work: number,
        /** 工作天数中的补班天数 */
        makeup: number
    }

/** 可快捷选择的放假区间。 */
export interface PickerPeriod extends HolidayPeriod {
    /** 当前所选区间是否与此假期完全相同 */
    active: boolean
    /** 假期名称和起止日期 */
    title: string
}

/** 日期面板的加载状态、出勤统计和快捷假期。 */
export interface PickerInfo {
    /** 面板显示的公历年份 */
    year: number
    /** 加载中、数据缺失或失败的提示 */
    status: string
    /** 请求失败、可重试的年份 */
    failed: number[]
    /** 当前日期区间统计，无有效区间时为 null */
    stats: RangeStats | null
    /** 区间统计摘要 */
    summary: string
    /** 当前聚焦日期的事件和出勤说明 */
    detail: string
    /** 可选择的完整放假区间，支持跨年 */
    periods: PickerPeriod[]
}

/** 各端独立的年历缓存、并发加载与日期显示接口。 */
export interface HolidaySource {
    /** 按年份保存的日历数据 */
    calendars: Map<number, HolidayCalendar>
    /** 按年份保存的加载失败原因 */
    calendarErrors: Map<number, string>
    /** 以年份合并的在途请求 */
    pending: Map<number, Promise<void>>
    /**
     * 查询已缓存的日期显示信息。
     *
     * @param date - 格式为 YYYY-MM-DD 的日期
     * @returns 日期标记及文字，尚未加载时为空白信息
     */
    calendarDay: (date: string) => CalendarDay
    /**
     * 按需读取指定年份的日历，同一天的成功结果可直接复用。
     *
     * @param year - 公历年
     * @param reload - 是否忽略当日成功缓存
     * @returns 本轮读取结束后的任务，失败原因保存在 calendarErrors
     */
    loadHolidays: (year: number, reload?: boolean) => Promise<void>
    /**
     * 根据日期面板的可见月份补读当年及可能跨年的安排。
     *
     * @param dates - 单个或多个可见月份的代表日期
     * @returns 涉及年份的读取任务结束后完成
     */
    loadPanelDates: (dates: Date | Date[]) => Promise<void>
    /**
     * 按年依次读取日期区间覆盖的年历。
     *
     * @param start - 起始日期
     * @param end - 结束日期
     * @param reload - 是否忽略当日成功缓存
     * @returns 区间内各年份的读取任务结束后完成
     */
    loadRange: (start: string, end: string, reload?: boolean) => Promise<void>
    /**
     * 汇总当前面板和所选日期区间的节假日信息。
     *
     * @param year - 当前面板年份
     * @param start - 已选起始日期
     * @param end - 已选结束日期
     * @param focus - 需要显示单日详情的日期
     * @returns 加载状态、完整假期列表和日期统计等展示数据
     */
    pickerInfo: (year: number, start: string, end: string, focus: string) => PickerInfo
}

/** 用于计算 UTC 零点间隔的单日毫秒数。 */
const dayMs: number = 86400000
/**
 * 从日历日期中提取年份。
 *
 * @param date - 以年开头的日历日期
 * @returns 四位公历年份
 */
const yearOf: (date: string) => number = (date: string): number => Number(date.slice(0, 4))
/**
 * 将日历日期统一换算到 UTC 零点，便于计算跨日间隔。
 *
 * @param date - 格式为 YYYY-MM-DD 的日期
 * @returns UTC 零点对应的毫秒时间戳
 */
const isoTime: (date: string) => number = (date: string): number => Date.parse(date + 'T00:00:00Z')
/**
 * 将月份或日补齐至两位。
 *
 * @param value - 月份或日
 * @returns 两位数字文本
 */
const pad: (value: number) => string = (value: number): string => String(value).padStart(2, '0')

/**
 * 构造按日读取年历的索引键。
 *
 * @param value - 日期字符串或 Date 对象
 * @returns 字符串的前十位或本地日期的 YYYY-MM-DD 文本，其他输入返回空字符串
 */
export function dateKey(value: unknown): string {
    if (typeof value === 'string') return value.slice(0, 10)
    if (!(value instanceof Date) || !Number.isFinite(value.getTime())) return ''
    return value.getFullYear() + '-' + pad(value.getMonth() + 1) + '-' + pad(value.getDate())
}

/**
 * 将日期缩写为中文月日。
 *
 * @param day - 格式为 YYYY-MM-DD 的日期
 * @returns 不含年份的月日文本
 */
export function shortDate(day: string): string {
    return Number(day.slice(5, 7)) + '月' + Number(day.slice(8)) + '日'
}

/**
 * 判断事件是否属于公告中的放假或补班安排。
 *
 * @param event - 年历中的单项事件
 * @returns 是否为放假或补班事件
 */
function isAnnouncement(event: HolidayEvent): boolean {
    return event.type === eventType.holiday || event.type === eventType.makeup
}

/**
 * 按年历中的出现顺序合并重复名称。
 *
 * @param events - 同一日期上的事件
 * @returns 去重后的事件名称列表
 */
function names(events: HolidayEvent[]): string[] {
    return [...new Set<string>(events.map((event: HolidayEvent): string => event.name))]
}

/**
 * 合并同一天的放假和补班公告名称。
 *
 * @param day - 年历中的单日记录
 * @returns 公告名称文本，无公告时为空字符串
 */
function scheduleName(day: HolidayDay): string {
    return names(day.events.filter(isAnnouncement)).join(' · ')
}

/**
 * 从日历事件中筛出节气或其他节日，排除放假及补班公告。
 *
 * @param day - 年历中的单日记录
 * @param terms - 为 true 时只取节气，否则取其余节日及纪念日
 * @returns 按出现顺序去重的名称列表
 */
export function festivalNames(day: HolidayDay, terms: boolean): string[] {
    return names(day.events.filter((event: HolidayEvent): boolean => !isAnnouncement(event) && (event.type === eventType.term) === terms))
}

// 休班、节日和节气均来自公历年接口。此处只合并同名标签，保留接口中的不同类型。
/**
 * 根据出勤状态和事件生成日期单元格信息。
 *
 * @param day - 单日记录，未加载时传 null
 * @returns 出勤标记、节日名称和提示文案，未加载时使用空白内容
 */
function presentDay(day: HolidayDay | null): CalendarDay {
    const events: HolidayEvent[] = day?.events ?? []
    const regular: string[] = names(events.filter((event: HolidayEvent): boolean => !isAnnouncement(event)))
    const announced: string[] = names(events.filter(isAnnouncement))
    const holiday: boolean = day?.dayType === dayType.rest
    const makeup: boolean = day?.dayType === dayType.makeup
    const weekend: boolean = day?.dayType === dayType.weekend
    const kind: CalendarDay['kind'] = holiday ? 'rest' : makeup ? 'work' : weekend ? 'weekend' : regular.length ? 'festival' : ''
    const mark: CalendarDay['mark'] = holiday || weekend ? '休' : makeup ? '班' : regular.length ? '节' : ''
    const status: '' | '补班' | '放假' | '周末休息' = holiday ? '放假' : makeup ? '补班' : weekend ? '周末休息' : ''
    const labels: string[] = [...new Set<string>([...regular, ...announced])]
    const display: string[] = regular.length ? regular : announced
    return {
        kind, mark,
        festival: regular.join(' · '),
        festivalCount: regular.length,
        caption: regular.length > 1 ? regular[0] + ' +' : regular[0] || '',
        label: display.join(' · '),
        compact: display.length <= 1 ? [] : !regular.length ? [makeup ? '补班' : '假期']
            : regular.length === 2 ? regular : [regular.length + ' 项'],
        description: [...labels.filter((label: string): boolean => !labels.includes(label + '节')), status].filter(Boolean).join(' · ')
    }
}

/** 未加载日期时使用的空展示信息。 */
const emptyDay: CalendarDay = presentDay(null)

// 只合并连续、同名、同出勤类型的日期。补班不能延长假期。
/**
 * 合并连续、同名且出勤类型相同的放假或补班日。
 *
 * @param days - 按日期升序排列的日历记录，可跨年
 * @returns 含首尾日期及天数的区间列表
 */
export function holidayPeriods(days: HolidayDay[]): HolidayPeriod[] {
    const periods: HolidayPeriod[] = []
    for (const item of days) {
        if (item.dayType !== dayType.rest && item.dayType !== dayType.makeup) continue
        const name: string = scheduleName(item)
        const isOffDay: boolean = item.dayType === dayType.rest
        const last: HolidayPeriod = periods[periods.length - 1]
        if (last && last.name === name && last.isOffDay === isOffDay && isoTime(item.date) - isoTime(last.end) === dayMs) {
            last.end = item.date
            last.count++
        } else {
            periods.push({name, isOffDay, date: item.date, end: item.date, count: 1})
        }
    }
    return periods
}

// 划分自然日用 UTC 零点之差，不把本地时区、夏令时或选择的时分秒计入天数。
/**
 * 统计闭区间内的自然日、休息日、工作日和补班日。
 *
 * @param calendars - 以年份为键的年历缓存
 * @param start - 起始日期，格式为 YYYY-MM-DD
 * @param end - 结束日期，格式与起始日期一致
 * @returns 区间无效时为 null，年历未完整同步时只返回总天数及不完整标记
 */
export function rangeStats(calendars: Map<number, HolidayCalendar>, start: string, end: string): RangeStats | null {
    const total: number = (isoTime(end) - isoTime(start)) / dayMs + 1
    if (!(total > 0)) return null
    let count: number = 0, rest: number = 0, makeup: number = 0
    for (let year: number = yearOf(start); year <= yearOf(end); year++) {
        const calendar: HolidayCalendar | undefined = calendars.get(year)
        if (!calendar?.syncedAt) break
        for (const day of calendar.days) {
            if (day.date < start || day.date > end) continue
            if (day.dayType === dayType.rest || day.dayType === dayType.weekend) rest++
            else if (day.dayType === dayType.makeup) makeup++
            else if (day.dayType !== dayType.workday) break
            count++
        }
    }
    if (count !== total) return {total, complete: false}
    return {total, complete: true, rest, work: total - rest, makeup}
}

// 年度内的任一月份都可直接点元旦，不能依赖用户先翻到十二月或一月。
/**
 * 检查年初和年末的假期是否需要读取相邻年份以确认边界。
 *
 * @param calendar - 当前年历，未同步时不补读
 * @returns 年历支持范围内需要补读的年份
 */
function adjacentYears(calendar?: HolidayCalendar): number[] {
    if (!calendar?.syncedAt) return []
    const {year, days}: HolidayCalendar = calendar
    const neighbors: number[] = []
    if (days[0]?.dayType === dayType.rest && year > firstHolidayYear) neighbors.push(year - 1)
    if (days[days.length - 1]?.dayType === dayType.rest && year < lastHolidayYear) neighbors.push(year + 1)
    return neighbors
}

/**
 * 将日期区间限制在年历支持范围内。
 *
 * @param start - 起始日期
 * @param end - 结束日期
 * @returns 区间内按升序排列的年份
 */
function yearsIn(start: string, end: string): number[] {
    const years: number[] = []
    const first: number = Math.max(firstHolidayYear, yearOf(start))
    const last: number = Math.min(lastHolidayYear, yearOf(end))
    for (let year: number = first; year <= last; year++) years.push(year)
    return years
}

// PC 和 uni-app 各自提供请求封装和 Vue 的 shallowReactive。
/**
 * 创建按年缓存的年历数据源。同年并发查询复用在途任务，失败信息按年记录。
 *
 * @param request - 根据公历年份获取完整年度日历的接口
 * @param observe - 将各类年度映射接入当前端响应系统的函数
 * @returns 日历缓存、失败信息和日期选择器所需的读取方法
 */
export function createHolidaySource(request: (year: number) => Promise<{data: HolidayCalendar}>,
                                    observe: <V>(value: Map<number, V>) => Map<number, V>): HolidaySource {
    const calendars: Map<number, HolidayCalendar> = observe<HolidayCalendar>(new Map<number, HolidayCalendar>())
    const calendarErrors: Map<number, string> = observe<string>(new Map<number, string>())
    const pending: Map<number, Promise<void>> = observe<Promise<void>>(new Map<number, Promise<void>>())
    const byDate: Map<number, Map<string, CalendarDay>> = new Map<number, Map<string, CalendarDay>>()
    const fetchedOn: Map<number, string> = new Map<number, string>()

    function loadHolidays(year: number, reload: boolean = false): Promise<void> {
        if (year < firstHolidayYear || year > lastHolidayYear || !Number.isInteger(year)) return Promise.resolve()
        const loading: Promise<void> | undefined = pending.get(year)
        if (loading) return loading
        const today: string = dateKey(new Date())
        if (!reload && fetchedOn.get(year) === today) return Promise.resolve()
        calendarErrors.delete(year)
        const result: Promise<void> = request(year).then(({data}: { data: HolidayCalendar }): void => {
            if (data.year !== year || !Array.isArray(data.days) || !data.days.length) throw new Error('年度日历数据不完整')
            byDate.set(year, new Map<string, CalendarDay>(data.days.map((day: HolidayDay): [string, CalendarDay] => [day.date, presentDay(day)])))
            calendars.set(year, data)
            fetchedOn.set(year, today)
        }).catch((error: Error): void => {
            calendars.delete(year)
            byDate.delete(year)
            fetchedOn.delete(year)
            calendarErrors.set(year, error.message || '暂时无法读取节假日安排')
        }).finally((): boolean => pending.delete(year))
        pending.set(year, result)
        return result
    }

    function calendarDay(date: string): CalendarDay {
        const year: number = yearOf(date)
        return (calendars.get(year) && byDate.get(year)?.get(date)) || emptyDay
    }

    async function loadPanelDates(dates: Date | Date[]): Promise<void> {
        const years: Set<number> = new Set<number>()
        const visible: Set<number> = new Set<number>()
        for (const date of [dates].flat()) {
            const year: number = date.getFullYear()
            visible.add(year)
            years.add(year)
            if (date.getMonth() >= 10) years.add(year + 1)
            if (date.getMonth() === 0) years.add(year - 1)
        }
        await Promise.all([...years].map(async (year: number): Promise<void> => {
            await loadHolidays(year)
            if (!visible.has(year)) return
            for (const neighbor of adjacentYears(calendars.get(year))) {
                if (!years.has(neighbor)) await loadHolidays(neighbor)
            }
        }))
    }

    async function loadRange(start: string, end: string, reload: boolean = false): Promise<void> {
        // 优先读可见月份，不让长区间同时占满小程序网络队列。
        for (const year of yearsIn(start, end)) await loadHolidays(year, reload)
    }

    function pickerInfo(year: number, start: string, end: string, focus: string): PickerInfo {
        const current: HolidayCalendar | undefined = calendars.get(year)
        const neighbors: number[] = adjacentYears(current)
        const years: number[] = [...new Set<number>([year, ...neighbors, ...yearsIn(start, end)])]
        const loading: boolean = years.some((value: number): boolean => pending.has(value))
        const failed: number[] = years.filter((value: number): boolean => calendarErrors.has(value))
        const stats: RangeStats | null = rangeStats(calendars, start, end)
        const status: string = failed.length ? '部分年度日历读取失败' : loading ? '正在读取节假日…'
            : year < firstHolidayYear || year > lastHolidayYear ? '该年度暂无安排'
            : !current?.syncedAt || (stats && !stats.complete) ? '调休安排尚未同步' : ''
        const detail: string = focus && calendarDay(focus).description
        // 元旦的连续休假可能从上年十二月开始，避免在一月一日截断。
        const previous: HolidayDay[] = calendars.get(year - 1)?.days ?? []
        const next: HolidayDay[] = calendars.get(year + 1)?.days ?? []
        const periods: HolidayPeriod[] = current?.syncedAt
            ? holidayPeriods([...previous, ...current.days, ...next])
                .filter((item: HolidayPeriod): boolean | '' => item.isOffDay && item.name && yearOf(item.date) <= year && yearOf(item.end) >= year)
                .filter((item: HolidayPeriod): boolean => !(item.date === year + '-01-01' && neighbors.includes(year - 1) && !calendars.has(year - 1))
                    && !(item.end === year + '-12-31' && neighbors.includes(year + 1) && !calendars.has(year + 1)))
            : []
        return {
            year, status, failed, stats,
            summary: stats ? '自然日 ' + stats.total + ' 天' + (stats.complete
                ? ' · 休息 ' + stats.rest + ' 天 · 工作 ' + stats.work + ' 天（含补班 ' + stats.makeup + ' 天）' : '') : '',
            detail: detail ? shortDate(focus) + ' · ' + detail : '',
            periods: periods.map((item: HolidayPeriod): PickerPeriod => ({
                ...item, active: item.date === start && item.end === end,
                title: item.name + ' · ' + shortDate(item.date) + (item.count > 1 ? ' 至 ' + shortDate(item.end) : '')
            }))
        }
    }

    return {calendars, calendarErrors, pending, calendarDay, loadHolidays, loadPanelDates, loadRange, pickerInfo}
}
