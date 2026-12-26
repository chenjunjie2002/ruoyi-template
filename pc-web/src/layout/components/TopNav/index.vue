<template>
  <el-menu :default-active="activeMenu" mode="horizontal" @select="handleSelect">
    <el-menu-item v-for="item in topMenus" :key="item.path" :index="item.path">
      <svg-icon v-if="item.meta?.icon && item.meta.icon !== '#'" class="nav-symbol" :icon-class="item.meta.icon"/>
      {{ item.meta?.title }}
    </el-menu-item>
  </el-menu>
</template>

<script setup lang="ts">
import {constantRoutes} from "@/router"
import {isHttp} from '@/utils/validate'
import useAppStore from '@/store/modules/app'
import usePermissionStore from '@/store/modules/permission'

// 隐藏侧边栏路由
const hideList = ['/index', '/user/profile']

const appStore = useAppStore()
const permissionStore = usePermissionStore()
const route = useRoute()
const router = useRouter()

// 所有的路由信息
const routers = computed(() => permissionStore.topbarRouters)

// 顶部显示菜单
const topMenus = computed(() => {
  const topMenus: any[] = []
  routers.value.map((menu: any) => {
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
const childrenMenus = computed(() => {
  const childrenMenus: any[] = []
  routers.value.map((router: any) => {
    for (const item in router.children) {
      if (router.children[item].parentPath === undefined) {
        if (router.path === "/") {
          router.children[item].path = "/" + router.children[item].path
        } else {
          if (!isHttp(router.children[item].path)) {
            router.children[item].path = router.path + "/" + router.children[item].path
          }
        }
        router.children[item].parentPath = router.path
      }
      childrenMenus.push(router.children[item])
    }
  })
  return constantRoutes.concat(childrenMenus)
})

// 默认激活的菜单
const activeMenu = computed(() => {
  const path = route.path
  let activePath = path
  if (path !== undefined && path.lastIndexOf("/") > 0 && hideList.indexOf(path) === -1) {
    const tmpPath = path.substring(1, path.length)
    if (!route.meta.link) {
      activePath = "/" + tmpPath.substring(0, tmpPath.indexOf("/"))
      appStore.toggleSideBarHide(false)
    }
  } else if (!(route as any).children) {
    activePath = path
    appStore.toggleSideBarHide(true)
  }
  activeRoutes(activePath)
  return activePath
})

function handleSelect(key: string): void {
  const route = routers.value.find((item: any) => item.path === key)
  if (isHttp(key)) {
    // http(s):// 路径新窗口打开
    window.open(key, '_blank', 'noopener')
  } else if (!route || !route.children) {
    // 没有子路由路径内部打开
    const routeMenu = childrenMenus.value.find((item: any) => item.path === key)
    if (routeMenu && 'query' in routeMenu && typeof routeMenu.query === 'string' && routeMenu.query) {
      const query = JSON.parse(routeMenu.query)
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

function activeRoutes(key: string) {
  const routes: any[] = []
  if (childrenMenus.value && childrenMenus.value.length > 0) {
    childrenMenus.value.map((item: any) => {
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
