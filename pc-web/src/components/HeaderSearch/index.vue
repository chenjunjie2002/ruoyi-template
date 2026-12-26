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
          <el-icon>
            <Close/>
          </el-icon>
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
                <span v-for="(part, i) in textParts(item.title, keyword)" :key="i" :class="{highlight: i % 2}">{{
                    part
                  }}</span>
              </div>
              <div class="menu-path" :title="item.path">
                <span v-for="(part, i) in textParts(item.subtitle, keyword)" :key="i"
                      :class="{highlight: i % 2}">{{ part }}</span>
              </div>
            </div>
            <span v-if="item.path === route.path" class="open-state">当前页</span>
            <span v-else-if="openedPaths.has(item.path)" class="open-state">已打开</span>
            <el-icon v-if="isExternal(item.path)" aria-label="在新窗口打开">
              <TopRight/>
            </el-icon>
            <svg-icon v-else-if="index === activeIndex" icon-class="enter"/>
          </div>
        </el-scrollbar>
      </div>

      <div v-if="!options.length" class="empty-state">
        <el-icon aria-hidden="true">
          <Search/>
        </el-icon>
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
import Fuse from 'fuse.js'
import type {InputInstance, ScrollbarInstance} from 'element-plus'
import type {LocationQueryRaw} from 'vue-router'
import type {RouterVo} from '@/types/api/menu'
import {getNormalPath} from '@/utils/ruoyi'
import {isExternal} from '@/utils/validate'
import usePermissionStore from '@/store/modules/permission'
import useTagsViewStore from '@/store/modules/tagsView'

interface SearchItem {
  path: string
  title: string
  subtitle: string
  icon: string
  query?: LocationQueryRaw
}

const route = useRoute()
const router = useRouter()
const permissions = usePermissionStore()
const tabs = useTagsViewStore()
const listId = useId()
const trigger = ref<HTMLButtonElement>()
const searchInput = ref<InputInstance>()
const scrollbar = ref<ScrollbarInstance>()
const show = ref(false)
const search = ref('')
const activeIndex = ref(-1)
const keyword = computed(() => search.value.trim())
const openedPaths = computed(() => new Set(tabs.visitedViews.map(view => view.path)))
const searchPool = computed(() => generateRoutes(permissions.defaultRoutes))
const fuse = computed(() => new Fuse(searchPool.value, {
  threshold: .2, ignoreLocation: true,
  keys: [{name: 'title', weight: .75}, {name: 'subtitle', weight: .25}]
}))

const options = computed(() => {
  if (!keyword.value) return searchPool.value
  const term = keyword.value.toLowerCase()
  const exact = searchPool.value.filter(item => item.path.toLowerCase().includes(term))
  const matches = fuse.value.search(keyword.value).map(result => result.item)
  return [...new Set([...exact, ...matches])]
})

