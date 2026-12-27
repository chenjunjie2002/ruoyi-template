<template>
  <div :class="classObj" class="app-wrapper">
    <sidebar v-if="!sidebar.hide && device !== 'mobile'" class="sidebar-container"/>
    <div :class="{ hasTagsView: needTagsView, sidebarHide: sidebar.hide }" class="main-container">
      <el-scrollbar ref="workspace" class="workspace-scroll" wrap-class="workspace-viewport"
                    view-class="workspace-view" :tabindex="0" :aria-label="route.meta.title">
        <div class="window-toolbar" :class="{ 'fixed-header': fixedHeader }">
          <navbar :mobile-menu-open="mobileMenuOpen" @toggle-mobile-menu="mobileMenuOpen = !mobileMenuOpen" @setLayout="setLayout"/>
          <tags-view v-if="needTagsView"/>
          <sidebar v-if="mobileMenuOpen" ref="mobileNavigation" id="mobile-navigation"
                   class="sidebar-container mobile-navigation" role="navigation" aria-label="主菜单"
                   @select="mobileMenuOpen = false"/>
        </div>
        <app-main/>
      </el-scrollbar>
      <settings ref="settingRef"/>
    </div>
  </div>
</template>

<script setup lang="ts">
import type {RouteLocationNormalizedLoaded} from 'vue-router'
import type {TemplateRef, Ref, ComputedRef} from 'vue'
import {onClickOutside, onKeyStroke, useWindowSize} from '@vueuse/core'
import type {ScrollbarInstance} from 'element-plus/es/components/scrollbar'
import Sidebar from './components/Sidebar/index.vue'
import {AppMain, Navbar, Settings, TagsView} from './components'
import useAppStore, {type SidebarState} from '@/store/modules/app'
import useSettingsStore from '@/store/modules/settings'

const workspace: Ref<ScrollbarInstance | undefined> = ref<ScrollbarInstance>()
const route: RouteLocationNormalizedLoaded = useRoute()
watch((): string => route.path, (): void => workspace.value?.setScrollTop(0))

const settingsStore: ReturnType<typeof useSettingsStore> = useSettingsStore()
const sidebar: ComputedRef<SidebarState> = computed<SidebarState>((): SidebarState => useAppStore().sidebar)
const device: ComputedRef<string> = computed<string>((): string => useAppStore().device)
const needTagsView: ComputedRef<boolean> = computed<boolean>((): boolean => settingsStore.tagsView)
const fixedHeader: ComputedRef<boolean> = computed<boolean>((): boolean => settingsStore.fixedHeader)
const mobileMenuOpen: Ref<boolean> = ref<boolean>(false)
const menuOpen: ComputedRef<boolean> = computed<boolean>((): boolean => device.value === 'mobile' ? mobileMenuOpen.value : sidebar.value.opened)

/** 根据屏幕宽度和侧栏状态应用的布局类名。 */
type LayoutClasses = {
  /** 是否应用收起侧栏的样式。 */
  hideSidebar: boolean,
  /** 是否展开侧栏。 */
  openSidebar: boolean,
  /** 是否停用侧栏过渡。 */
  withoutAnimation: boolean,
  /** 是否采用窄屏布局。 */
  mobile: boolean
}
const classObj: ComputedRef<LayoutClasses> = computed<LayoutClasses>((): LayoutClasses => ({
  hideSidebar: !menuOpen.value,
  openSidebar: menuOpen.value,
  withoutAnimation: sidebar.value.withoutAnimation,
  mobile: device.value === 'mobile'
}))

// 窄屏菜单仅在本次展开时显示，不覆盖桌面的菜单模式与收起偏好。
const {width}: ReturnType<typeof useWindowSize> = useWindowSize()
watchEffect((): void => useAppStore().toggleDevice(width.value <= 992 ? 'mobile' : 'desktop'))
watch([device, (): string => route.fullPath, (): number => settingsStore.navType], (): void => { mobileMenuOpen.value = false })

const mobileNavigation: TemplateRef<{$el: HTMLElement}> = useTemplateRef<{$el: HTMLElement}>('mobileNavigation')
watch(mobileMenuOpen, async (open: boolean): Promise<void> => {
  if (!open) return
  await nextTick()
  const menu: HTMLElement | undefined = mobileNavigation.value?.$el as HTMLElement | undefined
  const link: HTMLAnchorElement | null | undefined = menu?.querySelector<HTMLElement>('.el-menu-item.is-active')?.closest('a')
    ?? menu?.querySelector<HTMLAnchorElement>('.el-menu a')
  link?.focus({preventScroll: true})
  link?.scrollIntoView({block: 'nearest', inline: 'nearest'})
})
onClickOutside((): HTMLElement | undefined => mobileNavigation.value?.$el as HTMLElement | undefined, (): void => { mobileMenuOpen.value = false }, {ignore: ['#hamburger-container']})
onKeyStroke('Escape', (event: KeyboardEvent): void => {
  if (!mobileMenuOpen.value || event.defaultPrevented || event.isComposing) return
  if ((event.target as Element)?.closest?.('[aria-modal="true"]')) return
  mobileMenuOpen.value = false
  document.getElementById('hamburger-container')?.focus({preventScroll: true})
})

const settingRef: TemplateRef<{
  /** 显示界面设置面板。 */
  openSetting(): void
}> = useTemplateRef<{
  /** 显示界面设置面板。 */
  openSetting(): void
}>('settingRef')

/** 通过设置组件实例打开布局选项。 */
function setLayout(): void {
  settingRef.value?.openSetting()
}
</script>

<style lang="scss" scoped>
.app-wrapper {
  display: flex;
  gap: var(--admin-gap);
  height: 100dvh;
  padding: var(--admin-frame);
}

.main-container {
  flex: 1;
  min-width: 0;
  background: transparent;
}


.workspace-scroll {
  // 内容仍由内部 viewport 裁切。外层滚动条放进页面留白，避免与表格或弹层的滑块重叠。
  overflow: visible;
  border-radius: inherit;

  :deep(.workspace-view) {
    display: flex;
    flex-direction: column;
    min-height: 100%;
  }

  :deep(.workspace-viewport:focus-visible) {
    outline: 2px solid var(--el-color-primary);
    outline-offset: -2px;
  }

  > :deep(.el-scrollbar__bar.is-vertical) {
    z-index: 12;
    right: max(-14px, calc(-1 * var(--admin-frame)));
    top: .75rem;
    bottom: .75rem;
  }
}

.window-toolbar {
  position: relative;
  flex: none;
  &:has(.mobile-navigation) { z-index: 10; }
  background: var(--glass-sheen), var(--admin-toolbar);
  border: 1px solid var(--glass-edge);
  border-radius: var(--admin-window-radius);
  box-shadow: var(--glass-shadow);
}

.fixed-header {
  position: sticky;
  top: 0;
  z-index: 10;
}

</style>
