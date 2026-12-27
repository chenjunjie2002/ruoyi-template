<template>
  <div class="tree-sidebar"
       :class="{ collapsed: collapsed, resizing: isResizing, 'no-initial-transition': isLoadingFromStorage}"
       :style="{ width: sidebarWidth + 'px' }">
    <!-- 右侧拖动条 -->
    <div v-if="!collapsed" class="resize-handle" @mousedown="startResize" @touchstart="startResize"
         :class="{ active: isResizing }"/>
    <div class="tree-header">
      <span class="tree-title" v-show="!collapsed || compact">
        <el-icon><component :is="titleIcon"/></el-icon> {{ title }}
      </span>
      <div class="tree-actions" v-show="!collapsed">
        <el-tooltip :content="isExpandedAll ? '收起全部' : '展开全部'" placement="top" :enterable="false">
          <button type="button" class="tree-action-icon" :aria-label="isExpandedAll ? '收起全部' : '展开全部'"
                  :aria-expanded="isExpandedAll" @click="toggleExpandAll">
            <el-icon><ArrowDown v-if="isExpandedAll"/><ArrowUp v-else/></el-icon>
          </button>
        </el-tooltip>
        <el-tooltip content="刷新" placement="top" :enterable="false">
          <button type="button" class="tree-action-icon" aria-label="刷新" @click="handleRefresh">
            <el-icon><Refresh/></el-icon>
          </button>
        </el-tooltip>
        <slot name="actions"></slot>
      </div>
      <div class="collapse-button-container">
        <el-button
            link
            class="collapse-button"
            :aria-label="collapsed ? '展开' : '收起'"
            :aria-expanded="!collapsed"
            @click="toggleCollapsed"
        >
          <el-icon>
            <ArrowDown v-if="compact && collapsed"/>
            <ArrowUp v-else-if="compact"/>
            <DArrowRight v-else-if="collapsed"/>
            <DArrowLeft v-else/>
          </el-icon>
        </el-button>
      </div>
    </div>

    <div class="tree-search" v-show="!collapsed" v-if="showSearch">
      <el-input v-model="searchKeyword" :placeholder="searchPlaceholder" clearable>
        <template #prefix>
          <el-icon>
            <Search/>
          </el-icon>
        </template>
      </el-input>
    </div>

    <div class="tree-wrap" v-show="!collapsed">
      <el-tree
          ref="treeRef"
          :data="treeData"
          :props="treeProps"
          :expand-on-click-node="expandOnClickNode"
          :filter-node-method="filterNodeMethod"
          :default-expand-all="defaultExpandAll"
          :default-expanded-keys="defaultExpandedKeys"
          :node-key="nodeKey"
          :check-strictly="checkStrictly"
          :show-checkbox="showCheckbox"
          @node-click="onNodeClick"
          @check="onCheck"
          @node-expand="onNodeExpand"
          @node-collapse="onNodeCollapse"
      >
        <template #default="{ node, data }">
          <slot name="node" :node="node" :data="data">
            <span class="tree-node">
              <el-icon class="node-icon" :class="{ branch: data.children?.length }">
                <Folder v-if="data.children && data.children.length"/>
                <Document v-else/>
              </el-icon>
              <span class="node-label" :title="node.label">{{ node.label }}</span>
            </span>
          </slot>
        </template>
      </el-tree>
    </div>
  </div>
</template>

<script setup lang="ts">
import type {Ref, WritableComputedRef, Component, ComponentInternalInstance} from 'vue'
import type {TreeOptionProps} from 'element-plus/es/components/tree/src/tree.type'
import {useMediaQuery} from '@vueuse/core'

/** 标识树节点的字符串或数字键。 */
type TreeKey = string | number
/** 可递归展示的业务节点。 */
interface TreeData {
  /** 树节点标识。 */
  id?: string
  /** 节点标题。 */
  label?: string
  /** 直接子节点。 */
  children?: TreeData[]
}

