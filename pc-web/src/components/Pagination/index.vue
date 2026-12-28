<template>
  <div :class="{ 'hidden': hidden }" class="pagination-container">
    <el-pagination
        :background="background"
        v-model:current-page="currentPage"
        v-model:page-size="pageSize"
        :layout="layout"
        :page-sizes="pageSizes"
        :pager-count="compact ? Math.min(5, pagerCount) : pagerCount"
        :total="total"
        @size-change="handleSizeChange"
        @current-change="handleCurrentChange"
    />
  </div>
</template>

<script setup lang="ts">
import type {WritableComputedRef} from 'vue'
import {useMediaQuery} from '@vueuse/core'
import {scrollTo} from '@/utils/scroll-to'
import {FIRST_PAGE} from '@shared/constants/pagination'

const compact: ReturnType<typeof useMediaQuery> = useMediaQuery('(max-width: 991px)')
/** 分页器的页码、每页条数与布局设置。 */
interface PaginationProps {
  /** 查询结果总记录数。 */
  total: number
  /** 从一开始的当前页码。 */
  page?: number
  /** 当前每页条数。 */
  limit?: number
  /** 候选的每页条数。 */
  pageSizes?: number[]
  /** 显示的页码按钮数量。 */
  pagerCount?: number
  /** 分页控件排列方式。 */
  layout?: string
  /** 是否显示按钮背景。 */
  background?: boolean
  /** 翻页时是否自动滚动。 */
  autoScroll?: boolean
  /** 是否隐藏分页器。 */
  hidden?: boolean
}

/** 分页绑定值和查询条件变更事件。 */
interface PaginationEvents {
  /** 同步当前页码。 */
  (event: 'update:page', value: number): void
  /** 同步每页条数。 */
  (event: 'update:limit', value: number): void
  /** 通知父组件使用新页码和每页条数查询。 */
  (event: 'pagination', value: {page: number, limit: number}): void
}

const props: Readonly<Required<PaginationProps>> = withDefaults(defineProps<PaginationProps>(), {
  page: 1,
  limit: 20,
  /**
   * 生成分页器的默认每页条数选项。
   *
   * @returns 可选择的每页条数
   */
  pageSizes: (): number[] => [10, 20, 30, 50],
  pagerCount: 7, // 在紧凑布局中最多展示 5 个页码。
  layout: 'total, sizes, prev, pager, next, jumper',
  background: false,
  autoScroll: false,
  hidden: false
})

const emit: PaginationEvents = defineEmits<PaginationEvents>()
const currentPage: WritableComputedRef<number> = computed<number>({
  /**
   * 读取父组件绑定的当前页码。
   *
   * @returns 当前页码
   */
  get(): number {
    return props.page
  },
  /**
   * 通知父组件页码发生变化。
   *
   * @param val - 目标页码
   */
  set(val: number): void {
    emit('update:page', val)
  }
})
const pageSize: WritableComputedRef<number> = computed<number>({
  /**
   * 读取父组件绑定的每页条数。
   *
   * @returns 当前每页条数
   */
  get(): number {
    return props.limit
  },
  /**
   * 通知父组件每页条数发生变化。
   *
   * @param val - 新的每页条数
   */
  set(val: number): void {
    emit('update:limit', val)
  }
})

/**
 * 更新每页条数并在原页超出结果范围时回到首页。
 *
 * @param val - 新选择的每页条数
 */
function handleSizeChange(val: number): void {
  const page: number = currentPage.value > Math.ceil(props.total / val) ? FIRST_PAGE : currentPage.value
  if (currentPage.value !== page) currentPage.value = page
  emit('pagination', {page, limit: val})
  if (props.autoScroll) {
    scrollTo(0, 800)
  }
}

/**
 * 通知父组件加载目标页，并按组件配置处理滚动。
 *
 * @param val - 目标页码
 */
function handleCurrentChange(val: number): void {
  emit('pagination', {page: val, limit: pageSize.value})
  if (props.autoScroll) {
    scrollTo(0, 800)
  }
}
</script>

<style scoped lang="scss">
@use '../../../../shared/platinum';

.pagination-container {
  font-size: var(--admin-font-sm);
  container-type: inline-size;

  &.hidden { display: none; }

  :deep(.el-pagination) {
    width: 100%;
    display: flex;
    flex-wrap: wrap;
    justify-content: flex-end;
    row-gap: .5rem;
    --el-pagination-border-radius: var(--admin-radius);
    --el-pagination-button-bg-color: transparent;
    --el-pagination-button-disabled-bg-color: transparent;
    --el-pagination-text-color: var(--admin-body);
    --el-pagination-hover-color: var(--mac-blue);

    .el-pagination__total { color: var(--admin-muted); font-size: .8125rem; }
    .el-pager li { font-variant-numeric: tabular-nums; font-weight: 500; }
    .el-pagination__sizes, .el-pagination__total:not(:has(~ .el-pagination__sizes)) {
      margin-inline-end: auto;
    }

    .btn-prev, .btn-next, .el-pager li {
      border: 1px solid transparent;
      border-radius: var(--admin-radius);
      transition: background-color .16s, border-color .16s, box-shadow .16s;
    }

    .el-pager li.is-active {
      @include platinum.liquid-selection;
      border-color: transparent;
    }

    :is(.el-pager li:not(.is-active), .btn-prev, .btn-next):hover:not(:disabled) {
      @include platinum.liquid-hover(var(--admin-radius));
    }

    .btn-prev:disabled, .btn-next:disabled {
      color: var(--admin-muted);
      opacity: .52;
    }
  }
}

@container (width < 44rem) {
  .pagination-container :deep(.el-pagination) {
    .el-pagination__sizes { margin-inline-start: .5rem; }
    .el-pagination__jump { margin-inline-start: .75rem; }
  }
}

@media (max-width: 768px) {
  .pagination-container :deep(.el-pagination) {
    justify-content: center;
    .el-pagination__jump, .el-pagination__sizes { display: none; }
    .el-pagination__total { margin-inline: 0 .5rem; }
    .el-pager li, .btn-prev, .btn-next { min-width: clamp(28px, 10cqi, 44px); height: 44px; }
  }
}

@container (width < 23rem) {
  .pagination-container :deep(.el-pagination:has(.el-pager li:nth-child(5)) .el-pagination__total) {
    flex-basis: 100%;
    justify-content: center;
    margin: 0;
  }
}
</style>
