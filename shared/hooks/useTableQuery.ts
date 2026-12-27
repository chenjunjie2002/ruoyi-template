import {queryFailure, type QueryFailure} from '../utils/query'

// 由各端提供响应式状态，避免跨端共享 Vue 实例。
/** 表格请求共用的加载与失败状态。 */
interface QueryState {
  /** 最近一次请求是否仍在进行 */
  loading: {
        /** 是否正在加载 */
        value: boolean
    }
  /** 最近一次请求的失败分类，正常时为 undefined */
  failure: {
        /** 无权限或通用加载失败状态 */
        value: QueryFailure | undefined
    }
}

/** 只允许最近一次表格查询更新界面的请求控制方法。 */
export interface TableQuery {
  /**
   * 执行查询并忽略已被后续请求替代的响应。
   *
   * @param fetchRows - 创建本次查询任务的函数
   * @param render - 向表格写入查询结果的回调
   * @param clear - 最新请求失败时清空旧结果的可选回调
   * @returns 最新请求结束时清除加载状态，失败时记录原因
   */
  load<T>(fetchRows: () => Promise<T>, render: (result: T) => void, clear?: () => void): Promise<void>
  /**
   * 使当前查询的结果失效并重置状态，已发出的网络请求继续运行。
   */
  cancel(): void
}

/**
 * 在列表条件快速变化时仅允许最后一次查询更新结果。
 *
 * @param options - 可写的加载与失败状态
 * @returns 查询和取消结果回写的方法
 */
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
