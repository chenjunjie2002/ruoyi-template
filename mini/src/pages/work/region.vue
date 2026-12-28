<template>
  <!-- #ifdef MP-WEIXIN -->
  <page-meta :page-style="$appearance.pageStyle" :background-color="$appearance.navigationColor">
    <navigation-bar :background-color="$appearance.navigationColor" :front-color="$appearance.dark ? '#ffffff' : '#000000'"/>
  </page-meta>
  <!-- #endif -->
  <mobile-navigation :title="titles[mode]" back fallback-tab="/pages/work/index"
                     :before-back="mode === 'list' ? undefined : backToList" :modified="guard.dirty.value">
    <view class="work-panel">
      <view v-if="!authorized" class="page-state">{{ forbiddenMessage }}</view>
      <template v-else>
        <view v-show="mode === 'list'">
          <work-filters :key="filterKey" resource="region" :applied="applied" :statuses="statuses" :loading="busy || loading"
                        v-model:excluded="excluded" @search="search">
            <button v-if="canAdd" class="mobile-action" :class="buttonActions.add.tone" :disabled="locked" @click="add()">
              <uni-icons :type="buttonActions.add.mobileIcon" color="var(--action-tone)" size="18"/>新增
            </button>
            <button class="mobile-action" :class="buttonActions.expand.tone" :disabled="locked" @click="toggleAll">
              <uni-icons :type="buttonActions.expand.mobileIcon" color="var(--action-tone)" size="18"/>
              {{ expanded.size ? '全部折叠' : '全部展开' }}
            </button>
            <button class="mobile-action" :class="buttonActions.refresh.tone" :disabled="loading || busy" @click="reload">
              <uni-icons :type="buttonActions.refresh.mobileIcon" color="var(--action-tone)" size="18"/>刷新
            </button>
          </work-filters>
          <view v-if="loading" class="page-state">加载中</view>
          <view v-else-if="failure === 'forbidden'" class="page-state">{{ forbiddenMessage }}</view>
          <button v-else-if="failure" class="mobile-action page-retry" :class="buttonActions.refresh.tone" @click="reload">重新加载</button>
          <view v-else-if="!page.total" class="page-state">
            暂无数据
            <button v-if="filtered" class="mobile-action" :class="buttonActions.reset.tone" @click="resetEmpty">
              <uni-icons :type="buttonActions.reset.mobileIcon" color="var(--action-tone)" size="18"/>重置筛选
            </button>
          </view>
          <template v-else>
            <view v-for="card in cards" :key="card.code" class="work-card region-row"
                  :class="{expanded: revealed === card.node.regionCode}" :style="{'--tree-depth': card.lines.length}">
              <tree-guides :branch="card" :active="revealed === card.node.regionCode" dot/>
              <view class="region-head">
                <button v-if="card.branch" class="mobile-action" :aria-label="(card.open ? '折叠' : '展开') + card.node.regionName"
                        :aria-expanded="card.open" @click="toggle(card.node.regionCode)">
                  <uni-icons :type="card.open ? 'down' : 'right'" color="var(--admin-muted)" size="16"/>
                </button>
                <button class="row-title" :aria-expanded="revealed === card.node.regionCode"
                        @click="revealed = revealed === card.node.regionCode ? '' : card.node.regionCode">
                  <text>{{ card.node.regionName }}</text>
                  <text v-if="card.subtitle" class="muted">{{ card.subtitle }}</text>
                </button>
                <text v-if="!excluded.includes('status')" class="status" :class="statusTone(card.status)">{{ card.status }}</text>
              </view>
              <view v-if="revealed === card.node.regionCode">
                <view v-for="field in card.fields" :key="field.key" class="field-value">
                  <text class="muted">{{ field.label }}</text><text selectable>{{ field.value }}</text>
                </view>
              </view>
              <view class="work-tools-row row-actions">
                <button v-if="canQuery" class="mobile-action" :class="buttonActions.detail.tone" :disabled="locked"
                        @click="openRow(card.node, 'detail')">
                  <uni-icons :type="buttonActions.detail.mobileIcon" color="var(--action-tone)" size="17"/>详情
                </button>
                <button v-if="canEdit" class="mobile-action" :class="buttonActions.edit.tone" :disabled="locked"
                        @click="openRow(card.node, 'edit')">
                  <uni-icons :type="buttonActions.edit.mobileIcon" color="var(--action-tone)" size="17"/>修改
                </button>
                <button v-if="canAdd && card.node.regionLevel < county" class="mobile-action" :class="buttonActions.add.tone"
                        :disabled="locked || card.disabled" @click="add(card.node)">
                  <uni-icons :type="buttonActions.add.mobileIcon" color="var(--action-tone)" size="17"/>新增下级
                </button>
                <button v-if="canChange" class="mobile-action" :disabled="locked"
                        :class="card.node.status === normalStatus ? buttonActions.remove.tone : buttonActions.add.tone"
                        @click="changeStatus(card.node)">
                  <uni-icons :type="card.node.status === normalStatus ? 'minus' : 'checkmarkempty'" color="var(--action-tone)" size="17"/>
                  {{ card.node.status === normalStatus ? '停用' : '启用' }}
                </button>
              </view>
            </view>
            <uni-pagination v-if="page.total > pageSize" :current="page.pageNum" :total="page.total" :page-size="pageSize"
                            @change="current = $event.current"/>
          </template>
        </view>
        <view v-if="mode === 'detail'" class="work-card">
          <view v-for="field in details" :key="field.key" class="field-value">
            <field-label :label="field.label"/><text selectable>{{ field.value }}</text>
          </view>
          <button class="mobile-action" @click="backToList">关闭</button>
        </view>
        <view v-if="mode === 'create' || mode === 'edit'" class="mobile-panel work-card" :inert="busy || undefined">
          <uni-forms :model="form" label-position="top">
            <uni-forms-item v-for="field in editFields" :key="field.key" :id="'field-edit-' + field.key"
                            :name="field.key" :required="field.required" :label="field.label" :error-message="errors[field.key]">
              <template #label><field-label :label="field.label" :required="field.required" form/></template>
              <uni-data-checkbox v-if="field.key === 'regionLevel'" class="mac-options" mode="tag" :localdata="levels"
                                 :model-value="form.regionLevel" :disabled="busy" @update:model-value="changeLevel"/>
              <view v-else-if="field.key === 'parentCode'">
                <button class="parent-value" :aria-expanded="choosing" :disabled="busy" @click="toggleParents">
                  <text>{{ parentName || '请选择上级地区' }}</text>
                  <uni-icons :type="choosing ? 'up' : 'down'" color="var(--admin-muted)" size="17"/>
                </button>
                <view v-if="choosing">
                  <uni-easyinput v-model="word" placeholder="名称、代码、简称或邮编" prefix-icon="search"/>
                  <scroll-view v-if="parents.length" scroll-y class="parents" :key="word">
                    <button v-for="choice in parents" :key="choice.code" class="parent-option"
                            :style="{'--tree-depth': choice.lines.length}" :class="{selected: choice.code === form.parentCode}"
                            :disabled="choice.disabled || busy" @click="selectParent(choice.code)">
                      <tree-guides :branch="choice" :active="choice.code === form.parentCode"/>
                      {{ choice.name }} · {{ choice.code }}{{ choice.disabled ? '（停用）' : '' }}
                    </button>
                  </scroll-view>
                  <view v-else class="page-state">暂无数据</view>
                </view>
              </view>
              <uni-data-checkbox v-else-if="field.key === 'status'" v-model="form.status" :localdata="statusOptions"
                                 :disabled="busy" class="mac-options" mode="tag"/>
              <uni-easyinput v-else :model-value="inputValue(field.key)" :maxlength="field.max" :placeholder="field.label"
                             :type="field.key === 'remark' ? 'textarea' : field.numeric ? 'number' : 'text'"
                             :disabled="busy || (field.key === 'regionCode' && mode === 'edit')"
                             :error-message="!!errors[field.key]" @update:model-value="updateField(field.key, $event)"
                             @blur="finishField(field.key, $event.detail.value)"/>
            </uni-forms-item>
          </uni-forms>
          <view class="work-tools-row editor-actions">
            <button class="mobile-action" :disabled="busy" @click="backToList">取消</button>
            <button class="primary" :disabled="busy" :loading="busy" @click="save">确定</button>
          </view>
        </view>
      </template>
    </view>
    <page-feedback :show-top="showTop"/>
  </mobile-navigation>
