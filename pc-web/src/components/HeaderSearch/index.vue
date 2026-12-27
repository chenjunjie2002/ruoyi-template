<template>
  <div class="header-search">
    <button ref="trigger" type="button" class="search-trigger" aria-label="菜单搜索" aria-haspopup="dialog"
            :aria-expanded="show" :aria-keyshortcuts="isMac ? 'Meta+k' : 'Control+k'"
            :title="'菜单搜索 (' + shortcutLabel + ')'" @click.stop="open">
      <svg-icon icon-class="search"/>
      <span>搜索菜单</span>
      <kbd>{{ shortcutLabel }}</kbd>
    </button>
    <el-dialog v-model="show" title="菜单搜索" class="menu-search-dialog" :show-close="false" append-to-body
               @open-auto-focus="focusSearch" @closed="onClosed">
      <div class="search-heading">
        <el-input ref="searchInput" v-model="search" class="search-field" size="large" clearable
                  container-role="combobox" aria-label="按菜单名称或路径搜索" aria-autocomplete="list"
                  :aria-controls="listId" :aria-expanded="show"
                  :aria-activedescendant="activeIndex >= 0 ? listId + '-' + activeIndex : undefined"
                  prefix-icon="Search" placeholder="搜索菜单名称或路径" @keydown="onInputKey"/>
        <button type="button" class="close-search" aria-label="关闭菜单搜索" @click="show = false">
          <el-icon><Close/></el-icon>
        </button>
      </div>

      <div v-show="options.length" class="result-wrap" :id="listId" role="listbox" aria-label="菜单搜索结果">
        <el-scrollbar ref="scrollbar" max-height="min(46dvh, 22rem)" :tabindex="-1">
          <div v-for="(item, index) in options" :key="item.path" :id="listId + '-' + index"
               class="search-item" :class="{'is-active': index === activeIndex}"
               role="option" :aria-selected="index === activeIndex"
               @pointermove="activatePointer(index, $event)" @mousedown.prevent @click="choose(item)">
            <svg-icon class="menu-icon nav-symbol" :icon-class="item.icon"/>
            <div class="search-info">
              <div class="menu-title">
                <span v-for="(part, i) in textParts(item.title, keyword)" :key="i" :class="{highlight: i % 2}">{{ part }}</span>
              </div>
              <div class="menu-path" :title="item.path">
                <span v-for="(part, i) in textParts(item.subtitle, keyword)" :key="i" :class="{highlight: i % 2}">{{ part }}</span>
              </div>
            </div>
            <span v-if="item.path === route.path" class="open-state">当前页</span>
            <span v-else-if="openedPaths.has(item.path)" class="open-state">已打开</span>
            <el-icon v-if="isExternal(item.path)" aria-label="在新窗口打开"><TopRight/></el-icon>
            <svg-icon v-else-if="index === activeIndex" icon-class="enter"/>
          </div>
        </el-scrollbar>
      </div>

      <div v-if="!options.length" class="empty-state">
        <el-icon aria-hidden="true"><Search/></el-icon>
        <strong>{{ keyword ? '未找到相关菜单' : '暂无可用菜单' }}</strong>
        <button v-if="keyword" type="button" @click="resetSearch">清空搜索</button>
      </div>

      <div class="search-footer">
        <span role="status" aria-live="polite">{{ keyword ? '匹配' : '全部' }} {{ options.length }} 项</span>
        <span class="shortcut-item"><kbd>↑</kbd><kbd>↓</kbd> 切换</span>
        <span class="shortcut-item"><kbd>↵</kbd> 打开</span>
        <span class="shortcut-item"><kbd>Esc</kbd> 关闭</span>
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import type {RouteLocationNormalizedLoaded, Router, LocationQueryRaw} from 'vue-router'
import type {FuseResult} from 'fuse.js'
import type {Ref, ComputedRef} from 'vue'
import Fuse from 'fuse.js'
import type {InputInstance, ScrollbarInstance} from 'element-plus'
import type {View} from '@/store/modules/tagsView'
import type {AppRoute} from '@/types/api/menu'
import {textParts} from '@shared/ui-fields'
import {getNormalPath} from '@/utils/ruoyi'
import {isExternal} from '@/utils/validate'
import usePermissionStore from '@/store/modules/permission'
import useTagsViewStore from '@/store/modules/tagsView'

