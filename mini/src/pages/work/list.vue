<template>
  <!-- #ifdef MP-WEIXIN -->
  <page-meta :page-style="$appearance.pageStyle" :background-color="$appearance.navigationColor">
    <navigation-bar :background-color="$appearance.navigationColor" :front-color="$appearance.dark ? '#ffffff' : '#000000'"/>
  </page-meta>
  <!-- #endif -->
  <mobile-navigation :title="navigationTitle" back fallback-tab="/pages/work/index">
    <view class="work-list">
      <view v-if="!authorized" class="page-state">{{ forbiddenMessage }}</view>
      <template v-else>
        <view v-if="logs.length > 1" class="log-tabs">
          <button v-for="key in logs" :key="key" :class="{ selected: type === key }" :aria-pressed="type === key"
                  @click="switchLog(key)">{{ workPages[key].name }}
          </button>
        </view>
        <view v-if="changeSource" class="change-context">
          <text>{{ workPages[changeSource].name }}</text>
          <text v-if="recordId">#{{ recordId }}</text>
        </view>
        <view class="search-line" :class="{ 'calendar-open': calendarOpen }">
          <view class="query-grid">
            <view v-for="field in visibleFilters" :key="field.key" :id="'field-' + field.key"
                  class="query-field" :class="{ 'query-date': field.end, 'is-focused': calendarOpen === field.key,
                                             'is-invalid': field.invalid }">
              <text class="query-label" :class="{ 'is-active': field.active, 'is-invalid': field.invalid }">{{ field.label }}</text>
              <uni-datetime-picker v-if="field.end" type="daterange" :model-value="field.range"
                                   start-placeholder="开始时间" end-placeholder="结束时间" range-separator="至"
                                   :calendar-extras="calendarOpen === field.key ? calendarExtras : emptyCalendar"
                                   @show="showCalendar(field)" @mask-click="calendarOpen = ''"
                                   @calendar-click="previewRange" @month-switch="calendarMonthChanged" @retry="retryCalendar"
                                   @change="setRange(field, $event)"/>
              <uni-easyinput v-else-if="field.kind === 'text' || field.kind === 'integer' || field.kind === 'dictTypes'"
                             :name="field.key" :model-value="field.value" :placeholder="field.label" confirm-type="search"
                             :type="field.kind === 'integer' ? 'number' : 'text'"
                             :disabled="field.kind === 'dictTypes'" :error-message="field.invalid"
                             @update:model-value="setField(field, $event)"
                             @blur="setField(field, $event.detail.value)" @confirm="confirmSearch"/>
              <uni-data-checkbox v-else-if="field.radio" class="mac-options" mode="tag" :localdata="field.options"
                                 :model-value="field.value" @update:model-value="setField(field, $event)"/>
              <uni-data-select v-else :localdata="field.options" :model-value="field.value"
                               :placeholder="field.label" @update:model-value="setField(field, $event)"/>
              <text v-if="field.invalid" class="query-error" role="alert">请输入最多 20 位的整数</text>
            </view>
          </view>
          <view class="query-actions">
            <button class="mobile-action" :class="filterButton.tone" :aria-expanded="more" @click="toggleMore">
              <uni-icons :type="filterButton.mobileIcon" size="18" color="var(--action-tone)"/>
              {{ filterButton.label }}{{ !more && hiddenFilterCount ? ' ' + hiddenFilterCount : '' }}
            </button>
            <button class="mobile-action" :class="buttonActions.reset.tone" :disabled="loading" @click="resetSearch">
              <uni-icons :type="buttonActions.reset.mobileIcon" size="18" color="var(--action-tone)"/>重置
            </button>
            <button class="mobile-action action-search" :class="buttonActions.search.tone" :loading="loading"
                    :disabled="loading" @click="search">
              <uni-icons v-if="!loading" :type="buttonActions.search.mobileIcon" size="18" color="var(--action-tone)"/>搜索
            </button>
          </view>
          <view v-if="!more && filterChips.length" class="filter-chips" aria-label="已应用的筛选条件">
            <button v-for="chip in filterChips" :key="chip.field.key" :disabled="loading"
                    :aria-label="'移除' + chip.field.label + '并搜索'" @click="removeApplied(chip.field)">
              <text>{{ chip.caption }}</text>
              <uni-icons type="closeempty" size="15" color="inherit" aria-hidden="true"/>
            </button>
          </view>
        </view>
        <view class="list-toolbar">
          <button v-if="canAdd" class="mobile-action action-add" :class="buttonActions.add.tone" @click="edit()">
            <uni-icons :type="buttonActions.add.mobileIcon" size="18" color="var(--action-tone)"/>新增
          </button>
          <button v-if="canViewChanges" class="mobile-action" :class="buttonActions.changes.tone" @click="openChanges()">
            <uni-icons :type="buttonActions.changes.mobileIcon" size="18" color="var(--action-tone)"/>变更日志
          </button>
          <button class="mobile-action column-button" :class="buttonActions.columns.tone" :aria-expanded="showColumns" @click="toggleColumns">
            <uni-icons :type="buttonActions.columns.mobileIcon" size="18" color="var(--action-tone)"/>显隐列
          </button>
        </view>
        <view v-if="showColumns" class="column-settings">
          <view class="column-settings-header">
            <text>{{ columns.length }} / {{ allColumns.length }}</text>
            <button :disabled="!hiddenColumns.length" @click="saveColumns([])">恢复默认</button>
          </view>
          <checkbox-group class="column-grid" @change="setColumns">
            <label v-for="column in allColumns" :key="column.key" class="column-choice" :class="{'is-disabled': column.key === primary.key}">
              <view class="choice-check" :class="{'is-checked': column.visible}">
                <uni-icons v-if="column.visible" type="checkmarkempty" size="18" color="var(--liquid-ink)" aria-hidden="true"/>
                <checkbox class="native-check" :value="column.key" :checked="column.visible" :disabled="column.key === primary.key"/>
              </view>
              {{ column.label }}
            </label>
          </checkbox-group>
        </view>
        <view v-if="loading && !rows.length" class="result-list" role="status" aria-label="加载中">
          <view v-for="i in 3" :key="i" class="record placeholder" aria-hidden="true"/>
        </view>
        <view v-else-if="!rows.length" class="page-state list-status" role="status">
          <uni-icons :type="failed ? 'info' : 'search'" size="30" color="inherit" aria-hidden="true"/>
          <text v-if="failed === 'forbidden'">{{ forbiddenMessage }}</text>
          <template v-else-if="failed">
            <text>加载失败</text>
            <button class="mobile-action" :class="buttonActions.refresh.tone" @click="loadRows">
              <uni-icons :type="buttonActions.refresh.mobileIcon" size="18" color="var(--action-tone)"/>重新加载
            </button>
          </template>
          <template v-else-if="hasApplied">
            <text>没有符合条件的记录</text>
            <button class="mobile-action" :class="buttonActions.reset.tone" @click="resetSearch">
              <uni-icons :type="buttonActions.reset.mobileIcon" size="18" color="var(--action-tone)"/>重置筛选
            </button>
          </template>
          <text v-else>暂无数据</text>
        </view>
        <view v-else class="result-list" :class="{refreshing: loading}" :aria-busy="loading">
          <view v-for="(row, index) in rows" :key="row.rowKey" class="record" :class="{expanded: expanded === row.rowKey, 'tree-record': row.branch}"
                :style="row.branch ? {'--tree-depth': row.branch.lines.length} : null">
            <tree-guides v-if="row.branch && !loading" :branch="row.branch" :active="expanded === row.rowKey" dot/>
            <button class="summary" :aria-expanded="expanded === row.rowKey" @click="toggle(row)">
              <view class="record-info">
                <view class="record-heading">
                  <text class="record-title">
                    <text v-for="(part, i) in parts(row, primary)" :key="i" :class="{'search-hit': i % 2}">{{ part }}</text>
                  </text>
                  <text v-if="type === 'changes' && visibleKeys.actionName" class="record-status audit-action"
                        :class="row.actionTone">{{ row.actionName }}</text>
                  <text v-else-if="status" class="record-status"
                        :class="statusTone(valueOf(row, status))">{{ valueOf(row, status) }}
                  </text>
                </view>
                <view v-if="type === 'changes'" class="record-description">
                  <text v-if="visibleKeys.objectName && row.objectName">{{ row.objectName }}</text>
                  <text v-if="visibleKeys.createTime">{{ row.createTime }}</text>
                </view>
                <view v-else class="record-description">
                  <text v-for="column in summary" :key="column.key">
                    <text v-for="(part, i) in parts(row, column)" :key="i" :class="{'search-hit': i % 2}">{{ part }}</text>
                  </text>
                </view>
              </view>
              <uni-icons v-if="type !== 'changes' || row.eventId" :type="expanded === row.rowKey ? 'up' : 'down'" size="17" color="var(--admin-muted)"/>
            </button>
            <view v-if="expanded === row.rowKey" class="detail">
              <view v-if="detailLoading" class="page-state">加载中</view>
              <view v-else-if="detailFailed === 'forbidden'" class="page-state">{{ forbiddenMessage }}</view>
              <button v-else-if="detailFailed" class="page-retry mobile-action" :class="buttonActions.refresh.tone"
                      @click="loadDetail(row, detailPage)">
                <uni-icons :type="buttonActions.refresh.mobileIcon" size="18" color="var(--action-tone)"/>重新加载
              </button>
              <view v-for="column in detailColumns" :key="column.key" class="detail-row">
                <view class="detail-label"><field-label :label="column.label"/></view>
                <view class="detail-value">
                  <text selectable :class="{'log-message': type === 'operlog' && column.key === 'errorMsg', identifier: column.key === page.id || column.key === 'traceId'}">
                    <text v-for="(part, i) in parts(detailRecord || row, column)" :key="i" :class="{'search-hit': i % 2}">{{ part }}</text>
                  </text>
                  <button v-if="canCopy(detailRecord || row, column)" class="copy-value" :aria-label="'复制' + column.label"
                          @click="copyValue(detailRecord || row, column)">复制</button>
                </view>
              </view>
              <rich-text v-if="type === 'notice' && detail?.noticeContent" class="article" :nodes="detail.noticeContent"/>
              <view v-if="type === 'changes' && row.eventId && !detailLoading && !detailFailed" class="audit-detail">
                <template v-if="detail">
                  <view v-if="(row.recordCount || 0) > 1" class="audit-person">
                    <text>{{ detail.objectName }}</text>
                    <text>{{ detail.objectLabel }} #{{ detail.objectId }}</text>
                  </view>
                  <view v-for="(field, index) in detail.fields" :key="index" class="audit-diff">
                    <view class="audit-field">
                      <field-label :label="field.label"/>
                      <uni-icons v-if="field.masked" type="locked" size="15" color="var(--admin-muted)"/>
                    </view>
                    <view class="audit-value"><text>原值</text><text selectable>{{ field.before }}</text></view>
                    <view class="audit-value audit-after"><text>新值</text><text selectable>{{ field.after }}</text></view>
                  </view>
                  <uni-pagination v-if="detailTotal > 1" :current="detailPage" :total="detailTotal" :page-size="1"
                                  @change="loadDetail(row, $event.current)"/>
                </template>
                <view v-else class="page-state">暂无数据</view>
              </view>
            </view>
            <view v-if="rowButtons[index].visible.length" class="record-actions">
              <button v-for="item in rowButtons[index].visible" :key="item.key" class="mobile-action"
                      :class="item.tone" :aria-label="item.label" :aria-expanded="expandedState(row, item.key)"
                      :disabled="item.key === 'remove' && removing" @click="runRowAction(row, item.key)">
                <uni-icons :type="item.mobileIcon" size="18" color="var(--action-tone)"/>
                <text class="button-label">{{ item.label }}</text>
              </button>
            </view>
            <view v-if="menuId === row.rowKey && rowButtons[index].menu.length" class="record-menu">
              <button v-for="item in rowButtons[index].menu" :key="item.key" class="mobile-action"
                      :class="item.tone" @click="runRowAction(row, item.key)">
                <uni-icons :type="item.mobileIcon" size="18" color="var(--action-tone)"/>{{ item.label }}
              </button>
            </view>
          </view>
        </view>
        <view v-if="total > pageSize" :class="{refreshing: loading}">
          <uni-pagination :current="current" :total="total" :page-size="pageSize" @change="changePage"/>
        </view>
      </template>
      <button v-if="standalone" class="page-retry mobile-action" :class="buttonActions.back.tone"
              @click="tab.switchTab('/pages/work/index')">
        <uni-icons :type="buttonActions.back.mobileIcon" size="18" color="var(--action-tone)"/>工作台
      </button>
    </view>
    <page-feedback :show-top="showTop"/>
  </mobile-navigation>
