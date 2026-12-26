<template>
  <div ref="container" id="tags-view-container" class="tags-view-container" role="navigation" aria-label="已打开的页面"
       :class="{ 'tags-view-container--chrome': tagsViewStyle === 'chrome' }">
    <!-- 左切换箭头 -->
    <button type="button" class="tags-nav-btn tags-nav-btn--left" aria-label="向左切换" :disabled="!canScrollLeft"
            @click="scrollLeft">
      <el-icon>
        <arrow-left/>
      </el-icon>
    </button>

    <!-- 标签滚动区 -->
    <scroll-pane ref="scrollPaneRef" class="tags-view-wrapper" @scroll="handleScroll" @resize="handleResize">
      <div v-for="tag in visitedViews" :key="tag.path" :data-path="tag.path"
           :class="{ 'active': isActive(tag), 'has-icon': tagsIcon }" class="tags-view-item"
           @auxclick.middle.prevent="!isAffix(tag) && closeSelectedTag(tag)"
           @contextmenu.prevent="openMenu(tag, $event)">
        <router-link class="tag-link" :to="{ path: tag.path, query: tag.query }"
                     :aria-current="isActive(tag) ? 'page' : undefined"
                     :aria-keyshortcuts="!isAffix(tag) ? 'Delete' : undefined"
                     @keydown="onTagKey(tag, $event)">
          <svg-icon v-if="tagsIcon && tag.meta?.icon && tag.meta.icon !== '#'" class="nav-symbol"
                    :icon-class="tag.meta.icon"/>
          {{ tag.title }}
        </router-link>
        <button v-if="!isAffix(tag)" type="button" class="tags-close-btn" :aria-label="'关闭' + tag.title"
                :title="'关闭' + tag.title" @click="closeSelectedTag(tag, $event.detail === 0)">
          <close class="el-icon-close"/>
        </button>
      </div>
    </scroll-pane>

    <!-- 右切换箭头 -->
    <button type="button" class="tags-nav-btn tags-nav-btn--right" aria-label="向右切换" :disabled="!canScrollRight"
            @click="scrollRight">
      <el-icon>
        <arrow-right/>
      </el-icon>
    </button>

    <!-- 下拉操作菜单 -->
    <el-dropdown class="tags-action-dropdown" trigger="click" placement="bottom-end" @command="handleDropdownCommand">
      <button type="button" class="tags-action-btn" aria-label="页签操作">
        <el-icon>
          <Menu/>
        </el-icon>
      </button>
      <template #dropdown>
        <el-dropdown-menu class="tags-dropdown-menu">
          <el-dropdown-item v-if="!isAffix(selectedDropdownTag)" command="close">
            <close style="width: 1em; height: 1em;"/>
            关闭当前
          </el-dropdown-item>
          <el-dropdown-item command="closeOthers">
            <circle-close style="width: 1em; height: 1em;"/>
            关闭其他
          </el-dropdown-item>
          <el-dropdown-item command="closeLeft" :disabled="isFirstView(selectedDropdownTag)">
            <back style="width: 1em; height: 1em;"/>
            关闭左侧
          </el-dropdown-item>
          <el-dropdown-item command="closeRight" :disabled="isLastView(selectedDropdownTag)">
            <right style="width: 1em; height: 1em;"/>
            关闭右侧
          </el-dropdown-item>
          <el-dropdown-item command="closeAll">
            <circle-close style="width: 1em; height: 1em;"/>
            全部关闭
          </el-dropdown-item>
          <el-dropdown-item command="fullscreen" divided>
            <template v-if="!isFullscreen">
              <full-screen style="width: 1em; height: 1em;"/>
              全屏显示
            </template>
            <template v-else>
              <close style="width: 1em; height: 1em;"/>
              退出全屏
            </template>
          </el-dropdown-item>
        </el-dropdown-menu>
      </template>
    </el-dropdown>

    <!-- 刷新按钮 -->
    <button type="button" class="tags-action-btn" title="刷新页面" aria-label="刷新页面"
            @click="refreshSelectedTag(selectedDropdownTag)">
      <el-icon>
        <refresh-right/>
      </el-icon>
    </button>

    <!-- 右键上下文菜单 -->
    <teleport to="body">
      <ul ref="contextMenu" v-show="visible" class="contextmenu" role="menu" :aria-label="selectedTag.title"
          :style="{ left: left + 'px', top: top + 'px' }" @keydown="onMenuKey">
        <li role="menuitem" tabindex="-1" @click="refreshSelectedTag(selectedTag)">
          <refresh-right style="width: 1em; height: 1em;"/>
          刷新页面
        </li>
        <li role="menuitem" tabindex="-1" v-if="!isAffix(selectedTag)" @click="closeSelectedTag(selectedTag)">
          <close style="width: 1em; height: 1em;"/>
          关闭当前
        </li>
        <li role="menuitem" tabindex="-1" @click="closeOthersTags">
          <circle-close style="width: 1em; height: 1em;"/>
          关闭其他
        </li>
        <li role="menuitem" tabindex="-1" v-if="!isFirstView()" @click="closeLeftTags">
          <back style="width: 1em; height: 1em;"/>
          关闭左侧
        </li>
        <li role="menuitem" tabindex="-1" v-if="!isLastView()" @click="closeRightTags">
          <right style="width: 1em; height: 1em;"/>
          关闭右侧
        </li>
        <li role="menuitem" tabindex="-1" @click="closeAllTags(selectedTag)">
          <circle-close style="width: 1em; height: 1em;"/>
          全部关闭
        </li>
      </ul>
    </teleport>
  </div>
