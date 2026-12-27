<template>
  <el-menu :default-active="activeMenu" mode="horizontal" @select="handleSelect">
    <el-menu-item v-for="item in topMenus" :key="item.path" :index="item.path">
      <svg-icon v-if="item.meta?.icon && item.meta.icon !== '#'" class="nav-symbol" :icon-class="item.meta.icon"/>
      {{ item.meta?.title }}
    </el-menu-item>
  </el-menu>
</template>

<script setup lang="ts">
import type {RouteLocationNormalizedLoaded, Router, LocationQueryRaw} from 'vue-router'
import type {ComputedRef} from 'vue'
import type {AppRoute} from '@/types'
import {constantRoutes} from "@/router"
import {isHttp} from '@/utils/validate'
import useAppStore from '@/store/modules/app'
import usePermissionStore from '@/store/modules/permission'

// 隐藏侧边栏路由
/** 不在顶栏子导航中显示的路由路径。 */
const hideList: string[] = ['/index', '/user/profile']

const appStore: ReturnType<typeof useAppStore> = useAppStore()
const permissionStore: ReturnType<typeof usePermissionStore> = usePermissionStore()
const route: RouteLocationNormalizedLoaded = useRoute()
const router: Router = useRouter()

// 所有的路由信息
const routers: ComputedRef<AppRoute[]> = computed<AppRoute[]>((): AppRoute[] => permissionStore.topbarRouters)

// 顶部显示菜单
const topMenus: ComputedRef<AppRoute[]> = computed<AppRoute[]>((): AppRoute[] => {
  const topMenus: AppRoute[] = []
  routers.value.map((menu: AppRoute): void => {
    if (menu.hidden !== true) {
      // 兼容顶部栏一级菜单内部跳转
      if (menu.path === '/' && menu.children) {
        topMenus.push(menu.children[0])
      } else {
        topMenus.push(menu)
      }
    }
  })
  return topMenus
})

// 设置子路由
const childrenMenus: ComputedRef<AppRoute[]> = computed<AppRoute[]>((): AppRoute[] => {
  const childrenMenus: AppRoute[] = []
  routers.value.map((router: AppRoute): void => {
    for (const child of router.children ?? []) {
      if (child.parentPath === undefined) {
        if (router.path === "/") {
          child.path = "/" + child.path
        } else {
          if (!isHttp(child.path)) {
            child.path = router.path + "/" + child.path
          }
        }
        child.parentPath = router.path
      }
      childrenMenus.push(child)
    }
  })
  return constantRoutes.concat(childrenMenus)
})

// 默认激活的菜单
const activeMenu: ComputedRef<string> = computed<string>((): string => {
  const path: string = route.path
  let activePath: string = path
  if (path !== undefined && path.lastIndexOf("/") > 0 && hideList.indexOf(path) === -1) {
    const tmpPath: string = path.substring(1, path.length)
    if (!route.meta.link) {
      activePath = "/" + tmpPath.substring(0, tmpPath.indexOf("/"))
      appStore.toggleSideBarHide(false)
    }
  } else if (!('children' in route && route.children)) {
    activePath = path
    appStore.toggleSideBarHide(true)
  }
  activeRoutes(activePath)
  return activePath
})

/**
 * 按所选顶层菜单更新导航或打开链接。
 *
 * @param key - 顶层菜单的路径标识
 */
function handleSelect(key: string): void {
  const route: AppRoute | undefined = routers.value.find((item: AppRoute): boolean => item.path === key)
  if (isHttp(key)) {
    // http(s):// 路径新窗口打开
    window.open(key, '_blank', 'noopener')
  } else if (!route || !route.children) {
    // 没有子路由路径内部打开
    const routeMenu: AppRoute | undefined = childrenMenus.value.find((item: AppRoute): boolean => item.path === key)
    if (routeMenu && 'query' in routeMenu && typeof routeMenu.query === 'string' && routeMenu.query) {
      const query: LocationQueryRaw = JSON.parse(routeMenu.query)
      router.push({path: key, query: query})
    } else {
      router.push({path: key})
    }
    appStore.toggleSideBarHide(true)
  } else {
    // 显示左侧联动菜单
    activeRoutes(key)
    appStore.toggleSideBarHide(false)
  }
}

/**
 * 查找归属于指定顶层菜单的路由。
 *
 * @param key - 顶层菜单的路径标识
 * @returns 与该菜单关联的子路由
 */
function activeRoutes(key: string): AppRoute[] {
  const routes: AppRoute[] = []
  if (childrenMenus.value && childrenMenus.value.length > 0) {
    childrenMenus.value.map((item: AppRoute): void => {
      if (key == item.parentPath || (key == "index" && "" == item.path)) {
        routes.push(item)
      }
    })
  }
  if (routes.length > 0) {
    permissionStore.setSidebarRouters(routes)
  } else {
    appStore.toggleSideBarHide(true)
  }
  return routes
}

</script>

<style lang="scss">
.topmenu-container.el-menu--horizontal {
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