</template>

<script setup lang="ts">
import TreeGuides from '@/components/TreeGuides.vue'
import {useTableQuery, type TableQuery} from '@shared/hooks/useTableQuery'
import {activeFilter, quickFilters as sortedQuickFilters, radioFilter, type QueryFailure} from '@shared/utils/query'
import {DEFAULT_PAGINATION, FIRST_PAGE} from '@shared/constants/pagination'
import {loadAvailablePage, localPage, type LocalPage} from '@shared/utils/pagination'
import {listedTreeRows, type TreeRow} from '@shared/tree-branches'
import FieldLabel from '@/components/FieldLabel.vue'
import MobileNavigation from '@/components/MobileNavigation.vue'
import {locateField, pageTop, formatPhone, parseTime, showConfirm} from '@/utils/common'
import PageFeedback from '@/components/PageFeedback.vue'
import {onPageScroll} from '@dcloudio/uni-app'
import {formatLogJson, textParts, adminUserId, adminRoleId, rootId} from '@shared/ui-fields'
import {type ButtonAction, buttonActions, rowActionOrder, statusTone} from '@shared/button-actions'
import {computed, nextTick, ref, shallowReactive, type Ref, type ComputedRef} from 'vue'
import {createHolidaySource, dateKey} from '@shared/holiday'
import {onLoad, onPullDownRefresh, onResize, onShow} from '@dcloudio/uni-app'
import {type FilterField, clearFilters, filterFields, filterLabelOnly, filterValue, invalidInteger, operLogSources, operLogClearable, updateFilter} from '@shared/table-filters'
import {useUserStore} from '@/store'
import type {DictOption} from '@/store/modules/dict'
import type {ChangeField, ChangeOptions, Filters, PageQuery, WorkRow, Department, ChangeRow, Menu} from '@/api/system/work'
import type {PageRes, R} from '@/utils/request'
import {getHolidayCalendar, workApi} from '@/api/system/work'
import {type EditablePage, type WorkPage, type WorkPageConfig, changePages, changePermissions, logPages, menuType, normalStatus, workPages, yesNo} from '@/utils/constant'
import {useDict} from '@/utils/dict'
import {forbiddenMessage} from '@shared/error-code'
import auth from '@/plugins/auth'
import modal from '@/plugins/modal'
import tab from '@/plugins/tab'
// #ifdef H5
import {useRouter} from 'vue-router'
const router: ReturnType<typeof useRouter> = useRouter()
// #endif

const navigationTitle: Ref<string> = ref<string>('系统管理')
const user: ReturnType<typeof useUserStore> = useUserStore()
const pageSize: number = DEFAULT_PAGINATION.pageSize
/** 附带稳定行键和变更信息的工作台记录。 */
interface ListRow extends WorkRow {
  /** 列表渲染使用的稳定行键。 */
  rowKey: string
  /** 可展开查看明细的变更事件编号。 */
  eventId?: string
  /** 事件内涉及的记录数。 */
  recordCount?: number
}
/** 已转换为显示文本的字段变更明细。 */
type DisplayChangeField = ChangeField & {
  /** 变更前的显示值。 */
  before: string;
  /** 变更后的显示值。 */
  after: string
}
/** 可展开查看字段变化的业务详情。 */
interface Detail extends WorkRow {
  /** 变更字段明细。 */
  fields?: DisplayChangeField[]
}
/** 列表列名、字段键及可选字典。 */
interface Column {
  /** 记录字段键。 */
  key: string;
  /** 列表列标题。 */
  label: string;
  /** 展示字段值所用的字典标识。 */
  dict?: string
}
/** 带显隐状态的列表列配置。 */
interface ListColumn extends Column {
  /** 列表中是否显示该列。 */
  visible: boolean
}
/** 筛选项的编辑草稿及校验状态。 */
interface SearchField extends FilterField {
  /** 单值条件的草稿。 */
  value: string
  /** 日期区间的起止值。 */
  range: string[]
  /** 当前筛选项是否激活。 */
  active: boolean
  /** 是否平铺显示单选项。 */
  radio: boolean
  /** 当前输入是否无效。 */
  invalid: boolean
  /** 筛选候选项。 */
  options: (DictOption & {
    /** 状态标签样式。 */
    tagClass?: string
  })[]
}
/** 已应用条件和对应的摘要文字。 */
type FilterChip = {
  /** 摘要对应的筛选条件。 */
  field: SearchField;
  /** 摘要显示文字。 */
  caption: string
}
/** 绑定共享动作定义的单行按钮。 */
type RowButton = {
  /** 共享按钮动作键。 */
  key: ButtonAction
} & typeof buttonActions[ButtonAction]
/** 直接显示和收进更多菜单的行操作。 */
type RowActions = {
  /** 行内可见按钮。 */
  visible: RowButton[];
  /** 折叠到更多菜单中的按钮。 */
  menu: RowButton[]
}

