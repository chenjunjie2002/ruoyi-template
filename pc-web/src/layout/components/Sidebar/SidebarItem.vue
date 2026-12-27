<template>
  <div v-if="!item.hidden">
    <template
        v-if="hasOneShowingChild(item.children, item) && (!onlyOneChild.children || onlyOneChild.noShowingChildren) && !item.alwaysShow">
      <app-link v-if="onlyOneChild.meta" :to="resolvePath(onlyOneChild.path, onlyOneChild.query)">
        <el-menu-item :index="resolvePath(onlyOneChild.path)" :class="{ 'submenu-title-noDropdown': !isNest }">
          <svg-icon class="nav-symbol" :icon-class="onlyOneChild.meta.icon || (item.meta && item.meta.icon)"/>
          <template #title><span class="menu-title"
                                 :title="hasTitle(onlyOneChild.meta.title)">{{ onlyOneChild.meta.title }}</span>
          </template>
        </el-menu-item>
      </app-link>
    </template>

    <el-sub-menu v-else ref="subMenu" :index="basePath" teleported>
      <template v-if="item.meta" #title>
        <svg-icon class="nav-symbol" :icon-class="item.meta && item.meta.icon"/>
        <span class="menu-title" :title="hasTitle(item.meta.title)">{{ item.meta.title }}</span>
      </template>

      <sidebar-item
          v-for="(child, index) in item.children"
          :key="child.path + index"
          :is-nest="true"
          :item="child"
          :base-path="resolvePath(child.path)"
          class="nest-menu"
      />
    </el-sub-menu>
  </div>
</template>

<script setup lang="ts">
import type {Ref, PropType} from 'vue'
import type {LocationQueryRaw} from 'vue-router'
import {isExternal} from '@/utils/validate'
import AppLink from './Link.vue'
import {getNormalPath} from '@/utils/ruoyi'

const props: {
  /** 当前菜单节点。 */
  readonly item: SidebarEntry;
  /** 是否为嵌套层级。 */
  readonly isNest: boolean;
  /** 父级菜单路径。 */
  readonly basePath: string
} = defineProps({
  // route object
  item: {
    type: Object as PropType<SidebarEntry>,
    required: true
  },
  isNest: {
    type: Boolean,
    default: false
  },
  basePath: {
    type: String,
    default: ''
  }
})

/** 用于侧栏层级和导航地址解析的菜单节点。 */
interface SidebarEntry {
  /** 当前节点路径。 */
  path: string
  /** 是否从菜单中隐藏。 */
  hidden?: boolean
  /** 只有一个子项时是否仍展示父项。 */
  alwaysShow?: boolean
  /** 默认查询参数的 JSON 文本。 */
  query?: string
  /** 菜单展示信息。 */
  meta?: {
    /** 节点标题。 */
    title?: string,
    /** 图标名称。 */
    icon?: string
  }
  /** 是否没有可展示的子项。 */
  noShowingChildren?: boolean
  /** 直接下级菜单。 */
  children?: SidebarEntry[]
}

const onlyOneChild: Ref<SidebarEntry> = ref<SidebarEntry>({path: ''})

/**
 * 检查当前菜单能否直接展示唯一可见项，并记录该项。
 *
 * @param children - 所有子菜单
 * @param parent - 上级菜单
 * @returns 可直接展示单项时为 true
 */
function hasOneShowingChild(children: SidebarEntry[] = [], parent: SidebarEntry): boolean {
  if (!children) {
    children = []
  }
  const showingChildren: SidebarEntry[] = children.filter((item: SidebarEntry): boolean => {
    if (item.hidden) {
      return false
    }
    onlyOneChild.value = item
    return true
  })

  // When there is only one child router, the child router is displayed by default
  if (showingChildren.length === 1) {
    return true
  }

  // Show parent if there are no child router to display
  if (showingChildren.length === 0) {
    onlyOneChild.value = {...parent, path: '', noShowingChildren: true}
    return true
  }

  return false
}

/**
 * 在父菜单路径下解析子路由，保留外链地址。
 *
 * @param routePath - 菜单路由片段
 * @returns 完整导航地址
 */
function resolvePath(routePath: string): string
/**
 * 解析带有默认查询参数的菜单地址。
 *
 * @param routePath - 菜单路由片段
 * @param routeQuery - 可选的查询参数 JSON 文本
 * @returns 地址字符串或包含路径及参数的路由对象
 */
function resolvePath(routePath: string, routeQuery?: string): string | {path: string, query: LocationQueryRaw}
/**
 * 保留外链，拼接内部菜单路径并解析可选查询参数。
 *
 * @param routePath - 菜单路由片段
 * @param routeQuery - 可选的查询参数 JSON 文本
 * @returns 可直接交给导航组件的目标
 */
function resolvePath(routePath: string, routeQuery?: string): string | { path: string; query: LocationQueryRaw } {
  if (isExternal(routePath)) {
    return routePath
  }
  if (isExternal(props.basePath)) {
    return props.basePath
  }
  if (routeQuery) {
    const query: LocationQueryRaw = JSON.parse(routeQuery)
    return {path: getNormalPath(props.basePath + '/' + routePath), query: query}
  }
  return getNormalPath(props.basePath + '/' + routePath)
}

/**
 * 仅为较长的菜单标题提供完整提示。
 *
 * @param title - 原始菜单标题
 * @returns 超过五个字符时返回原文，否则返回空字符串
 */
function hasTitle(title: string = ''): string {
  if (title.length > 5) {
    return title
  } else {
    return ""
  }
}
</script>
