<template>
  <div :class="classObj" class="app-wrapper">
    <sidebar v-if="!sidebar.hide && device !== 'mobile'" class="sidebar-container"/>
    <div :class="{ hasTagsView: needTagsView, sidebarHide: sidebar.hide }" class="main-container">
      <el-scrollbar ref="workspace" class="workspace-scroll" wrap-class="workspace-viewport"
                    view-class="workspace-view" :tabindex="0" :aria-label="route.meta.title">
        <div class="window-toolbar" :class="{ 'fixed-header': fixedHeader }">
          <navbar @setLayout="setLayout"/>
          <tags-view v-if="needTagsView"/>
        </div>
        <sidebar v-if="device === 'mobile' && sidebar.opened && !sidebar.hide"
                 class="sidebar-container mobile-navigation"/>
        <app-main/>
      </el-scrollbar>
      <settings ref="settingRef"/>
    </div>
  </div>
</template>

<script setup lang="ts">
import {useWindowSize} from '@vueuse/core'
import type {ScrollbarInstance} from 'element-plus/es/components/scrollbar'
import Sidebar from './components/Sidebar/index.vue'
import {AppMain, Navbar, Settings, TagsView} from './components'
import useAppStore from '@/store/modules/app'
import useSettingsStore from '@/store/modules/settings'

const workspace = ref<ScrollbarInstance>()
const route = useRoute()
watch(() => route.path, () => workspace.value?.setScrollTop(0))

const settingsStore = useSettingsStore()
const sidebar = computed(() => useAppStore().sidebar)
const device = computed(() => useAppStore().device)
const needTagsView = computed(() => settingsStore.tagsView)
const fixedHeader = computed(() => settingsStore.fixedHeader)

const classObj = computed(() => ({
  hideSidebar: !sidebar.value.opened,
  openSidebar: sidebar.value.opened,
  withoutAnimation: sidebar.value.withoutAnimation,
  mobile: device.value === 'mobile'
}))

const {width} = useWindowSize()
const WIDTH = 992 // refer to Bootstrap's responsive design

watch(() => device.value, () => {
  if (device.value === 'mobile' && sidebar.value.opened) {
    useAppStore().closeSideBar({withoutAnimation: false})
  }
})

watchEffect(() => {
  if (width.value - 1 < WIDTH) {
    useAppStore().toggleDevice('mobile')
    useAppStore().closeSideBar({withoutAnimation: true})
  } else {
    useAppStore().toggleDevice('desktop')
  }
})

const settingRef = ref(null)

function setLayout() {
  settingRef.value.openSetting()
}
</script>

<style lang="scss" scoped>
.app-wrapper {
  display: flex;
  height: 100dvh;
  padding: var(--admin-frame);
}

.main-container {
  flex: 1;
  min-width: 0;
  background: var(--admin-window);
  backdrop-filter: var(--glass-window-filter);
  border: 1px solid var(--glass-edge);
  border-radius: 0 var(--admin-window-radius) var(--admin-window-radius) 0;
  box-shadow: var(--glass-shadow);
}

.mobile .main-container, .main-container.sidebarHide {
  border-radius: var(--admin-window-radius);
}

.workspace-scroll {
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
    width: 7px;
    right: 3px;
    top: .75rem;
    bottom: .75rem;
  }
}

.window-toolbar {
  flex: none;
  background: var(--glass-sheen), var(--admin-toolbar);
  backdrop-filter: var(--glass-nav-filter);
  border-bottom: 1px solid var(--admin-border);
}

.fixed-header {
  position: sticky;
  top: 0;
  z-index: 10;
}

@media (max-width: 768px) {
  .main-container {
    border: 0;
  }
}
</style>