const type: Ref<WorkPage> = ref<WorkPage>('user')
const authorized: Ref<boolean> = ref<boolean>(false)
const dictType: Ref<string> = ref<string>('')
const rows: Ref<ListRow[]> = ref<ListRow[]>([])
const draft: Ref<Filters> = ref<Filters>({})
const applied: Ref<Filters> = ref<Filters>({})
const more: Ref<boolean> = ref<boolean>(false)
const showColumns: Ref<boolean> = ref<boolean>(false)
const hiddenColumns: Ref<string[]> = ref<string[]>([])
const windowWidth: Ref<number> = ref<number>(uni.getWindowInfo().windowWidth)
const holiday: ReturnType<typeof createHolidaySource> = createHolidaySource(getHolidayCalendar, shallowReactive)
const calendarOpen: Ref<string> = ref<string>('')
const calendarMonth: Ref<string> = ref<string>(dateKey(new Date()).slice(0, 7))
const previewDates: Ref<string[]> = ref<string[]>([])
const inspectedDate: Ref<string> = ref<string>('')
/** 日历数据尚未加载时的空状态。 */
const emptyCalendar: {failed: number[]} = {failed: []}
/** 自然日上展示的日历标记。 */
type CalendarMark = {
  /** 日期标记类别。 */
  kind: string;
  /** 日历格子显示的短标记。 */
  mark: string;
  /** 日期提示标题。 */
  caption: string;
  /** 节日及调休说明。 */
  description: string
}
/** 区间选择器的节假日数据及加载失败信息。 */
type CalendarExtras = typeof emptyCalendar | (ReturnType<typeof holiday.pickerInfo> & {
  /** 按日期键索引的日历提示。 */
  marks: Record<string, CalendarMark>
})
const calendarExtras: ComputedRef<CalendarExtras> = computed<CalendarExtras>((): CalendarExtras => {
  if (!calendarOpen.value) return emptyCalendar
  const [start = '', end = '']: typeof previewDates.value = previewDates.value
  const month: string = calendarMonth.value
  const year: number = Number(month.slice(0, 4))
  const info: ReturnType<typeof holiday.pickerInfo> = holiday.pickerInfo(year, start, end || start, inspectedDate.value)
  // 微信只向视图传当月标记，不把整年数据放入 setData。
  const marks: Record<string, CalendarMark> = {}
  for (const day of holiday.calendars.get(year)?.days ?? []) {
    if (!day.date.startsWith(month)) continue
    const {kind, mark, caption, description}: ReturnType<typeof holiday.calendarDay> = holiday.calendarDay(day.date)
    if (kind) marks[day.date] = {kind, mark, caption, description}
  }
  // 单日已展示完整日期；跨日保留焦点日期，便于区分首尾的休班安排。
  const detail: string = start && (!end || end === start) ? holiday.calendarDay(start).description : info.detail
  return {...info, marks, detail}
})

/**
 * 加载当前日期筛选项的区间和日历面板数据。
 *
 * @param field - 正在编辑的日期区间筛选项
 */
function showCalendar(field: {key: string; range: string[]}): void {
  calendarOpen.value = field.key
  previewDates.value = field.range
  const [start = '', end = '']: typeof field.range = field.range
  inspectedDate.value = end
  calendarMonth.value = (start || dateKey(new Date())).slice(0, 7)
  const [year, month]: number[] = calendarMonth.value.split('-').map(Number)
  holiday.loadPanelDates(new Date(year, month - 1, 1))
  if (start && end) void holiday.loadRange(start, end)
}

/**
 * 更新当前显示月份并补加载相邻日期的节假日信息。
 *
 * @param event - 日历面板发出的 year 和 month
 */
function calendarMonthChanged({year, month}: {year: number; month: number}): void {
  calendarMonth.value = dateKey(new Date(year, month - 1, 1)).slice(0, 7)
  holiday.loadPanelDates(new Date(year, month - 1, 1))
}

/**
 * 预览点选日期与起止区间，暂不提交筛选。
 *
 * @param event - 包含 range 和 fulldate 的选日事件
 */
function previewRange({range, fulldate}: {range: {before: string; after: string}; fulldate: string}): void {
  const {before, after}: typeof range = range
  inspectedDate.value = fulldate
  previewDates.value = after ? [before, after].sort() : [before]
  if (after) void holiday.loadRange(previewDates.value[0], previewDates.value[1])
}

/** 按当前显示月份重试加载缺失年度的日历数据。 */
function retryCalendar(): void {
  const [year, month]: number[] = calendarMonth.value.split('-').map(Number)
  for (const failed of calendarExtras.value.failed) void holiday.loadHolidays(failed, true)
  holiday.loadPanelDates(new Date(year, month - 1, 1))
}
const parents: Map<string, string> = new Map<string, string>()
onResize(({size}: Page.ResizeOption): void => { if (size) windowWidth.value = size.windowWidth })
const current: Ref<number> = ref<number>(FIRST_PAGE)
const total: Ref<number> = ref<number>(0)
const loading: Ref<boolean> = ref<boolean>(false)
const failed: Ref<QueryFailure | undefined> = ref<QueryFailure>()
const listQuery: TableQuery = useTableQuery({loading, failure: failed})
const removing: Ref<boolean> = ref<boolean>(false)
const expanded: Ref<string | undefined> = ref<string>()
const menuId: Ref<string | undefined> = ref<string>()
const filterButton: ComputedRef<typeof buttonActions.filter> = computed<typeof buttonActions.filter>((): typeof buttonActions.filter =>
    more.value ? buttonActions.collapse : buttonActions.filter)
const standalone: Ref<boolean> = ref<boolean>(false)
const dictionaries: Ref<Record<string, DictOption[]>> = ref<Record<string, DictOption[]>>({})
const changeSource: Ref<EditablePage | undefined> = ref<EditablePage>()
const recordId: Ref<string> = ref<string>('')
const changeOptions: Ref<ChangeOptions | undefined> = ref<ChangeOptions>()
const detail: Ref<Detail | undefined> = ref<Detail>()
const detailPage: Ref<number> = ref<number>(FIRST_PAGE)
const detailTotal: Ref<number> = ref<number>(0)
const detailLoading: Ref<boolean> = ref<boolean>(false)
const detailFailed: Ref<QueryFailure | undefined> = ref<QueryFailure>()
const detailQuery: TableQuery = useTableQuery({loading: detailLoading, failure: detailFailed})
/** 针对某个业务对象的变更记录筛选上下文。 */
type ChangeContext = {
  /** 关联对象类型。 */
  objectType?: EditablePage;
  /** 关联业务记录编号。 */
  objectId?: string;
  /** 发起变更的功能。 */
  sourceKey?: EditablePage
}
const context: ComputedRef<ChangeContext> = computed<ChangeContext>((): ChangeContext => {
  if (type.value !== 'changes' || !changeSource.value) return {}
  if (recordId.value) return {objectType: changeSource.value, objectId: recordId.value}
  if (changeSource.value === 'data') return {sourceKey: 'dict', objectType: 'data'}
  return {sourceKey: changeSource.value}
})
const canViewChanges: ComputedRef<boolean> = computed<boolean>((): boolean => changePages.some((key: EditablePage): boolean => key === type.value)
    && auth.hasPermi(page.value.permission + ':query'))

/**
 * 检查工作台页面是否存在并满足当前用户的访问条件。
 *
 * @param key - 待检查的页面键
 * @returns 页面可访问时为 true，并将键收窄为工作台页面类型
 */
function canOpen(key: string): key is WorkPage {
  if (!Object.prototype.hasOwnProperty.call(workPages, key)) return false
  if (key === 'changes') {
    if (changeSource.value) return auth.hasPermi(workPages[changeSource.value].permission + ':query')
    if (!auth.hasPermiOr(changePermissions)) return false
  }
  return auth.hasPermi(workPages[key as WorkPage].permission + ':list')
}

/**
 * 打开当前业务或单条记录对应的变更日志。
 *
 * @param row - 可选的来源记录，省略时查看该业务全部变更
 */
function openChanges(row?: ListRow): void {
  const id: string = row ? '&id=' + row.rowKey : ''
  tab.navigateTo('/pages/work/list?type=changes&source=' + type.value + id)
}

/**
 * 根据变更动作名称选择日志标签色。
 *
 * @param name - 变更动作显示名称
 * @returns 对应的状态样式，无匹配时为空字符串
 */
