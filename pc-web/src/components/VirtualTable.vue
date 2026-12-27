<template>
  <div ref="host" class="virtual-table"
       :class="{ 'is-tree': treeColumn, 'is-card-list': cards, 'two-fields': twoFields, 'is-wide': wide, 'has-row-click': selectOnClick || highlight }"
       :style="treeColumn && cards ? {'--tree-title-height': cardLineHeight + 'px'} : undefined"
       :tabindex="maxScroll > 0 ? 0 : undefined"
       @keydown.self="scrollByKey">
    <div v-if="!externalTools" ref="toolbar" class="table-inline-tools">
      <right-toolbar :columns="columnMenu" :search="false" :refresh="false"/>
    </div>
    <div v-if="failure" class="table-empty table-error" role="status">
      <el-icon aria-hidden="true"><Lock v-if="failure === 'forbidden'"/><Warning v-else/></el-icon>
      <span>{{ failure === 'forbidden' ? '无权限访问' : '加载失败' }}</span>
      <async-button v-if="failure === 'failed'" kind="refresh" @click="emit('retry')">重新加载</async-button>
    </div>
    <el-table-v2
        v-else-if="width > 0"
        ref="table"
        :data="data"
        :columns="layout"
        :row-key="rowKey"
        :width="width"
        :height="height"
        :row-height="rowHeight"
        :header-height="headerHeight"
        :v-scrollbar-size="0"
        :h-scrollbar-size="0"
        :cache="2"
        :indent-size="0"
        :icon-size="18"
        :expand-column-key="treeColumn"
        :default-expanded-row-keys="expanded"
        v-model:expanded-row-keys="expanded"
        :row-class="rowClass"
        :row-props="rowProps"
        :cell-props="cellAttributes"
        :row-event-handlers="rowEvents"
        :sort-by="sortBy"
        :header-cell-props="headerAttributes"
        @column-sort="changeSort"
        @scroll="trackScroll"
        fixed
    >
      <template #empty>
        <div class="table-empty" role="status">
          <el-icon aria-hidden="true"><Search v-if="resetFilters"/><FolderOpened v-else/></el-icon>
          <template v-if="resetFilters">
            <span>没有符合条件的记录</span>
            <el-button link type="primary" @click="resetFilters">重置筛选</el-button>
          </template>
          <span v-else>{{ labels.emptyText }}</span>
        </div>
      </template>
      <template #header-cell="{ column }">
        <div v-if="column.key === 'selection'" class="selection-tools">
          <template v-if="!single">
            <el-checkbox aria-label="全选本页" :model-value="allChecked"
                         :indeterminate="!!pageChecked && !allChecked" :disabled="!selectableRows.length"
                         @change="togglePage(Boolean($event))">{{ cards && width >= 340 ? '全选本页' : '' }}</el-checkbox>
            <el-dropdown trigger="click" :disabled="!selectableRows.length" @command="selectPage">
              <button type="button" class="select-options" aria-label="选择操作" :disabled="!selectableRows.length">
                <el-icon><ArrowDown/></el-icon>
              </button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="all" :disabled="allChecked">全选本页</el-dropdown-item>
                  <el-dropdown-item command="invert">反选本页</el-dropdown-item>
                  <el-dropdown-item command="clear" :disabled="!pageChecked">取消本页选择</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
          <span v-else>选择</span>
        </div>
        <component v-else :is="column.sortable ? 'button' : 'span'" class="column-heading"
                   :class="{'sort-heading': column.sortable}" :type="column.sortable ? 'button' : undefined"
                   :aria-label="column.sortable ? '按' + column.title + '排序' : undefined"
                   :title="column.sortable ? column.title + (sortBy?.key === column.key && sortBy?.order === 'desc' ? '升序排列' : '降序排列') : column.title">
          <i v-if="!cards && (column.icon || column.artwork)" class="heading-icon" aria-hidden="true">
            <svg-icon v-if="column.icon" :icon-class="column.icon" class="column-symbol"/>
            <img v-else :src="column.artwork" class="column-symbol" alt=""/>
          </i>
          <span>{{ column.title }}</span>
          <template v-if="column.sortable">
            <el-icon v-if="sortBy?.key === column.key" aria-hidden="true"><Top/></el-icon>
            <el-icon v-else class="sort-pair" aria-hidden="true"><ArrowUpBold/><ArrowDownBold/></el-icon>
          </template>
        </component>
      </template>
      <template #cell="{ column, rowData, rowIndex }">
        <el-radio v-if="column.key === 'selection' && single" :aria-label="'选择本页第 ' + (rowIndex + 1) + ' 行'"
                  :model-value="selection[0]?.[rowKey] as Key | undefined" :value="rowData[rowKey]" :disabled="!canSelect(rowData)"
                  @click.stop @change="toggleRow(rowData)"><span/></el-radio>
        <el-checkbox
            v-else-if="column.key === 'selection'"
            :aria-label="'选择本页第 ' + (rowIndex + 1) + ' 行'"
            :model-value="checked.has(rowData[rowKey])"
            :disabled="!canSelect(rowData)"
            @click.stop
            @change="toggleRow(rowData)"
        />
        <template v-else>
          <span v-if="column.key === treeColumn && branches[rowIndex]" class="tree-guides" aria-hidden="true"
                :class="{ open: branches[rowIndex].open }">
            <span v-for="(line, depth) in branches[rowIndex].lines" :key="depth" class="tree-segment" :class="line"/>
          </span>
          <div class="virtual-value" :class="{ 'table-actions': column.key === 'actions' }"
               @contextmenu="openContext($event, column)"
               @mouseenter="showFullText" @mouseleave="hideFullText"
               @focusin="showFullText" @focusout="hideFullText" @keydown.esc="hideFullText">
            <template v-if="column.key === 'actions' && rowActions">
              <template v-for="group in [actionsFor(rowData)]" :key="rowData[rowKey]">
                <template v-for="key in group.visible" :key="key">
                  <async-button v-if="key === 'more'" kind="more" title="更多" aria-label="更多"
                                aria-haspopup="menu" :aria-expanded="menuOpen && menuTarget?.row === rowData"
                                @keydown.esc.stop="dismissActions"
                                @click.stop="openActions($event, rowData, group.menu)"/>
                  <async-button v-else :kind="key" :aria-label="buttonActions[key].label"
                                :title="buttonActions[key].label" :disabled="group.commands[key] === null"
                                :action="group.commands[key] || undefined" @click.stop/>
                </template>
              </template>
            </template>
            <slot v-else :name="column.key" :row="rowData" :index="rowIndex">
              <span v-if="column.key === 'index'">{{ rowIndex + 1 }}</span>
              <match-text v-else-if="keyword(String(column.key))" :text="rowData[String(column.key)]" :keyword="keyword(String(column.key))"/>
              <span v-else>{{ rowData[String(column.key)] }}</span>
            </slot>
          </div>
        </template>
      </template>
    </el-table-v2>
    <el-dropdown v-if="menuTarget" ref="actionMenu" class="virtual-menu" virtual-triggering :virtual-ref="menuTarget.anchor"
                 trigger="contextmenu" placement="bottom-end" popper-class="row-action-menu" :show-arrow="false"
                 @visible-change="menuOpen = $event" @command="runCommand">
      <template #dropdown>
        <el-dropdown-menu @keydown.esc.stop="dismissActions">
          <el-dropdown-item v-for="key in menuTarget.keys" :key="key" :command="key"
                            :disabled="!rowActions?.(menuTarget.row)[key]"
                            :class="buttonActions[key].tone" :icon="buttonActions[key].icon">
            {{ buttonActions[key].label }}
          </el-dropdown-item>
        </el-dropdown-menu>
      </template>
    </el-dropdown>
    <el-dropdown v-if="context" ref="contextMenu" class="virtual-menu" virtual-triggering :virtual-ref="context.anchor"
                 trigger="contextmenu" placement="bottom-start" popper-class="table-cell-menu"
                 :show-arrow="false" @command="onCommand">
      <template #dropdown>
        <el-dropdown-menu>
          <el-dropdown-item icon="View" command="expand">查看完整内容</el-dropdown-item>
          <el-dropdown-item v-if="isSupported" icon="DocumentCopy" command="copy">复制</el-dropdown-item>
          <el-dropdown-item icon="Hide" command="hide" :disabled="!canHide">隐藏此列</el-dropdown-item>
          <el-dropdown-item icon="RefreshLeft" command="reset" :disabled="!hiddenKeys.size">恢复默认</el-dropdown-item>
        </el-dropdown-menu>
      </template>
    </el-dropdown>
    <el-dialog v-model="showText" :title="fullText.title" append-to-body destroy-on-close>
      <el-scrollbar max-height="55dvh"><div class="full-text">{{ fullText.text }}</div></el-scrollbar>
      <template #footer>
        <async-button v-if="isSupported" kind="copy" @click="copyText(fullText.text)"/>
      </template>
    </el-dialog>
    <el-tooltip virtual-triggering :virtual-ref="preview?.target" :visible="!!preview"
                :content="preview?.text" placement="top" effect="light" :show-arrow="false"
                :enterable="false" :persistent="false" popper-class="table-value-preview"/>
  </div>
