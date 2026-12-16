<template>
  <div class="header-search">
    <button type="button" class="search-trigger" aria-label="菜单搜索" @click.stop="click">
      <svg-icon icon-class="search"/>
      <span>搜索</span>
      <kbd>{{ shortcutLabel }}</kbd>
    </button>
    <el-dialog
        v-model="show"
        aria-label="菜单搜索"
        class="menu-search-dialog"
        @close="close"
        @opened="onDialogOpened"
        :show-close="false"
        append-to-body
    >
      <el-input
          class="search-field"
          v-model="search"
          ref="headerSearchSelectRef"
          size="large"
          @input="querySearch"
          prefix-icon="Search"
          placeholder="菜单搜索，支持标题、URL模糊查询"
          clearable
          @keyup.enter="selectActiveResult"
          @keydown.up.prevent="navigateResult('up')"
          @keydown.down.prevent="navigateResult('down')"
      >
      </el-input>

      <div class="result-count" v-if="search && options.length > 0">
        找到 <strong>{{ options.length }}</strong> 个结果
      </div>

      <div ref="resultWrap" class="result-wrap">
        <el-scrollbar>

          <template v-if="options.length > 0">
            <div
                class="search-item"
                role="button"
                tabindex="0"
                v-for="(item, index) in options"
                :key="item.path"
                :class="{ 'is-active': index === activeIndex }"
                @click="change(item)"
                @keydown.enter.prevent="change(item)"
                @keydown.space.prevent="change(item)"
                @mouseenter="activeIndex = index"
                @mouseleave="activeIndex = -1"
            >
              <div class="left">
                <svg-icon class="menu-icon" :icon-class="item.icon"/>
              </div>
              <div class="search-info">
                <div class="menu-title" v-html="highlightText(item.title.join(' / '))"></div>
                <div class="menu-path" v-html="highlightText(item.path)"></div>
              </div>
              <svg-icon icon-class="enter" v-show="index === activeIndex"/>
            </div>
          </template>

          <div class="empty-state" v-else-if="search && options.length === 0">
            <el-icon class="empty-icon">
              <Search/>
            </el-icon>
            <p class="empty-text">未找到 "<strong>{{ search }}</strong>" 相关菜单</p>
            <p class="empty-tip">试试其他关键词或路径</p>
          </div>

        </el-scrollbar>
      </div>

      <div class="search-footer">
        <span class="shortcut-item">
          <kbd>↑</kbd><kbd>↓</kbd> 切换
        </span>
        <span class="shortcut-item">
          <kbd>↵</kbd> 选择
        </span>
        <span class="shortcut-item">
          <kbd>Esc</kbd> 关闭
        </span>
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import Fuse from 'fuse.js'
import {getNormalPath} from '@/utils/ruoyi'
import {isHttp} from '@/utils/validate'
import usePermissionStore from '@/store/modules/permission'

interface SearchItem {
  path: string
  title: string[]
  icon: string
  query?: string
}

const search = ref<string>('')
const options = ref<SearchItem[]>([])
const searchPool = ref<SearchItem[]>([])
const activeIndex = ref<number>(-1)
const resultWrap = ref<HTMLElement>()
const show = ref<boolean>(false)
const fuse = ref<Fuse<SearchItem> | undefined>(undefined)
const headerSearchSelectRef = ref<any>(null)
const router = useRouter()
const routes = computed(() => usePermissionStore().defaultRoutes)

function click(): void {
  show.value = !show.value
  if (show.value) {
    options.value = searchPool.value
  }
}

function onDialogOpened(): void {
  nextTick(() => {
    headerSearchSelectRef.value && headerSearchSelectRef.value.focus()
  })
}

function close(): void {
  headerSearchSelectRef.value && headerSearchSelectRef.value.blur()
  search.value = ''
  options.value = searchPool.value
  show.value = false
  activeIndex.value = -1
}

function change(val: SearchItem): void {
  const p = val.path
  const query = val.query
  if (isHttp(p)) {
    // http(s):// 路径新窗口打开
    const pindex = p.indexOf("http")
    window.open(p.substr(pindex, p.length), "_blank")
  } else {
    if (query) {
      router.push({path: p, query: JSON.parse(query)})
    } else {
      router.push(p)
    }
  }
  search.value = ''
  options.value = searchPool.value
  nextTick(() => {
    show.value = false
  })
}