</template>

<script setup lang="ts">
import tab from '@/plugins/tab'
import ScrollPane from './ScrollPane.vue'
import {getNormalPath} from '@/utils/ruoyi'
import useTagsViewStore, {type View} from '@/store/modules/tagsView'
import useSettingsStore from '@/store/modules/settings'
import usePermissionStore from '@/store/modules/permission'

const visible = ref<boolean>(false)
const top = ref<number>(0)
const left = ref<number>(0)
const container = ref<HTMLElement>()
const contextMenu = ref<HTMLElement>()
let contextAnchor: HTMLElement | null
const selectedTag = ref<any>({})
const affixTags = ref<any[]>([])
const scrollPaneRef = ref<InstanceType<typeof ScrollPane>>()
const canScrollLeft = ref<boolean>(false)
const canScrollRight = ref<boolean>(false)
const isFullscreen = ref<boolean>(false)
const hiddenElements = ref<any>([])

const route = useRoute()
const router = useRouter()
const settingsStore = useSettingsStore()

const visitedViews = computed(() => useTagsViewStore().visitedViews)
const routes = computed(() => usePermissionStore().routes)
const tagsIcon = computed(() => useSettingsStore().tagsIcon)
const tagsViewPersist = computed(() => useSettingsStore().tagsViewPersist)
const tagsViewStyle = computed(() => useSettingsStore().tagsViewStyle)

// 下拉菜单针对当前激活的 tag
const selectedDropdownTag = computed(() => visitedViews.value.find(isActive) || route)

watch(route, () => {
  addTags()
  moveToCurrentTag()
})

watch(visible, (value: boolean) => {
  if (value) {
    document.body.addEventListener('click', closeMenu)
  } else {
    document.body.removeEventListener('click', closeMenu)
  }
})

onMounted(() => {
  initTags()
  addTags()
  window.addEventListener('keydown', handleKeyDown)
})

onBeforeUnmount(() => {
  document.body.removeEventListener('click', closeMenu)
  window.removeEventListener('keydown', handleKeyDown)
  if (isFullscreen.value) toggleFullscreen()
})

function handleResize() {
  closeMenu()
  updateArrowState()
  moveToCurrentTag()
}

function handleKeyDown(event: KeyboardEvent) {
  if (event.key !== 'Escape' || event.defaultPrevented || event.isComposing) return
  if (visible.value) {
    contextAnchor?.focus({preventScroll: true})
    closeMenu()
    return
  }
  if (isFullscreen.value && !Array.from(document.querySelectorAll('[aria-modal="true"]')).some(el => el.getClientRects().length)) {
    toggleFullscreen()
  }
}

// 方向键只移动焦点，回车沿用链接跳转，关闭仍经过页面离开守卫。
function onTagKey(tag: View, event: KeyboardEvent) {
  if (event.ctrlKey || event.metaKey || event.altKey || event.shiftKey || event.isComposing) return
  if (event.key === 'Delete' && !isAffix(tag)) {
    event.preventDefault()
    if (!event.repeat) closeSelectedTag(tag, true)
    return
  }
  const links = container.value?.querySelectorAll<HTMLAnchorElement>('.tag-link')
  if (!links?.length) return
  const index = visitedViews.value.indexOf(tag)
  moveFocus(links, index, event, 'ArrowLeft', 'ArrowRight')
}