</template>

<script setup lang="ts">
import type {TreeRow} from '@shared/tree-branches'
import type {Ref, ShallowRef, ComputedRef, ModelRef} from 'vue'
import type {ButtonAction} from '@shared/button-actions'
import type {RemovableRef} from '@vueuse/core'
import {treeRows} from '@shared/tree-branches'
import {pageSelection} from '@shared/ui-fields'
import {fieldIcon} from '@shared/field-icons'
import {buttonActions, rowActionOrder} from '@shared/button-actions'
import {useClipboard, useElementSize, useMutationObserver, useResizeObserver, useStorage, useWindowSize} from '@vueuse/core'
import {ElMessage, type SortBy} from 'element-plus'
import useUserStore from '@/store/modules/user'
import type {TableColumnMenu, RowActions, TableColumn} from '@/types/api/common'
import zhCn from 'element-plus/es/locale/lang/zh-cn'

/** 稳定标识表格行的键类型。 */
type Key = string | number
/** 可含子行的业务记录。 */
type Row = Record<string, unknown> & {
  /** 树表中当前记录的下级行。 */
  children?: Row[]
}
/** 共享按钮动作键。 */
type ActionKey = keyof typeof buttonActions
/** 当前行可用、禁用或隐藏的命令。 */
type Commands = RowActions
/** 表格列的业务定义。 */
type Field = TableColumn

/** 虚拟表格的记录、布局和交互配置。 */
interface Props {
  /** 当前需要展示的业务行。 */
  data: Row[]
  /** 区分表格配置与列偏好的标识。 */
  tableId: string
  /** 是否在表格外部提供工具条。 */
  externalTools?: boolean
  /** 唯一行键的字段名。 */
  rowKey: string
  /** 按行返回操作命令及其可用状态。 */
  rowActions?: {
    /**
     * 为指定行解析可用操作。
     *
     * @param row - 当前业务行
     * @returns 按动作名称组织的命令
     */
    run(row: Row): Commands
  }['run']
  /** 业务列定义。 */
  columns: Field[]
  /** 承载树层级与展开图标的列键。 */
  treeColumn?: string
  /** 是否展开所有分支。 */
  expandAll?: boolean
  /** 请求无权访问或加载失败时的展示状态。 */
  failure?: 'forbidden' | 'failed'
  /** 需高亮的字段关键字。 */
  keywords?: Record<string, unknown>
  /** 空结果页使用的筛选重置操作。 */
  resetFilters?: () => void
  /** 是否限制为单选。 */
  single?: boolean
  /** 是否保留其他页面的已选项。 */
  reserveSelection?: boolean
  /** 判断当前行是否可选。 */
  selectable?: (row: Row) => boolean
  /** 点击行时是否切换选中。 */
  selectOnClick?: boolean
  /** 是否高亮当前行。 */
  highlight?: boolean
  /** 受控的排序字段及方向。 */
  sortBy?: SortBy
  /** 为每行提供附加属性的函数。 */
  rowProps?: (params: { rowData: Row, rowIndex: number }) => Record<string, unknown>
  /** 是否启用宽表布局。 */
  wide?: boolean
}
const props: Readonly<Props> = defineProps<Props>()
/** 查询重试、行点击和排序通知。 */
interface TableEvents {
  /** 请求重新加载表格数据。 */
  (event: 'retry'): void
  /** 通知父组件被点击的业务行。 */
  (event: 'row-click', row: Row): void
  /** 报告新的排序列及方向。 */
  (event: 'sort-change', sort: {prop: string, order: string}): void
}
const emit: TableEvents = defineEmits<TableEvents>()
const selection: ModelRef<Row[]> = defineModel<Row[]>('selection', {
  /**
   * 为表格实例创建初始行数据。
   *
   * @returns 空行列表
   */
  default: (): Row[] => []
})
/**
 * 读取字段对应的有效高亮关键字。
 *
 * @param key - 列字段键
 * @returns 可用于高亮的文本，无有效输入时为空字符串
 */
function keyword(key: string): string {
  const term: unknown = props.keywords?.[key]
  return typeof term === 'string' && term.length > 0 ? term : ''
}
const showText: Ref<boolean> = ref<boolean>(false)
const fullText: Ref<{ title: string; text: string }> = ref<{ title: string; text: string }>({title: '', text: ''})
const labels: typeof zhCn.el.table = zhCn.el.table
const host: Ref<HTMLElement | undefined> = ref<HTMLElement>()
const table: Ref<{ scrollToTop: (top: number) => void } | undefined> = ref<{ scrollToTop: (top: number) => void }>()
const {width: hostWidth}: ReturnType<typeof useElementSize> = useElementSize(host)
const {height: screenHeight, width: screenWidth}: ReturnType<typeof useWindowSize> = useWindowSize()
const width: ComputedRef<number> = computed<number>((): number => Math.floor(hostWidth.value))

