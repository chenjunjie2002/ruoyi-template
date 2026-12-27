<template>
  <div :class="['sidebar-theme-wrapper', {'has-logo':showLogo}, sideTheme]" class="sidebar-container">
    <logo v-if="showLogo" :collapse="isCollapse"/>
    <el-scrollbar wrap-class="scrollbar-wrapper">
      <el-menu
          :default-active="activeMenu"
          @select="emit('select')"
          :collapse="isCollapse"
          :unique-opened="true"
          :collapse-transition="false"
          mode="vertical"
          :class="sideTheme"
      >
        <sidebar-item
            v-for="(route, index) in sidebarRouters"
            :key="route.path + index"
            :item="route"
            :base-path="route.path"
        />
      </el-menu>
    </el-scrollbar>
  </div>
</template>

<script setup lang="ts">
import type {RouteLocationNormalizedLoaded} from 'vue-router'
import type {AppRoute} from '@/types'
import type {ComputedRef} from 'vue'
import Logo from './Logo.vue'
import SidebarItem from './SidebarItem.vue'
import useAppStore from '@/store/modules/app'
import useSettingsStore from '@/store/modules/settings'
import usePermissionStore from '@/store/modules/permission'

const route: RouteLocationNormalizedLoaded = useRoute()
const appStore: ReturnType<typeof useAppStore> = useAppStore()
const settingsStore: ReturnType<typeof useSettingsStore> = useSettingsStore()
const permissionStore: ReturnType<typeof usePermissionStore> = usePermissionStore()

/** 通知布局组件已经选择菜单项。 */
const emit: (event: 'select') => void = defineEmits(['select'])
const mobile: ComputedRef<boolean> = computed<boolean>((): boolean => appStore.device === 'mobile')
const sidebarRouters: ComputedRef<AppRoute[]> = computed<AppRoute[]>((): AppRoute[] => mobile.value ? permissionStore.defaultRoutes : permissionStore.sidebarRouters)
const showLogo: ComputedRef<boolean> = computed<boolean>((): boolean => settingsStore.sidebarLogo)
const sideTheme: ComputedRef<string> = computed<string>((): string => settingsStore.sideTheme)
const isCollapse: ComputedRef<boolean> = computed<boolean>((): boolean => !mobile.value && !appStore.sidebar.opened)

const activeMenu: ComputedRef<string> = computed<string>((): string => {
  const {meta, path}: typeof route = route
  if (meta.activeMenu) {
    return String(meta.activeMenu)
  }
  return path
})
</script>
