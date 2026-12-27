import {FORBIDDEN_CODE} from '../error-code'
import {filterValue, type FilterField} from '../table-filters'

/**
 * 列表加载失败原因，区分无访问权限与普通请求失败。
 *
 * @see {@link queryFailure}
 */
export type QueryFailure = 'forbidden' | 'failed'

/**
 * 根据 HTTP 状态或业务码区分无权限和普通失败。
 *
 * @param error - 列表查询抛出的异常
 * @returns 403 映射为 forbidden，其余错误映射为 failed
 */
export function queryFailure(error: unknown): QueryFailure {
  if (!error || typeof error !== 'object') return 'failed'
  const response: unknown = 'response' in error ? error.response : undefined
  const status: unknown = response && typeof response === 'object' && 'status' in response ? response.status : undefined
  const code: unknown = status ?? ('code' in error ? error.code : undefined)
  return Number(code) === FORBIDDEN_CODE ? 'forbidden' : 'failed'
}

/**
 * 判断筛选项是否已启用，排除固定上下文和字典类型。
 *
 * @param model - 当前筛选模型
 * @param field - 字段配置
 * @returns 起始值或结束值非空时为 true
 */
export function activeFilter(model: Record<string, unknown>, field: FilterField): boolean {
  if (field.kind === 'context' || field.kind === 'dictTypes') return false
  return filterValue(model, field) !== '' || (!!field.end && filterValue(model, field, true) !== '')
}

/**
 * 选出快捷筛选字段并按配置顺序排列。
 *
 * @param fields - 全部筛选项
 * @returns 顺序号非负的字段列表
 */
export function quickFilters<T extends FilterField>(fields: readonly T[]): T[] {
  return fields.filter((field: T): boolean => field.quick >= 0)
    .sort((a: T, b: T): number => a.quick - b.quick)
}

/**
 * 判断筛选选项是否适合用单选方式展示。
 *
 * @param kind - 筛选方式
 * @param optionCount - 有效选项数
 * @returns 非字典类型且有一到两个选项时为 true
 */
export function radioFilter(kind: string, optionCount: number): boolean {
  return kind !== 'dictTypes' && optionCount > 0 && optionCount <= 2
}