</template>

<script setup lang="ts">
import {computed, nextTick, ref, shallowRef, type ComputedRef, type Ref, type ShallowRef} from 'vue'
import {onLoad, onPageScroll, onUnload} from '@dcloudio/uni-app'
import MobileNavigation from '@/components/MobileNavigation.vue'
import PageFeedback from '@/components/PageFeedback.vue'
import FieldLabel from '@/components/FieldLabel.vue'
import TreeGuides from '@/components/TreeGuides.vue'
import WorkFilters from './WorkFilters.vue'
import {apiClient, type R} from '@/utils/request'
import {workTools} from '@/utils/constant'
import {locateField, pageTop, protectEditor} from '@/utils/common'
import {useDict} from '@/utils/dict'
import type {DictOption} from '@/store/modules/dict'
import auth from '@/plugins/auth'
import modal from '@/plugins/modal'
import {createRegionApi, type Region, type RegionApi} from '@shared/api/system/region'
import {normalStatus, disabledStatus, regionIndex, regionLevels, rootRegion, validSortOrder, sortOrderConstraint, type RegionIndex} from '@shared/ui-fields'
import {buttonActions, statusTone} from '@shared/button-actions'
import {filterFields, filterValue, type FilterField} from '@shared/table-filters'
import {treeRows, type TreeRow} from '@shared/tree-branches'
import {DEFAULT_PAGINATION, FIRST_PAGE} from '@shared/constants/pagination'
import {localPage, type LocalPage} from '@shared/utils/pagination'
import {useTableQuery, type TableQuery} from '@shared/hooks/useTableQuery'
import {type QueryFailure} from '@shared/utils/query'
import {forbiddenMessage, isNotified, isVersionConflict} from '@shared/error-code'

