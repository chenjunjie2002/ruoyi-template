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
          <svg-icon v-if="tagsIcon && tag.meta?.icon && tag.meta.icon !== '#'" class="nav-symbol" :icon-class="tag.meta.icon"/>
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
import type {RouteLocationNormalizedLoaded, Router} from 'vue-router'
import type {Ref, ComputedRef} from 'vue'
import type {AppRoute} from '@/types'
import tab from '@/plugins/tab'
import ScrollPane from './ScrollPane.vue'
import {getNormalPath} from '@/utils/ruoyi'
import useTagsViewStore, {type View} from '@/store/modules/tagsView'
import useSettingsStore from '@/store/modules/settings'
import usePermissionStore from '@/store/modules/permission'

const visible: Ref<boolean> = ref<boolean>(false)
const top: Ref<number> = ref<number>(0)
const left: Ref<number> = ref<number>(0)
const container: Ref<HTMLElement | undefined> = ref<HTMLElement>()
const contextMenu: Ref<HTMLElement | undefined> = ref<HTMLElement>()
let contextAnchor: HTMLElement | null
const selectedTag: Ref<View> = ref<View>({path: '', meta: {}})
const affixTags: Ref<View[]> = ref<View[]>([])
const scrollPaneRef: Ref<InstanceType<typeof ScrollPane> | undefined> = ref<InstanceType<typeof ScrollPane>>()
const canScrollLeft: Ref<boolean> = ref<boolean>(false)
const canScrollRight: Ref<boolean> = ref<boolean>(false)
const isFullscreen: Ref<boolean> = ref<boolean>(false)
/** 内容区进入全屏前保存的元素显隐状态。 */
type HiddenElement = {
  /** 暂时隐藏的页面元素。 */
  el: HTMLElement | null,
  /** 进入全屏前的 display 样式。 */
  originalDisplay: string
}
const hiddenElements: Ref<HiddenElement[]> = ref<HiddenElement[]>([])

const route: RouteLocationNormalizedLoaded = useRoute()
const router: Router = useRouter()
const settingsStore: ReturnType<typeof useSettingsStore> = useSettingsStore()

const visitedViews: ComputedRef<View[]> = computed<View[]>((): View[] => useTagsViewStore().visitedViews)
const routes: ComputedRef<AppRoute[]> = computed<AppRoute[]>((): AppRoute[] => usePermissionStore().routes)
const tagsIcon: ComputedRef<boolean> = computed<boolean>((): boolean => settingsStore.tagsIcon)
const tagsViewPersist: ComputedRef<boolean> = computed<boolean>((): boolean => settingsStore.tagsViewPersist)
const tagsViewStyle: ComputedRef<string> = computed<string>((): string => settingsStore.tagsViewStyle)

// 下拉菜单针对当前激活的 tag
const selectedDropdownTag: ComputedRef<View> = computed<View>((): View => visitedViews.value.find(isActive) || route)

watch(route, (): void => {
  addTags()
  moveToCurrentTag()
})

watch(visible, (value: boolean): void => {
  if (value) {
    document.body.addEventListener('click', closeMenu)
  } else {
    document.body.removeEventListener('click', closeMenu)
  }
})

onMounted((): void => {
  initTags()
  addTags()
  window.addEventListener('keydown', handleKeyDown)
})

onBeforeUnmount((): void => {
  document.body.removeEventListener('click', closeMenu)
  window.removeEventListener('keydown', handleKeyDown)
  if (isFullscreen.value) toggleFullscreen()
})

/** 尺寸变化时关闭菜单，更新滚动箭头并重新定位当前标签。 */
function handleResize(): void {
  closeMenu()
  updateArrowState()
  moveToCurrentTag()
}

/**
 * 在非输入法组字状态下响应 Esc 关闭菜单。
 *
 * @param event - 全局键盘事件
 */
function handleKeyDown(event: KeyboardEvent): void {
  if (event.key !== 'Escape' || event.defaultPrevented || event.isComposing) return
  if (visible.value) {
    contextAnchor?.focus({preventScroll: true})
    closeMenu()
    return
  }
  if (isFullscreen.value && !Array.from(document.querySelectorAll('[aria-modal="true"]')).some((el: Element): number => el.getClientRects().length)) {
    toggleFullscreen()
  }
}

