<template>
  <div id="tags-view-container" class="tags-view-container"
       :class="{ 'tags-view-container--chrome': tagsViewStyle === 'chrome' }">
    <!-- 左切换箭头 -->
    <button type="button" class="tags-nav-btn tags-nav-btn--left" aria-label="向左切换" :disabled="!canScrollLeft"
            @click="scrollLeft">
      <el-icon>
        <arrow-left/>
      </el-icon>
    </button>

    <!-- 标签滚动区 -->
    <scroll-pane ref="scrollPaneRef" class="tags-view-wrapper" @scroll="handleScroll" @update-arrows="updateArrowState">
      <router-link
          v-for="tag in visitedViews"
          :key="tag.path"
          :data-path="tag.path"
          :class="{ 'active': isActive(tag), 'has-icon': tagsIcon }"
          :to="{ path: tag.path, query: tag.query, fullPath: tag.fullPath }"
          class="tags-view-item"
          :aria-current="isActive(tag) ? 'page' : undefined"
          @click.middle="!isAffix(tag) ? closeSelectedTag(tag) : ''"
          @contextmenu.prevent="openMenu(tag, $event)"
      >
        <svg-icon v-if="tagsIcon && tag.meta && tag.meta.icon && tag.meta.icon !== '#'" :icon-class="tag.meta.icon"
                  style="margin-right: 3px;"/>
        {{ tag.title }}
        <span v-if="!isAffix(tag)" @click.prevent.stop="closeSelectedTag(tag)" class="tags-close-btn">
          <close class="el-icon-close"/>
        </span>
      </router-link>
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
          <el-dropdown-item command="closeLeft" :disabled="isFirstView()">
            <back style="width: 1em; height: 1em;"/>
            关闭左侧
          </el-dropdown-item>
          <el-dropdown-item command="closeRight" :disabled="isLastView()">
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
      <ul ref="contextMenu" v-show="visible" :style="{ left: left + 'px', top: top + 'px' }" class="contextmenu">
        <li @click="refreshSelectedTag(selectedTag)">
          <refresh-right style="width: 1em; height: 1em;"/>
          刷新页面
        </li>
        <li v-if="!isAffix(selectedTag)" @click="closeSelectedTag(selectedTag)">
          <close style="width: 1em; height: 1em;"/>
          关闭当前
        </li>
        <li @click="closeOthersTags">
          <circle-close style="width: 1em; height: 1em;"/>
          关闭其他
        </li>
        <li v-if="!isFirstView()" @click="closeLeftTags">
          <back style="width: 1em; height: 1em;"/>
          关闭左侧
        </li>
        <li v-if="!isLastView()" @click="closeRightTags">
          <right style="width: 1em; height: 1em;"/>
          关闭右侧
        </li>
        <li @click="closeAllTags(selectedTag)">
          <circle-close style="width: 1em; height: 1em;"/>
          全部关闭
        </li>
      </ul>
    </teleport>
  </div>
</template>

<script setup lang="ts">
import ScrollPane from './ScrollPane.vue'
import {getNormalPath} from '@/utils/ruoyi'
import useTagsViewStore from '@/store/modules/tagsView'
import useSettingsStore from '@/store/modules/settings'
import usePermissionStore from '@/store/modules/permission'

const visible = ref<boolean>(false)
const top = ref<number>(0)
const left = ref<number>(0)
const contextMenu = ref<HTMLElement>()
const selectedTag = ref<any>({})
const affixTags = ref<any[]>([])
const scrollPaneRef = ref<any>(null)
const canScrollLeft = ref<boolean>(false)
const canScrollRight = ref<boolean>(false)
const isFullscreen = ref<boolean>(false)
const hiddenElements = ref<any>([])

const {proxy} = getCurrentInstance()
const route = useRoute()
const router = useRouter()
const settingsStore = useSettingsStore()

const visitedViews = computed(() => useTagsViewStore().visitedViews)
const routes = computed(() => usePermissionStore().routes)
const tagsIcon = computed(() => useSettingsStore().tagsIcon)
const tagsViewPersist = computed(() => useSettingsStore().tagsViewPersist)
const tagsViewStyle = computed(() => useSettingsStore().tagsViewStyle)

// 下拉菜单针对当前激活的 tag
const selectedDropdownTag = computed(() => visitedViews.value.find((v: any) => isActive(v)) || {})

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

watch(visitedViews, () => {
  nextTick(() => updateArrowState())
})

onMounted(() => {
  initTags()
  addTags()
  window.addEventListener('resize', updateArrowState)
  window.addEventListener('keydown', handleKeyDown)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', updateArrowState)
  window.removeEventListener('keydown', handleKeyDown)
})

function handleKeyDown(event: KeyboardEvent): void {
  // 当按下Esc键且处于全屏状态时，退出全屏
  if (event.key === 'Escape' && isFullscreen.value) {
    toggleFullscreen()
  }
}