/** 地区管理的列表、详情和两种写入状态。 */
type Mode = 'list' | 'detail' | 'create' | 'edit'
/** 编辑框保留原始数字文本，提交前再转换为数值。 */
type Draft = Omit<Region, 'centerLongitude' | 'centerLatitude' | 'orderNum' | 'children'> & {
  /** 经度，允许负号与八位小数。 */
  centerLongitude: string
  /** 纬度，与经度成对提交。 */
  centerLatitude: string
  /** 排序文本。 */
  orderNum: string
}
/** 编辑表单中的字段。 */
interface EditorField {
  /** 可写字段。 */
  key: keyof Draft
  /** 业务字段标题。 */
  label: string
  /** 是否必填。 */
  required?: boolean
  /** 输入最大长度。 */
  max?: number
  /** 仅用于正整数或数字编码。 */
  numeric?: boolean
}
/** 显示值。 */
interface DisplayField {
  /** 字段名。 */
  key: string
  /** 字段标题。 */
  label: string
  /** 经字典或地区索引解析的值。 */
  value: string
}
/** 仅为当前页生成可见摘要，避免小程序向视图发送完整地区树。 */
interface Card extends TreeRow<Region> {
  /** 用于小程序行键的行政区划代码。 */
  code: string
  /** 当前筛选下是否仍有子项。 */
  branch: boolean
  /** 当前路径是否有停用节点。 */
  disabled: boolean
  /** 地区代码和级别。 */
  subtitle: string
  /** 状态文字。 */
  status: string
  /** 展开后的附加信息。 */
  fields: DisplayField[]
}
/** 上级地区候选行。 */
interface Parent extends Pick<TreeRow<Region>, 'lines' | 'open'> {
  /** 上级地区代码。 */
  code: string
  /** 上级名称。 */
  name: string
  /** 停用的上级仅允许原样回显。 */
  disabled: boolean
}

/** 地区管理标题。 */
const titles: Record<Mode, string> = {list: '地区管理', detail: '地区详情', create: '新增地区', edit: '修改地区'}
/** 省级地区无上级。 */
const province: number = regionLevels[0].value
/** 县级地区不再新增下级。 */
const county: number = regionLevels[2].value
/** 经度范围上限。 */
const longitudeLimit: number = 180
/** 纬度范围上限。 */
const latitudeLimit: number = 90
/** 经纬度支持的小数位数。 */
const precision: number = 8
const levels: {value: number; text: string}[] = regionLevels.map((item: typeof regionLevels[number]): {value: number; text: string} =>
  ({value: item.value, text: item.label}))
