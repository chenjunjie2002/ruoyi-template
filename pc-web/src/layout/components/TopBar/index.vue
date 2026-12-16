<template>
  <el-menu class="topbar-menu" :ellipsis="false" :default-active="activeMenu" :active-text-color="theme"
           mode="horizontal">
    <sidebar-item :key="route.path + index" v-for="(route, index) in topMenus" :item="route" :base-path="route.path"/>

    <el-sub-menu index="more" class="el-sub-menu__hide-arrow" v-if="moreRoutes.length > 0">
      <template #title>
        <span>更多菜单</span>
      </template>
      <sidebar-item :key="route.path + index" v-for="(route, index) in moreRoutes" :item="route"
                    :base-path="route.path"/>
    </el-sub-menu>
  </el-menu>
</template>

<script setup lang="ts">
import SidebarItem from '../Sidebar/SidebarItem.vue'
import useAppStore from '@/store/modules/app'
import useSettingsStore from '@/store/modules/settings'
import usePermissionStore from '@/store/modules/permission'

const route = useRoute()
const appStore = useAppStore()
const settingsStore = useSettingsStore()
const permissionStore = usePermissionStore()

const sidebarRouters = computed(() => permissionStore.sidebarRouters)
const theme = computed(() => settingsStore.theme)
const device = computed(() => appStore.device)
const activeMenu = computed(() => {
  const {meta, path} = route
  if (meta.activeMenu) {
    return meta.activeMenu
  }
  return path
})

const visibleNumber = ref<number>(5)
const topMenus = computed(() => {
  return permissionStore.sidebarRouters.filter((f: any) => !f.hidden).slice(0, visibleNumber.value)
})
const moreRoutes = computed(() => {
  return permissionStore.sidebarRouters.filter((f: any) => !f.hidden).slice(visibleNumber.value)
})

function setVisibleNumber(): void {
  const width = document.body.getBoundingClientRect().width / 3
  visibleNumber.value = Math.max(1, parseInt(String(width / 85)))
}

onMounted(() => {
  window.addEventListener('resize', setVisibleNumber)
})
onBeforeUnmount(() => {
  window.removeEventListener('resize', setVisibleNumber)
})

onMounted(() => {
  setVisibleNumber()
})
</script>

<style lang="scss">
.topbar-menu.el-menu--horizontal {
  --el-menu-horizontal-height: calc(var(--admin-header-height) - 1px);
  --el-menu-bg-color: var(--admin-surface);
  --el-menu-text-color: var(--admin-fg);
  --el-menu-hover-bg-color: var(--admin-accent);
  --el-menu-active-color: var(--admin-active-fg);
  border-bottom: 0;

  :is(.el-menu-item, .el-sub-menu__title) {
    padding-inline: var(--admin-space-3);
    gap: var(--admin-space-1);
  }

  .el-sub-menu__icon-arrow {
    position: static;
    margin: 0 0 0 var(--admin-space-1);
  }
}
</style>
