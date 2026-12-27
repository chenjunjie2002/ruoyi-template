<template>
  <div ref="toolbar" class="top-right-btn">
    <div class="table-tool-actions">
      <div v-if="columns?.selection" class="selection-slot">
        <div v-if="columns.selection.total" class="selection-status">
          <span role="status" aria-atomic="true">已选 <strong>{{ columns.selection.total }}</strong><span class="unit"> 项</span></span>
          <button v-if="columns.selection.clearable" type="button" aria-label="取消本页选择"
                  :title="'取消本页 ' + columns.selection.clearable + ' 项选择'" @click="clearPage">
            <el-icon aria-hidden="true"><Close/></el-icon>
          </button>
        </div>
      </div>
      <el-tooltip v-if="search" :content="showSearch ? '隐藏搜索' : '显示搜索'" placement="top">
        <async-button kind="search" icon-only :aria-expanded="showSearch" :aria-label="showSearch ? '隐藏搜索' : '显示搜索'"
                      @click="toggleSearch"/>
      </el-tooltip>
      <el-tooltip v-if="refresh" content="刷新" placement="top">
        <async-button kind="refresh" icon-only @click="emits('queryTable')"/>
      </el-tooltip>
      <el-popover v-if="columns?.items.length" ref="columnPopover" v-model:visible="open" placement="bottom-end" trigger="click"
                  @after-enter="focusColumns"
                  width="min(88vw, 17rem)" :show-arrow="false" popper-class="table-columns-popover">
        <template #reference>
          <async-button kind="columns" icon-only title="显隐列" :aria-expanded="open"
                        class="column-trigger" :class="{ 'is-active': open || hiddenCount }"/>
        </template>
        <div ref="settings" class="column-settings" role="group" aria-label="显隐列" @keydown.esc.stop.prevent="closeColumns">
          <div class="column-title">
            <span>显隐列</span>
            <span class="visible-count" role="status" aria-atomic="true">{{ columns.items.length - hiddenCount }} / {{ columns.items.length }}</span>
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
import type {Ref, ComputedRef, TemplateRef} from 'vue'
import type {TableColumnMenu} from '@/types/api/common'
import type {PopoverInstance} from 'element-plus/es/components/popover'

/** 列表工具条的搜索、刷新和列设置选项。 */
interface ToolbarProps {
  /** 是否展开筛选区。 */
  showSearch?: boolean
  /** 当前表格的列设置菜单。 */
  columns?: TableColumnMenu
  /** 是否提供筛选区开关。 */
  search?: boolean
  /** 是否提供刷新按钮。 */
  refresh?: boolean
}

/** 搜索区显隐和刷新列表的通知。 */
interface ToolbarEvents {
  /** 同步筛选区显隐状态。 */
  (event: 'update:showSearch', value: boolean): void
  /** 请求父组件刷新列表。 */
  (event: 'queryTable'): void
}

/** 合并默认值后的工具条配置。 */
type ToolbarSettings = Required<Omit<ToolbarProps, 'columns'>> & Pick<ToolbarProps, 'columns'>
const props: Readonly<ToolbarSettings> = withDefaults(defineProps<ToolbarProps>(), {
  showSearch: true,
  search: true,
  refresh: true
})

const emits: ToolbarEvents = defineEmits<ToolbarEvents>()
const open: Ref<boolean> = ref<boolean>(false)
const columnPopover: Ref<PopoverInstance | undefined> = ref<PopoverInstance>()
const hiddenCount: ComputedRef<number> = computed<number>((): number => props.columns?.items.filter((item: TableColumnMenu['items'][number]): boolean => !item.visible).length ?? 0)
const toolbar: TemplateRef<HTMLElement> = useTemplateRef<HTMLElement>('toolbar')
const settings: TemplateRef<HTMLElement> = useTemplateRef<HTMLElement>('settings')

/**
 * 取消本页可清除的选择，并为键盘操作恢复工具栏焦点。
 *
 * @param event - 清空按钮的点击事件
 */
function clearPage(event: MouseEvent): void {
  props.columns?.selection?.clearPage()
  if (!event.detail) toolbar.value?.querySelector<HTMLElement>('.el-button:not(:disabled)')?.focus({preventScroll: true})
}

/** 通过键盘打开列设置时将焦点移入可用选项。 */
function focusColumns(): void {
  if (toolbar.value?.querySelector('.column-trigger:focus-visible')) {
    settings.value?.querySelector<HTMLInputElement>('input[type=checkbox]:enabled')?.focus()
  }
}