function moveFocus(items: NodeListOf<HTMLElement>, index: number, event: KeyboardEvent, previous: string, next: string) {
  const count = items.length
  const target = {[previous]: index - 1, [next]: index + 1, Home: 0, End: count - 1}[event.key]
  if (target === undefined || !count) return
  event.preventDefault()
  items[(target + count) % count]?.focus()
}

function onMenuKey(event: KeyboardEvent) {
  const item = event.target
  if (!(item instanceof HTMLElement) || !contextMenu.value) return
  if (event.key === 'Enter' || event.key === ' ') {
    event.preventDefault()
    item.click()
  } else if (event.key === 'Tab') {
    contextAnchor?.focus({preventScroll: true})
    closeMenu()
  } else {
    const items = contextMenu.value.querySelectorAll<HTMLElement>('[role=menuitem]')
    moveFocus(items, Array.from(items).indexOf(item), event, 'ArrowUp', 'ArrowDown')
  }
}

function isActive(r: any): boolean {
  return r.path === route.path
}

function isAffix(tag: any): boolean {
  return tag && tag.meta && tag.meta.affix
}

function isFirstView(tag = selectedTag.value): boolean {
  return visitedViews.value.findIndex(item => item.path === tag.path) <= 1
}

function isLastView(tag = selectedTag.value): boolean {
  return tag.path === visitedViews.value.at(-1)?.path
}

function filterAffixTags(routes: any[], basePath = ''): any[] {
  const tags: any[] = []
  routes.forEach(route => {
    if (route.meta && route.meta.affix) {
      const tagPath = getNormalPath(basePath + '/' + route.path)
      tags.push({
        fullPath: tagPath,
        path: tagPath,
        name: route.name,
        meta: {...route.meta}
      })
    }
    if (route.children) {
      const tempTags = filterAffixTags(route.children, route.path)
      if (tempTags.length >= 1) {
        tags.push(...tempTags)
      }
    }
  })
  return tags
}

function initTags(): void {
  if (tagsViewPersist.value) {
    useTagsViewStore().loadPersistedViews()
  }
  const res = filterAffixTags(routes.value)
  affixTags.value = res
  for (const tag of res) {
    if (tag.name) {
      useTagsViewStore().addAffixView(tag)
    }
  }
}

function addTags(): void {
  const {name} = route
  if (name) {
    useTagsViewStore().addView(route)
  }
}

function moveToCurrentTag(): void {
  nextTick(() => {
    for (const r of visitedViews.value) {
      if (r.path === route.path) {
        scrollPaneRef.value?.moveToTarget(r)
        if (r.fullPath !== route.fullPath) {
          useTagsViewStore().updateVisitedView(route)
        }
      }
    }
  })
}

function scrollLeft(): void {
  if (!canScrollLeft.value) return
  scrollPaneRef.value?.scrollToStart()
}

function scrollRight(): void {
  if (!canScrollRight.value) return
  scrollPaneRef.value?.scrollToEnd()
}

function updateArrowState(): void {
  nextTick(() => {
    if (scrollPaneRef.value) {
      const state = scrollPaneRef.value.getScrollState()
      canScrollLeft.value = state.canLeft
      canScrollRight.value = state.canRight
    }
  })
}

function toggleFullscreen() {
  const mainContainer = document.querySelector('.main-container') as HTMLElement | null
  const navbar = document.querySelector('.navbar') as HTMLElement | null
  const sidebar = document.querySelector('.sidebar-container') as HTMLElement | null
  if (!mainContainer) return

  if (!isFullscreen.value) {
    mainContainer.classList.add('fullscreen-mode')
    document.body.style.overflow = 'hidden'
    const elementsToHide = [{el: navbar, originalDisplay: navbar?.style.display || ''}, {
      el: sidebar,
      originalDisplay: sidebar?.style.display || ''
    }]
    elementsToHide.forEach(item => {
      if (item.el && item.el.style.display !== 'none') {
        item.originalDisplay = item.el.style.display
        item.el.style.display = 'none'
        hiddenElements.value.push(item)
      }
    })
    isFullscreen.value = true
  } else {
    mainContainer.classList.remove('fullscreen-mode')
    document.body.style.overflow = ''
    hiddenElements.value.forEach((item: any) => {
      if (item.el) {
        item.el.style.display = item.originalDisplay
      }
    })
    hiddenElements.value = []
    const tagsBtn = document.querySelector('.tags-action-btn') as HTMLElement | null
    tagsBtn?.blur()
    isFullscreen.value = false
  }
}