function changeTone(name: string): '' | 'audit-danger' | 'audit-success' | 'audit-warning' {
  const key: string | undefined = changeOptions.value?.actions.find((option: { label: string; value: string }): boolean => option.label === name)?.value
  if (key === 'delete' || key === 'revoke') return 'audit-danger'
  if (key === 'create' || key === 'grant') return 'audit-success'
  if (key === 'resetPassword' || key === 'scope') return 'audit-warning'
  return ''
}

/**
 * 格式化变更值并区分空字符串与空值。
 *
 * @param value - 变更前或变更后的字段值
 * @returns 详情中可直接显示的文本
 */
function displayChange(value: string | null): string {
  if (value === null) return '—'
  return value === '' ? '""' : value
}

/**
 * 按业务类型读取记录详情或变更明细的指定页。
 *
 * @param row - 展开的列表记录
 * @param number - 变更明细页码
 * @returns 明细加载任务
 */
async function loadDetail(row: ListRow, number: number = FIRST_PAGE): Promise<void> {
  detailPage.value = number
  detail.value = undefined
  const key: WorkPage = type.value
  if (key === 'logininfor' || key === 'operlog') return
  if (key !== 'changes') {
    return detailQuery.load<WorkRow | undefined>(
      async (): Promise<WorkRow | undefined> => key === 'user'
        ? (await workApi.user.get(row.rowKey)).data.user
        : (await workApi[key].get(row.rowKey)).data,
      (record: WorkRow | undefined): void => {
        if (record) detail.value = record
        else detailFailed.value = 'failed'
      })
  }
  const params: PageQuery = {...applied.value, ...context.value, eventId: row.eventId, pageNum: number, pageSize: 1}
  return detailQuery.load<PageRes<ChangeRow>>(
    (): Promise<PageRes<ChangeRow>> => loadAvailablePage<ChangeRow, PageQuery>(workApi.changes.list, params),
    (result: PageRes<ChangeRow>): void => {
      detailPage.value = result.total ? result.pageNum : FIRST_PAGE
      detailTotal.value = result.total
      const item: ChangeRow | undefined = result.data[0]
      if (!item) return
      detail.value = {
        ...item,
        objectLabel: changeOptions.value?.objects.find((option: { label: string; value: string }): boolean => option.value === item.objectType)?.label,
        fields: item.fields.map((field: ChangeField): DisplayChangeField => ({
          ...field, before: displayChange(field.beforeValue), after: displayChange(field.afterValue)
        }))
      }
    })
}

/**
 * 菜单类型代码对应的显示名称。
 *
 * @see [menuType](../../../../shared/ui-fields.ts)
 */
const menuLabels: Record<string, string> = {[menuType.directory]: '目录', [menuType.page]: '菜单', [menuType.button]: '按钮'}

// 保留首列作为记录标题，从用户选中的字段中生成窄屏摘要和详情。
/** 由字段键、标签和可选字典标识组成的列定义。 */
type ColumnSpec = [key: string, label: string, dict?: string]
/** 各工作台列表的字段键、标题与关联字典。 */
const fields: Record<WorkPage, ColumnSpec[]> = {
  user: [
    ['userName', '用户名称'], ['nickName', '用户昵称'], ['phonenumber', '手机号码'],
    ['dept', '部门名称'], ['email', '邮箱'], ['sex', '用户性别', 'sys_user_sex'],
    ['status', '状态', 'sys_normal_disable'], ['createTime', '创建时间'], ['remark', '备注']
  ],
  role: [
    ['roleName', '角色名称'], ['roleKey', '权限字符'], ['roleSort', '显示顺序'],
    ['status', '状态', 'sys_normal_disable'], ['createTime', '创建时间'], ['remark', '备注']
  ],
  menu: [
    ['menuName', '菜单名称'], ['menuType', '菜单类型'], ['parentName', '上级菜单'],
    ['orderNum', '显示排序'], ['path', '路由地址'], ['perms', '权限标识'], ['component', '组件路径'],
    ['visible', '显示状态', 'sys_show_hide'], ['status', '状态', 'sys_normal_disable']
  ],
  dept: [
    ['deptName', '部门名称'], ['parentName', '上级部门'], ['leader', '负责人'],
    ['orderNum', '显示排序'], ['status', '状态', 'sys_normal_disable'], ['phone', '联系电话'], ['email', '邮箱']
  ],
  post: [
    ['postName', '岗位名称'], ['postCode', '岗位编码'], ['postSort', '显示顺序'],
    ['status', '状态', 'sys_normal_disable'], ['createTime', '创建时间'], ['remark', '备注']
  ],
  dict: [
    ['dictName', '字典名称'], ['dictType', '字典类型'], ['createTime', '创建时间'],
    ['status', '状态', 'sys_normal_disable'], ['remark', '备注']
  ],
  data: [
    ['dictLabel', '数据标签'], ['dictValue', '数据键值'], ['dictSort', '数据排序'],
    ['status', '状态', 'sys_normal_disable'], ['dictType', '字典类型'], ['remark', '备注']
  ],
  config: [
    ['configName', '参数名称'], ['configKey', '参数键名'], ['configValue', '参数键值'],
    ['configType', '系统内置', 'sys_yes_no'], ['createTime', '创建时间'], ['remark', '备注']
  ],
  notice: [
    ['noticeTitle', '公告标题'], ['noticeType', '公告类型', 'sys_notice_type'], ['createBy', '操作人员'],
    ['status', '状态', 'sys_notice_status'], ['createTime', '创建时间']
  ],
  changes: [
    ['actorName', '操作人员'], ['actionName', '变更动作'], ['objectName', '记录名称'],
    ['sourceName', '发起功能'], ['objectLabel', '对象类型'], ['objectId', '记录编号'],
    ['createTime', '操作时间'], ['eventId', '操作编号'], ['actorId', '操作人编号']
  ],
  operlog: [
    ['title', '系统模块'], ['operName', '操作人员'], ['operTime', '操作时间'], ['changeEventId', '变更操作编号'],
    ['businessType', '操作类型', 'sys_oper_type'], ['operIp', '操作地址'], ['operLocation', '操作地点'],
    ['requestMethod', '请求方式'], ['operUrl', '请求地址'], ['method', '操作方法'],
    ['status', '操作状态', 'sys_common_status'], ['costTime', '消耗时间'], ['traceId', 'Trace ID'],
    ['logSource', '日志来源'], ['clearable', '清除类型'], ['errorMsg', '错误消息']
  ],
  logininfor: [
    ['userName', '用户名称'], ['ipaddr', '登录地址'], ['loginTime', '登录时间'],
    ['loginLocation', '登录地点'], ['browser', '浏览器'], ['os', '操作系统'],
    ['status', '登录状态', 'sys_common_status'], ['msg', '操作信息']
  ]
}

const page: ComputedRef<WorkPageConfig> = computed<WorkPageConfig>((): WorkPageConfig => workPages[type.value])
const api: ComputedRef<typeof workApi[WorkPage]> = computed<typeof workApi[WorkPage]>((): typeof workApi[WorkPage] => workApi[type.value])
const allColumns: ComputedRef<ListColumn[]> = computed<ListColumn[]>((): ListColumn[] =>
    fields[type.value].map(([key, label, dict]: ColumnSpec, index: number): ListColumn => ({
      key, label, dict, visible: index === 0 || !hiddenColumns.value.includes(key)
    })))
const columns: ComputedRef<ListColumn[]> = computed<ListColumn[]>((): ListColumn[] => allColumns.value.filter((column: ListColumn): boolean => column.visible))
const visibleKeys: ComputedRef<Record<string, boolean>> = computed<Record<string, boolean>>((): Record<string, boolean> =>
    Object.fromEntries(columns.value.map((column: ListColumn): [string, boolean] => [column.key, true])))
const detailRecord: ComputedRef<WorkRow | undefined> = computed<WorkRow | undefined>((): WorkRow | undefined => {
  const row: ListRow | undefined = rows.value.find((item: ListRow): boolean => item.rowKey === expanded.value)
  if (!detail.value || type.value === 'changes') return row
  return {...row, ...detail.value, parentName: detail.value.parentName || row?.parentName}
})
const detailColumns: ComputedRef<ListColumn[]> = computed<ListColumn[]>((): ListColumn[] => {
  if (detailLoading.value || detailFailed.value) return []
  if (type.value !== 'changes') return columns.value
  return columns.value.filter(({key}: ListColumn): boolean => detailRecord.value?.[key] != null
      && !['actorName', 'actionName', 'objectName', 'createTime'].includes(key))
})
const columnKey: ComputedRef<string> = computed<string>((): string => 'ruoyi:columns:' + user.id + ':work-' + type.value)
const definitions: ComputedRef<FilterField[]> = computed<FilterField[]>((): FilterField[] => authorized.value
    ? filterFields(type.value).filter((field: FilterField): boolean => !Object.prototype.hasOwnProperty.call(context.value, field.key)) : [])
