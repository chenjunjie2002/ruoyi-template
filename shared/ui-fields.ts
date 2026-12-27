// PC 和 uni-app 共用同一组输入与展示规则。金额在编辑、展示及提交时始终是十进制字符串。
export const mobilePattern: RegExp = /^1[3-9]\d{9}$/
export const emailPattern: RegExp = /^[^\s@]+@[^\s@.]+(?:\.[^\s@.]+)+$/
export const accountLength: { min: number; max: number } = {min: 2, max: 20}
export const passwordPattern: RegExp = /^[^<>"'|\\]+$/
export const passwordLength: { min: number; max: number } = {min: 6, max: 20}
export const amountPrecision: 2 = 2
// 各管理页的排序列均为有符号 INT。
export const maxSortOrder: 2147483647 = 2_147_483_647
export const menuType: { readonly directory: 'M'; readonly page: 'C'; readonly button: 'F' } = {directory: 'M', page: 'C', button: 'F'} as const
// 菜单的外链与缓存使用同一组开关值。
export const menuSwitch: { readonly yes: '0'; readonly no: '1' } = {yes: '0', no: '1'} as const
export const normalStatus: '0' = '0'
export const rootId: '0' = '0'
export const adminUserId: '1' = '1'
export const adminRoleId: '1' = '1'
export const yesNo: { readonly yes: 'Y'; readonly no: 'N' } = {yes: 'Y', no: 'N'} as const
export const rootRegion: '0' = '0'
export const regionLevels: { value: number; label: string }[] = [
  {value: 1, label: '省级'}, {value: 2, label: '地级'}, {value: 3, label: '县级'}
]

// 只有 JSON 对象可作为路由参数。空值表示无需携带参数。
export function isMenuQuery(value: unknown): boolean {
  if (value == null) return true
  if (typeof value !== 'string') return false
  if (!value.trim()) return true
  try {
    const query: unknown = JSON.parse(value)
    return query !== null && typeof query === 'object' && !Array.isArray(query)
  } catch {
    return false
  }
}

// 切换类型时保留表单里的草稿，保存时排除隐藏项。同类型编辑沿用详情中的隐藏值。
export function menuPayload<T extends {menuType?: unknown}>(form: T, original?: Partial<T>): T {
  const data: T = {...form}
  if (form.menuType === menuType.page) return data
  const hidden: string[] = ['component', 'query', 'routeName', 'isCache']
  if (form.menuType === menuType.directory) hidden.push('perms')
  if (form.menuType === menuType.button) hidden.push('path', 'isFrame', 'visible', 'icon')
  for (const key of hidden as (keyof T)[]) {
    if (original && original.menuType === form.menuType && key in original) {
      Object.assign(data, {[key]: original[key]})
    } else {
      delete data[key]
    }
  }
  return data
}

export function amountInput(value: unknown, precision: number = amountPrecision, previous: string = ''): string {
  const input: string = String(value ?? '')
  if (!input || input === '-') return input
  if (!/^-?(?:\d*|\d{1,3}(?:,\d{3})+)(?:\.\d*)?$/.test(input)) return previous
  const sign: '' | '-' = input.startsWith('-') ? '-' : ''
  const [integer, fraction]: string[] = input.slice(sign.length).replace(/,/g, '').split('.')
  const decimal: string = fraction != null && precision > 0 ? '.' + fraction.slice(0, precision) : ''
  return sign + (integer || '0').replace(/^0+(?=\d)/, '') + decimal
}

export function formatAmount(value: unknown, precision: number = amountPrecision, group: boolean = true): string {
  const raw: string = String(value ?? '')
  if (!/^-?\d+(?:\.\d*)?$/.test(raw)) return ''
  const [whole, fraction = '']: string[] = raw.split('.')
  // 回显已有高精度值时不截断，输入时由 amountInput 限制精度。
  const integer: string = group ? whole.replace(/\B(?=(\d{3})+(?!\d))/g, ',') : whole
  const decimal: string = fraction.padEnd(precision, '0')
  return decimal ? integer + '.' + decimal : integer
}

export function formatPhone(value: unknown): string {
  return String(value ?? '').replace(/^(1[3-9]\d)(\d{4})(\d{4})$/, '$1 $2 $3')
}

// 只调整 JSON 字符串外的空白，保留原始长整数、小数精度、键顺序和转义。
export function formatLogJson(value?: string | null): string | null | undefined {
  if (typeof value !== 'string' || !/^\s*[\[{]/.test(value)) return value
  try {
    JSON.parse(value)
  } catch {
    return value
  }

  let depth: number = 0
  // 限制极深报文的缩进宽度，避免产生过多空格。
  const newline: () => string = (): string => '\n' + '  '.repeat(Math.min(depth, 16))
  return value.replace(/"[^"\\]*(?:\\.[^"\\]*)*"|\{\s*\}|\[\s*\]|[{}\[\],:]|\s+/g, (token: string): string => {
    if (token.startsWith('"')) return token
    if (token === ':') return ': '
    if (token === ',') return ',' + newline()
    if (token === '{' || token === '[') {
      depth++
      return token + newline()
    }
    if (token === '}' || token === ']') {
      depth--
      return newline() + token
    }
    return token.replace(/\s/g, '')
  })
}

export function formatPercent(value: unknown, decimals: number = 0): string {
  if (value == null || value === '' || !Number.isFinite(Number(value))) return '—'
  return Number(value).toFixed(decimals) + '%'
}

export function fileSizeLabel(value?: number | null): string {
  if (value == null) return '—'
  if (value < 1024) return value + ' B'
  if (value < 1024 * 1024) return (value / 1024).toFixed(1) + ' KB'
  return (value / 1024 / 1024).toFixed(2) + ' MB'
}

// 只更新本页可编辑的键。不可选项和其他页中原本勾选的键保持不变。
export function pageSelection<K>(selected: K[], available: K[], action: 'all' | 'clear' | 'invert'): K[] {
  const keys: Set<K> = new Set<K>(available)
  const before: Set<K> = new Set<K>(selected)
  const result: K[] = selected.filter((key: K): boolean => !keys.has(key))
  if (action === 'clear') return result
  for (const key of keys) {
    if (action === 'all' || !before.has(key)) result.push(key)
  }
  return result
}

// 返回纯文本片段，关键字不作为正则或 HTML 解释。
export function textParts(value: unknown, keyword?: unknown): string[] {
  const text: string = String(value ?? '')
  const word: string = String(keyword ?? '')
  if (!word) return [text]
  const escaped: string = word.replace(/[.*+?^\x24{}()|[\]\\]/g, '\\$&')
  return text.split(new RegExp('(' + escaped + ')', 'gi'))
}

export interface RegionOption {
    regionCode: string
    parentCode: string
    regionName: string
    regionAbbr?: string | null
    postalCode?: string | null
    centerLongitude?: number | null
    centerLatitude?: number | null
    regionLevel: number
    status: string
}

export interface RegionIndex<T extends RegionOption = RegionOption> {
  byCode: Map<string, T>
  children: Map<string, T[]>
  path: (code?: string) => T[]
  selectable: Set<string>
  leaves: T[]
  branches: (parent: string) => T[]
  label: (code: string) => string
  matches: (code: string, word: string) => boolean
}

// 区划代码是唯一关联键。按上级关联组树，直管区县不添加虚构的市级节点。
export function regionIndex<T extends RegionOption>(rows: T[]): RegionIndex<T> {
  const byCode: Map<string, T> = new Map<string, T>(rows.map((row: T): [string, T] => [row.regionCode, row]))
  const children: Map<string, T[]> = new Map<string, T[]>()
  for (const row of rows) {
    if (!children.has(row.parentCode)) children.set(row.parentCode, [])
    children.get(row.parentCode)!.push(row)
  }
  function path(code: string = ''): T[] {
    const parts: T[] = []
    let next: T | undefined = byCode.get(code)
    while (next && !parts.includes(next)) {
      parts.unshift(next)
      next = byCode.get(next.parentCode)
    }
    return parts
  }
  // 父级有子项但所有子项均停用时，不能将父级当成新的末级地址。
  const selectable: Set<string> = new Set<string>()
  const leaves: T[] = rows.filter((row: T): boolean => {
    if (children.has(row.regionCode)) return false
    const chain: T[] = path(row.regionCode)
    if (chain[0]?.parentCode !== rootRegion || chain.some((item: T): boolean => item.status !== normalStatus)) return false
    chain.forEach((item: T): Set<string> => selectable.add(item.regionCode))
    return true
  })
  const branches: (parent: string) => T[] = (parent: string): T[] => (children.get(parent) || []).filter((child: T): boolean => selectable.has(child.regionCode))
  const label: (code: string) => string = (code: string): string => path(code).map((item: T): string => item.regionName).join(' / ')
  function matches(code: string, word: string): boolean {
    const keyword: string = word.trim().toUpperCase()
    const row: T | undefined = byCode.get(code)
    if (!row) return false
    if (code.includes(keyword) || row.postalCode?.includes(keyword)) return true
    const chain: T[] = path(code)
    return chain.map((item: T): string => item.regionName).join('').includes(keyword)
      || chain.some((item: T): boolean | undefined => item.regionAbbr?.toUpperCase().includes(keyword))
  }
  return {byCode, children, path, selectable, leaves, branches, label, matches}
}

export function parseTime(time?: Date | string | number | null, pattern?: string): string | null {
    if (arguments.length === 0 || !time) {
        return null
    }
    const format: string = pattern || '{y}-{m}-{d} {h}:{i}:{s}'
    let date: Date
    if (typeof time === 'object') {
        date = time
    } else {
        if ((typeof time === 'string') && (/^[0-9]+$/.test(time))) {
            time = parseInt(time)
        } else if (typeof time === 'string') {
            time = time.replace(new RegExp(/-/gm), '/').replace('T', ' ').replace(new RegExp(/\.[\d]{3}/gm), '')
        }
        if ((typeof time === 'number') && (time.toString().length === 10)) {
            time = time * 1000
        }
        date = new Date(time)
    }
    if (Number.isNaN(date.getTime())) return null
    const formatObj: { y: number; m: number; d: number; h: number; i: number; s: number; a: number } = {
        y: date.getFullYear(),
        m: date.getMonth() + 1,
        d: date.getDate(),
        h: date.getHours(),
        i: date.getMinutes(),
        s: date.getSeconds(),
        a: date.getDay()
    }
    return format.replace(/{(y|m|d|h|i|s|a)+}/g, (_: string, key: keyof typeof formatObj): string => {
        const value: number = formatObj[key]
        // Note: getDay() returns 0 on Sunday
        if (key === 'a') {
            return ['日', '一', '二', '三', '四', '五', '六'][value]
        }
        return String(value).padStart(2, '0')
    })
}