function initFuse(list: SearchItem[]): void {
  fuse.value = new Fuse(list, {
    shouldSort: true,
    threshold: 0.2,
    minMatchCharLength: 1,
    keys: ['title', 'path']
  })
}

function generateRoutes(routes: any, basePath = '', prefixTitle: string[] = []): SearchItem[] {
  let res: SearchItem[] = []
  for (const r of routes) {
    if (r.hidden) {
      continue
    }
    const p = r.path.length > 0 && r.path[0] === '/' ? r.path : '/' + r.path
    const data: SearchItem = {
      path: !isHttp(r.path) ? getNormalPath(basePath + p) : r.path,
      title: [...prefixTitle],
      icon: ''
    }
    if (r.meta && r.meta.title) {
      data.title = [...data.title, r.meta.title as string]
      data.icon = (r.meta.icon as string) || ''
      if (r.redirect !== "noRedirect") {
        res.push(data)
      }
    }
    if (r.query) {
      data.query = r.query
    }
    if (r.children) {
      const tempRoutes = generateRoutes(r.children, data.path, data.title)
      if (tempRoutes.length >= 1) {
        res = [...res, ...tempRoutes]
      }
    }
  }
  return res
}

function querySearch(query: string): void {
  activeIndex.value = -1
  if (query !== '') {
    const q = query.toLowerCase()
    const pathMatches = searchPool.value.filter((item: SearchItem) =>
        item.path.toLowerCase().includes(q)
    )
    const fuseMatches = (fuse.value?.search(query) ?? []).map((item: any) => item.item as SearchItem)
    const merged: SearchItem[] = [...pathMatches]
    fuseMatches.forEach((item: SearchItem) => {
      if (!merged.find((m: SearchItem) => m.path === item.path)) {
        merged.push(item)
      }
    })
    options.value = merged
  } else {
    options.value = searchPool.value
  }
}

function navigateResult(direction: 'up' | 'down'): void {
  if (direction === "up") {
    activeIndex.value = activeIndex.value <= 0 ? options.value.length - 1 : activeIndex.value - 1
  } else if (direction === "down") {
    activeIndex.value = activeIndex.value >= options.value.length - 1 ? 0 : activeIndex.value + 1
  }
  nextTick(() => resultWrap.value?.querySelector('.search-item.is-active')?.scrollIntoView({block: 'nearest'}))
}

function selectActiveResult(): void {
  if (options.value.length > 0 && activeIndex.value >= 0) {
    change(options.value[activeIndex.value])
  }
}

function highlightText(text: string): string {
  if (!text) return ''
  if (!search.value) return text
  const keyword = escapeRegExp(search.value)
  const reg = new RegExp(`(${keyword})`, 'gi')
  return text.replace(reg, '<span class="highlight">$1</span>')
}

function escapeRegExp(str: string): string {
  return str.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
}

onMounted(() => {
  searchPool.value = generateRoutes(routes.value)
})

watch(searchPool, (list: SearchItem[]) => {
  initFuse(list)
})
const isMac = /Mac/.test(navigator.platform)
const shortcutLabel = isMac ? '⌘ K' : 'Ctrl K'

function handleShortcut(event: KeyboardEvent) {
  if (event.key.toLowerCase() !== 'k' || !(isMac ? event.metaKey : event.ctrlKey)) return
  event.preventDefault()
  if (!show.value) click()
}

onMounted(() => window.addEventListener('keydown', handleShortcut))
onBeforeUnmount(() => window.removeEventListener('keydown', handleShortcut))

</script>

<style lang='scss' scoped>
:global(.el-dialog.menu-search-dialog .el-dialog__header) {
  display: none;
}

:global(.el-dialog.menu-search-dialog:not(.is-fullscreen)) {
  --el-dialog-width: min(94vw, 38rem);
}

.search-field :deep(.el-input__wrapper) {
  min-height: 2.875rem;
  border-radius: .875rem;
  font-size: var(--admin-font-md);
  .el-input__prefix { color: var(--mac-blue); }
}