/** 树面板的查询、勾选、展开和宽度配置。 */
interface TreePanelProps {
  /** 树的业务节点列表。 */
  treeData?: TreeData[]
  /** 面板标题。 */
  title?: string
  /** 标题前的图标。 */
  titleIcon?: string | Component
  /** 是否提供节点搜索。 */
  showSearch?: boolean
  /** 搜索框占位文字。 */
  searchPlaceholder?: string
  /** 是否默认收起面板。 */
  defaultCollapsed?: boolean
  /** 树组件的字段映射。 */
  treeProps?: TreeOptionProps
  /** 节点唯一键的字段名。 */
  nodeKey?: string
  /** 点击行时是否切换展开状态。 */
  expandOnClickNode?: boolean
  /** 是否显示勾选框。 */
  showCheckbox?: boolean
  /** 是否禁止父子勾选联动。 */
  checkStrictly?: boolean
  /** 是否默认展开全部节点。 */
  defaultExpandAll?: boolean
  /** 初始展开的节点键。 */
  defaultExpandedKeys?: TreeKey[]
  /** 展开时的默认宽度。 */
  defaultWidth?: number
  /** 折叠后的宽度。 */
  collapsedWidth?: number
  /** 拖动允许的最小宽度。 */
  minWidth?: number
  /** 拖动允许的最大宽度。 */
  maxWidth?: number
  /** 保存宽度偏好的本地存储键。 */
  storageKey?: string
  /** 是否持久化宽度偏好。 */
  enableStorage?: boolean
  /** 自定义节点筛选规则。 */
  filterMethod?: ((value: string, data: TreeData) => boolean) | null
}

const props: Readonly<Required<TreePanelProps>> = withDefaults(defineProps<TreePanelProps>(), {
  /**
   * 为未传入节点的树创建独立的初始数据。
   *
   * @returns 空节点列表
   */
  treeData: (): TreeData[] => [],
  title: '树形结构',
  titleIcon: 'OfficeBuilding',
  showSearch: true,
  searchPlaceholder: '请输入名称',
  defaultCollapsed: false,
  /**
   * 指定默认的子节点与标签字段。
   *
   * @returns 树字段映射
   */
  treeProps: (): TreeOptionProps => ({children: 'children', label: 'label'}),
  nodeKey: 'id',
  expandOnClickNode: false,
  showCheckbox: false,
  checkStrictly: false,
  defaultExpandAll: false,
  /**
   * 为当前树创建默认展开键集合。
   *
   * @returns 空键列表
   */
  defaultExpandedKeys: (): TreeKey[] => [],
  defaultWidth: 220,
  collapsedWidth: 44,
  minWidth: 180,
  maxWidth: 400,
  storageKey: 'tree-sidebar-width',
  enableStorage: true,
  filterMethod: null
})

/** 勾选变化后的节点及键集合。 */
interface CheckedInfo {
  /** 本次勾选后的节点数据。 */
  checkedNodes: TreeData[]
  /** 本次勾选后的键列表。 */
  checkedKeys: TreeKey[]
}

/** 面板状态和树节点交互通知。 */
interface TreePanelEvents {
  /** 通知父组件面板收起状态发生变化。 */
  (event: 'collapsed-change', value: boolean): void
  /** 同步树节点的全部展开状态。 */
  (event: 'expanded-all-change', value: boolean): void
  /** 请求父组件刷新树数据。 */
  (event: 'refresh'): void
  /** 通知父组件点击的树节点。 */
  (event: 'node-click', data: TreeData, node: TreeNode, click: MouseEvent): void
  /** 报告本次勾选后的节点与选中键。 */
  (event: 'check', data: TreeData, checked: CheckedInfo): void
  /** 通知父组件节点已展开。 */
  (event: 'node-expand', data: TreeData, node: TreeNode, instance: ComponentInternalInstance | null): void
  /** 通知父组件节点已收起。 */
  (event: 'node-collapse', data: TreeData, node: TreeNode, instance: ComponentInternalInstance | null): void
  /** 通知父组件当前搜索关键字。 */
  (event: 'search', keyword: string): void
}

