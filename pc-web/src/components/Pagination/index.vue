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

const compact: ReturnType<typeof useMediaQuery> = useMediaQuery('(max-width: 991px)')
interface PaginationProps {
  total: number
  page?: number
  limit?: number
  pageSizes?: number[]
  pagerCount?: number
  layout?: string
  background?: boolean
  autoScroll?: boolean
  hidden?: boolean
}

interface PaginationEvents {
  (event: 'update:page', value: number): void
  (event: 'update:limit', value: number): void
  (event: 'pagination', value: {page: number, limit: number}): void
}

const props: Readonly<Required<PaginationProps>> = withDefaults(defineProps<PaginationProps>(), {
  page: 1,
  limit: 20,
  pageSizes: (): number[] => [10, 20, 30, 50],
  pagerCount: 7, // 在紧凑布局中最多展示 5 个页码。
  layout: 'total, sizes, prev, pager, next, jumper',
  background: false,
  autoScroll: false,
  hidden: false
})

const emit: PaginationEvents = defineEmits<PaginationEvents>()
const currentPage: WritableComputedRef<number> = computed<number>({
  get(): number {
    return props.page
  },
  set(val: number): void {
    emit('update:page', val)
  }
})
const pageSize: WritableComputedRef<number> = computed<number>({
  get(): number {
    return props.limit
  },
  set(val: number): void {
    emit('update:limit', val)
  }
})

function handleSizeChange(val: number): void {
  if (currentPage.value * val > props.total) {
    currentPage.value = 1
  }
  emit('pagination', {page: currentPage.value, limit: val})
  if (props.autoScroll) {
    scrollTo(0, 800)
  }
}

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