// 方向键只移动焦点，回车沿用链接跳转，关闭仍经过页面离开守卫。
/**
 * 处理标签页的键盘导航和快捷操作。
 *
 * @param tag - 当前标签页
 * @param event - 标签上的键盘事件
 */
function onTagKey(tag: View, event: KeyboardEvent): void {
  if (event.ctrlKey || event.metaKey || event.altKey || event.shiftKey || event.isComposing) return
  if (event.key === 'Delete' && !isAffix(tag)) {
    event.preventDefault()
    if (!event.repeat) closeSelectedTag(tag, true)
    return
  }
  const links: NodeListOf<HTMLAnchorElement> | undefined = container.value?.querySelectorAll<HTMLAnchorElement>('.tag-link')
  if (!links?.length) return
  const index: number = visitedViews.value.indexOf(tag)
  moveFocus(links, index, event, 'ArrowLeft', 'ArrowRight')
}

/**
 * 按导航键在标签或菜单项之间移动焦点。
 *
 * @param items - 可聚焦的元素
 * @param index - 当前元素索引
 * @param event - 键盘事件
 * @param previous - 移至上一项的按键
 * @param next - 移至下一项的按键
 */
function moveFocus(items: NodeListOf<HTMLElement>, index: number, event: KeyboardEvent, previous: string, next: string): void {
  const count: number = items.length
  const target: number = {[previous]: index - 1, [next]: index + 1, Home: 0, End: count - 1}[event.key]
  if (target === undefined || !count) return
  event.preventDefault()
  items[(target + count) % count]?.focus()
}

/**
 * 在右键菜单内响应键盘导航。
 *
 * @param event - 菜单按键事件
 */
function onMenuKey(event: KeyboardEvent): void {
  const item: EventTarget | null = event.target
  if (!(item instanceof HTMLElement) || !contextMenu.value) return
  if (event.key === 'Enter' || event.key === ' ') {
    event.preventDefault()
    item.click()
  } else if (event.key === 'Tab') {
    contextAnchor?.focus({preventScroll: true})
    closeMenu()
  } else {
    const items: NodeListOf<HTMLElement> = contextMenu.value.querySelectorAll<HTMLElement>('[role=menuitem]')
    moveFocus(items, Array.from(items).indexOf(item), event, 'ArrowUp', 'ArrowDown')
  }
}

/**
 * 按当前路由判断标签是否激活。
 *
 * @param r - 待检查的标签
 * @returns 路径与当前路由一致时为 true
 */
function isActive(r: View): boolean {
  return r.path === route.path
}

/**
 * 判断标签是否配置为固定显示。
 *
 * @param tag - 标签页
 * @returns 固定标签返回 true
 */
function isAffix(tag: View): boolean {
  return !!tag?.meta?.affix
}

/**
 * 判断目标是否位于标签列表首位。
 *
 * @param tag - 待检查的标签，默认取当前菜单目标
 * @returns 位于首位时为 true
 */
function isFirstView(tag: typeof selectedTag.value = selectedTag.value): boolean {
  return visitedViews.value.findIndex((item: View): boolean => item.path === tag.path) <= 1
}

/**
 * 判断目标是否位于标签列表末位。
 *
 * @param tag - 待检查的标签，默认取当前菜单目标
 * @returns 位于末位时为 true
 */
function isLastView(tag: typeof selectedTag.value = selectedTag.value): boolean {
  return tag.path === visitedViews.value.at(-1)?.path
}

/**
 * 递归提取配置为固定标签的路由并补全路径。
 *
 * @param routes - 待遍历的路由
 * @param basePath - 上级路径
 * @returns 应固定显示的标签页
 */
function filterAffixTags(routes: AppRoute[], basePath: string = ''): View[] {
  const tags: View[] = []
  routes.forEach((route: AppRoute): void => {
    if (route.meta && route.meta.affix) {
      const tagPath: string = getNormalPath(basePath + '/' + route.path)
      tags.push({
        fullPath: tagPath,
        path: tagPath,
        name: route.name,
        meta: {...route.meta}
      })
    }
    if (route.children) {
      const tempTags: View[] = filterAffixTags(route.children, route.path)
      if (tempTags.length >= 1) {
        tags.push(...tempTags)
      }
    }
  })
  return tags
}