/**
 * 按操作顺序区分直接展示和收进菜单的行命令。
 *
 * @param row - 当前业务行
 * @returns 命令映射、展示项和更多菜单项
 */
function actionsFor(row: Row): { commands: Partial<Record<ButtonAction, false | (() => unknown) | null>>; visible: ButtonAction[]; menu: ButtonAction[] } {
  const commands: Partial<Record<ButtonAction, false | (() => unknown) | null>> = props.rowActions!(row)
  const available: ButtonAction[] = (Object.keys(commands) as ActionKey[]).filter((key: ButtonAction): boolean => commands[key] === null || !!commands[key])
  return {...rowActionOrder(available), commands}
}

// 全表只挂载一个业务菜单。滚动、翻页、树节点变化时释放锚点，避免复用的行执行上条记录的操作。
const actionMenu: Ref<{handleOpen: () => void, handleClose: () => void} | undefined> = ref<{handleOpen: () => void, handleClose: () => void}>()
const menuTarget: ShallowRef<{row: Row, keys: ActionKey[], anchor: HTMLElement} | undefined> = shallowRef<{row: Row, keys: ActionKey[], anchor: HTMLElement}>()
const menuOpen: Ref<boolean> = ref<boolean>(false)
/**
 * 按触发按钮的位置打开当前行的更多操作菜单。
 *
 * @param event - 点击事件
 * @param row - 触发操作的数据行
 * @param keys - 菜单中应显示的操作键
 * @returns 菜单定位和打开任务
 */
async function openActions(event: MouseEvent, row: Row, keys: ActionKey[]): Promise<void> {
  const anchor: HTMLElement = event.currentTarget as HTMLElement
  const toggling: boolean = menuOpen.value && menuTarget.value?.row === row
  closeContext()
  if (toggling) return
  menuTarget.value = {row, keys, anchor}
  await nextTick()
  if (menuTarget.value?.anchor === anchor && anchor.isConnected) actionMenu.value?.handleOpen()
}

/** 关闭更多操作并尽可能将焦点还给原按钮。 */
function dismissActions(): void {
  const anchor: HTMLElement | undefined = menuTarget.value?.anchor
  closeContext()
  if (anchor?.isConnected) anchor.focus({preventScroll: true})
}

/**
 * 关闭操作菜单并等待可执行的行命令完成。
 *
 * @param key - 选中的操作键
 * @returns 命令执行任务
 */
async function runCommand(key: ActionKey): Promise<void> {
  const target: { row: Row; keys: ActionKey[]; anchor: HTMLElement } | undefined = menuTarget.value
  if (!target || !target.keys.includes(key)) return
  const command: false | (() => unknown) | null | undefined = props.rowActions?.(target.row)[key]
  closeContext()
  if (!command) return
  try {
    await command()
  } catch (error: unknown) {
    if (!(error && typeof error === 'object' && 'notified' in error && error.notified) && error !== 'cancel' && error !== 'close') throw error
  }
}
// 仅存当前账号在这张表隐藏的字段名，新增列默认显示。选择、操作、树节点和最后一列始终可用。
const storageKey: ComputedRef<string> = computed<string>((): string => `ruoyi:columns:${useUserStore().id}:${props.tableId}`)
const hidden: RemovableRef<string[]> = useStorage<string[]>(storageKey, [], undefined, {writeDefaults: false})
const choices: ComputedRef<TableColumn[]> = computed<TableColumn[]>((): TableColumn[] => props.columns.filter((field: Field): boolean | "" | undefined => field.title && field.key !== 'actions' && field.key !== 'selection'))
const hiddenKeys: ComputedRef<Set<string>> = computed<Set<string>>((): Set<string> => {
  const keys: Set<string> = new Set<string>(Array.isArray(hidden.value) ? hidden.value : [])
  if (props.treeColumn) keys.delete(props.treeColumn)
  const data: TableColumn[] = choices.value.filter((field: Field): boolean => field.key !== 'index')
  if (data.length && data.every((field: Field): boolean => keys.has(field.key))) keys.delete(data[0].key)
  return keys
})
/**
 * 检查当前行是否有可展示的操作项。
 *
 * @param row - 当前业务行
 * @returns 至少存在一个可见命令时为 true
 */
function hasRowCommands(row: Row): boolean {
  return Object.values(props.rowActions!(row)).some((command: false | (() => unknown) | null): command is (() => unknown) | null => command !== false && command !== undefined)
      || !!(props.treeColumn && row.children?.some(hasRowCommands))
}

// 没有任何可见操作时把空间留给数据，树形表格也要检查受保护根节点下的子记录。
const fields: ComputedRef<TableColumn[]> = computed<TableColumn[]>((): TableColumn[] => props.columns.filter((field: Field): boolean => {
  if (field.key === 'actions') return !props.rowActions || !props.data.length || props.data.some(hasRowCommands)
  return !field.title || field.key === 'selection' || !hiddenKeys.value.has(field.key)
}))
const columnMenu: ComputedRef<TableColumnMenu> = computed<TableColumnMenu>((): TableColumnMenu => {
  const visibleData: TableColumn[] = choices.value.filter((field: Field): boolean => field.key !== 'index' && !hiddenKeys.value.has(field.key))
  return {
    selection: !props.single && fields.value.some((field: Field): boolean => field.key === 'selection')
      ? {total: checked.value.size, clearable: pageChecked.value,
        // 清空当前页的选择。
        clearPage: (): void => selectPage('clear')
      }
      : undefined,
    items: choices.value.map((field: Field): TableColumnMenu['items'][number] => ({
      key: field.key, label: field.title!, visible: !hiddenKeys.value.has(field.key),
      locked: field.key === props.treeColumn || (visibleData.length === 1 && visibleData[0].key === field.key)
    })),
    // 切换指定列的显示状态。
    toggle(key: string): void {
      const item: TableColumnMenu['items'][number] | undefined = this.items.find((field: TableColumnMenu['items'][number]): boolean => field.key === key)
      if (!item || item.locked) return
      const next: Set<string> = new Set<string>(hiddenKeys.value)
      if (item.visible) next.add(key)
      else next.delete(key)
      hidden.value = [...next]
    },
    // 清除自定义隐藏列，恢复默认列布局。
    reset(): void { hidden.value = [] }
  }
})
defineExpose({columnMenu})

const toolbar: Ref<HTMLElement | undefined> = ref<HTMLElement>()
const {height: toolbarHeight}: ReturnType<typeof useElementSize> = useElementSize(toolbar, {width: 0, height: 0}, {box: 'border-box'})

const cards: ComputedRef<boolean> = computed<boolean>((): boolean => !props.wide && (width.value < Math.max(596, fields.value.length * 82) || (screenWidth.value <= 768 && fields.value.length > 4)))
const twoFields: ComputedRef<boolean> = computed<boolean>((): boolean => cards.value && width.value >= 496)
const hasActions: ComputedRef<boolean> = computed<boolean>((): boolean => fields.value.some((field: Field): boolean => field.key === 'actions'))
const headerHeight: ComputedRef<0 | 38 | 44> = computed<0 | 38 | 44>((): 0 | 38 | 44 => {
  if (!cards.value) return 38
  return fields.value.some((field: Field): boolean | undefined => field.key === 'selection' || field.sortable) ? 44 : 0
})