/** 可从顶部搜索直接访问的菜单目标。 */
interface SearchItem {
  /** 目标菜单路径。 */
  path: string
  /** 菜单标题。 */
  title: string
  /** 辅助搜索的上级路径说明。 */
  subtitle: string
  /** 菜单图标标识。 */
  icon: string
  /** 目标路由的查询参数。 */
  query?: LocationQueryRaw
}

const route: RouteLocationNormalizedLoaded = useRoute()
const router: Router = useRouter()
const permissions: ReturnType<typeof usePermissionStore> = usePermissionStore()
const tabs: ReturnType<typeof useTagsViewStore> = useTagsViewStore()
const listId: string = useId()
const trigger: Ref<HTMLButtonElement | undefined> = ref<HTMLButtonElement>()
const searchInput: Ref<InputInstance | undefined> = ref<InputInstance>()
const scrollbar: Ref<ScrollbarInstance | undefined> = ref<ScrollbarInstance>()
const show: Ref<boolean> = ref<boolean>(false)
const search: Ref<string> = ref<string>('')
const activeIndex: Ref<number> = ref<number>(-1)
const keyword: ComputedRef<string> = computed<string>((): string => search.value.trim())
const openedPaths: ComputedRef<Set<string>> = computed<Set<string>>((): Set<string> => new Set<string>(tabs.visitedViews.map((view: View): string => view.path)))
const searchPool: ComputedRef<SearchItem[]> = computed<SearchItem[]>((): SearchItem[] => generateRoutes(permissions.defaultRoutes))
const fuse: ComputedRef<Fuse<SearchItem>> = computed<Fuse<SearchItem>>((): Fuse<SearchItem> => new Fuse(searchPool.value, {
  threshold: .2, ignoreLocation: true,
  keys: [{name: 'title', weight: .75}, {name: 'subtitle', weight: .25}]
}))

const options: ComputedRef<SearchItem[]> = computed<SearchItem[]>((): SearchItem[] => {
  if (!keyword.value) return searchPool.value
  const term: string = keyword.value.toLowerCase()
  const exact: SearchItem[] = searchPool.value.filter((item: SearchItem): boolean => item.path.toLowerCase().includes(term))
  const matches: SearchItem[] = fuse.value.search(keyword.value).map((result: FuseResult<SearchItem>): SearchItem => result.item)
  return [...new Set<SearchItem>([...exact, ...matches])]
})

// 从有权限的菜单生成入口。父级与路径保留在副标题中，优先展示可打开的页面名。
/**
 * 递归收集可见菜单，生成带完整路径及祖先标题的搜索项。
 *
 * @param routes - 当前层路由
 * @param base - 上级基础路径
 * @param ancestors - 沿途菜单标题
 * @returns 可供检索和跳转的菜单项
 */
function generateRoutes(routes: AppRoute[], base: string = '', ancestors: string[] = []): SearchItem[] {
  const items: SearchItem[] = []
  for (const r of routes) {
    if (r.hidden || r.path == null) continue
    const path: string = isExternal(r.path) ? r.path : getNormalPath(base + '/' + r.path)
    const title: string | undefined = r.meta?.title
    if (title && r.redirect !== 'noRedirect') {
      const icon: string | undefined = r.meta?.icon
      const item: SearchItem = {
        path, title, icon: icon && icon !== '#' ? icon : 'dashboard',
        subtitle: ancestors.length ? ancestors.join(' / ') + ' · ' + path : path
      }
      if (r.query && !isExternal(path)) {
        try {
          item.query = JSON.parse(r.query)
        } catch {
          continue
        }
      }
      items.push(item)
    }
    if (r.children) items.push(...generateRoutes(r.children, path, title ? [...ancestors, title] : ancestors))
  }
  return items
}

watch([show, options], (): void => {
  if (!show.value) return
  activeIndex.value = keyword.value && options.value.length ? 0 : -1
  scrollbar.value?.setScrollTop(0)
}, {flush: 'post'})

/** 显示菜单搜索弹窗。 */
function open(): void {
  show.value = true
}