const fields: FilterField[] = filterFields('region')
const api: RegionApi = createRegionApi(apiClient())
const mode: Ref<Mode> = ref<Mode>('list')
const authorized: ComputedRef<boolean> = computed<boolean>((): boolean => auth.hasPermi(workTools.region.permission))
const canAdd: ComputedRef<boolean> = computed<boolean>((): boolean => auth.hasPermi('system:region:add'))
const canEdit: ComputedRef<boolean> = computed<boolean>((): boolean => auth.hasPermi('system:region:edit'))
const canQuery: ComputedRef<boolean> = computed<boolean>((): boolean => auth.hasPermi('system:region:query'))
const canChange: ComputedRef<boolean> = computed<boolean>((): boolean => auth.hasPermi('system:region:status'))
const busy: Ref<boolean> = ref<boolean>(false)
const loading: Ref<boolean> = ref<boolean>(false)
const failure: Ref<QueryFailure | undefined> = ref<QueryFailure>()
const locked: ComputedRef<boolean> = computed<boolean>((): boolean => busy.value || loading.value || !!failure.value || !authorized.value)
const query: TableQuery = useTableQuery({loading, failure})
const rows: ShallowRef<Region[]> = shallowRef<Region[]>([])
const statuses: Ref<DictOption[]> = ref<DictOption[]>([])
type StatusOption = DictOption & {tagClass: string}
const statusOptions: ComputedRef<StatusOption[]> = computed<StatusOption[]>((): StatusOption[] =>
  statuses.value.map((item: DictOption): DictOption & {tagClass: string} => ({...item, tagClass: statusTone(item.text)})))
const applied: Ref<Record<string, string>> = ref<Record<string, string>>({})
const filterKey: Ref<number> = ref<number>(0)
const filtered: ComputedRef<boolean> = computed<boolean>((): boolean => Object.keys(applied.value).length > 0)
const excluded: Ref<string[]> = ref<string[]>([])
const revealed: Ref<string> = ref<string>('')
const expanded: Ref<Set<string>> = ref<Set<string>>(new Set<string>())
const current: Ref<number> = ref<number>(FIRST_PAGE)
const pageSize: number = DEFAULT_PAGINATION.pageSize
const index: ComputedRef<RegionIndex<Region>> = computed<RegionIndex<Region>>((): RegionIndex<Region> => regionIndex(rows.value))
const visible: ComputedRef<RegionIndex<Region>> = computed<RegionIndex<Region>>((): RegionIndex<Region> => {
  if (!filtered.value) return index.value
  const matched: Set<string> = new Set<string>()
  for (const row of rows.value) {
    if (!matches(row, applied.value)) continue
    for (const item of index.value.path(row.regionCode)) matched.add(item.regionCode)
  }
  return regionIndex(rows.value.filter((row: Region): boolean => matched.has(row.regionCode)))
})
const page: ComputedRef<LocalPage<TreeRow<Region>>> = computed<LocalPage<TreeRow<Region>>>((): LocalPage<TreeRow<Region>> => {
  const tree: RegionIndex<Region> = visible.value
  const list: TreeRow<Region>[] = treeRows<Region>(tree.children.get(rootRegion) || [], (row: Region): string => row.regionCode,
    (row: Region): Region[] | undefined => expanded.value.has(row.regionCode) ? tree.children.get(row.regionCode) : undefined)
  return localPage(list, current.value, pageSize)
})
const cards: ComputedRef<Card[]> = computed<Card[]>((): Card[] => page.value.data.map((row: TreeRow<Region>): Card => {
  const node: Region = row.node
  const summary: DisplayField[] = display(node).filter((item: DisplayField): boolean => !excluded.value.includes(item.key))
  return {...row, code: node.regionCode, branch: visible.value.children.has(node.regionCode), disabled: disabledPath(node),
    subtitle: summary.filter((item: DisplayField): boolean => ['regionLevel', 'regionCode'].includes(item.key))
      .map((item: DisplayField): string => item.value).join(' · '), status: statusName(node.status),
    fields: summary.filter((item: DisplayField): boolean => !['regionName', 'regionLevel', 'regionCode', 'status'].includes(item.key))}
}))
const chosen: Ref<Region | undefined> = ref<Region>()
const details: ComputedRef<DisplayField[]> = computed<DisplayField[]>((): DisplayField[] => chosen.value ? display(chosen.value) : [])
const word: Ref<string> = ref<string>('')
const choosing: Ref<boolean> = ref<boolean>(false)
const errors: Ref<Record<string, string>> = ref<Record<string, string>>({})
const form: Ref<Draft> = ref<Draft>(blank())
const guard: ReturnType<typeof protectEditor> = protectEditor((): string => JSON.stringify(form.value), (): boolean => busy.value)
const parentName: ComputedRef<string> = computed<string>((): string => index.value.label(form.value.parentCode))
const parents: ComputedRef<Parent[]> = computed<Parent[]>((): Parent[] => {
  if (!choosing.value) return []
  const choices: Region[] = rows.value.filter((item: Region): boolean => item.regionLevel < form.value.regionLevel &&
    !index.value.path(item.regionCode).some((node: Region): boolean => node.regionCode === form.value.regionCode))
  const tree: RegionIndex<Region> = regionIndex(choices)
  return treeRows<Region>(tree.children.get(rootRegion) || [], (item: Region): string => item.regionCode,
    (item: Region): Region[] | undefined => tree.children.get(item.regionCode))
    .filter((item: TreeRow<Region>): boolean => !word.value || index.value.matches(item.node.regionCode, word.value))
    .map(({node, lines, open}: TreeRow<Region>): Parent => ({
      code: node.regionCode, name: word.value ? index.value.label(node.regionCode) : node.regionName,
      disabled: disabledPath(node), lines: word.value ? [] : lines, open: !word.value && open
    }))
})
const editFields: ComputedRef<EditorField[]> = computed<EditorField[]>((): EditorField[] => {
  const items: EditorField[] = [
    {key: 'regionName', label: '地区名称', required: true, max: 100},
    {key: 'regionCode', label: '行政区划代码', required: true, max: 6, numeric: true},
    {key: 'regionLevel', label: '行政级别', required: true}
  ]
  if (form.value.regionLevel !== province) items.push({key: 'parentCode', label: '上级地区', required: true})
  items.push({key: 'regionAbbr', label: '地区简称', max: 8}, {key: 'postalCode', label: '默认邮编', max: 6, numeric: true},
    {key: 'centerLongitude', label: '中心经度（GCJ-02）', max: 16}, {key: 'centerLatitude', label: '中心纬度（GCJ-02）', max: 16},
    {key: 'orderNum', label: '显示顺序', required: true, max: 10, numeric: true})
  if (mode.value === 'create') items.push({key: 'status', label: '状态', required: true})
  items.push({key: 'remark', label: '备注', max: 500})
  return items
})