const filters: ComputedRef<SearchField[]> = computed<SearchField[]>((): SearchField[] => definitions.value.map((field: FilterField): SearchField => {
  const {kind, end}: typeof field = field
  const from: string = kind === 'dictTypes' ? dictType.value : filterValue(draft.value, field)
  const to: string = end ? filterValue(draft.value, field, true) : ''
  const options: DictOption[] = dictionaries.value[kind] ?? field.options
  const radio: boolean = radioFilter(kind, options.length)
  return {
    ...field, value: from, range: end && from && to ? [from.slice(0, 10), to.slice(0, 10)] : [],
    active: activeFilter(draft.value, field), radio, invalid: invalidInteger(draft.value, field),
    options: radio ? [...options, {text: '全部', value: ''}]
        .map((item: DictOption): DictOption & {tagClass: string} => ({...item, tagClass: statusTone(item.text)})) : options
  }
}))
const quickFilters: ComputedRef<SearchField[]> = computed<SearchField[]>((): SearchField[] =>
    sortedQuickFilters<SearchField>(filters.value.filter((item: SearchField): boolean => item.kind !== 'dictTypes'))
      .slice(0, windowWidth.value >= 800 ? 3 : windowWidth.value >= 560 ? 2 : 1))
const visibleFilters: ComputedRef<SearchField[]> = computed<SearchField[]>((): SearchField[] => more.value ? filters.value : quickFilters.value)
const hiddenFilterCount: ComputedRef<number> = computed<number>((): number =>
    filters.value.filter((field: SearchField): boolean => field.active && !quickFilters.value.includes(field)).length)
// 已生效的条件与正在编辑的内容分开，避免收起面板后看不出哪些条件仍在限制结果。
const appliedFilters: ComputedRef<SearchField[]> = computed<SearchField[]>((): SearchField[] =>
    filters.value.filter((field: SearchField): boolean => activeFilter(applied.value, field)))
const hasApplied: ComputedRef<boolean> = computed<boolean>((): boolean => appliedFilters.value.length > 0)
const filterChips: ComputedRef<FilterChip[]> = computed<FilterChip[]>((): FilterChip[] => {
  // 快捷项的草稿可能在失焦时才同步。把动态提示放在最后，避免点按时移走其他条件。
  const hidden: SearchField[] = appliedFilters.value.filter((field: SearchField): boolean => !quickFilters.value.includes(field))
  const edited: SearchField[] = appliedFilters.value.filter((field: SearchField): boolean => quickFilters.value.includes(field) && !matchesDraft(field))
  return [...hidden, ...edited].map((field: SearchField): FilterChip => {
    const value: string = filterValue(applied.value, field)
    const text: string = field.end
        ? value.slice(0, 10) + ' 至 ' + filterValue(applied.value, field, true).slice(0, 10)
        : field.options.find((option: DictOption): boolean => option.value === value)?.text || value
    return {field, caption: filterLabelOnly.has(field.key) ? field.label : field.label + ' · ' + text}
  })
})

/**
 * 比较筛选项草稿与已应用的值，区间同时核对两端。
 *
 * @param field - 待比较的筛选项
 * @returns 当前条件未被再次编辑时为 true
 */
function matchesDraft(field: FilterField): boolean {
  return filterValue(draft.value, field) === filterValue(applied.value, field)
      && (!field.end || filterValue(draft.value, field, true) === filterValue(applied.value, field, true))
}

const primary: ComputedRef<ListColumn> = computed<ListColumn>((): ListColumn => columns.value[0])
const summary: ComputedRef<ListColumn[]> = computed<ListColumn[]>((): ListColumn[] =>
    columns.value.slice(1).filter((item: ListColumn): boolean => item.key !== 'status').slice(0, 2))
const status: ComputedRef<ListColumn | undefined> = computed<ListColumn | undefined>((): ListColumn | undefined =>
    columns.value.find((item: ListColumn): boolean => item.key === 'status'))
const logs: ComputedRef<WorkPage[]> = computed<WorkPage[]>((): WorkPage[] => !changeSource.value && logPages.includes(type.value) ? logPages.filter(canOpen) : [])
const canQuery: ComputedRef<boolean> = computed<boolean>((): boolean => auth.hasPermi(page.value.permission + ':query'))
const canAdd: ComputedRef<boolean> = computed<boolean>((): boolean => 'add' in api.value && auth.hasPermi(page.value.permission + ':add')
    && (type.value !== 'user' || auth.hasPermi('system:user:query')))
const canEdit: ComputedRef<boolean> = computed<boolean>((): boolean => 'update' in api.value && auth.hasPermiAnd([
  page.value.permission + ':edit', page.value.permission + ':query'
]))
const canRemove: ComputedRef<boolean> = computed<boolean>((): boolean => auth.hasPermi(page.value.permission + ':remove'))

const keywords: ComputedRef<Record<string, string>> = computed<Record<string, string>>((): Record<string, string> => Object.fromEntries(definitions.value
    .filter((field: FilterField): boolean => field.kind === 'text')
    .map((field: FilterField): [string, string] => [field.key, filterValue(applied.value, field)])))

/**
 * 按当前搜索关键词拆分单元格文本以突出命中片段。
 *
 * @param row - 当前行
 * @param column - 需要展示的列
 * @returns 供逐段渲染的文本
 */
function parts(row: WorkRow, column: Column): string[] {
  const term: string = keywords.value[column.key]
  const value: unknown = term && column.key === 'phonenumber' ? row[column.key] : valueOf(row, column)
  if (type.value === 'operlog' && column.key === 'errorMsg') return textParts(formatLogJson(String(value ?? '')), term)
  return textParts(value, term)
}

/**
 * 按内容长度和字段类型判断是否显示复制操作。
 *
 * @param row - 当前行
 * @param column - 待检查的列
 * @returns 允许复制时为 true
 */
function canCopy(row: WorkRow, column: Column): boolean {
  const value: unknown = valueOf(row, column)
  return value !== '-' && (String(value).length > 12 || ['phonenumber', 'email', 'userName'].includes(column.key))
}
/**
 * 复制单元格内容，手机号使用原始字段值。
 *
 * @param row - 当前行
 * @param column - 要复制的列
 */
function copyValue(row: WorkRow, column: Column): void {
  const value: unknown = column.key === 'phonenumber' ? row[column.key] : valueOf(row, column)
  uni.setClipboardData({
    data: String(value), showToast: false,
    // 在剪贴板写入成功后显示提示。
    success: (): (() => void) | undefined => modal.msgSuccess('复制成功'),
      // 在剪贴板写入失败后显示错误提示。
      fail: (): (() => void) | undefined => modal.msgError('复制失败')
  })
}

/**
 * 按列解释关联对象、字典值及缺失字段。
 *
 * @param row - 当前行
 * @param column - 展示列定义
 * @returns 适合在列表单元格中展示的值
 */
function valueOf(row: WorkRow, column: Column): unknown {
  const value: unknown = row[column.key]
  if (column.key === 'dept') return row.dept?.deptName || '-'
  if (column.key === 'clearable') return operLogClearable[value ? '1' : '0']
  if (column.key === 'logSource') return operLogSources[value as keyof typeof operLogSources] || '-'
  if (column.key === 'menuType') return menuLabels[String(value)] || '-'
  if (value == null || value === '') return '-'
  if (column.key === 'phonenumber') return formatPhone(value)
  if (column.key === 'createTime') return parseTime(String(value)) || value
  if (!column.dict) return value
  return dictionaries.value[column.dict]?.find((item: DictOption): boolean => item.value === String(value))?.text || value
}

/**
 * 检查访问权限及必要上下文后切换列表业务类型。
 *
 * @param key - 目标页面键
 */
function selectPage(key: string): void {
  if (!canOpen(key)) return
  if (key === 'data' && !dictType.value) return
  type.value = key
  authorized.value = true
  const saved: string[] | undefined = uni.getStorageSync<string[] | undefined>(columnKey.value)
  hiddenColumns.value = Array.isArray(saved) ? saved : []
  showColumns.value = false
  parents.clear()
  navigationTitle.value = recordId.value ? '变更历史' : logs.value.length > 1 ? '日志管理' : page.value.name
  uni.setNavigationBarTitle({title: navigationTitle.value})
}

/**
 * 切换日志类型并清除上一页签的记录和搜索条件。
 *
 * @param key - 目标日志页面键
 */