/** 等待弹窗完成自动聚焦后将焦点移至搜索框。 */
function focusSearch(): void {
  // Element Plus 在 open-auto-focus 之后的微任务中聚焦弹窗容器。
  requestAnimationFrame((): void => {
    if (show.value) searchInput.value?.focus()
  })
}

/** 清空菜单关键词并重新聚焦输入框。 */
function resetSearch(): void {
  search.value = ''
  focusSearch()
}

/** 重置搜索内容和活动项，必要时将焦点交还触发按钮。 */
function onClosed(): void {
  search.value = ''
  activeIndex.value = -1
  if (document.activeElement === document.body) trigger.value?.focus({preventScroll: true})
}

/**
 * 关闭搜索框并按菜单类型打开外部链接或内部路由。
 *
 * @param item - 选中的搜索结果
 */
function choose(item: SearchItem): void {
  show.value = false
  if (isExternal(item.path)) window.open(item.path, '_blank', 'noopener')
  else router.push({path: item.path, query: item.query})
}

/**
 * 仅在鼠标移入时切换活动搜索结果。
 *
 * @param index - 目标结果下标
 * @param event - 指针进入事件
 */
function activatePointer(index: number, event: PointerEvent): void {
  if (event.pointerType === 'mouse') activeIndex.value = index
}

/**
 * 处理结果列表的键盘导航和选择，避免输入法确认触发跳转。
 *
 * @param event - 搜索输入框的键盘事件
 */
function onInputKey(event: Event): void {
  if (!(event instanceof KeyboardEvent)) return
  // 中文输入法的确认键只上屏，不跳转页面。
  if (event.isComposing || event.keyCode === 229 || event.defaultPrevented) return
  const count: number = options.value.length
  if (!count) return
  if (event.key === 'Enter') {
    event.preventDefault()
    const item: SearchItem = options.value[activeIndex.value]
    if (item && !event.repeat) choose(item)
  } else if (event.key === 'ArrowUp' || event.key === 'ArrowDown') {
    event.preventDefault()
    const down: boolean = event.key === 'ArrowDown'
    activeIndex.value = activeIndex.value < 0 ? (down ? 0 : count - 1)
      : (activeIndex.value + (down ? 1 : -1) + count) % count
    nextTick((): void => document.getElementById(listId + '-' + activeIndex.value)?.scrollIntoView({block: 'nearest'}))
  }
}

const isMac: boolean = /Mac/.test(navigator.platform)
const shortcutLabel: "⌘ K" | "Ctrl K" = isMac ? '⌘ K' : 'Ctrl K'

/**
 * 识别当前平台的菜单搜索快捷键并跳过输入法事件。
 *
 * @param event - 页面键盘事件
 */
function handleShortcut(event: KeyboardEvent): void {
  if (event.defaultPrevented || event.isComposing || event.altKey || event.shiftKey ||
      event.key.toLowerCase() !== 'k' || !(isMac ? event.metaKey : event.ctrlKey)) return
  if (!show.value && Array.from(document.querySelectorAll('[aria-modal="true"]')).some((el: Element): number => el.getClientRects().length)) return
  event.preventDefault()
  if (event.repeat) return
  if (show.value) searchInput.value?.select()
  else open()
}

onMounted((): void => window.addEventListener('keydown', handleShortcut))
onBeforeUnmount((): void => window.removeEventListener('keydown', handleShortcut))
</script>

<style lang="scss" scoped>
@use '../../../../shared/platinum';

:global(.el-dialog.menu-search-dialog .el-dialog__header) {
  display: none;
}

:global(.el-dialog.menu-search-dialog:not(.is-fullscreen)) {
  --el-dialog-width: min(94vw, 38rem);
  max-block-size: 94dvh;
  // 结果多少只改变底边位置，连续输入时搜索框保持不动。
  margin-block-start: clamp(3dvh, 28dvh - 4.5rem, 17dvh);
}

