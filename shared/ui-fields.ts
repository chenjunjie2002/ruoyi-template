// PC 和 uni-app 共用同一组输入与展示规则。金额在编辑、展示及提交时始终是十进制字符串。
/** 金额输入和展示的默认小数位数。 */
export const amountPrecision: 2 = 2
/** 后端有符号整数排序字段允许的最大值。 */
export const maxSortOrder: 2147483647 = 2_147_483_647
/** 菜单路由参数的格式错误与合法对象示例。 */
export const menuQueryMessage: string = '路由参数必须为 JSON 对象，例如 {"tab":"1"}'

/**
 * 生成排序字段的非负整数规则，表单和行内编辑共用相同边界。
 *
 * @param label - 排序字段名称
 * @returns 排序范围与错误提示
 */
export function sortOrderConstraint(label: string): { required: true; type: 'integer'; min: number; max: number; message: string } {
  return {required: true, type: 'integer', min: 0, max: maxSortOrder, message: label + '必须为 0 到 ' + maxSortOrder + ' 的整数'}
}

/**
 * 校验数字输入框的数值或移动端尚未转换的原始文本。
 *
 * @param value - 待提交的排序值，文本仅允许十进制数字
 * @returns 是否为后端整数范围内的非负整数
 */
export function validSortOrder(value?: number | string): boolean {
  if (value == null || (typeof value === 'string' && !/^\d+$/.test(value))) return false
  const order: number = Number(value)
  return Number.isInteger(order) && order >= 0 && order <= maxSortOrder
}

/**
 * 菜单节点代码，M 目录，C 菜单，F 按钮。
 *
 * @see [MenuType.value](../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/MenuType.java)
 */
export const menuType: { readonly directory: 'M'; readonly page: 'C'; readonly button: 'F' } = {directory: 'M', page: 'C', button: 'F'} as const
/**
 * 菜单外链与缓存开关，字符串 0 表示是，1 表示否。
 *
 * @see [MenuFrame.value](../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/MenuFrame.java)
 * @see [MenuCache.value](../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/MenuCache.java)
 */
export const menuSwitch: { readonly yes: '0'; readonly no: '1' } = {yes: '0', no: '1'} as const
/**
 * 系统管理模块正常启用状态的字符串代码。
 *
 * @see [EnableStatus.value](../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/EnableStatus.java)
 */
export const normalStatus: '0' = '0'
/** 用户与角色停用状态，参见 [EnableStatus](../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/EnableStatus.java)。 */
export const disabledStatus: '1' = '1'
/** 菜单和部门树根层的父级编号。 */
export const rootId: '0' = '0'
/** 内置管理员的用户编号，保留字符串形式。 */
export const adminUserId: '1' = '1'
/** 内置管理员的角色编号，保留字符串形式。 */
export const adminRoleId: '1' = '1'
/**
 * 是否选项代码，Y 表示是，N 表示否。
 *
 * @see [YesNo.value](../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/YesNo.java)
 */
export const yesNo: { readonly yes: 'Y'; readonly no: 'N' } = {yes: 'Y', no: 'N'} as const
/** 省级节点使用的上级区划代码。 */
export const rootRegion: '0' = '0'
/**
 * 省级、地级、县级对应的行政区划级别及名称。
 *
 * @see [RegionLevel.value](../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/RegionLevel.java)
 */
export const regionLevels: { value: number; label: string }[] = [
  {value: 1, label: '省级'}, {value: 2, label: '地级'}, {value: 3, label: '县级'}
]

// 只有 JSON 对象可作为路由参数。空值表示无需携带参数。
/**
 * 验证菜单默认参数是否为空或可解析为 JSON 对象。
 *
 * @param value - 菜单默认参数
 * @returns 空值、空白文本或对象格式的 JSON 返回 true
 */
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
/**
 * 生成菜单提交副本，按节点类型去掉不适用字段，同类型编辑时保留其原值。
 *
 * @param form - 当前编辑表单
 * @param original - 编辑前菜单详情，新增时省略
 * @returns 可提交的菜单副本，原表单保持不变
 */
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