const emit: TreePanelEvents = defineEmits<TreePanelEvents>()
/** 用于递归切换展开状态的树节点实例。 */
interface TreeNode {
  /** 节点当前是否展开。 */
  expanded?: boolean
  /** 直接子节点实例。 */
  childNodes?: TreeNode[]
}
/** 树面板调用的底层树控件能力。 */
interface TreeControl {
  /** 整棵树的根节点。 */
  root: TreeNode
  /** 按关键字筛选树中的节点。 */
  filter: (value: string) => void
  /** 指定或清空当前节点键。 */
  setCurrentKey: (key: TreeKey | null) => void
  /** 获取当前节点键。 */
  getCurrentKey: () => TreeKey | null
  /** 获取当前业务节点。 */
  getCurrentNode: () => TreeData | null
  /** 按键设置全部勾选项。 */
  setCheckedKeys: (keys: TreeKey[]) => void
  /** 读取已勾选节点的键。 */
  getCheckedKeys: () => TreeKey[]
  /** 读取已勾选的业务节点。 */
  getCheckedNodes: () => TreeData[]
}
const treeRef: Ref<TreeControl | null> = ref<TreeControl | null>(null)

// 响应式数据
const searchKeyword: Ref<string> = ref<string>('')
const compact: ReturnType<typeof useMediaQuery> = useMediaQuery('(max-width: 768px)')
const desktopCollapsed: Ref<boolean> = ref<boolean>(props.defaultCollapsed)
const phoneCollapsed: Ref<boolean> = ref<boolean>(true)
const collapsed: WritableComputedRef<boolean> = computed<boolean>({
  /**
   * 读取当前屏幕尺寸下的侧栏收起状态。
   *
   * @returns 当前是否收起
   */
  get: (): boolean => compact.value ? phoneCollapsed.value : desktopCollapsed.value,
  /**
   * 分别记住窄屏和桌面端的面板状态。
   *
   * @param value - 是否收起面板
   */
  set: (value: boolean): void => {
    if (compact.value) phoneCollapsed.value = value
    else desktopCollapsed.value = value
  }
})
const sidebarWidth: Ref<number> = ref<number>(collapsed.value ? props.collapsedWidth : props.defaultWidth)
const isResizing: Ref<boolean> = ref<boolean>(false)
const startX: Ref<number> = ref<number>(0)
const startWidth: Ref<number> = ref<number>(0)
const saveWidthTimer: Ref<NodeJS.Timeout | null> = ref<NodeJS.Timeout | null>(null)
const rafId: Ref<number | null> = ref<number | null>(null)
const isLoadingFromStorage: Ref<boolean> = ref<boolean>(false)
const expandedAll: Ref<boolean> = ref<boolean>(props.defaultExpandAll)

// 计算属性
const isExpandedAll: WritableComputedRef<boolean> = computed<boolean>({
  /**
   * 读取整棵树的展开开关。
   *
   * @returns 是否全部展开
   */
  get: (): boolean => expandedAll.value,
  /**
   * 更新整棵树的展开开关。
   *
   * @param val - 是否全部展开
   */
  set: (val: boolean): void => {
    expandedAll.value = val
  }
})

// 节点过滤方法
/**
 * 优先使用外部筛选规则，否则按节点标签筛选。
 *
 * @param value - 搜索文本
 * @param data - 当前节点数据
 * @returns 节点是否满足条件
 */
function filterNodeMethod(value: string, data: TreeData): boolean {
  if (props.filterMethod) {
    return props.filterMethod(value, data)
  }
  if (!value) return true
  return !!data.label && data.label.indexOf(value) !== -1
}

// 监听折叠状态
watch(collapsed, (newVal: boolean, oldVal: boolean): void => {
  if (newVal !== oldVal) {
    handleCollapseChange(newVal)
    emit('collapsed-change', newVal)
  }
})

// 监听内部展开状态变化，触发实际树的展开/收起
watch(expandedAll, (newVal: boolean): void => {
  nextTick((): void => {
    if (newVal) {
      expandAllNodes()
    } else {
      collapseAllNodes()
    }
  })
  emit('expanded-all-change', newVal)
})

// 监听搜索关键词
watch(searchKeyword, (val: string): void => {
  if (treeRef.value) {
    treeRef.value.filter(val)
    emit('search', val)
  }
})

