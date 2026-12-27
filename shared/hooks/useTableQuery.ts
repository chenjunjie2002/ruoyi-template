import {queryFailure, type QueryFailure} from '../utils/query'

// 由各端提供响应式状态，避免跨端共享 Vue 实例。
interface QueryState {
  loading: {value: boolean}
  failure: {value: QueryFailure | undefined}
}

export interface TableQuery {
  load<T>(fetchRows: () => Promise<T>, render: (result: T) => void, clear?: () => void): Promise<void>
  cancel(): void
}

export function useTableQuery({loading, failure}: QueryState): TableQuery {
  let last: number = 0

  async function load<T>(fetchRows: () => Promise<T>, render: (result: T) => void, clear?: () => void): Promise<void> {
    const request: number = ++last
    loading.value = true
    failure.value = undefined
    try {
      const result: Awaited<T> = await fetchRows()
      if (request === last) render(result)
    } catch (error: unknown) {
      if (request !== last) return
      clear?.()
      failure.value = queryFailure(error)
    } finally {
      if (request === last) loading.value = false
    }
  }

  // 关闭详情时只撤销该次请求回写页面的资格。
  function cancel(): void {
    ++last
    loading.value = false
    failure.value = undefined
  }

  return {load, cancel}
}
