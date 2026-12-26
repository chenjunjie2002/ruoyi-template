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
import {useMediaQuery} from '@vueuse/core'
import {scrollTo} from '@/utils/scroll-to'

const compact = useMediaQuery('(max-width: 991px)')
const props = defineProps({
  total: {
    required: true,
    type: Number
  },
  page: {
    type: Number,
    default: 1
  },
  limit: {
    type: Number,
    default: 20
  },
  pageSizes: {
    type: Array as PropType<number[]>,
    default() {
      return [10, 20, 30, 50]
    }
  },
  // 在紧凑布局中最多展示 5 个页码。
  pagerCount: {
    type: Number,
    default: 7
  },
  layout: {
    type: String,
    default: 'total, sizes, prev, pager, next, jumper'
  },
  background: {
    type: Boolean,
    default: false
  },
  autoScroll: {
    type: Boolean,
    default: false
  },
  hidden: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits()
const currentPage = computed({
  get() {
    return props.page
  },
  set(val: number) {
    emit('update:page', val)
  }
})
const pageSize = computed({
  get() {
    return props.limit
  },
  set(val: number) {
    emit('update:limit', val)
  }
})

function handleSizeChange(val: number) {
  if (currentPage.value * val > props.total) {
    currentPage.value = 1
  }
  emit('pagination', {page: currentPage.value, limit: val})
  if (props.autoScroll) {
    scrollTo(0, 800)
  }
}

function handleCurrentChange(val: number) {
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

  &.hidden {
    display: none;
  }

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

    .el-pagination__total {
      color: var(--admin-muted);
      font-size: .8125rem;
    }

    .el-pager li {
      font-variant-numeric: tabular-nums;
      font-weight: 500;
    }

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
      background-color: var(--accent-wash);
      border-color: var(--glass-edge);
    }

    .btn-prev:disabled, .btn-next:disabled {
      color: var(--admin-muted);
      opacity: .52;
    }
  }
}

@container (width < 44rem) {
  .pagination-container :deep(.el-pagination) {
    .el-pagination__sizes {
      margin-inline-start: .5rem;
    }

    .el-pagination__jump {
      margin-inline-start: .75rem;
    }
  }
}

@media (max-width: 768px) {
  .pagination-container :deep(.el-pagination) {
    justify-content: center;

    .el-pagination__jump, .el-pagination__sizes {
      display: none;
    }

    .el-pagination__total {
      margin-inline: 0 .5rem;
    }

    .el-pager li, .btn-prev, .btn-next {
      min-width: clamp(28px, 10cqi, 44px);
      height: 44px;
    }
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