// 清理定时器和动画帧
/** 清除面板尺寸更新任务及拖动中的监听。 */
function cleanup(): void {
  if (rafId.value) {
    cancelAnimationFrame(rafId.value)
    rafId.value = null
  }
  if (saveWidthTimer.value) {
    clearTimeout(saveWidthTimer.value)
    saveWidthTimer.value = null
  }
}

// 处理收起/展开状态变化
/**
 * 收起时保留原宽度，重新展开时恢复面板布局。
 *
 * @param isCollapsed - 是否已收起
 */
function handleCollapseChange(isCollapsed: boolean): void {
  if (isCollapsed) {
    saveWidthToStorage()
    sidebarWidth.value = props.collapsedWidth
  } else {
    const savedWidth: number | null = getSavedWidth()
    sidebarWidth.value = savedWidth !== null ? savedWidth : props.defaultWidth
  }
}

// 获取保存的宽度
/**
 * 从本地存储读取上次保存的面板宽度。
 *
 * @returns 有效宽度，未启用存储或无法读取时为 null
 */
function getSavedWidth(): number | null {
  if (!props.enableStorage) {
    return null
  }
  try {
    const savedWidth: string | null = localStorage.getItem(props.storageKey)
    if (savedWidth) {
      const width: number = parseInt(savedWidth, 10)
      if (!isNaN(width) && width >= props.minWidth && width <= props.maxWidth) {
        return width
      }
    }
  } catch (error: unknown) {
    console.warn(`Failed to load sidebar width from storage with key ${props.storageKey}:`, error)
  }
  return null
}

// 保存宽度到本地存储
/** 在启用存储且面板展开时保存宽度。 */
function saveWidthToStorage(): void {
  if (collapsed.value || !props.enableStorage) return
  try {
    localStorage.setItem(props.storageKey, sidebarWidth.value.toString())
  } catch (error: unknown) {
    console.warn(`Failed to save sidebar width to storage with key ${props.storageKey}:`, error)
  }
}

// 切换侧边栏收起/展开状态
/** 在展开和收起之间切换侧栏。 */
function toggleCollapsed(): void {
  collapsed.value = !collapsed.value
}

// 切换展开/折叠所有节点
/** 切换树节点的全部展开状态。 */
function toggleExpandAll(): void {
  expandedAll.value = !expandedAll.value
}

// 展开所有节点
/** 将树中的可展开节点全部展开。 */
function expandAllNodes(): void {
  if (!treeRef.value) return
  const allNodes: TreeNode[] = getAllNodes(treeRef.value.root)
  allNodes.forEach((node: TreeNode): void => {
    if (node.expanded !== undefined && !node.expanded) {
      node.expanded = true
    }
  })
}

// 获取所有节点
/**
 * 从根节点开始递归收集树节点。
 *
 * @param rootNode - 遍历起点
 * @returns 包含遍历起点的节点列表
 */
function getAllNodes(rootNode: TreeNode): TreeNode[] {
  const nodes: TreeNode[] = []
  // 把当前节点和它的后代追加到列表。
  function traverse(node: TreeNode): void {
    if (!node) return
    nodes.push(node)
    if (node.childNodes && node.childNodes.length) {
      node.childNodes.forEach((child: TreeNode): void => traverse(child))
    }
  }
  traverse(rootNode)
  return nodes
}

// 收起所有节点
/** 收起树中的展开节点。 */
function collapseAllNodes(): void {
  if (!treeRef.value) return
  const allNodes: TreeNode[] = getAllNodes(treeRef.value.root)
  allNodes.forEach((node: TreeNode): void => {
    if (node.expanded !== undefined && node.expanded) {
      node.expanded = false
    }
  })
}

// 处理刷新操作
/** 请求父组件刷新树数据。 */
function handleRefresh(): void {
  emit('refresh')
}

// 节点点击事件
/**
 * 把点击的节点信息转交给父组件。
 *
 * @param data - 节点业务数据
 * @param node - 树节点实例
 * @param _instance - 树组件提供的内部实例
 * @param e - 原始点击事件
 */