/** 恢复持久化标签并装载固定标签。 */
function initTags(): void {
  if (tagsViewPersist.value) {
    useTagsViewStore().loadPersistedViews()
  }
  const res: View[] = filterAffixTags(routes.value)
  affixTags.value = res
  for (const tag of res) {
    if (tag.name) {
      useTagsViewStore().addAffixView(tag)
    }
  }
}

/** 把当前有名称的路由加入已访问标签列表。 */
function addTags(): void {
  const {name}: typeof route = route
  if (name) {
    useTagsViewStore().addView(route)
  }
}

/** 等待标签渲染后将当前页面定位到可见区域。 */
function moveToCurrentTag(): void {
  nextTick((): void => {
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

/** 在左侧仍有内容时滚动到起点。 */
function scrollLeft(): void {
  if (!canScrollLeft.value) return
  scrollPaneRef.value?.scrollToStart()
}

/** 在右侧仍有内容时滚动到末尾。 */
function scrollRight(): void {
  if (!canScrollRight.value) return
  scrollPaneRef.value?.scrollToEnd()
}

/** 在布局更新后重新计算两侧滚动箭头状态。 */
function updateArrowState(): void {
  nextTick((): void => {
    if (scrollPaneRef.value) {
      const state: { canLeft: boolean; canRight: boolean } = scrollPaneRef.value.getScrollState()
      canScrollLeft.value = state.canLeft
      canScrollRight.value = state.canRight
    }
  })
}

/** 切换内容区全屏状态并恢复相关元素的显隐。 */
function toggleFullscreen(): void {
  const mainContainer: HTMLElement | null = document.querySelector('.main-container') as HTMLElement | null
  const navbar: HTMLElement | null = document.querySelector('.navbar') as HTMLElement | null
  const sidebar: HTMLElement | null = document.querySelector('.sidebar-container') as HTMLElement | null
  if (!mainContainer) return

  if (!isFullscreen.value) {
    mainContainer.classList.add('fullscreen-mode')
    document.body.style.overflow = 'hidden'
    const elementsToHide: { el: HTMLElement | null; originalDisplay: string }[] = [{el: navbar, originalDisplay: navbar?.style.display || ''}, {
      el: sidebar,
      originalDisplay: sidebar?.style.display || ''
    }]
    elementsToHide.forEach((item: { el: HTMLElement | null; originalDisplay: string }): void => {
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
    hiddenElements.value.forEach((item: HiddenElement): void => {
      if (item.el) {
        item.el.style.display = item.originalDisplay
      }
    })
    hiddenElements.value = []
    const tagsBtn: HTMLElement | null = document.querySelector('.tags-action-btn') as HTMLElement | null
    tagsBtn?.blur()
    isFullscreen.value = false
  }
}

/**
 * 在下拉菜单的目标标签上执行选定动作。
 *
 * @param command - 选中的菜单命令
 */
function handleDropdownCommand(command: string): void {
  const tag: typeof selectedDropdownTag.value = selectedDropdownTag.value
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

/**
 * 重新加载指定标签并处理内嵌页面缓存。
 *
 * @param view - 要刷新的标签
 */
function refreshSelectedTag(view: View): void {
  tab.refreshPage(view)
  if (route.meta.link) {
    useTagsViewStore().delIframeView(route)
  }
}

/**
 * 关闭指定标签，可在关闭后恢复键盘焦点。
 *
 * @param view - 要关闭的标签
 * @param restoreFocus - 关闭后是否恢复焦点
 * @returns 关闭页面及焦点恢复任务
 */
async function closeSelectedTag(view: View, restoreFocus: boolean = false): Promise<void> {
  await tab.closePage(view)
  if (!restoreFocus || visitedViews.value.some((item: View): boolean => item.path === view.path)) return
  await nextTick()
  container.value?.querySelector<HTMLElement>('.active .tag-link')?.focus()
}

/**
 * 关闭当前选中标签一侧可关闭的页面。
 *
 * @param right - 为 true 时关闭右侧，否则关闭左侧
 * @returns 批量关闭任务
 */
async function closeRange(right: boolean): Promise<void> {
  const tags: View[] = useTagsViewStore().visitedViews
  const index: number = tags.findIndex((tag: View): boolean => tag.path === selectedTag.value.path)
  if (index < 0) return
  const remaining: View[] = tags.filter((tag: View, i: number): boolean => tag.meta?.affix || (right ? i <= index : i >= index))
  if (!remaining.some((tag: View): boolean => tag.path === route.path) && await router.push(remaining[remaining.length - 1].fullPath!)) return
  if (right) tab.closeRightPage(selectedTag.value)
  else tab.closeLeftPage(selectedTag.value)
}

/**
 * 关闭当前标签右侧可关闭的页面。
 *
 * @returns 右侧页面关闭任务
 */
function closeRightTags(): Promise<void> {
  return closeRange(true)
}

/**
 * 关闭当前标签左侧可关闭的页面。
 *
 * @returns 左侧页面关闭任务
 */
function closeLeftTags(): Promise<void> {
  return closeRange(false)
}

/**
 * 只保留选中页与固定页，必要时先切换路由。
 *
 * @returns 其他页面关闭任务
 */
async function closeOthersTags(): Promise<void> {
  if (!isActive(selectedTag.value) && await router.push(selectedTag.value)) return
  await tab.closeOtherPage(selectedTag.value)
  moveToCurrentTag()
}

/**
 * 关闭所有可关闭的标签并确保有可见页面。
 *
 * @param _view - 菜单传入的目标标签，本操作作用于全部页面
 * @returns 全部可关闭页面的关闭任务
 */
async function closeAllTags(_view: View): Promise<void> {
  if (!affixTags.value.some((tag: View): boolean => tag.path === route.path) && await router.push('/')) return
  await tab.closeAllPage()
}

/**
 * 记录目标标签和原始焦点，定位并打开右键菜单。
 *
 * @param tag - 右键目标标签
 * @param e - 鼠标右键事件
 */
function openMenu(tag: View, e: MouseEvent): void {
  contextAnchor = (e.currentTarget as HTMLElement).querySelector('.tag-link')
  left.value = e.clientX
  top.value = e.clientY
  visible.value = true
  selectedTag.value = tag
  nextTick((): void => {
    const menu: HTMLElement | undefined = contextMenu.value
    if (!menu || !visible.value) return
    menu.querySelector<HTMLElement>('[role=menuitem]')?.focus({preventScroll: true})
    left.value = Math.max(8, Math.min(e.clientX, window.innerWidth - menu.offsetWidth - 8))
    top.value = Math.max(8, Math.min(e.clientY, window.innerHeight - menu.offsetHeight - 8))
  })
}

/** 隐藏当前标签页的右键菜单。 */
function closeMenu(): void {
  visible.value = false
}

/** 标签栏滚动时关闭菜单并更新箭头状态。 */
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

  &:not(:last-child) { padding-right: .25rem; }
}

.tag-link:focus-visible, .tags-close-btn:focus-visible {
  outline: 2px solid currentColor;
  outline-offset: -2px;
}

.tags-view-item:not(.active):is(:hover, :focus-within) {
  @include platinum.liquid-hover;
}

.tags-view-item.active {
  @include platinum.liquid-selection;
  font-weight: 600;
  border-color: transparent;
  border-radius: 999px;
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

  &:hover:not(.active) { @include platinum.liquid-hover(.5rem .5rem 0 0); }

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

  svg { width: 1rem; height: 1rem; }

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

  &:hover:not(:disabled) { @include platinum.liquid-hover; }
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
  .tags-view-container { padding-inline: .25rem; }
  .tags-view-wrapper { padding-inline: .125rem; }
  .tags-view-item { --tag-padding: .5rem; }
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
  background-color: var(--glass-dense);
  color: var(--admin-fg);
  @include platinum.dew-panel;

  li {
    display: flex;
    align-items: center;
    gap: var(--admin-space-2);
    padding: var(--admin-space-2);
    border-radius: var(--el-border-radius-small);
    cursor: pointer;

    &:hover, &:focus-visible { @include platinum.liquid-hover(.6rem); }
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