function handleDropdownCommand(command: string): void {
  const tag = selectedDropdownTag.value
  selectedTag.value = tag
  switch (command) {
    case 'refresh':
      refreshSelectedTag(tag);
      break
    case 'fullscreen':
      toggleFullscreen();
      break
    case 'close':
      closeSelectedTag(tag);
      break
    case 'closeOthers':
      closeOthersTags();
      break
    case 'closeLeft':
      closeLeftTags();
      break
    case 'closeRight':
      closeRightTags();
      break
    case 'closeAll':
      closeAllTags(tag);
      break
  }
}

function refreshSelectedTag(view: any): void {
  tab.refreshPage(view)
  if (route.meta.link) {
    useTagsViewStore().delIframeView(route)
  }
}

async function closeSelectedTag(view: View, restoreFocus = false) {
  await tab.closePage(view)
  if (!restoreFocus || visitedViews.value.some(item => item.path === view.path)) return
  await nextTick()
  container.value?.querySelector<HTMLElement>('.active .tag-link')?.focus()
}

async function closeRange(right: boolean) {
  const tags: View[] = useTagsViewStore().visitedViews
  const index = tags.findIndex(tag => tag.path === selectedTag.value.path)
  if (index < 0) return
  const remaining = tags.filter((tag, i) => tag.meta?.affix || (right ? i <= index : i >= index))
  if (!remaining.some(tag => tag.path === route.path) && await router.push(remaining[remaining.length - 1].fullPath)) return
  if (right) tab.closeRightPage(selectedTag.value)
  else tab.closeLeftPage(selectedTag.value)
}

function closeRightTags() {
  return closeRange(true)
}

function closeLeftTags() {
  return closeRange(false)
}

async function closeOthersTags() {
  if (!isActive(selectedTag.value) && await router.push(selectedTag.value)) return
  await tab.closeOtherPage(selectedTag.value)
  moveToCurrentTag()
}

async function closeAllTags(_view: any) {
  if (!affixTags.value.some((tag: any) => tag.path === route.path) && await router.push('/')) return
  await tab.closeAllPage()
}

function openMenu(tag: any, e: MouseEvent): void {
  contextAnchor = (e.currentTarget as HTMLElement).querySelector('.tag-link')
  left.value = e.clientX
  top.value = e.clientY
  visible.value = true
  selectedTag.value = tag
  nextTick(() => {
    const menu = contextMenu.value
    if (!menu || !visible.value) return
    menu.querySelector<HTMLElement>('[role=menuitem]')?.focus({preventScroll: true})
    left.value = Math.max(8, Math.min(e.clientX, window.innerWidth - menu.offsetWidth - 8))
    top.value = Math.max(8, Math.min(e.clientY, window.innerHeight - menu.offsetHeight - 8))
  })
}

function closeMenu(): void {
  visible.value = false
}

function handleScroll(): void {
  closeMenu()
  updateArrowState()
}
</script>

<style lang="scss" scoped>
@use '../../../../../shared/platinum';

.tags-view-container {
  display: flex;
  align-items: stretch;
  height: var(--admin-tabbar-height);
  padding: 0 .625rem .5rem;
  background: transparent;
  font-size: .8125rem;
}

.tags-view-wrapper {
  flex: 1;
  min-width: 0;
  padding-inline: var(--admin-space-2);

  :deep(.el-scrollbar__view) {
    display: flex;
    align-items: center;
    gap: var(--admin-space-1);
    min-width: max-content;
  }
}

.tags-view-item {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  --tag-padding: .875rem;
  min-height: calc(var(--admin-tabbar-height) - 10px);
  border: 1px solid transparent;
  border-radius: .5rem;
  color: var(--admin-muted);
  white-space: nowrap;
  transition: background-color .16s, color .16s;
}

.tag-link {
  display: inline-flex;
  align-items: center;
  align-self: stretch;
  gap: .375rem;
  padding-inline: var(--tag-padding);
  border-radius: inherit;
  color: inherit;

  &:not(:last-child) {
    padding-right: .25rem;
  }
}

.tag-link:focus-visible, .tags-close-btn:focus-visible {
  outline: 2px solid currentColor;
  outline-offset: -2px;
}