function switchLog(key: WorkPage): void {
  if (type.value === key || loading.value) return
  clearRows()
  selectPage(key)
  resetSearch()
}

/** 变更日志分页数据和筛选选项。 */
type ChangeResult = [PageRes<ChangeRow>, ChangeOptions]
/** 扁平化树节点与配套字典。 */
type TreeResult = [TreeRow<Department | Menu>[], Record<string, DictOption[]>]
/** 普通分页记录与配套字典。 */
type ListResult = [PageRes<WorkRow>, Record<string, DictOption[]>]

/** 同时清空当前列表及记录总数。 */
function clearRows(): void {
  rows.value = []
  total.value = 0
}

/**
 * 按已应用条件加载分页记录、树形数据或变更日志及所需字典。
 *
 * @returns 业务列表查询任务
 */
async function loadRows(): Promise<void> {
  if (!authorized.value || loading.value) return
  expanded.value = undefined
  menuId.value = undefined
  detailQuery.cancel()
  detail.value = undefined
  const key: WorkPage = type.value
  const query: Filters = {...applied.value, ...context.value}
  if (key === 'data') query.dictType = dictType.value
  const pageQuery: PageQuery = {...query, pageNum: current.value, pageSize}
  if (key === 'changes') {
    return listQuery.load<ChangeResult>((): Promise<ChangeResult> => Promise.all([
      loadAvailablePage<ChangeRow, PageQuery>(workApi.changes.list, pageQuery),
      changeOptions.value ?? workApi.changes.options().then((response: R<ChangeOptions>): ChangeOptions => response.data)
    ]), ([result, options]: ChangeResult): void => {
      changeOptions.value = options
      dictionaries.value = Object.fromEntries(Object.entries(options).map(
          ([kind, entries]: [string, ChangeOptions[keyof ChangeOptions]]): [string, DictOption[]] =>
              [kind, entries.map(({value, label}: ChangeOptions[keyof ChangeOptions][number]): DictOption => ({value, text: label}))]))
      rows.value = result.data.map((row: ChangeRow, i: number): ListRow => ({
        ...row, rowKey: row.eventId || 'deleted-' + i,
        objectName: row.recordCount > 1 ? row.recordCount + ' 条记录' : row.objectName,
        objectLabel: options.objects.find((option: { label: string; value: string }): boolean => option.value === row.objectType)?.label,
        actionTone: changeTone(row.actionName)
      }))
      current.value = result.total ? result.pageNum : FIRST_PAGE
      total.value = result.total
    }, clearRows)
  }
  const names: Set<string> = new Set<string>(allColumns.value
      .map((column: ListColumn): string | undefined => column.dict).filter((name: string | undefined): name is string => !!name))
  definitions.value.forEach((field: FilterField): void => {
    if (field.kind.startsWith('sys_')) names.add(field.kind)
  })
  if (key === 'menu' || key === 'dept') {
    // 接口返回完整树。先生成连线再分页，筛选后沿用首次加载的上级名称。
    return listQuery.load<TreeResult>((): Promise<TreeResult> => Promise.all([
      key === 'menu'
        ? workApi.menu.list(query).then(({data}: R<Menu[]>): TreeRow<Menu>[] => listedTreeRows<'menuId', Menu>(data, 'menuId'))
        : workApi.dept.list(query).then(({data}: R<Department[]>): TreeRow<Department>[] => listedTreeRows<'deptId', Department>(data, 'deptId')),
      useDict(...names)
    ]), ([matches, labels]: TreeResult): void => {
      dictionaries.value = labels
      if (!definitions.value.some((field: FilterField): boolean => activeFilter(query, field))) parents.clear()
      for (const {node} of matches) {
        if ('menuId' in node) parents.set(node.menuId, node.menuName)
        else parents.set(node.deptId, node.deptName)
      }
      const slice: LocalPage<TreeRow<Department | Menu>> = localPage<TreeRow<Department | Menu>>(matches, current.value, pageSize)
      total.value = slice.total
      current.value = slice.pageNum
      rows.value = slice.data.map(({node, lines, open}: TreeRow<Department | Menu>): ListRow => ({
        ...node, rowKey: 'menuId' in node ? node.menuId : node.deptId, parentName: parents.get(node.parentId), branch: {lines, open}
      }))
    }, clearRows)
  }
  return listQuery.load<ListResult>((): Promise<ListResult> => Promise.all([
    loadAvailablePage<WorkRow, PageQuery>(workApi[key].list, pageQuery), useDict(...names)
  ]), ([result, labels]: ListResult): void => {
    dictionaries.value = labels
    rows.value = result.data.map((row: WorkRow): ListRow => ({...row, rowKey: String(row[page.value.id])}))
    current.value = result.total ? result.pageNum : FIRST_PAGE
    total.value = result.total
  }, clearRows)
}

/**
 * 切换到指定页并在 H5 中同步日志页签的路由参数。
 *
 * @param event - 分页组件提供的 current 目标页码
 */
function changePage({current: number}: {current: number}): void {
  if (loading.value) return
  // #ifdef H5
  // 切换日志或清除联动编号时同步路由，刷新和浏览器前进不会恢复上一个页签。
  if (!changeSource.value && logPages.includes(type.value)) {
    const {query}: typeof router.currentRoute.value = router.currentRoute.value
    if (query.type !== type.value || query.operationId) {
      const operationId: string | undefined = applied.value.operationId ? String(applied.value.operationId) : undefined
      void router.replace({query: {...query, type: type.value, operationId}})
    }
  }
  // #endif
  current.value = number
  loadRows()
}

/**
 * 将单个筛选项写入未提交的查询草稿。
 *
 * @param field - 筛选定义
 * @param value - 新的字段值
 */
function setField(field: FilterField, value: string): void {
  updateFilter(draft.value, field, value)
}

/**
 * 关闭日历并同步日期区间两端，清除时移除对应条件。
 *
 * @param field - 日期筛选项
 * @param dates - 选择的开始和结束日期
 */
function setRange(field: FilterField, dates: string[]): void {
  calendarOpen.value = ''
  const [start, end]: string[] = dates || []
  updateFilter(draft.value, field, start ? start + ' 00:00:00' : '')
  updateFilter(draft.value, field, end ? end + ' 23:59:59' : '', true)
}

// uni-easyinput 回车后触发失焦，待最终输入值同步后再查询。
/** 等待最后一次输入更新后再发起搜索。 */
function confirmSearch(): void {
  nextTick(search)
}

/** 检查筛选条件并从首页重新加载已应用的查询结果。 */
function search(): void {
  if (loading.value) return
  const invalid: SearchField | undefined = filters.value.find((field: SearchField): boolean => field.invalid)
  if (invalid) {
    more.value = true
    void locateField(invalid.key)
    return
  }
  applied.value = {...draft.value}
  more.value = false
  changePage({current: FIRST_PAGE})
}

/**
 * 移除单个已应用条件，保留用户另行修改的草稿。
 *
 * @param field - 要移除的筛选项
 */
function removeApplied(field: FilterField): void {
  if (loading.value) return
  if (matchesDraft(field)) clearFilters(draft.value, [field])
  clearFilters(applied.value, [field])
  changePage({current: FIRST_PAGE})
}

/** 清空搜索草稿并重新提交查询。 */
function resetSearch(): void {
  if (loading.value) return
  draft.value = {}
  search()
}

/** 切换更多筛选面板并收起列设置。 */
function toggleMore(): void {
  more.value = !more.value
  showColumns.value = false
}

/** 切换列设置并收起更多筛选面板。 */
function toggleColumns(): void {
  showColumns.value = !showColumns.value
  more.value = false
}

/**
 * 根据复选框组值计算需要隐藏的非首列字段。
 *
 * @param event - 列选择变化事件
 */
function setColumns(event: {detail: {value: string[]}}): void {
  const checked: string[] = event.detail.value
  saveColumns(allColumns.value.slice(1).filter((column: ListColumn): boolean => !checked.includes(column.key)).map((column: ListColumn): string => column.key))
}

/**
 * 更新并持久化当前列表的隐藏列偏好。
 *
 * @param keys - 需要隐藏的列键
 */
function saveColumns(keys: string[]): void {
  hiddenColumns.value = keys
  uni.setStorage({key: columnKey.value, data: keys})
}

/**
 * 检查当前行是否属于不可执行敏感操作的内置记录。
 *
 * @param row - 待检查的列表记录
 * @returns 受保护时为 true
 */
function protectedRecord(row: ListRow): boolean {
  return row.admin || (type.value === 'user' && row.userId === adminUserId)
      || (type.value === 'role' && row.roleId === adminRoleId)
}