// V2 需要数值列宽。按可用空间和各列权重分配，累计取整让最后一列正好贴边。
/**
 * 按列用途调整表格宽度分配权重。
 *
 * @param field - 当前列定义
 * @returns 布局时使用的权重
 */
function columnWeight(field: Field): number {
  if (field.key === 'selection') return Math.max(.78, field.weight ?? 1)
  if (field.key === 'actions' && props.rowActions) return Math.max(2.6, field.weight ?? 1)
  return field.weight ?? 1
}
/** 合并宽度和展示属性后的渲染列。 */
interface LayoutColumn extends Field {
  /** 读取单元格数据的字段键。 */
  dataKey: string
  /** 分配给此列的实际宽度。 */
  width: number
  /** 表头图标资源。 */
  artwork: string
  /** 单元格水平对齐方式。 */
  align: 'left' | 'center' | 'right'
  /** 表头样式类。 */
  headerClass: string
  /** 单元格样式类。 */
  class: string
}
const layout: ComputedRef<LayoutColumn[]> = computed<LayoutColumn[]>((): LayoutColumn[] => {
  const total: number = fields.value.reduce((sum: number, field: Field): number => sum + columnWeight(field), 0)
  const space: number = props.wide ? Math.max(width.value, total * 108) : width.value
  let weight: number = 0
  let edge: number = 0
  return fields.value.map((field: Field): LayoutColumn => {
    weight += columnWeight(field)
    const next: number = Math.round(space * weight / total)
    const column: LayoutColumn = {
      ...field,
      dataKey: field.key,
      width: next - edge,
      artwork: field.title && !field.icon ? fieldIcon(field.title).artwork : '',
      align: (field.align || 'center') as 'left' | 'center' | 'right',
      headerClass: field.key === 'selection' ? 'selection' : '',
      class: (field.class || field.key) + (field.key === props.treeColumn ? ' tree-cell' : '')
    }
    edge = next
    return column
  })
})

const totalWidth: ComputedRef<number> = computed<number>((): number => layout.value.reduce((sum: number, column: {width: number}): number => sum + column.width, 0))
const cardLineHeight: ComputedRef<38 | 36 | 46> = computed<38 | 36 | 46>((): 38 | 36 | 46 => screenWidth.value > 768 ? 36 : (twoFields.value ? 46 : 38))
const rowHeight: ComputedRef<number> = computed<number>((): number => {
  if (cards.value) {
    const count: number = fields.value.length - Number(hasActions.value)
    const lines: number = twoFields.value ? Math.ceil(count / 2) : count
    return lines * cardLineHeight.value + (hasActions.value ? 50 : 0) + 12
  }
  if (screenWidth.value <= 768 || props.wide) return 56
  return 46
})

const expanded: Ref<Key[]> = ref<Key[]>([])
const current: Ref<Key | undefined> = ref<Key>()
/**
 * 按配置的行键字段取出稳定标识。
 *
 * @param row - 业务数据行
 * @returns 行键
 */
function keyOf(row: Row): Key {
  return row[props.rowKey] as Key
}
const checked: ComputedRef<Set<Key>> = computed<Set<Key>>((): Set<Key> => new Set<Key>(selection.value.map(keyOf)))
/**
 * 执行外部选择条件，未设置条件时允许选择。
 *
 * @param row - 要检查的数据行
 * @returns 允许选择时为 true
 */
const canSelect: (row: Row) => boolean = (row: Row): boolean => !props.selectable || props.selectable(row)
const selectableRows: ComputedRef<Row[]> = computed<Row[]>((): Row[] => props.data.filter(canSelect))
const pageChecked: ComputedRef<number> = computed<number>((): number => selectableRows.value.reduce((count: number, row: Row): number =>
    count + Number(checked.value.has(keyOf(row))), 0))
const allChecked: ComputedRef<boolean> = computed<boolean>((): boolean => !!pageChecked.value && pageChecked.value === selectableRows.value.length)

/**
 * 根据单选或多选规则更新当前行的选中状态。
 *
 * @param row - 被点击的行
 */
function toggleRow(row: Row): void {
  if (!canSelect(row)) return
  if (props.single) {
    selection.value = [row]
    return
  }
  const key: Key = keyOf(row)
  selection.value = checked.value.has(key)
      ? selection.value.filter((item: Row): boolean => item[props.rowKey] !== key)
      : [...selection.value, row]
}

/**
 * 对当前页可选行执行全选、反选或清空。
 *
 * @param action - 本页选择动作
 */
function selectPage(action: 'all' | 'invert' | 'clear'): void {
  const rows: Map<Key, Row> = new Map<Key, Row>()
  for (const row of [...selection.value, ...selectableRows.value]) rows.set(keyOf(row), row)
  const keys: Key[] = pageSelection<Key>([...checked.value], selectableRows.value.map(keyOf), action)
  selection.value = keys.map((key: Key): Row => rows.get(key)!)
}

/**
 * 响应表头复选框切换本页选择。
 *
 * @param checked - 是否选择当前页
 */
function togglePage(checked: boolean): void {
  selectPage(checked ? 'all' : 'clear')
}

/** 虚拟行与点击行为的绑定。 */
type RowEvents = {
  /** 点击业务行时的监听函数。 */
  onClick?: (event: {rowData: Row}) => void
}
const rowEvents: ComputedRef<RowEvents> = computed<RowEvents>((): RowEvents => props.selectOnClick || props.highlight ? {
  /**
   * 更新点击行的选择与高亮状态。
   *
   * @param event - 包含 rowData 的行事件
   */
  onClick({rowData}: { rowData: Row }): void {
    if (props.selectOnClick) toggleRow(rowData)
    if (props.highlight) current.value = keyOf(rowData)
    emit('row-click', rowData)
  }
} : {})

/**
 * 按选中状态及行号确定行样式。
 *
 * @param event - 当前行数据和行号
 * @returns 选中、隔行或默认样式类
 */
function rowClass({rowData, rowIndex}: { rowData: Row, rowIndex: number }): "" | "is-selected" | "even" {
  const key: Key = keyOf(rowData)
  if (checked.value.has(key) || (props.highlight && key != null && current.value === key)) return 'is-selected'
  return rowIndex % 2 ? 'even' : ''
}

/**
 * 为单元格提供窄屏标签及树层级。
 *
 * @param event - 当前列及行号
 * @returns 单元格的标签和布局属性
 */
function cellAttributes({column, rowIndex}: { column: Field, rowIndex: number }): {'data-label'?: string, style?: {'--tree-depth': number}} {
  const label: {'data-label'?: string} = cards.value ? {'data-label': column.title || labels.selectRowLabel} : {}
  if (!props.treeColumn || (column.key !== props.treeColumn && !cards.value)) return label
  return {...label, style: {'--tree-depth': branches.value[rowIndex]?.lines.length ?? 0}}
}

