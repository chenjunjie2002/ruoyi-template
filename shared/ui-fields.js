// PC 和 uni-app 共用同一组输入与展示规则。金额在编辑、展示及提交时始终是十进制字符串。
export const mobilePattern = /^1[3-9]\d{9}$/
export const emailPattern = /^[^\s@]+@[^\s@.]+(?:\.[^\s@.]+)+$/
export const accountLength = {min: 2, max: 20}
export const passwordPattern = /^[^<>"'|\\]+$/
export const passwordLength = {min: 6, max: 20}
export const amountPrecision = 2
export const rootId = '0'
export const adminUserId = '1'
export const adminRoleId = '1'
export const yesNo = {yes: 'Y', no: 'N'}
export const rootRegion = '0'
export const regionLevels = [
  {value: 1, label: '省级'}, {value: 2, label: '地级'}, {value: 3, label: '县级'}
]

export function amountInput(value, precision = amountPrecision, previous = '') {
  const input = String(value ?? '')
  if (!input || input === '-') return input
  if (!/^-?(?:\d*|\d{1,3}(?:,\d{3})+)(?:\.\d*)?$/.test(input)) return previous
  const sign = input.startsWith('-') ? '-' : ''
  const [integer, fraction] = input.slice(sign.length).replace(/,/g, '').split('.')
  const decimal = fraction != null && precision > 0 ? '.' + fraction.slice(0, precision) : ''
  return sign + (integer || '0').replace(/^0+(?=\d)/, '') + decimal
}

export function formatAmount(value, precision = amountPrecision, group = true) {
  const raw = String(value ?? '')
  if (!/^-?\d+(?:\.\d*)?$/.test(raw)) return ''
  const [whole, fraction = ''] = raw.split('.')
  // 回显已有高精度值时不截断，输入时由 amountInput 限制精度。
  const integer = group ? whole.replace(/\B(?=(\d{3})+(?!\d))/g, ',') : whole
  const decimal = fraction.padEnd(precision, '0')
  return decimal ? integer + '.' + decimal : integer
}

export function formatPhone(value) {
  return String(value ?? '').replace(/^(1[3-9]\d)(\d{4})(\d{4})$/, '$1 $2 $3')
}

// 只调整 JSON 字符串外的空白，保留原始长整数、小数精度、键顺序和转义。
export function formatLogJson(value) {
  if (typeof value !== 'string' || !/^\s*[\[{]/.test(value)) return value
  try {
    JSON.parse(value)
  } catch {
    return value
  }

  let depth = 0
  // 限制极深报文的缩进宽度，避免产生过多空格。
  const newline = () => '\n' + '  '.repeat(Math.min(depth, 16))
  return value.replace(/"[^"\\]*(?:\\.[^"\\]*)*"|\{\s*\}|\[\s*\]|[{}\[\],:]|\s+/g, token => {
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

export function formatPercent(value, decimals = 0) {
  if (value == null || value === '' || !Number.isFinite(Number(value))) return '—'
  return Number(value).toFixed(decimals) + '%'
}

export function fileSizeLabel(value) {
  if (value == null) return '—'
  if (value < 1024) return value + ' B'
  if (value < 1024 * 1024) return (value / 1024).toFixed(1) + ' KB'
  return (value / 1024 / 1024).toFixed(2) + ' MB'
}

// 只更新本页可编辑的键。不可选项和其他页中原本勾选的键保持不变。
export function pageSelection(selected, available, action) {
  const keys = new Set(available)
  const before = new Set(selected)
  const result = selected.filter(key => !keys.has(key))
  if (action === 'clear') return result
  for (const key of keys) {
    if (action === 'all' || !before.has(key)) result.push(key)
  }
  return result
}

// 返回纯文本片段，关键字不作为正则或 HTML 解释。
export function textParts(value, keyword) {
  const text = String(value ?? '')
  const word = String(keyword ?? '')
  if (!word) return [text]
  const escaped = word.replace(/[.*+?^\x24{}()|[\]\\]/g, '\\$&')
  return text.split(new RegExp('(' + escaped + ')', 'gi'))
}

// 区划代码是唯一关联键。按上级关联组树，直管区县不添加虚构的市级节点。
export function regionIndex(rows) {
  const byCode = new Map(rows.map(row => [row.regionCode, row]))
  const children = new Map()
  for (const row of rows) {
    if (!children.has(row.parentCode)) children.set(row.parentCode, [])
    children.get(row.parentCode).push(row)
  }
  function path(code) {
    const parts = []
    let next = byCode.get(code)
    while (next && !parts.includes(next)) {
      parts.unshift(next)
      next = byCode.get(next.parentCode)
    }
    return parts
  }
  // 父级有子项但所有子项均停用时，不能将父级当成新的末级地址。
  const selectable = new Set()
  const leaves = rows.filter(row => {
    if (children.has(row.regionCode)) return false
    const chain = path(row.regionCode)
    if (chain[0]?.parentCode !== rootRegion || chain.some(item => item.status !== '0')) return false
    chain.forEach(item => selectable.add(item.regionCode))
    return true
  })
  const branches = parent => (children.get(parent) || []).filter(child => selectable.has(child.regionCode))
  const label = code => path(code).map(item => item.regionName).join(' / ')
  function matches(code, word) {
    const keyword = word.trim().toUpperCase()
    const row = byCode.get(code)
    if (!row) return false
    if (code.includes(keyword) || row.postalCode?.includes(keyword)) return true
    const chain = path(code)
    return chain.map(item => item.regionName).join('').includes(keyword)
      || chain.some(item => item.regionAbbr?.toUpperCase().includes(keyword))
  }
  return {byCode, children, path, selectable, leaves, branches, label, matches}
}

/** @param {any} time @param {string} [pattern] */
export function parseTime(time, pattern = undefined) {
    if (arguments.length === 0 || !time) {
        return null
    }
    const format = pattern || '{y}-{m}-{d} {h}:{i}:{s}'
    let date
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
    const formatObj = {
        y: date.getFullYear(),
        m: date.getMonth() + 1,
        d: date.getDate(),
        h: date.getHours(),
        i: date.getMinutes(),
        s: date.getSeconds(),
        a: date.getDay()
    }
    const time_str = format.replace(/{(y|m|d|h|i|s|a)+}/g, (result, key) => {
        let value = formatObj[key]
        // Note: getDay() returns 0 on Sunday
        if (key === 'a') {
            return ['日', '一', '二', '三', '四', '五', '六'][value]
        }
        if (result.length > 0 && value < 10) {
            value = '0' + value
        }
        return value || 0
    })
    return time_str
}