const rowButtons: ComputedRef<RowActions[]> = computed<RowActions[]>((): RowActions[] => rows.value.map((row: ListRow): RowActions => {
  const keys: ButtonAction[] = []
  if (type.value === 'changes') {
    if (row.eventId) keys.push('detail')
  } else {
    if (canQuery.value) keys.push('detail')
    if (canEdit.value && !protectedRecord(row)) keys.push('edit')
    if (type.value === 'dict' && canOpen('data')) keys.push('dictData')
    if (type.value === 'operlog' && row.changeEventId && canOpen('changes')) keys.push('changes')
    if (canViewChanges.value) keys.push('history')
    if (allowRemove(row)) keys.push('remove')
  }
  const {visible, menu}: ReturnType<typeof rowActionOrder> = rowActionOrder(keys)
  // 合并动作键与共享按钮定义。
  const item: (key: ButtonAction) => RowButton = (key: ButtonAction): RowButton => ({key, ...buttonActions[key]})
  return {visible: visible.map(item), menu: menu.map(item)}
}))

/**
 * 读取详情或更多菜单的展开状态。
 *
 * @param row - 当前列表行
 * @param key - 行操作键
 * @returns 是否展开，非展开类动作返回 undefined
 */
function expandedState(row: ListRow, key: ButtonAction): boolean | undefined {
  if (key === 'more') return menuId.value === row.rowKey
  if (key === 'detail') return expanded.value === row.rowKey
}

/**
 * 根据动作键分派当前行的菜单、详情、编辑或删除操作。
 *
 * @param row - 动作所属行
 * @param key - 需要执行的动作
 * @returns 异步动作的完成结果或同步操作的空返回值
 */
function runRowAction(row: ListRow, key: ButtonAction): void | Promise<void> | Promise<UniApp.NavigateToSuccessOptions> {
  const id: string = row.rowKey
  if (key === 'more') {
    menuId.value = menuId.value === id ? undefined : id
    return
  }
  menuId.value = undefined
  if (key === 'detail') return toggle(row)
  if (key === 'edit') return edit(row)
  if (key === 'dictData') return openData(row)
  if (key === 'history') return openChanges(row)
  if (key === 'changes') return tab.navigateTo('/pages/work/list?type=changes&operationId=' + row.changeEventId)
  if (key === 'remove') return remove(row)
}

/**
 * 切换详情展开状态，取消上次请求并按需加载本行详情。
 *
 * @param row - 要切换的列表行
 * @returns 需要加载完整详情时返回查询任务
 */
function toggle(row: ListRow): Promise<void> | undefined {
  menuId.value = undefined
  if (type.value === 'changes' && !row.eventId) return
  const id: string = row.rowKey
  expanded.value = expanded.value === id ? undefined : id
  detailQuery.cancel()
  detail.value = undefined
  if (expanded.value === undefined) return
  if (type.value === 'changes' || ('get' in api.value && canQuery.value)) {
    return loadDetail(row)
  }
  if (type.value === 'operlog' && String(row.status) !== normalStatus
      && visibleKeys.value.errorMsg && row.errorMsg === undefined && canQuery.value) {
    // 列表只返回摘要，展开失败记录时仅把错误消息同步到页面。
    workApi.operlog.detail(id).then((result: R<{ errorMsg?: string }>): void => {
      row.errorMsg = result.data?.errorMsg || null
    }).catch((): void => {
      row.errorMsg = undefined
    })
  }
}

/**
 * 进入指定字典类型的数据列表。
 *
 * @param row - 字典类型记录
 */
function openData(row: ListRow): void {
  if (!row.dictType) return
  tab.navigateTo('/pages/work/list?type=data&dictType=' + encodeURIComponent(row.dictType))
}

/**
 * 进入新增或编辑页面，并携带主键及字典上下文。
 *
 * @param row - 可选的待编辑记录，省略时新增
 */
function edit(row?: ListRow): void {
  let url: string = '/pages/work/edit?type=' + type.value
  if (row) url += '&id=' + row.rowKey
  if (type.value === 'data') url += '&dictType=' + encodeURIComponent(dictType.value)
  tab.navigateTo(url)
}

/**
 * 按接口能力、权限与记录保护状态判断能否删除。
 *
 * @param row - 待检查的记录
 * @returns 当前用户可以删除此行时为 true
 */
function allowRemove(row: ListRow): boolean {
  if (!('remove' in api.value) || !canRemove.value || protectedRecord(row)) return false
  if (type.value === 'dept' && row.parentId === rootId) return false
  if (type.value === 'operlog' && !row.clearable) return false
  if (type.value === 'user' && row.userId === user.id) return false
  return type.value !== 'config' || row.configType !== yesNo.yes
}

/**
 * 确认后删除允许移除的记录并刷新当前列表。
 *
 * @param row - 要删除的列表记录
 * @returns 删除及列表刷新任务
 */
async function remove(row: ListRow): Promise<void> {
  if (!('remove' in api.value)) return
  if (removing.value || !allowRemove(row)) return
  const result: { confirm: boolean } = await showConfirm('是否确认删除“' + row[primary.value.key] + '”？', '删除')
  if (!result.confirm) return
  removing.value = true
  try {
    await api.value.remove(row.rowKey)
    if (rows.value.length === 1 && current.value > FIRST_PAGE) current.value--
    await loadRows()
    modal.msgSuccess('删除成功')
  } catch {
    if (expanded.value !== row.rowKey && rows.value.includes(row)) toggle(row)
  } finally {
    removing.value = false
  }
}

/** 进入工作台列表时的页面与筛选参数。 */
interface ListParams {
  /** 当前列表类型。 */
  type?: WorkPage
  /** 字典数据所属的字典标识。 */
  dictType?: string
  /** 跳转来源功能。 */
  source?: EditablePage
  /** 来源业务记录编号。 */
  id?: string
  /** 指定查询的变更批次编号。 */
  operationId?: string
}

onLoad((options: ListParams = {}): void => {
  standalone.value = getCurrentPages().length === 1
  dictType.value = options.dictType || ''
  if (options.type === 'changes' && options.source && changePages.includes(options.source)) {
    changeSource.value = options.source
    if (options.id && /^[0-9]+$/.test(options.id)) recordId.value = options.id
  }
  if (options.type === 'changes' && options.operationId && /^[0-9]{1,20}$/.test(options.operationId)) {
    draft.value = {operationId: options.operationId}
    applied.value = {...draft.value}
  }
  if (options.type) selectPage(options.type)
})
onShow(loadRows)
onPullDownRefresh((): Promise<void> => loadRows().finally((): void => uni.stopPullDownRefresh()))

const {visible: showTop, scroll}: ReturnType<typeof pageTop> = pageTop()
onPageScroll(scroll)
</script>

<style scoped lang="scss">
@use '../../../../shared/platinum';

.work-list {
  max-width: 800px;
  margin: 0 auto;
  padding: 14px clamp(12px, 4vw, 24px) 58px;
  color: var(--admin-fg);
  font-size: 15px;
}

button:not(.mobile-action) {
  margin: 0;
  font-size: 15px;
  line-height: 1.5;
  min-height: 44px;
  color: inherit;
  background-color: transparent;
}

button::after {
  border: none;
}

.log-tabs, .record-actions, .record-heading, .summary, .record-description {
  display: flex;
  align-items: center;
  gap: 8px;
}

.log-tabs {
  margin-bottom: 14px;
  border-radius: 25px;
  background: var(--control-pressed);
  padding: 3px;
}

.log-tabs button {
  display: grid;
  place-items: center;
  border-radius: 999px;
  flex: 1;
  color: var(--admin-muted);
  font-weight: 500;
}

.log-tabs .selected { font-weight: 600; }

.search-line {
  position: relative;
  z-index: 2;
  padding: 12px;
  margin-bottom: 12px;
}

.query-grid, .column-grid {
  display: grid;
  gap: 12px;
  grid-template-columns: minmax(0, 1fr);
}

.query-field {
  min-width: 0;
}

.query-label {
  display: block;
  margin-bottom: 6px;
  font-size: 13px;
  font-weight: 500;
  color: var(--admin-muted);
}

.query-label.is-active {
  color: var(--mac-blue);
}

.query-field :deep(.uni-easyinput__content), .query-field :deep(.uni-select) {
  min-height: 44px;
  border-radius: 10px;
}

.query-error, .query-label.is-invalid {
  color: var(--admin-danger);
}

.query-error { display: block; margin-top: 4px; font-size: 13px; }

.query-actions, .list-toolbar, .column-settings-header, .column-choice {
  display: flex;
  align-items: center;
  gap: 8px;
}