/** 收起列设置并将焦点交还触发按钮。 */
function closeColumns(): void {
  open.value = false
  toolbar.value?.querySelector<HTMLElement>('.column-trigger')?.focus({preventScroll: true})
}

let transition: Animation | undefined
/** 取消尚未结束的筛选区域过渡并清理动画引用。 */
function cancelTransition(): void {
  transition?.cancel()
  transition = undefined
}
onDeactivated((): void => {
  open.value = false
  cancelTransition()
})
onBeforeUnmount(cancelTransition)

/**
 * 切换筛选区显示状态，连续操作时从当前动画位置反向播放。
 *
 * @param event - 显隐按钮的点击事件
 * @returns 筛选区显示和过渡准备任务
 */
async function toggleSearch(event: MouseEvent): Promise<void> {
  // 连续切换时从当前位置反向播放，避免多个延迟回调互相覆盖显隐状态。
  if (transition) {
    transition.reverse()
    return
  }
  let el: HTMLElement | null = toolbar.value
  let formEl: HTMLElement | null = null
  while (el && (el = el.parentElement) && el !== document.body) {
    if ((formEl = el.querySelector('.table-filters'))) break
  }
  const hide: boolean = props.showSearch
  if (!hide) {
    emits('update:showSearch', true)
    await nextTick()
  }
  // 在过渡完成时同步筛选区显隐并恢复键盘焦点。
  function finish(hidden: boolean): void {
    if (hidden) emits('update:showSearch', false)
    else if (!event.detail && toolbar.value?.querySelector('[data-action=search]:focus')) {
      formEl?.querySelector<HTMLInputElement>('input:enabled:not([type=hidden])')?.focus({preventScroll: true})
    }
    if (open.value) nextTick((): void => {
      void columnPopover.value?.popperRef?.popperInstanceRef?.update()
    })
  }
  if (!formEl || window.matchMedia('(prefers-reduced-motion: reduce)').matches) return finish(hide)
  const motion: Animation = formEl.animate([
    {maxHeight: '0px', opacity: 0, paddingBlock: '0px', marginBottom: '0px', overflow: 'hidden'},
    {maxHeight: formEl.offsetHeight + 'px', opacity: 1, overflow: 'hidden'}
  ], {duration: 220, easing: 'ease-in-out', direction: hide ? 'reverse' : 'normal', fill: 'both'})
  transition = motion
  motion.onfinish = (): void => {
    if (transition !== motion) return
    finish(hide === (motion.playbackRate > 0))
    cancelTransition()
  }
}

</script>

<style lang="scss" scoped>
@use '../../../../shared/platinum';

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
    @include platinum.liquid-still;
  }
}

// 多选表格预留计数和清除入口，首次勾选时不把工具栏挤到下一行。
.selection-slot {
  display: flex;
  justify-content: flex-end;
  min-inline-size: 7.75rem;
  min-height: var(--admin-control-height);
}

.selection-status {
  --tag-tone: var(--btn-blue);
  display: inline-flex;
  align-items: center;
  min-height: var(--admin-control-height);
  padding-inline: .625rem;
  gap: .25rem;
  white-space: nowrap;
  @include platinum.tag;
  font-size: var(--admin-font-sm);
  font-variant-numeric: tabular-nums;
  button {
    display: grid;
    place-items: center;
    padding: 0;
    margin-inline-end: -.5rem;
    border: 0;
    border-radius: inherit;
    color: inherit;
    background: transparent;
    width: 28px;
    height: 28px;
    cursor: pointer;
    &:hover, &:focus-visible { background: var(--accent-wash); }
    &:focus-visible { outline: 2px solid var(--btn-blue); outline-offset: -2px; }
    @media (max-width: 768px), (pointer: coarse) { width: 44px; height: 44px; }
  }
}

@media (max-width: 768px), (pointer: coarse) {
  .table-tool-actions { gap: .25rem; }
  .selection-slot { min-inline-size: 6.5rem; height: 44px; }
  .selection-status {
    gap: 0;
    padding-inline: .375rem 0;
    font-size: .8125rem;
    .unit { display: none; }
    button { margin-inline-end: 0; }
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

  &:hover:not(.is-disabled) { @include platinum.liquid-hover(var(--admin-radius)); }
}
</style>