function onNodeClick(data: TreeData, node: TreeNode, _instance: ComponentInternalInstance | null, e: MouseEvent): void {
  emit('node-click', data, node, e)
}

// 复选框选中事件
/**
 * 通知父组件节点勾选结果。
 *
 * @param data - 本次操作的节点数据
 * @param checkedInfo - 当前勾选节点及其键
 */
function onCheck(data: TreeData, checkedInfo: CheckedInfo): void {
  emit('check', data, checkedInfo)
}

// 节点展开事件
/**
 * 转发节点展开通知。
 *
 * @param data - 节点业务数据
 * @param node - 展开的节点
 * @param instance - 树组件内部实例
 */
function onNodeExpand(data: TreeData, node: TreeNode, instance: ComponentInternalInstance | null): void {
  emit('node-expand', data, node, instance)
}

// 节点折叠事件
/**
 * 转发节点收起通知。
 *
 * @param data - 节点业务数据
 * @param node - 收起的节点
 * @param instance - 树组件内部实例
 */
function onNodeCollapse(data: TreeData, node: TreeNode, instance: ComponentInternalInstance | null): void {
  emit('node-collapse', data, node, instance)
}

/**
 * 按键指定当前节点，传 null 可清除定位。
 *
 * @param key - 待定位的键
 */
function setCurrentKey(key: TreeKey | null): void {
  if (treeRef.value) {
    treeRef.value.setCurrentKey(key)
  }
}

/**
 * 获取当前定位的节点。
 *
 * @returns 节点业务数据，未定位时为 null
 */
function getCurrentNode(): TreeData | null {
  if (treeRef.value) {
    return treeRef.value.getCurrentNode()
  }
  return null
}

/**
 * 获取当前定位节点的键。
 *
 * @returns 当前节点键，未定位时为 null
 */
function getCurrentKey(): TreeKey | null {
  if (treeRef.value) {
    return treeRef.value.getCurrentKey()
  }
  return null
}

/**
 * 在允许勾选时按键设置选中节点。
 *
 * @param keys - 需要勾选的节点键
 */
function setCheckedKeys(keys: TreeKey[]): void {
  if (treeRef.value && props.showCheckbox) {
    treeRef.value.setCheckedKeys(keys)
  }
}

/**
 * 读取当前已勾选节点的键。
 *
 * @returns 已勾选键列表，未开启勾选时为空
 */
function getCheckedKeys(): TreeKey[] {
  if (treeRef.value && props.showCheckbox) {
    return treeRef.value.getCheckedKeys()
  }
  return []
}

/**
 * 读取已勾选节点的数据。
 *
 * @returns 已勾选业务节点，未开启勾选时为空
 */
function getCheckedNodes(): TreeData[] {
  if (treeRef.value && props.showCheckbox) {
    return treeRef.value.getCheckedNodes()
  }
  return []
}

/** 清空搜索框并取消节点筛选。 */
function clearSearch(): void {
  searchKeyword.value = ""
  if (treeRef.value) {
    treeRef.value.filter("")
  }
}

/**
 * 设置搜索关键字，联动更新可见节点。
 *
 * @param value - 新的筛选文本
 */
function filter(value: string): void {
  searchKeyword.value = value
}

/**
 * 记录面板拖动起点并绑定后续移动事件。
 *
 * @param e - 鼠标按下或触摸开始事件
 */
function startResize(e: MouseEvent | TouchEvent): void {
  e.preventDefault()
  e.stopPropagation()
  isResizing.value = true
  startX.value = 'touches' in e ? e.touches[0].clientX : e.clientX
  startWidth.value = sidebarWidth.value

  if (e.type === 'mousedown') {
    document.addEventListener('mousemove', handleResizeMove)
    document.addEventListener('mouseup', stopResize)
  } else {
    document.addEventListener('touchmove', handleResizeMove, {passive: false})
    document.addEventListener('touchend', stopResize)
  }
  disableUserSelect()
}

/**
 * 根据指针移动距离在允许范围内调整面板宽度。
 *
 * @param e - 鼠标或触摸移动事件
 */