const {visible: showTop, scroll}: ReturnType<typeof pageTop> = pageTop()
let listScroll: number = 0
onPageScroll((event: {scrollTop: number}): void => {
  if (mode.value === 'list') listScroll = event.scrollTop
  scroll(event)
})
onLoad((): void => { void reload() })
onUnload(query.cancel)

/**
 * 同时读取地区和启停字典。旧请求不能覆盖本次数据。
 *
 * @returns 加载完毕的任务
 */
async function reload(): Promise<void> {
  if (!authorized.value) return
  await query.load<[R<Region[]>, Record<string, DictOption[]>]>(
    (): Promise<[R<Region[]>, Record<string, DictOption[]>]> => Promise.all([api.listRegions(), useDict('sys_normal_disable')]),
    ([result, dictionaries]: [R<Region[]>, Record<string, DictOption[]>]): void => {
      rows.value = result.data
      statuses.value = dictionaries.sys_normal_disable
      current.value = page.value.pageNum
    }, (): void => { rows.value = [] })
}

/**
 * 使用共享筛选字段精确匹配编码值和坐标，文本模糊匹配，区间含首尾。
 *
 * @param row - 待筛选的地区
 * @param filters - 已应用筛选
 * @returns 是否命中全部已应用条件
 */
function matches(row: Region, filters: Record<string, string>): boolean {
  return fields.every((field: FilterField): boolean => {
    const from: string = filterValue(filters, field)
    const actual: unknown = row[field.key as keyof Region]
    if (field.end) {
      const end: string = filterValue(filters, field, true)
      return (!from && !end) || (typeof actual === 'string' && (!from || actual >= from) && (!end || actual <= end))
    }
    if (!from) return true
    if (field.kind === 'decimal') return actual != null && Number(actual) === Number(from)
    return field.kind === 'text' ? String(actual ?? '').toUpperCase().includes(from.toUpperCase()) : String(actual) === from
  })
}

/**
 * 应用筛选后展开命中记录的祖先。
 *
 * @param values - 本次已应用的条件
 */
function search(values: Record<string, string>): void {
  applied.value = values
  current.value = FIRST_PAGE
  revealed.value = ''
  expanded.value = filtered.value ? branches() : new Set<string>()
}

/**
 * 取可展开的真实区域，避免仅有根键时仍显示“全部折叠”。
 *
 * @returns 有下级的行政区划代码
 */
function branches(): Set<string> {
  const codes: Set<string> = new Set<string>(visible.value.children.keys())
  codes.delete(rootRegion)
  return codes
}

/** 无结果时清除已应用条件和筛选草稿。 */
function resetEmpty(): void {
  filterKey.value++
  search({})
}

