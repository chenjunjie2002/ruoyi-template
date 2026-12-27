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

type TreeKey = string | number
interface TreeData {
  id?: string
  label?: string
  children?: TreeData[]
}

interface TreePanelProps {
  treeData?: TreeData[]
  title?: string
  titleIcon?: string | Component
  showSearch?: boolean
  searchPlaceholder?: string
  defaultCollapsed?: boolean
  treeProps?: TreeOptionProps
  nodeKey?: string
  expandOnClickNode?: boolean
  showCheckbox?: boolean
  checkStrictly?: boolean
  defaultExpandAll?: boolean
  defaultExpandedKeys?: TreeKey[]
  defaultWidth?: number
  collapsedWidth?: number
  minWidth?: number
  maxWidth?: number
  storageKey?: string
  enableStorage?: boolean
  filterMethod?: ((value: string, data: TreeData) => boolean) | null
}

const props: Readonly<Required<TreePanelProps>> = withDefaults(defineProps<TreePanelProps>(), {
  treeData: (): TreeData[] => [],
  title: '树形结构',
  titleIcon: 'OfficeBuilding',
  showSearch: true,
  searchPlaceholder: '请输入名称',
  defaultCollapsed: false,
  treeProps: (): TreeOptionProps => ({children: 'children', label: 'label'}),
  nodeKey: 'id',
  expandOnClickNode: false,
  showCheckbox: false,
  checkStrictly: false,
  defaultExpandAll: false,
  defaultExpandedKeys: (): TreeKey[] => [],
  defaultWidth: 220,
  collapsedWidth: 44,
  minWidth: 180,
  maxWidth: 400,
  storageKey: 'tree-sidebar-width',
  enableStorage: true,
  filterMethod: null
})

interface CheckedInfo {
  checkedNodes: TreeData[]
  checkedKeys: TreeKey[]
}

interface TreePanelEvents {
  (event: 'collapsed-change', value: boolean): void
  (event: 'expanded-all-change', value: boolean): void
  (event: 'refresh'): void
  (event: 'node-click', data: TreeData, node: TreeNode, click: MouseEvent): void
  (event: 'check', data: TreeData, checked: CheckedInfo): void
  (event: 'node-expand', data: TreeData, node: TreeNode, instance: ComponentInternalInstance | null): void
  (event: 'node-collapse', data: TreeData, node: TreeNode, instance: ComponentInternalInstance | null): void
  (event: 'search', keyword: string): void
}

const emit: TreePanelEvents = defineEmits<TreePanelEvents>()
interface TreeNode {
  expanded?: boolean
  childNodes?: TreeNode[]
}
interface TreeControl {
  root: TreeNode
  filter: (value: string) => void
  setCurrentKey: (key: TreeKey | null) => void
  getCurrentKey: () => TreeKey | null
  getCurrentNode: () => TreeData | null
  setCheckedKeys: (keys: TreeKey[]) => void
  getCheckedKeys: () => TreeKey[]
  getCheckedNodes: () => TreeData[]
}
const treeRef: Ref<TreeControl | null> = ref<TreeControl | null>(null)

// 响应式数据
const searchKeyword: Ref<string> = ref<string>('')
const compact: ReturnType<typeof useMediaQuery> = useMediaQuery('(max-width: 768px)')
const desktopCollapsed: Ref<boolean> = ref<boolean>(props.defaultCollapsed)
const phoneCollapsed: Ref<boolean> = ref<boolean>(true)
const collapsed: WritableComputedRef<boolean> = computed<boolean>({
  get: (): boolean => compact.value ? phoneCollapsed.value : desktopCollapsed.value,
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
  get: (): boolean => expandedAll.value,
  set: (val: boolean): void => {
    expandedAll.value = val
  }
})

// 节点过滤方法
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
function saveWidthToStorage(): void {
  if (collapsed.value || !props.enableStorage) return
  try {
    localStorage.setItem(props.storageKey, sidebarWidth.value.toString())
  } catch (error: unknown) {
    console.warn(`Failed to save sidebar width to storage with key ${props.storageKey}:`, error)
  }
}

// 切换侧边栏收起/展开状态
function toggleCollapsed(): void {
  collapsed.value = !collapsed.value
}

// 切换展开/折叠所有节点
function toggleExpandAll(): void {
  expandedAll.value = !expandedAll.value
}

// 展开所有节点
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
function getAllNodes(rootNode: TreeNode): TreeNode[] {
  const nodes: TreeNode[] = []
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
function handleRefresh(): void {
  emit('refresh')
}

// 节点点击事件
function onNodeClick(data: TreeData, node: TreeNode, _instance: ComponentInternalInstance | null, e: MouseEvent): void {
  emit('node-click', data, node, e)
}

// 复选框选中事件
function onCheck(data: TreeData, checkedInfo: CheckedInfo): void {
  emit('check', data, checkedInfo)
}

// 节点展开事件
function onNodeExpand(data: TreeData, node: TreeNode, instance: ComponentInternalInstance | null): void {
  emit('node-expand', data, node, instance)
}

// 节点折叠事件
function onNodeCollapse(data: TreeData, node: TreeNode, instance: ComponentInternalInstance | null): void {
  emit('node-collapse', data, node, instance)
}

function setCurrentKey(key: TreeKey | null): void {
  if (treeRef.value) {
    treeRef.value.setCurrentKey(key)
  }
}

function getCurrentNode(): TreeData | null {
  if (treeRef.value) {
    return treeRef.value.getCurrentNode()
  }
  return null
}

function getCurrentKey(): TreeKey | null {
  if (treeRef.value) {
    return treeRef.value.getCurrentKey()
  }
  return null
}

function setCheckedKeys(keys: TreeKey[]): void {
  if (treeRef.value && props.showCheckbox) {
    treeRef.value.setCheckedKeys(keys)
  }
}

function getCheckedKeys(): TreeKey[] {
  if (treeRef.value && props.showCheckbox) {
    return treeRef.value.getCheckedKeys()
  }
  return []
}

function getCheckedNodes(): TreeData[] {
  if (treeRef.value && props.showCheckbox) {
    return treeRef.value.getCheckedNodes()
  }
  return []
}

function clearSearch(): void {
  searchKeyword.value = ""
  if (treeRef.value) {
    treeRef.value.filter("")
  }
}

function filter(value: string): void {
  searchKeyword.value = value
}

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

type SelectionStyle = CSSStyleDeclaration & {mozUserSelect?: string, msUserSelect?: string}
function disableUserSelect(): void {
  const bodyStyle: SelectionStyle = document.body.style
  bodyStyle.userSelect = 'none'
  bodyStyle.webkitUserSelect = 'none'
  bodyStyle.mozUserSelect = 'none'
  bodyStyle.msUserSelect = 'none'
}

function enableUserSelect(): void {
  const bodyStyle: SelectionStyle = document.body.style
  bodyStyle.userSelect = ''
  bodyStyle.webkitUserSelect = ''
  bodyStyle.mozUserSelect = ''
  bodyStyle.msUserSelect = ''
}

function resetWidth(): void {
  sidebarWidth.value = props.defaultWidth
  saveWidthToStorage()
}

function getCurrentWidth(): number {
  return sidebarWidth.value
}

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