// 从有权限的菜单生成入口。父级与路径保留在副标题中，优先展示可打开的页面名。
function generateRoutes(routes: RouterVo[], base = '', ancestors: string[] = []): SearchItem[] {
  const items: SearchItem[] = []
  for (const r of routes) {
    if (r.hidden || r.path == null) continue
    const path = isExternal(r.path) ? r.path : getNormalPath(base + '/' + r.path)
    const title = r.meta?.title
    if (title && r.redirect !== 'noRedirect') {
      const icon = r.meta?.icon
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

watch([show, options], () => {
  if (!show.value) return
  activeIndex.value = keyword.value && options.value.length ? 0 : -1
  scrollbar.value?.setScrollTop(0)
}, {flush: 'post'})

function open() {
  show.value = true
}

function focusSearch() {
  // Element Plus 在 open-auto-focus 之后的微任务中聚焦弹窗容器。
  requestAnimationFrame(() => {
    if (show.value) searchInput.value?.focus()
  })
}

function resetSearch() {
  search.value = ''
  focusSearch()
}

function onClosed() {
  search.value = ''
  activeIndex.value = -1
  if (document.activeElement === document.body) trigger.value?.focus({preventScroll: true})
}

function choose(item: SearchItem) {
  show.value = false
  if (isExternal(item.path)) window.open(item.path, '_blank', 'noopener')
  else router.push({path: item.path, query: item.query})
}

function activatePointer(index: number, event: PointerEvent) {
  if (event.pointerType === 'mouse') activeIndex.value = index
}

function onInputKey(event: Event) {
  if (!(event instanceof KeyboardEvent)) return
  // 中文输入法的确认键只上屏，不跳转页面。
  if (event.isComposing || event.keyCode === 229 || event.defaultPrevented) return
  const count = options.value.length
  if (!count) return
  if (event.key === 'Enter') {
    event.preventDefault()
    const item = options.value[activeIndex.value]
    if (item && !event.repeat) choose(item)
  } else if (event.key === 'ArrowUp' || event.key === 'ArrowDown') {
    event.preventDefault()
    const down = event.key === 'ArrowDown'
    activeIndex.value = activeIndex.value < 0 ? (down ? 0 : count - 1)
        : (activeIndex.value + (down ? 1 : -1) + count) % count
    nextTick(() => document.getElementById(listId + '-' + activeIndex.value)?.scrollIntoView({block: 'nearest'}))
  }
}

const isMac = /Mac/.test(navigator.platform)
const shortcutLabel = isMac ? '⌘ K' : 'Ctrl K'

function handleShortcut(event: KeyboardEvent) {
  if (event.defaultPrevented || event.isComposing || event.altKey || event.shiftKey ||
      event.key.toLowerCase() !== 'k' || !(isMac ? event.metaKey : event.ctrlKey)) return
  if (!show.value && Array.from(document.querySelectorAll('[aria-modal="true"]')).some(el => el.getClientRects().length)) return
  event.preventDefault()
  if (event.repeat) return
  if (show.value) searchInput.value?.select()
  else open()
}

onMounted(() => window.addEventListener('keydown', handleShortcut))
onBeforeUnmount(() => window.removeEventListener('keydown', handleShortcut))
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
  border: 1px solid var(--admin-control-edge);
  border-radius: var(--admin-radius);
  min-width: clamp(9.25rem, 13vw, 13rem);
  background: var(--admin-field);
  box-shadow: var(--glass-rim);
  color: var(--admin-muted);
  font: inherit;
  font-size: .8125rem;
  cursor: pointer;

  .svg-icon {
    color: var(--btn-blue);
    font-size: 1rem;
  }

  &:hover, &:focus-visible {
    background: var(--admin-control-hover);
    color: var(--admin-fg);
  }

  kbd {
    margin-inline-start: auto;
  }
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

  .el-input__prefix {
    color: var(--btn-blue);
  }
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

  &:hover, &:focus-visible {
    background: var(--admin-control-hover);
    color: var(--admin-fg);
  }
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

  > .svg-icon, > .el-icon {
    flex: none;
  }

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

  .menu-title {
    font-weight: 600;
  }

  .menu-path, .open-state {
    color: var(--admin-muted);
    font-size: .75rem;
  }

  .highlight {
    color: var(--btn-blue);
    font-weight: 600;
  }

  &.is-active {
    @include platinum.liquid-selection;

    .menu-icon {
      color: var(--admin-fg);
      background: var(--admin-surface);
    }

    .highlight, .menu-path, .open-state {
      color: inherit;
    }

    .highlight {
      text-decoration: underline;
      text-underline-offset: .2em;
    }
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

  .el-icon {
    font-size: 2rem;
  }

  button {
    padding-inline: .8rem;
    color: var(--btn-blue);
  }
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

  [role=status] {
    margin-right: auto;
  }

  .shortcut-item {
    display: flex;
    align-items: center;
    gap: .25rem;
  }
}

@media (max-width: 768px) {
  .close-search, .empty-state button {
    min-height: 44px;
    min-width: 44px;
  }
  .search-item {
    padding-inline: .5rem;
    gap: .5rem;
  }
}

@media (max-width: 480px), (max-height: 420px) {
  .search-footer .shortcut-item {
    display: none;
  }
}
</style>