/** 展开或收起所有分支。 */
function toggleAll(): void {
  expanded.value = expanded.value.size ? new Set<string>() : branches()
  current.value = FIRST_PAGE
}

/**
 * 单独切换节点的下级。
 *
 * @param code - 要切换的地区编号
 */
function toggle(code: string): void {
  if (expanded.value.has(code)) expanded.value.delete(code)
  else expanded.value.add(code)
  current.value = page.value.pageNum
}

/**
 * 显示字典标签，未知状态保留原值。
 *
 * @param value - 状态编码
 * @returns 对应名称
 */
function statusName(value: string): string {
  return statuses.value.find((item: DictOption): boolean => item.value === value)?.text || value
}

/**
 * 小数转回普通文本，避免经纬度变成科学计数法。
 *
 * @param value - 经纬度
 * @returns 空值显示为空文本
 */
function coordinate(value?: number | null): string {
  return value == null ? '' : Number(value).toFixed(precision).replace(/\.?0+$/, '')
}

/**
 * 按共享字段顺序整理卡片和只读详情。
 *
 * @param row - 地区记录
 * @returns 记录中可展示的字段
 */
function display(row: Region): DisplayField[] {
  return fields.filter((field: FilterField): boolean => field.key in row).map(({key, label}: FilterField): DisplayField => {
    let value: string = String(row[key as keyof Region] ?? '')
    if (key === 'regionLevel') value = levels.find((item: typeof levels[number]): boolean => item.value === row.regionLevel)?.text || value
    if (key === 'parentCode') {
      label = '上级地区'
      value = index.value.label(row.parentCode)
    }
    if (key === 'status') value = statusName(row.status)
    if (key === 'centerLongitude' || key === 'centerLatitude') {
      label += '（GCJ-02）'
      value = coordinate(row[key])
    }
    return {key, label, value: value || '—'}
  })
}

/**
 * 任何一层停用时，禁止新建或迁入下级。
 *
 * @param row - 候选上级
 * @returns 路径中是否存在停用节点
 */
function disabledPath(row: Region): boolean {
  return index.value.path(row.regionCode).some((part: Region): boolean => part.status !== normalStatus)
}

/**
 * 新建顶级地区或下级地区的默认值。
 *
 * @param parent - 已选上级
 * @returns 可编辑草稿
 */
function blank(parent?: Region): Draft {
  return {regionCode: '', parentCode: parent?.regionCode || rootRegion, regionName: '',
    regionLevel: parent ? parent.regionLevel + 1 : province, status: normalStatus, version: 0, orderNum: '0',
    regionAbbr: '', postalCode: '', centerLongitude: '', centerLatitude: '', remark: ''}
}

/**
 * 切到详情或编辑状态。待数据回显后保存草稿起点。
 *
 * @param target - 页内视图
 */
function show(target: Exclude<Mode, 'list'>): void {
  mode.value = target
  errors.value = {}
  choosing.value = false
  if (target !== 'detail') guard.begin()
  void nextTick((): void => { uni.pageScrollTo({scrollTop: 0, duration: 0}) })
}

/**
 * 进入新增地区表单。
 *
 * @param parent - 行内新增时的上级
 */
function add(parent?: Region): void {
  if (!canAdd.value || locked.value || (parent && (parent.regionLevel >= county || disabledPath(parent)))) return
  chosen.value = undefined
  form.value = blank(parent)
  show('create')
}

/**
 * 打开详情或修改表单。有修改权限但不能查询详情时复用列表原值。
 *
 * @param row - 列表行
 * @param action - 打开方式
 * @returns 初始化表单的任务
 */
async function openRow(row: Region, action: 'detail' | 'edit'): Promise<void> {
  if (locked.value || (action === 'detail' ? !canQuery.value : !canEdit.value)) return
  busy.value = true
  try {
    const value: Region = canQuery.value ? (await api.regionDetail(row.regionCode)).data : row
    chosen.value = value
    if (action === 'edit') form.value = {...value, centerLongitude: coordinate(value.centerLongitude),
      centerLatitude: coordinate(value.centerLatitude), orderNum: String(value.orderNum)}
    show(action)
  } catch (error: unknown) {
    if (!isNotified(error)) modal.msgError('读取地区失败')
  } finally {
    busy.value = false
  }
}

/**
 * 页内返回时先执行草稿保护，留在地区列表。
 *
 * @returns 阻止导航组件继续退到工作台
 */