/**
 * 规范金额输入，去除千分位和多余前导零并截取小数。
 *
 * @param value - 输入框当前内容
 * @param precision - 允许的小数位数，默认两位
 * @param previous - 上一个有效值
 * @returns 规范后的编辑文本，格式不合法时退回上个值
 */
export function amountInput(value: unknown, precision: number = amountPrecision, previous: string = ''): string {
  const input: string = String(value ?? '')
  if (!input || input === '-') return input
  if (!/^-?(?:\d*|\d{1,3}(?:,\d{3})+)(?:\.\d*)?$/.test(input)) return previous
  const sign: '' | '-' = input.startsWith('-') ? '-' : ''
  const [integer, fraction]: string[] = input.slice(sign.length).replace(/,/g, '').split('.')
  const decimal: string = fraction != null && precision > 0 ? '.' + fraction.slice(0, precision) : ''
  return sign + (integer || '0').replace(/^0+(?=\d)/, '') + decimal
}

/**
 * 以字符串补齐金额小数位并按需显示千分位，已有的小数位完整保留。
 *
 * @param value - 十进制金额
 * @param precision - 最少显示的小数位数，默认两位
 * @param group - 是否启用千分位
 * @returns 格式化金额，无效输入返回空字符串
 */
export function formatAmount(value: unknown, precision: number = amountPrecision, group: boolean = true): string {
  const raw: string = String(value ?? '')
  if (!/^-?\d+(?:\.\d*)?$/.test(raw)) return ''
  const [whole, fraction = '']: string[] = raw.split('.')
  // 回显已有高精度值时不截断，输入时由 amountInput 限制精度。
  const integer: string = group ? whole.replace(/\B(?=(\d{3})+(?!\d))/g, ',') : whole
  const decimal: string = fraction.padEnd(precision, '0')
  return decimal ? integer + '.' + decimal : integer
}

/**
 * 按前三位、中四位和后四位对手机号分组。
 *
 * @param value - 手机号码
 * @returns 带空格的号码，格式不匹配时保留原文本
 */
export function formatPhone(value: unknown): string {
  return String(value ?? '').replace(/^(1[3-9]\d)(\d{4})(\d{4})$/, '$1 $2 $3')
}

// 只调整 JSON 字符串外的空白，保留原始长整数、小数精度、键顺序和转义。
/**
 * 缩进日志中的 JSON 对象或数组，保留字符串和数值的原始文本。
 *
 * @param value - 请求参数或响应日志
 * @returns 排版后的 JSON，无法解析或非对象、数组时原样返回
 */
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

/**
 * 将已经按百分数计量的值补齐小数位并加百分号。
 *
 * @param value - 百分数数值
 * @param decimals - 保留的小数位数，默认不保留小数
 * @returns 百分比文本，空值或非有限数字显示占位符
 */
export function formatPercent(value: unknown, decimals: number = 0): string {
  if (value == null || value === '' || !Number.isFinite(Number(value))) return '—'
  return Number(value).toFixed(decimals) + '%'
}

/**
 * 以 B、KB 或 MB 展示文件大小。
 *
 * @param value - 文件字节数
 * @returns 按 1024 进位的文件大小，空值显示占位符
 */
export function fileSizeLabel(value?: number | null): string {
  if (value == null) return '—'
  if (value < 1024) return value + ' B'
  if (value < 1024 * 1024) return (value / 1024).toFixed(1) + ' KB'
  return (value / 1024 / 1024).toFixed(2) + ' MB'
}

