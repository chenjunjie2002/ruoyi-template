<template>
  <el-breadcrumb class="app-breadcrumb" :separator-icon="ArrowRight">
    <transition-group name="breadcrumb">
      <el-breadcrumb-item v-for="(item, index) in levelList" :key="item.path">
        <span v-if="item.redirect === 'noRedirect' || index == levelList.length - 1" class="no-redirect"
              :aria-current="index === levelList.length - 1 ? 'page' : undefined"><svg-icon
            v-if="item.meta?.icon && item.meta?.icon !== '#'" :icon-class="item.meta?.icon"/>{{ item.meta?.title }}</span>
        <a v-else :href="router.resolve(item.redirect || item.path).href" @click.prevent="handleLink(item)">
          <svg-icon v-if="item.meta?.icon && item.meta?.icon !== '#'" :icon-class="item.meta?.icon"/>
          {{ item.meta?.title }}</a>
      </el-breadcrumb-item>
    </transition-group>
  </el-breadcrumb>
</template>

<script setup lang="ts">
import type {RouteLocationNormalizedLoaded, Router, RouteMeta} from 'vue-router'
import type {Ref} from 'vue'
import type {AppRoute} from '@/types'
import {ArrowRight} from '@element-plus/icons-vue'
import usePermissionStore from '@/store/modules/permission'

const route: RouteLocationNormalizedLoaded = useRoute()
const router: Router = useRouter()
const permissionStore: ReturnType<typeof usePermissionStore> = usePermissionStore()
/** 面包屑导航使用的路由摘要。 */
type Crumb = {
  /** 面包屑对应的路由路径。 */
  path: string,
  /** 路由名称。 */
  name?: string | symbol | null,
  /** 重定向目标或禁止点击标记。 */
  redirect?: unknown,
  /** 路由标题等展示信息。 */
  meta?: RouteMeta
}
const levelList: Ref<Crumb[]> = ref<Crumb[]>([])

/** 根据当前路由及可见菜单层级重新组织面包屑。 */
function getBreadcrumb(): void {
  // only show routes with meta.title
  let matched: Crumb[] = []
  const pathNum: number = findPathNum(route.path)
  // multi-level menu
  if (pathNum > 2) {
    const reg: RegExp = /\/\w+/gi
    const pathList: string[] = route.path.match(reg)?.map((item: string, index: number): string => {
      if (index !== 0) item = item.slice(1)
      return item
    }) || []
    getMatched(pathList, permissionStore.defaultRoutes, matched)
  } else {
    matched = route.matched.filter((item: Crumb): unknown => item.meta && item.meta?.title)
  }
  // 判断是否为首页
  if (!isDashboard(matched[0])) {
    matched = [{path: "/index", meta: {title: "首页"}}, ...matched]
  }
  levelList.value = matched.filter((item: Crumb): unknown => item.meta && item.meta?.title && (item.meta?.breadcrumb as boolean) !== false)
}

/**
 * 统计指定字符在路径中出现的次数。
 *
 * @param str - 路由路径
 * @param char - 待计数的分隔字符
 * @returns 分隔字符出现次数
 */
function findPathNum(str: string, char: string = "/"): number {
  let index: number = str.indexOf(char)
  let num: number = 0
  while (index !== -1) {
    num++
    index = str.indexOf(char, index + 1)
  }
  return num
}

/**
 * 逐层匹配路由片段并收集对应的面包屑节点。
 *
 * @param pathList - 待匹配的路径片段
 * @param routeList - 当前层路由定义
 * @param matched - 按层级累积的匹配结果
 */
function getMatched(pathList: string[], routeList: AppRoute[], matched: Crumb[]): void {
  let data: AppRoute | undefined = routeList.find((item: AppRoute): boolean => item.path == pathList[0] || (item.name + '').toLowerCase() == pathList[0])
  if (data) {
    matched.push(data)
    if (data.children && pathList.length) {
      pathList.shift()
      getMatched(pathList, data.children, matched)
    }
  }
}

/**
 * 通过路由名称判断是否为首页。
 *
 * @param route - 待检查的路由
 * @returns 路由指向首页时为 true
 */
function isDashboard(route?: Crumb): boolean {
  const name: string | symbol | null | undefined = route && route.name
  if (!name) {
    return false
  }
  return String(name).trim() === 'Index'
}

/**
 * 点击面包屑时优先跳转重定向地址，否则进入节点路径。
 *
 * @param item - 目标面包屑节点
 */
function handleLink(item: Crumb): void {
  const {redirect, path}: typeof item = item
  if (redirect) {
    router.push(redirect as string)
    return
  }
  router.push(path)
}

watchEffect((): void => {
  // if you go to the redirect page, do not update the breadcrumbs
  if (route.path.startsWith('/redirect/')) {
    return
  }
  getBreadcrumb()
})
getBreadcrumb()
</script>

<style lang="scss" scoped>
.app-breadcrumb {
  display: flex;
  align-items: center;
  min-width: 0;
  font-size: var(--admin-font-sm);
  color: var(--admin-muted);

  :deep(.el-breadcrumb__inner),
  :deep(.el-breadcrumb__item),
  a, .no-redirect {
    display: inline-flex;
    align-items: center;
    gap: var(--admin-space-1);
    min-width: 0;
    white-space: nowrap;
    color: inherit;
  }

  [aria-current="page"] {
    color: var(--admin-fg);
    font-weight: 600;
  }

  a:hover {
    color: var(--admin-active-fg);
  }
}
</style>