async function backToList(): Promise<boolean> {
  if (!busy.value && await guard.leave()) {
    const scrollTop: number = listScroll
    mode.value = 'list'
    await nextTick()
    uni.pageScrollTo({scrollTop, duration: 0})
  }
  return false
}

/** 在打开上级树时清除上一次的搜索词。 */
function toggleParents(): void {
  choosing.value = !choosing.value
  word.value = ''
}

/**
 * 选择新的上级地区。
 *
 * @param code - 上级区划代码
 */
function selectParent(code: string): void {
  const item: Region | undefined = index.value.byCode.get(code)
  if (!item || disabledPath(item) || !parents.value.some((option: Parent): boolean => option.code === code)) return
  form.value.parentCode = code
  choosing.value = false
  validateField('parentCode')
}

/**
 * 级别变更后上级须重新选择。
 *
 * @param value - 新的地区级别
 */
function changeLevel(value: number): void {
  if (value === form.value.regionLevel) return
  form.value.regionLevel = value
  form.value.parentCode = value === province ? rootRegion : ''
  choosing.value = false
  delete errors.value.parentCode
}

/**
 * 读取输入框原文。
 *
 * @param key - 草稿字段名
 * @returns 输入框文本
 */
function inputValue(key: keyof Draft): string {
  return String(form.value[key] ?? '')
}

/**
 * 只允许写入文本字段，修改模式下不可改动区划代码。
 *
 * @param key - 表单项
 * @param value - 输入文本
 */
function updateField(key: keyof Draft, value: string | number): void {
  if (busy.value || (key === 'regionCode' && mode.value === 'edit')) return
  if (key === 'regionName' || key === 'regionCode' || key === 'regionAbbr' || key === 'postalCode' ||
      key === 'centerLongitude' || key === 'centerLatitude' || key === 'orderNum' || key === 'remark') {
    form.value[key] = String(value ?? '')
    if (errors.value[key]) validateField(key)
    if (key === 'centerLongitude' || key === 'centerLatitude') {
      const other: keyof Draft = key === 'centerLongitude' ? 'centerLatitude' : 'centerLongitude'
      if (errors.value[other]) validateField(other)
    }
  }
}

/**
 * 快速输入后立即保存时，失焦事件携带的最终文本早于节流后的输入事件到达。
 *
 * @param key - 表单项
 * @param value - 失焦时的原始文本
 */
function finishField(key: keyof Draft, value: string): void {
  updateField(key, value)
  validateField(key)
}

/**
 * 验证单个可见字段。
 *
 * @param key - 表单项
 * @returns 是否通过
 */
function validateField(key: keyof Draft): boolean {
  const draft: Draft = form.value
  let reason: string = ''
  if (key === 'regionName' && !draft.regionName.trim()) reason = '请输入地区名称'
  if (key === 'regionLevel' && !levels.some((item: typeof levels[number]): boolean => item.value === draft.regionLevel)) reason = '请选择行政级别'
  if (key === 'status' && draft.status !== normalStatus && draft.status !== disabledStatus) reason = '请选择状态'
  if (key === 'regionCode' && !/^[1-9]\d{5}$/.test(draft.regionCode)) reason = '行政区划代码应为六位数字'
  if (key === 'parentCode' && draft.regionLevel !== province && (!draft.parentCode || draft.parentCode === rootRegion)) reason = '请选择上级地区'
  if (key === 'postalCode' && draft.postalCode?.trim() && !/^\d{6}$/.test(draft.postalCode.trim())) reason = '默认邮编应为六位数字'
  if (key === 'orderNum' && !validSortOrder(draft.orderNum)) reason = sortOrderConstraint('显示顺序').message
  if (key === 'centerLongitude' || key === 'centerLatitude') {
    const limit: number = key === 'centerLongitude' ? longitudeLimit : latitudeLimit
    const value: string = draft[key].trim()
    if (!value && (draft.centerLongitude.trim() || draft.centerLatitude.trim())) reason = '请同时填写经度和纬度'
    if (value && (!/^-?\d{1,3}(\.\d{1,8})?$/.test(value) || Math.abs(Number(value)) > limit)) {
      reason = '范围为 -' + limit + ' 至 ' + limit + '，最多' + precision + '位小数'
    }
  }
  errors.value[key] = reason
  return !reason
}

/**
 * 保留更新版本号及原编号，清空时显式提交空坐标。
 *
 * @param draft - 校验通过的草稿
 * @returns 地区保存数据
 */