.tags-view-item:hover, .tags-view-item:focus-within {
  background: var(--admin-accent);
  color: var(--admin-fg);
}

.tags-view-item.active {
  @include platinum.liquid-selection;
  font-weight: 600;
  border-color: transparent;

  .svg-icon {
    color: inherit;
  }
}

.tags-view-container--chrome .tags-view-item {
  --tab-corner: 7px;
  --tab-fill: transparent;
  align-self: stretch;
  border: 0;
  border-radius: 0;
  margin-top: 3px;
  --tag-padding: calc(var(--admin-space-2) + var(--tab-corner));
  background: radial-gradient(circle at 0 0, transparent 6.5px, var(--tab-fill) 7px) left bottom / var(--tab-corner) var(--tab-corner) no-repeat,
  radial-gradient(circle at 100% 0, transparent 6.5px, var(--tab-fill) 7px) right bottom / var(--tab-corner) var(--tab-corner) no-repeat,
  radial-gradient(circle at 100% 100%, var(--tab-fill) 6.5px, transparent 7px) var(--tab-corner) 0 / var(--tab-corner) var(--tab-corner) no-repeat,
  radial-gradient(circle at 0 100%, var(--tab-fill) 6.5px, transparent 7px) calc(100% - var(--tab-corner)) 0 / var(--tab-corner) var(--tab-corner) no-repeat,
  linear-gradient(var(--tab-fill), var(--tab-fill)) center top / calc(100% - 4 * var(--tab-corner)) var(--tab-corner) no-repeat,
  linear-gradient(var(--tab-fill), var(--tab-fill)) center bottom / calc(100% - 2 * var(--tab-corner)) calc(100% - var(--tab-corner)) no-repeat;

  &:hover {
    --tab-fill: var(--admin-accent);
  }

  &.active {
    @include platinum.liquid-selection;
    border-radius: .5rem .5rem 0 0;
  }
}

.tags-close-btn {
  display: inline-grid;
  place-items: center;
  width: 1.5rem;
  height: 1.5rem;
  margin-right: calc(var(--tag-padding) - .375rem);
  padding: 0;
  border: 0;
  border-radius: 50%;
  color: inherit;
  background: transparent;
  cursor: pointer;

  svg {
    width: 1rem;
    height: 1rem;
  }

  &:hover {
    background: #80808047;
  }
}

.tags-action-btn,
.tags-nav-btn {
  display: inline-grid;
  place-items: center;
  flex: none;
  min-width: var(--admin-control-height);
  height: 100%;
  border: 0;
  background: transparent;
  color: var(--admin-muted);
  cursor: pointer;

  &:hover:not(:disabled) {
    color: var(--admin-fg);
    background: var(--admin-accent);
  }
}

.tags-action-btn {
  border-inline-start: 1px solid var(--admin-border);
}

.tags-nav-btn:disabled {
  display: none;
}

// 两侧箭头同时占位，切换方向时标签不会左右跳动。
.tags-view-container:has(.tags-nav-btn:not(:disabled)) .tags-nav-btn:disabled {
  display: inline-grid;
  visibility: hidden;
}

@media (max-width: 480px) {
  .tags-view-container {
    padding-inline: .25rem;
  }
  .tags-view-wrapper {
    padding-inline: .125rem;
  }
  .tags-view-item {
    --tag-padding: .5rem;
  }
}

.contextmenu {
  position: fixed;
  z-index: 2000;
  min-width: 9rem;
  max-height: calc(100dvh - 1rem);
  overflow: auto;
  margin: 0;
  padding: var(--admin-space-1);
  list-style: none;
  border: 1px solid var(--admin-border);
  border-radius: var(--admin-radius);
  background: var(--glass-dense);
  color: var(--admin-fg);
  box-shadow: var(--admin-popover-shadow);

  li {
    display: flex;
    align-items: center;
    gap: var(--admin-space-2);
    padding: var(--admin-space-2);
    border-radius: var(--el-border-radius-small);
    cursor: pointer;

    &:hover, &:focus-visible {
      background: var(--admin-accent);
    }
  }
}
</style>

<style lang="scss">
#app .main-container.fullscreen-mode {
  position: fixed;
  inset: 0;
  z-index: 30;
  height: 100dvh;
  border: 0;
  border-radius: 0;
  background: var(--admin-window);

  .tags-view-container {
    margin-top: .5rem;
  }
}
</style>