/**
 * 按当前排序状态切换列排序并通知父组件。
 *
 * @param event - 带列键的排序事件
 */
function changeSort({key}: { key: PropertyKey }): void {
  if (typeof key !== 'string') return
  const ascending: boolean = props.sortBy?.key === key && props.sortBy.order === 'desc'
  emit('sort-change', {prop: key, order: ascending ? 'ascending' : 'descending'})
}

/**
 * 按实际排序方向设置可访问的表头状态。
 *
 * @param event - 表头对应的列定义
 * @returns 表头的排序属性
 */
function headerAttributes({column}: { column: Field }): { ariaSort?: undefined; 'aria-sort'?: undefined } | { ariaSort: undefined; 'aria-sort': string } {
  if (!column.sortable) return {}
  // V2 将未排序列的 ariaSort 也写成 ascending。预留该属性，让真实的 aria-sort 最后生效。
  return {
    ariaSort: undefined,
    'aria-sort': props.sortBy?.key !== column.key ? 'none' : props.sortBy.order === 'desc' ? 'descending' : 'ascending'
  }
}

/**
 * 递归收集有子节点的行键。
 *
 * @param rows - 当前层的行数据
 * @returns 可展开行的键列表
 */
function branchKeys(rows: Row[]): Key[] {
  return rows.flatMap((row: Row): Key[] => row.children?.length ? [keyOf(row), ...branchKeys(row.children)] : [])
}

watch([(): Row[] => props.data, (): boolean | undefined => props.expandAll], (): void => {
  if (props.treeColumn) expanded.value = props.expandAll ? branchKeys(props.data) : []
  if (!props.reserveSelection && selection.value.length) selection.value = []
  current.value = undefined
}, {immediate: true})

const branches: ComputedRef<TreeRow<Row, Key>[]> = computed<TreeRow<Row, Key>[]>((): TreeRow<Row, Key>[] => {
  if (!props.treeColumn) return []
  const keys: Set<Key> = new Set<Key>(expanded.value)
  return treeRows<Row, Key>(props.data, keyOf, (row: Row): Row[] | undefined => keys.has(keyOf(row)) ? row.children : undefined)
})
const visibleCount: ComputedRef<number> = computed<number>((): number => props.treeColumn ? branches.value.length : props.data.length)

const available: Ref<number> = ref<number>(0)
const contentHeight: ComputedRef<number> = computed<number>((): number => headerHeight.value + (visibleCount.value * rowHeight.value || (props.resetFilters ? 152 : 112))
    + (props.wide && totalWidth.value > width.value ? 10 : 0))
// 正常为列表预留 214px，短屏允许缩至表头和约两行内容，不强制显示整张长卡片。
const preferredHeight: ComputedRef<number> = computed<number>((): number => Math.min(contentHeight.value, 214, screenHeight.value * .4))
const height: ComputedRef<number> = computed<number>((): number => {
  const minimum: number = Math.min(preferredHeight.value, 140)
  return Math.floor(Math.min(contentHeight.value, Math.max(minimum, available.value - toolbarHeight.value)))
})
/**
 * 查找同一列表的筛选表单。
 *
 * @returns 对应的表单元素，未挂载或未找到时为空
 */
const filterForm: () => HTMLElement | null | undefined = (): HTMLElement | null | undefined => host.value?.parentElement?.querySelector<HTMLElement>(':scope > .table-filters')

/** 按容器可用空间更新表格尺寸和滚动范围。 */
function measure(): void {
  const el: HTMLElement | undefined = host.value
  if (!el?.clientWidth) return
  const viewport: Element | null = el.closest('.workspace-viewport')
  if (el.closest('.el-dialog') || !viewport) {
    available.value = screenHeight.value * .44
    return
  }
  const bottom: number = viewport.getBoundingClientRect().bottom
  const top: number = el.getBoundingClientRect().top + viewport.scrollTop
  const pagination: Element | null = el.nextElementSibling?.matches('.pagination-container') ? el.nextElementSibling : null
  const tabs: Element | null = el.closest('.el-tabs')
  const footer: Element | null | undefined = (tabs || el).parentElement?.querySelector(':scope > .table-footer')
  const footerSpace: number = footer ? footer.getBoundingClientRect().height + parseFloat(getComputedStyle(footer).marginTop) : 0
  const main: Element | null = el.closest('.app-main')
  const footerInset: number = main ? parseFloat(getComputedStyle(main).paddingBottom) : 0
  let remaining: number = bottom - top - (pagination?.getBoundingClientRect().height || 0) - footerSpace - footerInset - (tabs ? 50 : 28)

  // 展开时筛选区与表格共享剩余空间。只限制字段区，筛选按钮和分页始终可操作。
  const filters: HTMLElement | null | undefined = filterForm()?.querySelector<HTMLElement>(':scope.is-expanded > .filter-area')
  if (filters?.clientHeight) {
    const space: number = filters.getBoundingClientRect().height + remaining
    const limit: string = Math.floor(space - toolbarHeight.value - preferredHeight.value) + 'px'
    if (filters.style.getPropertyValue('--filter-limit') !== limit) {
      filters.style.setProperty('--filter-limit', limit)
      remaining = space - filters.getBoundingClientRect().height
    }
  }
  available.value = remaining
}
// 展开和收起时在绘制前同步布局，避免旧表高撑出一帧外层滚动条。
useMutationObserver(filterForm, measure, {attributes: true, attributeFilter: ['class']})
// 调整筛选区和表格会反过来改变父容器高度，避免在同一轮尺寸通知中反复布局。
let measureFrame: number = 0
useResizeObserver([
  computed((): HTMLElement | null | undefined => host.value?.parentElement),
  computed((): HTMLElement | null | undefined => host.value?.closest<HTMLElement>('.workspace-view'))
], (): void => {
  cancelAnimationFrame(measureFrame)
  measureFrame = requestAnimationFrame(measure)
})
onBeforeUnmount((): void => cancelAnimationFrame(measureFrame))
watch([screenHeight, width, visibleCount], measure, {flush: 'post'})
onActivated(measure)

// 同一张表共用一个提示层，滚动回收行时同步关闭，避免提示与数据错位。
const preview: ShallowRef<{target: HTMLElement, text: string} | undefined> = shallowRef<{target: HTMLElement, text: string}>()
/**
 * 在需要时预览被截断的单元格文本。
 *
 * @param event - 单元格交互事件
 */
function showFullText(event: Event): void {
  const target: HTMLElement = event.currentTarget as HTMLElement
  if (target.classList.contains('table-actions') || target.querySelector('input, textarea, .el-select')) return
  const textBox: HTMLElement = target.querySelector<HTMLElement>('.el-button.is-link > span') || target
  if (textBox.scrollWidth <= textBox.clientWidth + 1) return
  const text: string = textBox.textContent?.trim()
  if (text) preview.value = {target, text}
}

