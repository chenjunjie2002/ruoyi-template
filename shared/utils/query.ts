import {FORBIDDEN_CODE} from '../error-code'
import {filterValue, type FilterField} from '../table-filters'

export type QueryFailure = 'forbidden' | 'failed'

export function queryFailure(error: unknown): QueryFailure {
  if (!error || typeof error !== 'object') return 'failed'
  const response: unknown = 'response' in error ? error.response : undefined
  const status: unknown = response && typeof response === 'object' && 'status' in response ? response.status : undefined
  const code: unknown = status ?? ('code' in error ? error.code : undefined)
  return Number(code) === FORBIDDEN_CODE ? 'forbidden' : 'failed'
}

// 固定上下文和字典类型不能通过清空筛选取消，不计入已选条件。
export function activeFilter(model: Record<string, unknown>, field: FilterField): boolean {
  if (field.kind === 'context' || field.kind === 'dictTypes') return false
  return filterValue(model, field) !== '' || (!!field.end && filterValue(model, field, true) !== '')
}

export function quickFilters<T extends FilterField>(fields: readonly T[]): T[] {
  return fields.filter((field: T): boolean => field.quick >= 0)
    .sort((a: T, b: T): number => a.quick - b.quick)
}

export function radioFilter(kind: string, optionCount: number): boolean {
  return kind !== 'dictTypes' && optionCount > 0 && optionCount <= 2
}
