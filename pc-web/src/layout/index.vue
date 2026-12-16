<template>
  <div :class="classObj" class="app-wrapper">
    <sidebar v-if="!sidebar.hide && device !== 'mobile'" class="sidebar-container"/>
    <div :class="{ hasTagsView: needTagsView, sidebarHide: sidebar.hide }" class="main-container">
      <div :class="{ 'fixed-header': fixedHeader }">
        <navbar @setLayout="setLayout"/>
        <tags-view v-if="needTagsView"/>
      </div>
      <sidebar v-if="device === 'mobile' && sidebar.opened && !sidebar.hide"
               class="sidebar-container mobile-navigation"/>
      <app-main/>
      <settings ref="settingRef"/>
    </div>
  </div>
</template>

<script setup lang="ts">
import {useWindowSize} from '@vueuse/core'
import Sidebar from './components/Sidebar/index.vue'
import {AppMain, Navbar, Settings, TagsView} from './components'
import useAppStore from '@/store/modules/app'
import useSettingsStore from '@/store/modules/settings'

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
  min-height: 100%;
  background: var(--admin-canvas);
}

.main-container:has(.fixed-header) {
  display: flex;
  flex-direction: column;
  height: 100dvh;
}

.fixed-header {
  z-index: 10;
  flex: none;
}

.mobile .main-container:has(.fixed-header) {
  display: block;
  height: auto;
}

.mobile .fixed-header {
  position: sticky;
  top: 0;
}
</style>
