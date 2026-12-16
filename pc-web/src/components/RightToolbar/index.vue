<template>
  <div class="top-right-btn">
    <div class="table-tool-actions">
      <el-tooltip v-if="search" :content="showSearch ? '隐藏搜索' : '显示搜索'" placement="top">
        <el-button :aria-expanded="showSearch" :aria-label="showSearch ? '隐藏搜索' : '显示搜索'"
                   icon="Search" @click="toggleSearch"/>
      </el-tooltip>
      <el-tooltip v-if="refresh" content="刷新" placement="top">
        <el-button aria-label="刷新" icon="Refresh" @click="emits('queryTable')"/>
      </el-tooltip>
      <el-popover v-if="columns?.items.length" v-model:visible="open" placement="bottom-end" trigger="click"
                  width="min(88vw, 17rem)" :show-arrow="false" popper-class="table-columns-popover">
        <template #reference>
          <el-button aria-label="显隐列" title="显隐列" icon="SetUp" :aria-expanded="open"
                     class="column-trigger" :class="{ 'is-active': open || hiddenCount }"/>
        </template>
        <div class="column-settings" role="group" aria-label="显隐列" @keydown.esc="open = false">
          <div class="column-title">
            <span>显隐列</span>
            <span class="visible-count">{{ columns.items.length - hiddenCount }} / {{ columns.items.length }}</span>
            <el-button link type="primary" icon="RefreshLeft" :disabled="!hiddenCount"
                       @click="columns.reset()">恢复默认</el-button>
          </div>
          <el-scrollbar max-height="min(50dvh, 23rem)">
            <el-checkbox v-for="item in columns.items" :key="item.key" :label="item.label"
                         :disabled="item.locked" :model-value="item.visible"
                         @change="columns.toggle(item.key)"/>
          </el-scrollbar>
        </div>
      </el-popover>
    </div>
  </div>
</template>

<script setup lang="ts">
import type {TableColumnMenu} from '@/types/api/common'

const props = withDefaults(defineProps<{
  showSearch?: boolean
  columns?: TableColumnMenu
  search?: boolean
  refresh?: boolean
}>(), {showSearch: true, search: true, refresh: true})

const emits = defineEmits(['update:showSearch', 'queryTable'])
const open = ref(false)
const hiddenCount = computed(() => props.columns?.items.filter((item: TableColumnMenu['items'][number]) => !item.visible).length ?? 0)
onDeactivated(() => { open.value = false })

const {proxy} = getCurrentInstance()!

function toggleSearch(): void {
  let el: HTMLElement | null = proxy!.$el
  let formEl: HTMLElement | null = null
  while ((el = el!.parentElement) && el !== document.body) {
    if ((formEl = el.querySelector('.table-filters'))) break
  }
  if (!formEl || window.matchMedia('(prefers-reduced-motion: reduce)').matches) return emits('update:showSearch', !props.showSearch)
  animateSearch(formEl, props.showSearch)
}

function animateSearch(el: HTMLElement, isHide: boolean): void {
  const DURATION = 260
  const TRANSITION = 'max-height 0.25s ease, opacity 0.2s ease'
  const clear = () => Object.assign(el.style, {transition: '', maxHeight: '', opacity: '', overflow: ''})
  Object.assign(el.style, {overflow: 'hidden', transition: ''})
  if (isHide) {
    Object.assign(el.style, {maxHeight: el.scrollHeight + 'px', opacity: '1', transition: TRANSITION})
    requestAnimationFrame(() => Object.assign(el.style, {maxHeight: '0', opacity: '0'}))
    setTimeout(() => {
      emits('update:showSearch', false);
      clear()
    }, DURATION)
  } else {
    emits('update:showSearch', true)
    nextTick(() => {
      Object.assign(el.style, {maxHeight: '0', opacity: '0'})
      requestAnimationFrame(() => requestAnimationFrame(() => {
        Object.assign(el.style, {transition: TRANSITION, maxHeight: el.scrollHeight + 'px', opacity: '1'})
      }))
      setTimeout(clear, DURATION)
    })
  }
}

</script>

<style lang="scss" scoped>
.table-tool-actions {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--admin-space-2);

  .el-button {
    margin: 0;
    height: var(--admin-control-height);
    width: var(--admin-control-height);
    padding: 0;
    font-size: 1rem;
  }

  .column-trigger.is-active {
    border-color: color-mix(in srgb, var(--mac-violet) 52%, transparent);
    background: color-mix(in srgb, var(--mac-violet) 17%, var(--mac-tint-base));
  }
}

.column-title {
  display: flex;
  gap: .5rem;
  align-items: center;
  color: var(--admin-fg);
  font-weight: 600;
  border-bottom: 1px solid var(--admin-border);
  padding: 0 .25rem .625rem;
  margin-bottom: .375rem;

  .visible-count { color: var(--admin-muted); font-size: var(--admin-font-sm); }
  .el-button { margin-left: auto; }
}

.column-settings .el-checkbox {
  display: flex;
  margin: 0;
  padding: 0 .625rem;
  height: max(var(--admin-control-height), 2.25rem);
  border-radius: var(--admin-radius);

  &:hover:not(.is-disabled) { background: var(--admin-selected-row); }
}
</style>