function payload(draft: Draft): Region {
  return {...draft, regionName: draft.regionName.trim(), orderNum: Number(draft.orderNum),
    centerLongitude: draft.centerLongitude.trim() ? Number(draft.centerLongitude) : null,
    centerLatitude: draft.centerLatitude.trim() ? Number(draft.centerLatitude) : null}
}

/**
 * 仅提交校验通过的可见编辑表单，失败时保留当前草稿。
 *
 * @returns 保存与刷新结束后的任务
 */
async function save(): Promise<void> {
  const editing: boolean = mode.value === 'edit'
  if (locked.value || (editing ? !canEdit.value : mode.value !== 'create' || !canAdd.value)) return
  const invalid: EditorField[] = editFields.value.filter((item: EditorField): boolean => !validateField(item.key))
  if (invalid.length) return locateField('edit-' + invalid[0].key)
  busy.value = true
  try {
    const value: Region = payload(form.value)
    await api.saveRegion(value, editing)
    guard.finish()
    mode.value = 'list'
    if (!editing && value.parentCode !== rootRegion) expanded.value.add(value.parentCode)
    modal.msgSuccess(editing ? '修改成功' : '新增成功')
    await reload()
  } catch (error: unknown) {
    if (!isNotified(error)) modal.msgError('保存地区失败')
  } finally {
    busy.value = false
  }
}

/**
 * 二次确认后按原版本更新状态，取消时不改列表，版本冲突时重读。
 *
 * @param row - 目标地区
 * @returns 确认及提交任务
 */
async function changeStatus(row: Region): Promise<void> {
  if (locked.value || !canChange.value) return
  busy.value = true
  try {
    const disable: boolean = row.status === normalStatus
    const verb: string = disable ? '停用' : '启用'
    if (!await modal.confirm('是否确认' + verb + '“' + row.regionName + '”？')) return
    await api.toggleRegion(row, disable ? disabledStatus : normalStatus)
    modal.msgSuccess(verb + '成功')
    await reload()
  } catch (error: unknown) {
    if (isVersionConflict(error)) await reload()
    if (!isNotified(error)) modal.msgError('状态修改失败')
  } finally {
    busy.value = false
  }
}
</script>

<style lang="scss" scoped>
@use '../../../../shared/platinum';

.region-row {
  --tree-step: clamp(11px, 3.6vw, 16px);
  --tree-indent: calc((var(--tree-depth) + 1) * var(--tree-step));
  --tree-start: calc(5px - var(--tree-indent));
  --tree-join: 34px;
  --tree-top: -6px;
  --tree-bottom: -6px;
  position: relative;
  margin-left: var(--tree-indent);
  overflow: visible;
  padding: 10px 12px;
  &.expanded { @include platinum.liquid-row; }
}
.region-head, .parent-value, .field-value {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}
.region-head .mobile-action { padding: 0; margin-left: -8px; }
.row-title, .parent-value, .parent-option {
  background: transparent;
  color: var(--admin-fg);
  border-radius: 10px;
  padding: 4px 0;
  margin: 0;
  text-align: left;
  font-size: 15px;
  &::after { border: none; }
  &:active { background: var(--control-pressed); }
  &:focus-visible { outline: 2px solid var(--admin-primary); }
}
.row-title { flex: 1; display: flex; flex-direction: column; align-items: flex-start; gap: 4px; font-weight: 600; }
.muted { font-size: 13px; font-weight: 400; color: var(--admin-muted); }
.status { flex-shrink: 0; @include platinum.tag; }
.field-value {
  font-size: 14px;
  padding: 8px 0;
  line-height: 1.5;
  border-top: 1px solid var(--glass-line);
  .muted { flex: none; }
  text:last-child { max-width: 58%; text-align: right; }
}
.row-actions {
  margin-top: 6px;
  gap: 4px;
  .mobile-action { flex: 1 1 auto; padding: 0 3px; font-size: 13px; gap: 3px; }
}
.parent-value { width: 100%; padding: 8px 12px; @include platinum.dew-field; }
.parents { height: 34vh; min-height: 168px; }
.parent-option {
  --tree-step: 16px;
  --tree-start: 0px;
  position: relative;
  padding-left: calc((1 + var(--tree-depth)) * var(--tree-step));
  width: 100%;
  &.selected { @include platinum.liquid-selection; }
  &[disabled] { color: var(--admin-muted); }
}
.editor-actions { margin-top: 12px; justify-content: flex-end; }
.editor-actions button { flex: 1; margin: 0; }
@media (max-width: 435px) {
  .row-actions .mobile-action { flex-direction: column; min-height: 52px; }
}
</style>