function handleResizeMove(e: MouseEvent | TouchEvent): void {
  if (!isResizing.value) return
  if (rafId.value) {
    cancelAnimationFrame(rafId.value)
  }
  rafId.value = requestAnimationFrame((): void => {
    e.preventDefault()
    e.stopPropagation()
    const clientX: number = 'touches' in e ? e.touches[0].clientX : e.clientX
    const deltaX: number = clientX - startX.value
    const newWidth: number = startWidth.value + deltaX
    const clampedWidth: number = Math.max(props.minWidth, Math.min(props.maxWidth, newWidth))
    if (Math.abs(clampedWidth - sidebarWidth.value) >= 1) {
      sidebarWidth.value = clampedWidth
    }
  })
}

/** 结束宽度调整，解绑拖动监听并恢复页面文本选择。 */
function stopResize(): void {
  if (!isResizing.value) return
  isResizing.value = false
  if (rafId.value) {
    cancelAnimationFrame(rafId.value)
    rafId.value = null
  }
  startX.value = 0
  startWidth.value = 0
  document.removeEventListener('mousemove', handleResizeMove)
  document.removeEventListener('mouseup', stopResize)
  document.removeEventListener('touchmove', handleResizeMove)
  document.removeEventListener('touchend', stopResize)
  enableUserSelect()
  saveWidthToStorage()
}

/** 调整面板宽度期间暂时禁止文本选择所需的样式。 */
type SelectionStyle = CSSStyleDeclaration & {
  /** Firefox 的文本选择样式。 */
  mozUserSelect?: string,
  /** 微软浏览器的文本选择样式。 */
  msUserSelect?: string
}
/** 拖动分隔条时禁止页面文本选中。 */
function disableUserSelect(): void {
  const bodyStyle: SelectionStyle = document.body.style
  bodyStyle.userSelect = 'none'
  bodyStyle.webkitUserSelect = 'none'
  bodyStyle.mozUserSelect = 'none'
  bodyStyle.msUserSelect = 'none'
}

/** 移除拖动期间的文本选择限制。 */
function enableUserSelect(): void {
  const bodyStyle: SelectionStyle = document.body.style
  bodyStyle.userSelect = ''
  bodyStyle.webkitUserSelect = ''
  bodyStyle.mozUserSelect = ''
  bodyStyle.msUserSelect = ''
}

/** 将面板宽度恢复为默认值并按配置保存。 */
function resetWidth(): void {
  sidebarWidth.value = props.defaultWidth
  saveWidthToStorage()
}

/**
 * 读取当前面板宽度。
 *
 * @returns 宽度像素值
 */
function getCurrentWidth(): number {
  return sidebarWidth.value
}

/**
 * 仅应用处于允许区间内的新宽度。
 *
 * @param width - 目标宽度，单位为像素
 */
function setWidth(width: number): void {
  if (typeof width === 'number' && width >= props.minWidth && width <= props.maxWidth) {
    sidebarWidth.value = width
    if (!collapsed.value) {
      saveWidthToStorage()
    }
  }
}

defineExpose({
  setCurrentKey,
  getCurrentNode,
  getCurrentKey,
  setCheckedKeys,
  getCheckedKeys,
  getCheckedNodes,
  clearSearch,
  filter,
  resetWidth,
  getCurrentWidth,
  setWidth,
  expandAllNodes,
  collapseAllNodes,
  toggleCollapsed,
  treeRef
})

onMounted((): void => {
  isLoadingFromStorage.value = true
  if (!collapsed.value && props.enableStorage) {
    const savedWidth: number | null = getSavedWidth()
    if (savedWidth !== null) {
      sidebarWidth.value = savedWidth
    }
  }
  nextTick((): void => {
    isLoadingFromStorage.value = false
  })
  if (expandedAll.value) {
    nextTick((): void => {
      expandAllNodes()
    })
  }
})

onBeforeUnmount((): void => {
  cleanup()
})
</script>

<style lang="scss" scoped>
@use '../../../../shared/platinum';