:deep(.highlight) {
  color: var(--mac-blue);
  font-weight: 600;
}

:deep(.is-active .highlight) {
  color: var(--mac-blue);
  font-weight: 650;
}

.search-trigger {
  display: inline-flex;
  align-items: center;
  gap: var(--admin-space-2);
  min-height: var(--admin-control-height);
  padding-inline: var(--admin-space-2);
  border: 1px solid var(--admin-control-edge);
  border-radius: var(--admin-radius);
  min-width: clamp(7rem, 12vw, 12rem);
  background: var(--admin-field);
  color: var(--admin-muted);
  font-family: inherit;
  font-size: .8125rem;
  cursor: pointer;

  &:hover {
    background: var(--admin-control-hover);
    color: var(--admin-fg);
  }

  kbd {
    margin-inline-start: auto;
    padding: 2px var(--admin-space-1);
    border: 1px solid var(--admin-border);
    border-radius: var(--el-border-radius-small);
    background: var(--admin-control-fill);
    font: inherit;
    font-size: .75rem;
  }
}

.result-count {
  padding: 6px 16px 0;
  font-size: 12px;
  color: var(--admin-muted);

  strong {
    color: var(--el-color-primary);
    font-weight: 600;
  }
}

.result-wrap {
  height: min(44dvh, 21rem);
  margin: .5rem 0;

  .search-item {
    display: flex;
    min-height: 3.5rem;
    align-items: center;
    gap: .75rem;
    padding: .375rem .75rem;
    border-radius: .75rem;
    transition: background-color .15s, box-shadow .15s;

    .left {
      flex: none;
      display: grid;
      place-items: center;

      .menu-icon {
        width: 2.125rem;
        height: 2.125rem;
        padding: .5rem;
        border-radius: 28%;
        color: white;
        background: linear-gradient(150deg, color-mix(in srgb, var(--icon-tint) 67%, white), var(--icon-tint) 80%);
        box-shadow: inset 0 1px #ffffff9e, 0 2px 5px color-mix(in srgb, var(--icon-tint) 22%, transparent);
      }
    }

    .search-info {
      min-width: 0;
      display: flex;
      flex-direction: column;
      justify-content: flex-start;
      flex: 1;
      overflow: hidden;

      .menu-title,
      .menu-path {
        line-height: 1.35rem;
        white-space: nowrap;
        overflow: hidden;
        text-overflow: ellipsis;
      }

      .menu-title { font-weight: 550; }

      .menu-path {
        color: var(--admin-muted);
        font-size: .75rem;
      }
    }
  }

  .search-item:hover,
  .search-item:focus-visible,
  .search-item.is-active {
    cursor: pointer;
    background: var(--mac-menu-active);
    color: var(--mac-menu-text);
    box-shadow: inset 0 0 0 1px var(--mac-menu-edge), 0 2px 5px #18519314;
  }

  .empty-state {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    height: 100%;

    .empty-icon {
      font-size: 42px;
      color: var(--admin-muted);
      margin-bottom: 14px;
    }

    .empty-text {
      font-size: 14px;
      overflow-wrap: anywhere;
      color: var(--admin-muted);
      margin: 0 0 6px;

      strong {
        color: var(--admin-fg);
      }
    }

    .empty-tip {
      font-size: 12px;
      color: var(--admin-muted);
      margin: 0;
    }
  }
}

.search-footer {
  display: flex;
  align-items: center;
  gap: var(--admin-space-3);
  flex-wrap: wrap;
  padding: .75rem .25rem 0;
  border-top: 1px solid var(--admin-border);
  color: var(--admin-muted);
  font-size: 12px;

  .shortcut-item {
    display: flex;
    align-items: center;
    gap: 5px;
  }

  kbd {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-width: 20px;
    height: 20px;
    padding: 0 5px;
    border: 1px solid var(--admin-border);
    border-radius: var(--el-border-radius-small);
    background: var(--admin-control-fill);
    color: var(--admin-fg);
    font-size: 11px;
    font-family: inherit;
    line-height: 1;
    box-shadow: var(--admin-control-shadow);
  }
}
</style>