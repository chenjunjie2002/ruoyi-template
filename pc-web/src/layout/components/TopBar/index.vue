<template>
  <el-menu class="topbar-menu" :default-active="activeMenu" mode="horizontal">
    <sidebar-item v-for="item in topMenus" :key="item.path" :item="item" :base-path="item.path"/>
  </el-menu>
</template>

<script setup lang="ts">
import SidebarItem from '../Sidebar/SidebarItem.vue'
import usePermissionStore from '@/store/modules/permission'

const route = useRoute()
const permissionStore = usePermissionStore()
const topMenus = computed(() => permissionStore.sidebarRouters.filter(item => !item.hidden))
const activeMenu = computed(() => String(route.meta.activeMenu || route.path))
</script>

<style lang="scss">
.topbar-menu.el-menu--horizontal {
  --el-menu-horizontal-height: calc(var(--admin-header-height) - 1px);
  --el-menu-bg-color: transparent;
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