function isActive(r: any): boolean {
  return r.path === route.path
}

function isAffix(tag: any): boolean {
  return tag && tag.meta && tag.meta.affix
}

function isFirstView(): boolean {
  try {
    const tag = selectedTag.value && selectedTag.value.fullPath ? selectedTag.value : selectedDropdownTag.value
    return tag.fullPath === '/index' || tag.fullPath === visitedViews.value[1].fullPath
  } catch (err) {
    return false
  }
}

function isLastView(): boolean {
  try {
    const tag = selectedTag.value && selectedTag.value.fullPath ? selectedTag.value : selectedDropdownTag.value
    return tag.fullPath === visitedViews.value[visitedViews.value.length - 1].fullPath
  } catch (err) {
    return false
  }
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
  if (tagsViewPersist) {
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
  proxy.$tab.refreshPage(view)
  if (route.meta.link) {
    useTagsViewStore().delIframeView(route)
  }
}

function closeSelectedTag(view: any): void {
  proxy.$tab.closePage(view).then(({visitedViews}: any) => {
    if (isActive(view)) {
      toLastView(visitedViews, view)
    }
  })
}

function closeRightTags(): void {
  proxy.$tab.closeRightPage(selectedTag.value).then((visitedViews: any) => {
    if (!visitedViews.find((i: any) => i.fullPath === route.fullPath)) {
      toLastView(visitedViews)
    }
  })
}

function closeLeftTags(): void {
  proxy.$tab.closeLeftPage(selectedTag.value).then((visitedViews: any) => {
    if (!visitedViews.find((i: any) => i.fullPath === route.fullPath)) {
      toLastView(visitedViews)
    }
  })
}

function closeOthersTags(): void {
  router.push(selectedTag.value).catch(() => {
  })
  proxy.$tab.closeOtherPage(selectedTag.value).then(() => {
    moveToCurrentTag()
  })
}

function closeAllTags(view: any): void {
  proxy.$tab.closeAllPage().then(({visitedViews}: any) => {
    if (affixTags.value.some((tag: any) => tag.path === route.path)) {
      return
    }
    toLastView(visitedViews, view)
  })
}

function toLastView(visitedViews: any[], view?: any): void {
  const latestView = visitedViews.slice(-1)[0]
  if (latestView) {
    router.push(latestView.fullPath)
  } else {
    if (view && view.name === 'Dashboard') {
      router.replace({path: '/redirect' + view.fullPath})
    } else {
      router.push('/')
    }
  }
}

function openMenu(tag: any, e: MouseEvent): void {
  left.value = e.clientX
  top.value = e.clientY
  visible.value = true
  selectedTag.value = tag
  nextTick(() => {
    const menu = contextMenu.value
    if (!menu) return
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
  gap: .375rem;
  min-height: calc(var(--admin-tabbar-height) - 10px);
  padding: 0 .875rem;
  border: 1px solid transparent;
  border-radius: .5rem;
  color: var(--admin-muted);
  white-space: nowrap;
  transition: background-color .16s, color .16s;
}

.tags-view-item:hover {
  background: var(--admin-accent);
  color: var(--admin-fg);
}

.tags-view-item.active {
  color: var(--mac-menu-text);
  background: var(--admin-control-fill);
  font-weight: 600;
  box-shadow: var(--admin-control-shadow);
  border-color: var(--admin-control-edge);

  .svg-icon {
    color: var(--icon-color);
  }
}

.tags-view-container--chrome .tags-view-item {
  --tab-corner: 7px;
  --tab-fill: transparent;
  align-self: stretch;
  border: 0;
  border-radius: 0;
  margin-top: 3px;
  padding-inline: calc(var(--admin-space-2) + var(--tab-corner));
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
    --tab-fill: var(--admin-active-bg);
  }
}

.tags-close-btn {
  display: inline-grid;
  place-items: center;
  width: 18px;
  height: 18px;
  border-radius: 50%;

  &:hover {
    background: var(--admin-accent-hover);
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

@media (max-width: 480px) {
  .tags-view-container {
    padding-inline: .25rem;
    &:has(.tags-nav-btn:not(:disabled)) .tags-nav-btn:disabled {
      display: inline-grid;
      visibility: hidden;
    }
  }
  .tags-view-wrapper { padding-inline: .125rem; }
  .tags-view-item {
    gap: .25rem;
    padding-inline: .5rem;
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
  backdrop-filter: var(--glass-dense-filter);
  color: var(--admin-fg);
  box-shadow: var(--admin-popover-shadow);

  li {
    display: flex;
    align-items: center;
    gap: var(--admin-space-2);
    padding: var(--admin-space-2);
    border-radius: var(--el-border-radius-small);
    cursor: pointer;

    &:hover {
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