.tree-sidebar {
  flex-shrink: 0;
  width: 220px;
  background: var(--glass-sheen), var(--glass-panel);
  box-shadow: var(--glass-shadow);
  border: 1px solid var(--glass-edge);
  border-radius: var(--admin-panel-radius);
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  grid-template-rows: auto auto minmax(0, 1fr);
  align-content: start;
  overflow: hidden;
  position: relative;
  transition: width 0.25s ease;

  @media (min-width: 769px) {
    // 由工作区决定高度，长树只滚动节点区，保留顶部检索和调整宽度的手柄。
    contain: size;
    align-self: stretch;

    &.collapsed {
      .tree-header { padding-inline: 0; justify-content: center; }
      .collapse-button-container { margin-inline: 0; }
    }
  }

  &.resizing {
    transition: none;
    will-change: width;

    * {
      pointer-events: none !important;
    }
  }

  &.no-initial-transition {
    transition: none;
  }
}

.resize-handle {
  grid-area: 1 / 2 / 4 / 3;
  width: 6px;
  cursor: col-resize;
  z-index: 20;
  background: transparent;
  transition: background 0.2s;

  &:hover {
    background: var(--admin-active-bg);
  }

  &.active {
    background: var(--el-color-primary);
  }
}

.collapse-button-container {
  margin-inline-start: auto;
  display: flex;
  align-items: center;

  .tree-sidebar.resizing & { pointer-events: none; }
}

.tree-header {
  display: flex;
  align-items: center;
  padding-inline: .5rem .125rem;
  min-height: 46px;
  border-bottom: 1px solid var(--glass-line);
  flex-shrink: 0;

  .tree-title {
    flex: 1;
    min-width: 0;
    font-size: var(--admin-font-sm);
    font-weight: 600;
    color: var(--admin-fg);
    white-space: nowrap;
    overflow: hidden;
    display: flex;
    align-items: center;
    gap: .3rem;

    .el-icon {
      flex: none;
      color: var(--mac-blue);
      font-size: 1rem;
    }
  }

  .tree-actions {
    display: flex;
    align-items: center;
  }

  .tree-action-icon, .collapse-button {
    display: grid;
    place-items: center;
    border: 0;
    padding: 0;
    width: 1.75rem;
    height: 2rem;
    border-radius: var(--admin-radius);
    font-size: .925rem;
    color: var(--mac-blue);
    background: transparent;
    cursor: pointer;
    transition: background-color .18s, box-shadow .18s;

    &:hover { @include platinum.liquid-hover; }
  }

  .tree-action-icon:last-of-type { color: var(--mac-teal); }
  .collapse-button { color: var(--mac-violet); }
}

.tree-search {
  padding: 10px 10px 4px;
  flex-shrink: 0;
}

.tree-wrap {
  flex: 1;
  overflow-y: auto;
  padding: 6px 6px 12px;

  .tree-sidebar.resizing & {
    overflow: hidden;
  }

  :deep(.el-tree) {
    background: transparent;
  }

  :deep(.el-tree-node__content) {
    min-height: 34px;
    border-radius: var(--admin-radius);
    margin-bottom: 1px;

    &:hover { @include platinum.liquid-hover(var(--admin-radius)); }
  }

  :deep(.el-tree-node.is-current > .el-tree-node__content) {
    @include platinum.liquid-selection;
    --admin-active-fg: var(--liquid-ink);
    font-weight: 600;
  }
}

.tree-node {
  display: flex;
  align-items: center;
  gap: 5px;
  font-size: 13px;
  overflow: hidden;

  .node-icon {
    font-size: 15px;
    color: var(--mac-cyan);
    flex-shrink: 0;
    &.branch { color: var(--mac-blue); }
  }

  .node-label {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}

@media (max-width: 768px) {
  .tree-sidebar {
    width: 100% !important;
    grid-template-columns: minmax(0, 1fr);
  }

  .resize-handle {
    display: none;
  }

  .tree-header :is(.tree-action-icon, .collapse-button) {
    height: 44px;
    width: 44px;
  }

  .tree-wrap :deep(.el-tree-node__content) { min-height: 44px; }

  .tree-wrap {
    max-height: 30dvh;
  }
}
</style>