/** 清除文本预览及其定位目标。 */
function hideFullText(): void {
  preview.value = undefined
}

watch([width, (): Row[] => props.data, fields, expanded], hideFullText)
onDeactivated(hideFullText)

// 保留输入、文本选择、链接和拖拽区域的原生菜单。仅复制当前单元格已展示的文本。
const context: ShallowRef<{key: string, text: string, anchor: {getBoundingClientRect: () => DOMRect}} | undefined> = shallowRef<{key: string, text: string, anchor: {getBoundingClientRect: () => DOMRect}}>()
const contextMenu: Ref<{handleOpen: () => void, handleClose: () => void} | undefined> = ref<{handleOpen: () => void, handleClose: () => void}>()
const {copy, isSupported}: import('@vueuse/core').UseClipboardReturn<false> = useClipboard({legacy: true})
const canHide: ComputedRef<boolean> = computed<boolean>((): boolean => columnMenu.value.items.some((item: TableColumnMenu['items'][number]): boolean => item.key === context.value?.key && !item.locked))

/**
 * 按右键触发点定位单元格操作菜单。
 *
 * @param event - 鼠标右键事件
 * @param column - 目标列信息
 * @returns 右键菜单打开任务
 */
async function openContext(event: MouseEvent, column: {key?: PropertyKey}): Promise<void> {
  if (typeof column.key !== 'string') return
  const cell: HTMLElement = event.currentTarget as HTMLElement
  if (event.shiftKey || column.key === 'actions' || window.getSelection()?.toString()) return
  if (cell.querySelector('a, button:not(.is-link), input, textarea, select, [contenteditable], [draggable="true"]')) return
  const text: string = cell.innerText.trim()
  if (!text) return
  event.preventDefault()
  hideFullText()
  closeContext()
  await nextTick()
  const point: DOMRect = new DOMRect(event.clientX, event.clientY, 0, 0)
  context.value = {key: column.key, text, anchor: {
    // 提供鼠标触发位置作为菜单锚点。
    getBoundingClientRect: (): DOMRect => point
  }}
  await nextTick()
  contextMenu.value?.handleOpen()
}

/**
 * 执行单元格菜单中选中的操作。
 *
 * @param command - 菜单命令标识
 * @returns 本次菜单操作任务
 */
async function onCommand(command: string): Promise<void> {
  const cell: { key: string; text: string; anchor: { getBoundingClientRect: () => DOMRect } } | undefined = context.value
  if (!cell) return
  if (command === 'hide') columnMenu.value.toggle(cell.key)
  if (command === 'reset') columnMenu.value.reset()
  if (command === 'expand') {
    fullText.value = {title: fields.value.find((f: Field): boolean => f.key === cell.key)?.title || '详情', text: cell.text}
    showText.value = true
  }
  if (command === 'copy') await copyText(cell.text)
}

/**
 * 复制单元格文本并提示处理结果。
 *
 * @param text - 要复制的内容
 * @returns 写入剪贴板的任务
 */
async function copyText(text: string): Promise<void> {
  try {
    await copy(text)
    ElMessage.success('复制成功')
  } catch {
    ElMessage.error('复制失败')
  }
}

/** 关闭行操作和单元格菜单并释放当前目标。 */
function closeContext(): void {
  contextMenu.value?.handleClose()
  actionMenu.value?.handleClose()
  menuOpen.value = false
  menuTarget.value = undefined
}
watch([width, (): Row[] => props.data, fields, expanded], closeContext)
onDeactivated(closeContext)

const maxScroll: ComputedRef<number> = computed<number>((): number => Math.max(0, visibleCount.value * rowHeight.value + headerHeight.value - height.value))
let scrollTop: number = 0
/**
 * 记录垂直偏移，滚动时关闭预览和菜单。
 *
 * @param position - 表格当前滚动位置
 */
function trackScroll(position: {scrollTop: number}): void {
  hideFullText()
  closeContext()
  scrollTop = position.scrollTop
}

// 只处理表格自身的键盘滚动，保留单元格中输入框、单选框等控件的默认按键。
/**
 * 响应键盘操作调整表格滚动位置。
 *
 * @param event - 表格区域收到的键盘事件
 */
function scrollByKey(event: KeyboardEvent): void {
  if (event.ctrlKey || event.altKey || event.metaKey || maxScroll.value === 0) return
  const page: number = Math.max(rowHeight.value, height.value - headerHeight.value - rowHeight.value)
  let top: number = scrollTop
  switch (event.key) {
    case 'ArrowDown': top += rowHeight.value; break
    case 'ArrowUp': top -= rowHeight.value; break
    case 'PageDown': top += page; break
    case 'PageUp': top -= page; break
    case 'End': top = maxScroll.value; break
    case 'Home': top = 0; break
    default: return
  }
  event.preventDefault()
  table.value?.scrollToTop(Math.min(Math.max(0, top), maxScroll.value))
}
</script>

<style scoped lang="scss">
@use '../../../shared/platinum';

.selection-tools, .select-options {
  display: inline-flex;
  align-items: center;
  justify-content: center;
}
.select-options {
  border: none;
  background: transparent;
  padding: .5rem .16rem;
  color: var(--admin-muted);
  cursor: pointer;
  &:hover { color: var(--mac-blue); }
}
.full-text { white-space: pre-wrap; overflow-wrap: anywhere; line-height: 1.7; }
.table-inline-tools {
  display: flex;
  align-items: center;
  padding: .45rem .875rem;
  background: var(--glass-sheen), var(--glass-panel);
  border-bottom: 1px solid var(--admin-border);
}