// 只更新本页可编辑的键。不可选项和其他页中原本勾选的键保持不变。
/**
 * 更新当页选择集合，保留其他页面已选的记录。
 *
 * @param selected - 现有选中标识
 * @param available - 本页允许选择的标识
 * @param action - 全选、清空或反选
 * @returns 更新后的选中标识列表
 */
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
/**
 * 按关键词拆分文本，忽略大小写并按字面量匹配。
 *
 * @param value - 原始内容
 * @param keyword - 用于高亮的关键词
 * @returns 奇数下标为匹配片段，未指定关键词时仅含原文
 */
export function textParts(value: unknown, keyword?: unknown): string[] {
  const text: string = String(value ?? '')
  const word: string = String(keyword ?? '')
  if (!word) return [text]
  const escaped: string = word.replace(/[.*+?^\x24{}()|[\]\\]/g, '\\$&')
  return text.split(new RegExp('(' + escaped + ')', 'gi'))
}

/** 地区选择接口返回的单个节点，以区划代码关联上级。 */
export interface RegionOption {
    /** 六位行政区划代码，编辑时不可修改 */
    regionCode: string
    /** 上级区划代码，省级节点传字符串 0 */
    parentCode: string
    /** 地区全称 */
    regionName: string
    /** 地区简称，可为空 */
    regionAbbr?: string | null
    /** 六位默认邮编，可为空 */
    postalCode?: string | null
    /** 中心经度，范围 -180 至 180，与纬度一起填写或清空 */
    centerLongitude?: number | null
    /** 中心纬度，范围 -90 至 90，与经度一起填写或清空 */
    centerLatitude?: number | null
    /**
     * 行政级别，1 省级，2 地级，3 县级
     *
     * @see {@link regionLevels}
     * @see [RegionLevel.value](../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/RegionLevel.java)
     */
    regionLevel: number
    /**
     * 启停状态，0 正常，1 停用
     *
     * @see {@link normalStatus}
     * @see [EnableStatus.value](../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/EnableStatus.java)
     */
    status: string
}

/** 根据完整区划数据构建的代码索引及可选路径。 */
export interface RegionIndex<T extends RegionOption = RegionOption> {
  /** 按区划代码查找完整节点 */
  byCode: Map<string, T>
  /** 按上级代码分组的全部下级节点 */
  children: Map<string, T[]>
  /**
   * 沿父级代码查找地区路径，遇到重复节点时停止。
   *
   * @param code - 目标区划代码
   * @returns 从上级到当前地区的记录列表，代码不存在时为空
   */
  path: (code?: string) => T[]
  /** 具备有效启用路径的末级地区及其祖级代码集合 */
  selectable: Set<string>
  /** 从根到叶全部正常的末级选项 */
  leaves: T[]
  /**
   * 读取可用于级联选择的下一层地区。
   *
   * @param parent - 上级区划代码，首层传 rootRegion
   * @returns 具有完整启用路径的直接下级
   */
  branches: (parent: string) => T[]
  /**
   * 拼接用于回显的完整地区名称。
   *
   * @param code - 目标区划代码
   * @returns 由斜杠分隔的地区名称，未知代码返回空字符串
   */
  label: (code: string) => string
  /**
   * 匹配地区代码、邮编、路径中的名称或简称。
   *
   * @param code - 目标区划代码
   * @param word - 待查找的关键词
   * @returns 目标地区是否命中关键词
   */
  matches: (code: string, word: string) => boolean
}

// 区划代码是唯一关联键。按上级关联组树，直管区县不添加虚构的市级节点。
/**
 * 建立区划路径索引，保留停用记录供回显，仅开放从根到叶均启用的路径。
 *
 * @param rows - 地区选项接口返回的扁平记录
 * @returns 按代码检索、路径回显和级联选择共用的地区索引
 */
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

/**
 * 将日期或时间戳按本地时间格式化，十位数字时间戳按秒换算。
 *
 * @param time - 日期、日期文本或时间戳
 * @param pattern - 日期格式，可使用年、月、日、时、分、秒和星期占位符
 * @returns 格式化文本，缺省或无效日期返回 null
 */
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