.query-actions {
  margin-top: 12px;
  flex-wrap: wrap;
}

.query-actions .mobile-action {
  flex: 1 1 auto;
  padding-inline: 6px;
  font-size: 14px;
}

.list-toolbar {
  flex-wrap: wrap;
  margin-bottom: 12px;
}

.list-toolbar .column-button {
  margin-left: auto;
}

.column-settings {
  box-sizing: border-box;
  margin-bottom: 12px;
  padding: 8px 14px 12px;
  border: 1px solid var(--glass-edge);
  border-radius: 16px;
  background: var(--glass-sheen), var(--glass-panel);
  box-shadow: var(--glass-shadow);
}

.column-settings-header {
  justify-content: space-between;
  border-bottom: 1px solid var(--admin-border);
  font-size: 14px;
  color: var(--admin-muted);
}

.column-settings-header button {
  color: var(--mac-blue);
  padding: 0 4px;
}

.column-grid {
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 8px;
}

.column-choice {
  min-height: 44px;
  font-size: 14px;
  gap: 8px;
}

@media (min-width: 560px) {
  .query-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .query-date { grid-column: span 2; }
  .column-grid { grid-template-columns: repeat(3, minmax(0, 1fr)); }
}

@media (min-width: 800px) {
  .query-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

.result-list {
  margin-bottom: 14px;
}

.list-status {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;

  .mobile-action {
    min-width: 44px;
    border-color: var(--glass-line);
    background: var(--glass-panel);
  }
}

// 再查询期间保留卡片高度，避免翻页、刷新时页面因列表临时消失而跳回顶部。
.refreshing {
  pointer-events: none;
  visibility: hidden;
  .record { visibility: visible; }
  .summary, .detail, .record-actions, .record-menu { visibility: hidden; }
}

.record.placeholder { min-height: 134px; }
.record.placeholder, .refreshing .record {
  --line: linear-gradient(var(--glass-line), var(--glass-line));
  background:
    var(--line) 16px 18px / 30% 14px no-repeat,
    var(--line) 16px 47px / 63% 11px no-repeat,
    var(--line) right 16px bottom 18px / 42% 12px no-repeat,
    var(--glass-panel);
}

.record {
  border: 1px solid var(--glass-edge);
  border-radius: 16px;
  overflow: hidden;
  // 展开时由公共露珠样式绘制背景与内阴影。
  &:not(.expanded) {
    background: var(--glass-panel);
    box-shadow: var(--glass-shadow);
  }
}

.tree-record {
  --tree-step: clamp(11px, 3.6vw, 16px);
  --tree-indent: calc((var(--tree-depth) + 1) * var(--tree-step));
  --tree-start: calc(5px - var(--tree-indent));
  --tree-join: 32px;
  --tree-top: -6px;
  --tree-bottom: -6px;
  position: relative;
  overflow: visible;
  margin-left: var(--tree-indent);

  .summary { border-radius: 16px; }
  &:first-child { --tree-top: -1px; --tree-join: 27px; }
  &:last-child { --tree-bottom: -1px; }
}

.record + .record {
  margin-top: 10px;
}

.summary {
  width: 100%;
  padding: 14px 15px;
  text-align: left;
}

.record-info {
  flex: 1;
  min-width: 0;
}

.record-heading {
  justify-content: space-between;
}

.record-title {
  font-size: 16px;
  font-weight: 600;
  overflow-wrap: anywhere;
}

.record-status {
  --tag-tone: var(--action-tone, var(--btn-gray));
  flex: none;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  line-height: 1.5;
  padding: 2px 8px;
  @include platinum.tag;
  &::before { @include platinum.status-dot; }
  &.audit-action { --tag-tone: var(--btn-blue); }
  &.audit-danger { --tag-tone: var(--btn-red); }
  &.audit-success { --tag-tone: var(--btn-green); }
  &.audit-warning { --tag-tone: var(--btn-yellow); }
}

.record-description {
  margin-top: 5px;
  font-size: 13px;
  color: var(--admin-muted);
  justify-content: space-between;
}

.record-description text {
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.detail {
  margin: 0 16px;
  padding: 8px 0 14px;
  border-top: 1px solid var(--glass-line);
}

.detail-row {
  display: grid;
  grid-template-columns: minmax(6.5em, 32%) minmax(0, 1fr);
  align-items: center;
  gap: 10px;
  min-height: 44px;
  padding: 2px 0;
  & + .detail-row { border-top: 1px solid var(--glass-line); }
}

.detail-row text, .article {
  overflow-wrap: anywhere;
}

.detail-value {
  min-width: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}
.detail-value text { min-width: 0; }
.detail-value .identifier { font-family: var(--data-font); font-size: 13px; }
.detail-value .log-message { white-space: pre-wrap; }
.detail-value .copy-value {
  flex: none;
  padding: 2px 8px;
  font-size: 12px;
  color: var(--admin-primary);
  border-radius: 8px;
  margin: 0;
  line-height: 2;
}
.search-hit {
  color: var(--mac-orange);
  background: var(--glass-dense);
  font-weight: 650;
}
.detail-label {
  min-width: 0;
  color: var(--admin-muted);
}

/* #ifdef H5 */
.article :deep(img) {
  max-width: 100%;
  height: auto;
}

/* #endif */
.record-actions, .record-menu {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  justify-content: flex-end;
  padding: 0 10px 10px;
}

.record-actions .mobile-action, .list-toolbar .mobile-action {
  min-width: 44px;
  padding: 0 8px;
}

.record-actions {
  margin-inline: 10px;
  padding: 4px 0;
  border-top: 1px solid var(--glass-line);
}

.record-actions .tone-red { margin-left: 3px; }
.record-actions .mobile-action:only-child { flex: none; padding-inline: 12px; }

.record-menu {
  margin: 0 10px 10px;
  padding: 6px;
  border: 1px solid var(--glass-line);
  background: var(--glass-dense);
  border-radius: 14px;
  @include platinum.dew-panel;
}

.record-menu .mobile-action { flex: 1 1 auto; }

@media (max-width: 440px) {
  .record-actions .mobile-action {
    flex: 1 1 0;
    font-size: 14px;
    gap: 4px;
    padding: 0 4px;
  }
  .record-actions .button-label { white-space: nowrap; }
  .record-actions .mobile-action.tone-slate { flex-grow: 1.45; }
}

@media (max-width: 385px) {
  .record-actions .mobile-action { font-size: 13px; gap: 3px; padding-inline: 2px; }
  .list-toolbar .mobile-action, .query-actions .mobile-action { font-size: 14px; gap: 3px; padding-inline: 6px; }
}

@media (max-width: 345px) {
  .record-actions { gap: 5px; padding-inline: 6px; }
  .record-actions .mobile-action.tone-slate { flex-grow: 1.55; }
}

// 树缩进会占用操作栏宽度，窄屏改为上图下文，保留动作名称和触控面积。
@media (max-width: 499px) {
  .tree-record .record-actions {
    margin-inline: 6px;
    gap: 5px;
    padding-inline: 0;

    .mobile-action { flex: 1 1 0; gap: 4px; padding-inline: 0; }
    .mobile-action.tone-slate { flex-grow: 1.55; }
  }
}

@media (max-width: 385px) {
  .tree-record .record-actions {
    .mobile-action { flex-direction: column; min-height: 50px; gap: 2px; }
    .mobile-action.tone-slate { flex-grow: 1.32; }
  }
}

.filter-chips {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px 8px;
  padding-top: 8px;
  margin-top: 8px;
  border-top: 1px solid var(--glass-line);

  button:not(.mobile-action) {
    --tag-tone: var(--btn-blue);
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 4px 10px;
    max-width: 100%;
    @include platinum.tag(13px);
  }

  text {
    min-width: 0;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}

.change-context, .audit-person, .audit-field {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
  font-weight: 550;
  overflow-wrap: anywhere;
}

.change-context {
  margin: 2px 4px 12px;
  color: var(--mac-blue);
}

.audit-person {
  justify-content: space-between;
  margin: 10px 0;
}

.audit-person text + text {
  color: var(--admin-muted);
  font-size: 13px;
}

.audit-diff {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 6px 12px;
  margin: 8px 0;
  padding: 10px 12px;
  border: 1px solid var(--glass-edge);
  border-radius: 12px;
  background: var(--glass-inset);
  overflow-wrap: anywhere;
}

.audit-field {
  grid-column: 1 / -1;
}

.audit-value text {
  display: block;
  white-space: pre-wrap;
}

.audit-value text:first-child {
  margin-bottom: 4px;
  font-size: 13px;
  color: var(--admin-muted);
}

.audit-after text:first-child {
  color: var(--mac-blue);
}
</style>