.virtual-table {
  width: 100%;
  min-width: 0;
  overflow: hidden;
  color: var(--admin-body);
  border-radius: 10px;

  &:focus-visible {
    outline: 2px solid var(--mac-blue);
    outline-offset: -2px;
  }

  // 两个菜单均使用外部锚点，空的触发容器不能在表格和分页之间撑出一行。
  > .virtual-menu {
    display: contents;
  }

  :deep(.el-table-v2) {
    --el-table-header-bg-color: transparent;
    --el-table-header-text-color: var(--admin-table-heading-fg);
    --el-table-text-color: var(--admin-body);
    --el-table-border: 1px solid var(--glass-line);
    --el-table-row-hover-bg-color: transparent;
    --el-table-scrollbar-size: 0px;
    font-size: var(--admin-font-md);
    font-weight: 400;
    font-variant-numeric: tabular-nums;
  }

  :deep(.el-table-v2__main),
  :deep(.el-table-v2__main .el-table-v2__header-wrapper) {
    background: transparent;
  }

  :deep(.el-table-v2__header-row) {
    background: transparent;
    border-bottom: 0;
  }

  :deep(.el-table-v2__header-cell) {
    font-weight: 500;
    font-size: .825rem;
    letter-spacing: .025em;
    background: transparent;
    white-space: nowrap;
    padding-inline: .125rem;
    gap: .125rem;

    // 原生按钮的点击和键盘激活统一冒泡给 V2，整列只保留一个焦点。
    &.is-sortable { padding-inline: 0; }
    .el-table-v2__sort-icon { display: none; }

    > span {
      min-width: 0;
      overflow: hidden;
      text-overflow: ellipsis;
    }
    .el-checkbox__label {
      line-height: 1.5;
      &:empty { display: none; }
    }
  }

  .column-heading {
    display: inline-flex;
    align-items: center;
    justify-content: inherit;
    min-width: 0;
    > span {
      flex: none;
      max-width: 100%;
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }
  }

  // 标题和排序方向优先。图标只用剩余空间，按真实字宽、字号和列宽自动收起。
  .heading-icon {
    container: heading-icon / inline-size;
    display: inline-flex;
    align-items: center;
    width: 1.55em;
    min-width: 0;
    flex-shrink: 1;
    .column-symbol { width: 1.18em; height: 1.18em; flex: none; }
  }
  @container heading-icon (width < 1.3em) {
    .column-symbol { width: .94em; height: .94em; }
  }
  @container heading-icon (width < 1.04em) {
    .column-symbol { display: none; }
  }

  .sort-heading {
    width: 100%;
    height: 100%;
    min-width: 0;
    border: 0;
    border-radius: .5rem;
    background: transparent;
    padding: 0 .125rem;
    font: inherit;
    letter-spacing: inherit;
    color: inherit;
    cursor: pointer;
    transition: color .16s;
    > span { max-width: calc(100% - 1.2em); }
    .el-icon {
      font-size: 1em;
      margin-inline-start: .2em;
      flex: none;
      opacity: .75;
      transition: transform .2s ease-out, color .16s, opacity .16s;
    }
    .sort-pair {
      flex-direction: column;
      gap: 1px;
      svg { width: .84em; height: .58em; flex: none; }
    }
    &:hover, &:focus-visible { color: var(--admin-fg); }
    &:hover .el-icon, &:focus-visible .el-icon { color: var(--btn-blue); opacity: 1; }
    &:active .el-icon { opacity: .55; }
    &:focus-visible { outline: 2px solid var(--btn-blue); outline-offset: -2px; }
    @media (prefers-reduced-motion: reduce) {
      &, .el-icon { transition: none; }
    }
  }
  :deep(.is-sortable:is([aria-sort="ascending"], [aria-sort="descending"])) {
    color: var(--admin-fg);
    font-weight: 600;
    .sort-heading .el-icon { color: var(--btn-blue); opacity: 1; }
    .sort-heading svg { stroke: currentColor; stroke-width: 28; }
  }
  :deep([aria-sort="descending"] .sort-heading .el-icon) { transform: rotate(180deg); }

  :deep(.el-table-v2__row) {
    color: var(--admin-body);
    // 保留 V2 的 46/56 像素定位高度，以透明边框在相邻玻璃行之间留 6 像素。
    box-sizing: border-box;
    border: 0;
    border-block: 3px solid transparent;
    border-radius: 10px;
    background: var(--admin-table-row) padding-box;
    box-shadow: var(--glass-rim), inset 0 0 0 1px var(--glass-line);
    // 阴影收进透明行缝内，避免上下两行同时亮起时边缘重叠。
    --dew-shadow: var(--dew-inset), 0 4px 8px -4px var(--liquid-shade);
    &:hover:not(.is-selected) { @include platinum.liquid-hover(1.125rem); }
    &:has(:focus-visible):not(.is-selected) { @include platinum.liquid-still(1.125rem); }
    &.is-selected {
      @include platinum.liquid-row;
      border-radius: 1.125rem;
    }
  }

  :deep(.el-table-v2__row-cell) {
    min-width: 0;
    &:is(.createTime, .updateTime, .uploadTime, .trashTime, .createdAt, .loginTime, .operTime) .virtual-value {
      white-space: normal;
      line-height: 1.28;
      font-size: .8125rem;
      font-variant-numeric: tabular-nums;
      word-break: keep-all;
    }
    padding-inline: .375rem;
    &.phonenumber {
      font-size: clamp(.775rem, 1vw, .875rem);
      font-variant-numeric: tabular-nums;
    }
    &:is(.userId,.roleId,.deptId,.postId,.noticeId,.operId,.dictId,.menuId,.configId,.dictCode,.infoId,
         .ipaddr,.operIp,.traceId,.amount,.costTime,.balance,.price) .virtual-value {
      font-family: var(--data-font);
      font-size: .8125rem;
    }
    &.actions { container: actions / inline-size; }
    &.status {
      container: status / inline-size;
      .el-tag__content:not(:has(.el-icon)) {
        display: inline-flex;
        align-items: center;
        gap: 6px;
        &::before { @include platinum.status-dot; }
      }
    }
    .el-table-v2__expand-icon {
      flex: none;
      color: var(--mac-blue);
    }
    &:is(.phonenumber, .ipaddr, .operIp) {
      font-size: .84375rem;
    }
    &:is(.createTime, .updateTime, .operTime, .loginTime, .readTime) .virtual-value {
      white-space: normal;
      line-height: 1.35;
      font-size: .84375rem;
      color: var(--admin-muted);
    }
    .el-input-number { width: min(100%, 6rem); }
  }

  :deep(.el-table-v2__header-cell:first-child:not(.selection)),
  :deep(.el-table-v2__row-cell:first-child:not(.selection)) {
    padding-inline-start: .875rem;
  }
}

.virtual-table.is-tree {
  --tree-step: 18px;
  --tree-start: .875rem;

  :deep(.el-table-v2__row-cell.tree-cell) {
    overflow: visible;
    padding-inline-start: calc(.875rem + var(--tree-depth, 0) * var(--tree-step));
    > :first-child { margin-inline: 0 4px; flex: none; display: inline-flex; align-items: center; }
    &:not(:has(.el-table-v2__expand-icon)) { --tree-tip: -5px; }
  }

  .tree-guides {
    top: -3px;
    bottom: -3px;
    left: calc(var(--tree-start) + 9px);
    @include platinum.tree-guides;
  }
  :deep(.el-table-v2__row:is(:hover, :focus-within, .is-selected)) {
    .tree-guides.open::after, .fork::after, .end::after { color: var(--tree-active); }
  }
}

.table-empty {
  --state-tone: var(--btn-cyan);
  &.table-error { --state-tone: var(--btn-yellow); }
  .el-button.is-link {
    min-height: var(--admin-control-height);
    padding-inline: .8rem;
    color: var(--btn-blue);
    border-radius: .625rem;
    &:hover, &:focus-visible { background: var(--accent-wash); }
  }
  min-height: 7rem;
  display: grid;
  justify-items: center;
  align-content: center;
  height: 100%;
  gap: .5rem;
  color: var(--admin-muted);

  .el-icon {
    padding: .625rem;
    border: 1px solid var(--glass-edge);
    border-radius: .9rem;
    box-sizing: content-box;
    font-size: 1.375rem;
    color: var(--state-tone);
    background: var(--glass-sheen), var(--glass-panel);
    box-shadow: var(--glass-rim);
  }
}

.has-row-click :deep(.el-table-v2__row) {
  cursor: pointer;
}