.search-trigger {
  display: inline-flex;
  align-items: center;
  gap: var(--admin-space-2);
  min-height: var(--admin-control-height);
  padding-inline: .75rem .375rem;
  border: 1px solid transparent;
  border-radius: var(--admin-radius);
  min-width: clamp(9.25rem, 13vw, 13rem);
  @include platinum.dew-field;
  color: var(--admin-muted);
  font: inherit;
  font-size: .8125rem;
  cursor: pointer;

  .svg-icon { color: var(--btn-blue); font-size: 1rem; }

  &:hover { @include platinum.liquid-hover(var(--admin-radius)); }
  &:focus-visible { @include platinum.dew-focus; }
  &:is(:hover, :focus-visible) { color: var(--admin-fg); }

  kbd { margin-inline-start: auto; }
}

kbd {
  display: inline-grid;
  place-items: center;
  min-width: 1.25rem;
  padding: 0 .3rem;
  border: 1px solid var(--admin-control-edge);
  border-radius: .35rem;
  background: var(--admin-control-fill);
  font: inherit;
  font-size: .75rem;
  line-height: 1.55;
}

.search-heading {
  display: flex;
  gap: .5rem;
  align-items: center;
}

.search-field :deep(.el-input__wrapper) {
  min-height: 2.875rem;
  border-radius: .875rem;
  font-size: var(--admin-font-md);
  .el-input__prefix { color: var(--btn-blue); }
}

.close-search, .empty-state button {
  display: inline-grid;
  place-items: center;
  border: none;
  border-radius: var(--admin-radius);
  color: var(--admin-muted);
  font: inherit;
  background: transparent;
  cursor: pointer;
  min-height: 2.25rem;
  min-width: 2.25rem;
  &:hover { @include platinum.liquid-hover; }
  &:is(:hover, :focus-visible) { color: var(--admin-fg); }
}

.close-search {
  flex: none;
  font-size: 1.125rem;
}

.result-wrap, .empty-state {
  margin-block: .75rem;
}

.result-wrap {
  :deep(.el-scrollbar__view) {
    display: grid;
    grid-template-columns: minmax(0, 1fr);
    gap: .15rem;
  }
}

.search-item {
  display: flex;
  align-items: center;
  gap: .75rem;
  min-height: 3.625rem;
  padding: .5rem .75rem;
  border-radius: .75rem;
  color: var(--admin-fg);
  cursor: pointer;
  transition: background-color .15s, box-shadow .15s;

  > .svg-icon, > .el-icon { flex: none; }

  .menu-icon {
    width: 2.25rem;
    height: 2.25rem;
    padding: .5rem;
    border-radius: 30%;
    background: color-mix(in srgb, currentColor 10%, var(--glass-panel));
    box-shadow: var(--glass-rim);
  }

  .search-info {
    flex: 1;
    min-width: 0;
  }

  .menu-title, .menu-path {
    line-height: 1.35rem;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  .menu-title { font-weight: 600; }

  .menu-path {
    color: var(--admin-muted);
    font-size: .75rem;
  }

  .open-state {
    --tag-tone: var(--btn-gray);
    flex: none;
    padding-inline: .375rem;
    line-height: 1.5;
    @include platinum.tag;
  }

  .highlight { color: var(--btn-blue); font-weight: 600; }

  &.is-active {
    @include platinum.liquid-selection;
    @include platinum.liquid-card;
    .highlight { text-decoration: underline; text-underline-offset: .2em; }
  }
}

.empty-state {
  min-height: min(26dvh, 12rem);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: .55rem;
  color: var(--admin-muted);

  .el-icon { font-size: 2rem; }
  button { padding-inline: .8rem; color: var(--btn-blue); }
}

.search-footer {
  display: flex;
  align-items: center;
  gap: .75rem;
  padding: .75rem .25rem 0;
  border-top: 1px solid var(--glass-line);
  color: var(--admin-muted);
  font-size: .75rem;
  font-variant-numeric: tabular-nums;

  [role=status] { margin-right: auto; }
  .shortcut-item { display: flex; align-items: center; gap: .25rem; }
}

@media (max-width: 768px) {
  .close-search, .empty-state button { min-height: 44px; min-width: 44px; }
  .search-item { padding-inline: .5rem; gap: .5rem; }
}

@media (max-width: 480px), (max-height: 420px) {
  .search-footer .shortcut-item { display: none; }
}
</style>