.is-wide .virtual-value {
  width: 100%;
}

.virtual-value {
  min-width: 0;
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;

  // 只截断文字，交互控件的焦点环与露珠边缘需要留在可见区。
  &:has(.el-input, .el-select, .el-button, .el-switch) { overflow: visible; }

  :deep(.el-input), :deep(.el-select) {
    min-width: 0;
  }

  &:not(.table-actions) :deep(.el-button.is-link) {
    color: var(--mac-blue);
    &:hover, &:focus-visible { text-decoration: underline; }
  }

  &:not(.table-actions) :deep(.el-button.is-link > span) {
    display: block;
    min-width: 0;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  :deep(.el-button.is-link) {
    max-width: 100%;
  }

  :deep(.table-status) {
    --segment-padding: clamp(.42rem, .7vw, .75rem);
    flex-wrap: nowrap;
    .el-radio__label { font-size: .8125rem; }
  }
}

.table-actions {
  display: flex;
  flex-wrap: nowrap;
  justify-content: center;
  align-items: center;
  gap: 6px;
  overflow: visible;

  :deep(.el-button.ui-action) {
    margin: 0;
    height: 28px;
    padding: 0 8px;
    border-radius: 999px;
    font-size: 13px;
    gap: 5px;
    .el-icon { font-size: 15px; }
    &.tone-red:not(:first-child) { margin-inline-start: 5px; }
  }
}

// 按实际操作列宽度压缩间距。图标与文字不会同时隐藏，窄列仍有名称和悬停提示。
@container actions (width < 315px) {
  .table-actions:has(> :nth-child(4)) {
    gap: 4px;
    :deep(.el-button.ui-action) { padding-inline: 5px; gap: 3px; }
  }
}

@container actions (width < 272px) {
  .table-actions:has(> :nth-child(3)) {
    gap: 3px;
    :deep(.el-button.ui-action) {
      padding-inline: 3px;
      font-size: 12px;
      gap: 2px;
      .el-icon { font-size: 14px; }
      &.tone-red:not(:first-child) { margin-inline-start: 3px; }
    }
  }
}

@mixin compact-icon {
  width: 28px;
  padding: 0;
  > span { display: none; }
}

@container actions (width < 352px) {
  .table-actions:has(> :nth-child(4)) :deep(.el-button.ui-action[data-action="trash"]) {
    @include compact-icon;
  }
}

@container actions (width < 239px) {
  .table-actions:has(> :nth-child(4)) :deep(.el-button.ui-action:nth-child(3)) {
    @include compact-icon;
  }
}

@container actions (width < 211px) {
  .table-actions:has(> :nth-child(4)) :deep(.el-button.ui-action:not(.tone-red)),
  .table-actions:has(> :nth-child(3)) :deep(.el-button.ui-action[data-action="trash"]) {
    @include compact-icon;
  }
}

@container actions (width < 190px) {
  .table-actions:has(> :nth-child(3)) :deep(.el-button.ui-action:not(.tone-red)) {
    @include compact-icon;
  }
}

@container actions (width < 154px) {
  .table-actions {
    gap: 3px;
    :deep(.el-button.ui-action) {
      @include compact-icon;
      min-width: 0;
      flex-shrink: 1;
      &.tone-red:not(:first-child) { margin-inline-start: 2px; }
    }
  }
}

@container actions (width < 258px) {
  .table-actions:has(> :nth-child(3)) :deep(.el-button.is-link:has(> span)) {
    .el-icon { display: none; }
    span { margin: 0; }
  }
}

@container actions (width < 196px) {
  .table-actions:has(> :nth-child(3)) :deep(.el-button.is-link:has(> span)) {
    width: 28px;
    padding: 0;
    font-size: 1rem;
    .el-icon { display: inline-flex; }
    span { display: none; }
  }
}

@container actions (width < 160px) {
  .table-actions {
    gap: .125rem;
    :deep(.el-button.is-link[aria-label]) {
      width: 24px;
      flex-shrink: 1;
      min-width: 0;
      min-height: 26px;
      font-size: .9375rem;
      padding: 0;
      span { display: none; }
    }
  }
}

@container status (width < 116px) {
  .virtual-value :deep(.table-status) {
    --segment-padding: .3rem;
    .el-radio__label { font-size: .75rem; }
  }
}

@container status (width < 60px) {
  .virtual-value :deep(.el-tag.el-tag--light) {
    padding-inline: .25rem;
  }
}

@container status (width < 48px) {
  .virtual-table :deep(.el-table-v2__row-cell.status .el-tag__content::before) {
    display: none;
  }
}

.virtual-table.is-card-list.is-tree {
  --tree-start: 1rem;
  --tree-step: 14px;
  // 固定首行对齐点，避免排序输入框、标签或操作按钮改变标题所在的网格高度。
  --tree-join: calc(6px + var(--tree-title-height) / 2);
  :deep(.el-table-v2__row) { grid-template-rows: var(--tree-title-height); }
  :deep(.el-table-v2__row > .el-table-v2__row-cell:not(.actions)) {
    padding-inline-start: calc(.375rem + var(--tree-depth, 0) * var(--tree-step));
    &.tree-cell {
      font-weight: 600;
      &::before { display: none; }
    }
  }
}

.is-card-list {
  :deep(.el-table-v2__header-cell) {
    width: auto !important;
    flex: 1 1 0 !important;
    &:not(.selection, .is-sortable) { display: none; }
    &.selection { flex: none !important; }
  }
  .sort-heading {
    padding-inline: 1px;
    font-size: clamp(12px, 3.4vw, .825rem);
    letter-spacing: normal;
    .el-icon { font-size: 1em; }
  }
  :deep(.el-table-v2__row) {
    display: grid;
    grid-template-columns: minmax(0, 1fr);
    padding: 3px .625rem;
  }
  // 触屏只对选中和键盘焦点应用卡片反光，松手后的模拟 hover 不改变底色。
  &.virtual-table :deep(.el-table-v2__row:is(.is-selected, :has(:focus-visible))) {
    @include platinum.liquid-card;
  }
  @media (hover: hover) and (pointer: fine) {
    &.virtual-table :deep(.el-table-v2__row:hover) { @include platinum.liquid-card; }
  }
  &.two-fields :deep(.el-table-v2__row) {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  :deep(.el-table-v2__row > .el-table-v2__row-cell) {
    width: auto !important;
    justify-content: flex-start;
    text-align: start;
    padding-inline: .375rem;
    &::before {
      content: attr(data-label);
      color: var(--admin-muted);
      font-size: .8125rem;
      flex: 0 0 min(7rem, 34%);
      white-space: normal;
      line-height: 1.25;
    }
    &.actions {
      grid-column: 1 / -1;
      justify-content: flex-end;
      &::before { display: none; }
      .el-button.is-link { min-height: 44px; }
      .el-button.is-link:not(:has(> span)) { width: 44px; }
      .el-button.ui-action { min-height: 44px; min-width: 44px; }
    }
  }
}
</style>
