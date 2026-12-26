<template>
  <!-- #ifdef MP-WEIXIN -->
  <page-meta :page-style="$appearance.pageStyle" :background-color="$appearance.navigationColor">
    <navigation-bar :background-color="$appearance.navigationColor"
                    :front-color="$appearance.dark ? '#ffffff' : '#000000'"/>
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
                  class="query-field" :class="{ 'query-date': field.end }">
              <text class="query-label" :class="{ 'is-active': field.active, 'is-invalid': field.invalid }">
                {{ field.label }}
              </text>
              <uni-datetime-picker v-if="field.end" type="daterange" :model-value="field.range"
                                   start-placeholder="开始时间" end-placeholder="结束时间" range-separator="至"
                                   :calendar-extras="calendarOpen === field.key ? calendarExtras : emptyCalendar"
                                   @show="showCalendar(field)" @mask-click="calendarOpen = ''"
                                   @calendar-click="previewRange" @month-switch="calendarMonthChanged"
                                   @retry="retryCalendar"
                                   @change="setRange(field, $event)"/>
              <uni-easyinput v-else-if="field.kind === 'text' || field.kind === 'integer' || field.kind === 'dictTypes'"
                             :name="field.key" :model-value="field.value" :placeholder="field.label"
                             confirm-type="search"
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
              <uni-icons :type="buttonActions.reset.mobileIcon" size="18" color="var(--action-tone)"/>
              重置
            </button>
            <button class="mobile-action action-search" :class="buttonActions.search.tone" :loading="loading"
                    :disabled="loading" @click="search">
              <uni-icons v-if="!loading" :type="buttonActions.search.mobileIcon" size="18" color="var(--action-tone)"/>
              搜索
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
            <uni-icons :type="buttonActions.add.mobileIcon" size="18" color="var(--action-tone)"/>
            新增
          </button>
          <button v-if="canViewChanges" class="mobile-action" :class="buttonActions.changes.tone"
                  @click="openChanges()">
            <uni-icons :type="buttonActions.changes.mobileIcon" size="18" color="var(--action-tone)"/>
            变更日志
          </button>
          <button class="mobile-action column-button" :class="buttonActions.columns.tone" :aria-expanded="showColumns"
                  @click="toggleColumns">
            <uni-icons :type="buttonActions.columns.mobileIcon" size="18" color="var(--action-tone)"/>
            显隐列
          </button>
        </view>
        <view v-if="showColumns" class="column-settings">
          <view class="column-settings-header">
            <text>{{ columns.length }} / {{ allColumns.length }}</text>
            <button :disabled="!hiddenColumns.length" @click="saveColumns([])">恢复默认</button>
          </view>
          <checkbox-group class="column-grid" @change="setColumns">
            <label v-for="column in allColumns" :key="column.key" class="column-choice">
              <checkbox color="var(--admin-primary)" :value="column.key" :checked="column.visible"
                        :disabled="column.key === primary.key"/>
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
              <uni-icons :type="buttonActions.refresh.mobileIcon" size="18" color="var(--action-tone)"/>
              重新加载
            </button>
          </template>
          <template v-else-if="hasApplied">
            <text>没有符合条件的记录</text>
            <button class="mobile-action" :class="buttonActions.reset.tone" @click="resetSearch">
              <uni-icons :type="buttonActions.reset.mobileIcon" size="18" color="var(--action-tone)"/>
              重置筛选
            </button>
          </template>
          <text v-else>暂无数据</text>
        </view>
        <view v-else class="result-list" :class="{refreshing: loading}" :aria-busy="loading">
          <view v-for="(row, index) in rows" :key="row.rowKey" class="record"
                :class="{expanded: expanded === row.rowKey, 'tree-record': row.branch}"
                :style="row.branch ? {'--tree-depth': row.branch.lines.length} : null">
            <tree-guides v-if="row.branch && !loading" :branch="row.branch" :active="expanded === row.rowKey" dot/>
            <button class="summary" :aria-expanded="expanded === row.rowKey" @click="toggle(row)">
              <view class="record-info">
                <view class="record-heading">
                  <text class="record-title">
                    <text v-for="(part, i) in parts(row, primary)" :key="i" :class="{'search-hit': i % 2}">{{
                        part
                      }}
                    </text>
                  </text>
                  <text v-if="type === 'changes' && visibleKeys.actionName" class="record-status audit-action"
                        :class="row.actionTone">{{ row.actionName }}
                  </text>
                  <text v-else-if="status" class="record-status"
                        :class="{ inactive: String(row[status.key]) !== normalStatus }">{{ valueOf(row, status) }}
                  </text>
                </view>
                <view v-if="type === 'changes'" class="record-description">
                  <text v-if="visibleKeys.objectName && row.objectName">{{ row.objectName }}</text>
                  <text v-if="visibleKeys.createTime">{{ row.createTime }}</text>
                </view>
                <view v-else class="record-description">
                  <text v-for="column in summary" :key="column.key">
                    <text v-for="(part, i) in parts(row, column)" :key="i" :class="{'search-hit': i % 2}">{{
                        part
                      }}
                    </text>
                  </text>
                </view>
              </view>
              <uni-icons v-if="type !== 'changes' || row.eventId" :type="expanded === row.rowKey ? 'up' : 'down'"
                         size="17" color="var(--admin-muted)"/>
            </button>
            <view v-if="expanded === row.rowKey" class="detail">
              <view v-if="detailLoading" class="page-state">加载中</view>
              <view v-else-if="detailFailed === 'forbidden'" class="page-state">{{ forbiddenMessage }}</view>
              <button v-else-if="detailFailed" class="page-retry mobile-action" :class="buttonActions.refresh.tone"
                      @click="loadDetail(row, detailPage)">
                <uni-icons :type="buttonActions.refresh.mobileIcon" size="18" color="var(--action-tone)"/>
                重新加载
              </button>
              <view v-for="column in detailColumns" :key="column.key" class="detail-row">
                <view class="detail-label">
                  <field-label :label="column.label"/>
                </view>
                <view class="detail-value">
                  <text selectable
                        :class="{'log-message': type === 'operlog' && column.key === 'errorMsg', identifier: column.key === page.id || column.key === 'traceId'}">
                    <text v-for="(part, i) in parts(detailRecord || row, column)" :key="i"
                          :class="{'search-hit': i % 2}">{{ part }}
                    </text>
                  </text>
                  <button v-if="canCopy(detailRecord || row, column)" class="copy-value"
                          :aria-label="'复制' + column.label"
                          @click="copyValue(detailRecord || row, column)">复制
                  </button>
                </view>
              </view>
              <rich-text v-if="type === 'notice' && detail?.noticeContent" class="article"
                         :nodes="detail.noticeContent"/>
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
                    <view class="audit-value">
                      <text>原值</text>
                      <text selectable>{{ field.before }}</text>
                    </view>
                    <view class="audit-value audit-after">
                      <text>新值</text>
                      <text selectable>{{ field.after }}</text>
                    </view>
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
                <uni-icons :type="item.mobileIcon" size="18" color="var(--action-tone)"/>
                {{ item.label }}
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
        <uni-icons :type="buttonActions.back.mobileIcon" size="18" color="var(--action-tone)"/>
        工作台
      </button>
    </view>
    <page-feedback :show-top="showTop"/>
  </mobile-navigation>
</template>

<script setup lang="ts">
import TreeGuides from '@/components/TreeGuides.vue'
import {listedTreeRows} from '@shared/tree-branches'
import FieldLabel from '@/components/FieldLabel.vue'
import MobileNavigation from '@/components/MobileNavigation.vue'
import {formatPhone, loadFailure, locateField, pageTop, parseTime, showConfirm} from '@/utils/common'
import PageFeedback from '@/components/PageFeedback.vue'
import {onLoad, onPageScroll, onPullDownRefresh, onResize, onShow} from '@dcloudio/uni-app'
import {adminRoleId, adminUserId, formatLogJson, rootId, textParts} from '@shared/ui-fields'
import {type ButtonAction, buttonActions, rowActionOrder} from '@shared/button-actions'
import {computed, nextTick, ref, shallowReactive} from 'vue'
import {createHolidaySource, dateKey} from '@shared/holiday'
import {
  clearFilters,
  type FilterField,
  filterFields,
  filterLabelOnly,
  filterValue,
  invalidInteger,
  operLogClearable,
  operLogSources,
  updateFilter
} from '@shared/table-filters'
import {useUserStore} from '@/store'
import type {DictOption} from '@/store/modules/dict'
import type {ChangeField, ChangeOptions, Filters, PageQuery, WorkRow} from '@/api/system/work'
import {getHolidayCalendar, workApi} from '@/api/system/work'
import type {PageRes} from '@/utils/request'
import {
  changePages,
  changePermissions,
  type EditablePage,
  logPages,
  menuType,
  normalStatus,
  type WorkPage,
  workPages,
  yesNo
} from '@/utils/constant'
import {useDict} from '@/utils/dict'
import auth from '@/plugins/auth'
import modal from '@/plugins/modal'
import tab from '@/plugins/tab'

const navigationTitle = ref('系统管理')
const user = useUserStore()
const pageSize = 10

interface ListRow extends WorkRow {
  rowKey: string
  eventId?: string
  recordCount?: number
}

interface Detail extends WorkRow {
  fields?: (ChangeField & { before: string; after: string })[]
}

interface Column {
  key: string;
  label: string;
  dict?: string
}

const type = ref<WorkPage>('user')
const authorized = ref(false)
const dictType = ref('')
const rows = ref<ListRow[]>([])
const draft = ref<Filters>({})
const applied = ref<Filters>({})
const more = ref(false)
const showColumns = ref(false)
const hiddenColumns = ref<string[]>([])
const windowWidth = ref(uni.getWindowInfo().windowWidth)
const holiday = createHolidaySource(getHolidayCalendar, shallowReactive)
const calendarOpen = ref('')
const calendarMonth = ref(dateKey(new Date()).slice(0, 7))
const previewDates = ref<string[]>([])
const inspectedDate = ref('')
const emptyCalendar = {failed: [] as number[]}
const calendarExtras = computed(() => {
  if (!calendarOpen.value) return emptyCalendar
  const [start = '', end = ''] = previewDates.value
  const month = calendarMonth.value
  const year = Number(month.slice(0, 4))
  const info = holiday.pickerInfo(year, start, end || start, inspectedDate.value)
  // 微信只向视图传当月标记，不把整年数据放入 setData。
  const marks: Record<string, { kind: string; mark: string; caption: string; description: string }> = {}
  for (const day of holiday.calendars.get(year)?.days ?? []) {
    if (!day.date.startsWith(month)) continue
    const {kind, mark, caption, description} = holiday.calendarDay(day.date)
    if (kind) marks[day.date] = {kind, mark, caption, description}
  }
  // 单日已展示完整日期；跨日保留焦点日期，便于区分首尾的休班安排。
  const detail = start && (!end || end === start) ? holiday.calendarDay(start).description : info.detail
  return {...info, marks, detail}
})

function showCalendar(field: { key: string; range: string[] }) {
  calendarOpen.value = field.key
  previewDates.value = field.range
  const [start = '', end = ''] = field.range
  inspectedDate.value = end
  calendarMonth.value = (start || dateKey(new Date())).slice(0, 7)
  const [year, month] = calendarMonth.value.split('-').map(Number)
  holiday.loadPanelDates(new Date(year, month - 1, 1))
  if (start && end) void holiday.loadRange(start, end)
}

function calendarMonthChanged({year, month}: { year: number; month: number }) {
  calendarMonth.value = dateKey(new Date(year, month - 1, 1)).slice(0, 7)
  holiday.loadPanelDates(new Date(year, month - 1, 1))
}

function previewRange({range, fulldate}: { range: { before: string; after: string }; fulldate: string }) {
  const {before, after} = range
  inspectedDate.value = fulldate
  previewDates.value = after ? [before, after].sort() : [before]
  if (after) void holiday.loadRange(previewDates.value[0], previewDates.value[1])
}

function retryCalendar() {
  const [year, month] = calendarMonth.value.split('-').map(Number)
  for (const failed of calendarExtras.value.failed) void holiday.loadHolidays(failed, true)
  holiday.loadPanelDates(new Date(year, month - 1, 1))
}

const parents = new Map<string, string>()
onResize(({size}) => {
  if (size) windowWidth.value = size.windowWidth
})
const current = ref(1)
const total = ref(0)
const loading = ref(false)
const failed = ref<false | ReturnType<typeof loadFailure>>(false)
const removing = ref(false)
const expanded = ref<string>()
const menuId = ref<string>()
const filterButton = computed(() => more.value ? buttonActions.collapse : buttonActions.filter)
const standalone = ref(false)
const dictionaries = ref<Record<string, DictOption[]>>({})
const changeSource = ref<EditablePage>()
const recordId = ref('')
const changeOptions = ref<ChangeOptions>()
const detail = ref<Detail>()
const detailPage = ref(1)
const detailTotal = ref(0)
const detailLoading = ref(false)
const detailFailed = ref<boolean | ReturnType<typeof loadFailure>>(false)
let detailRequest = 0
const context = computed(() => {
  if (type.value !== 'changes' || !changeSource.value) return {}
  if (recordId.value) return {objectType: changeSource.value, objectId: recordId.value}
  if (changeSource.value === 'data') return {sourceKey: 'dict', objectType: 'data'}
  return {sourceKey: changeSource.value}
})
const canViewChanges = computed(() => changePages.some(key => key === type.value)
    && auth.hasPermi(page.value.permission + ':query'))

function canOpen(key: string): key is WorkPage {
  if (!Object.prototype.hasOwnProperty.call(workPages, key)) return false
  if (key === 'changes') {
    if (changeSource.value) return auth.hasPermi(workPages[changeSource.value].permission + ':query')
    if (!auth.hasPermiOr(changePermissions)) return false
  }
  return auth.hasPermi(workPages[key as WorkPage].permission + ':list')
}

function openChanges(row?: ListRow) {
  const id = row ? '&id=' + row.rowKey : ''
  tab.navigateTo('/pages/work/list?type=changes&source=' + type.value + id)
}

function changeTone(name: string) {
  const key = changeOptions.value?.actions.find(option => option.label === name)?.value
  if (key === 'delete' || key === 'revoke') return 'audit-danger'
  if (key === 'create' || key === 'grant') return 'audit-success'
  if (key === 'resetPassword' || key === 'scope') return 'audit-warning'
  return ''
}

function displayChange(value: string | null) {
  if (value === null) return '—'
  return value === '' ? '""' : value
}

async function loadDetail(row: ListRow, number = 1) {
  const request = ++detailRequest
  detailPage.value = number
  detail.value = undefined
  detailFailed.value = false
  detailLoading.value = true
  try {
    if (type.value !== 'changes') {
      const key = type.value
      if (key === 'logininfor' || key === 'operlog') return
      const record = key === 'user'
          ? (await workApi.user.get(row.rowKey)).data.user
          : (await workApi[key].get(row.rowKey)).data
      if (request !== detailRequest) return
      if (!record) {
        detailFailed.value = true
        return
      }
      detail.value = record
      return
    }
    const result = await loadAvailablePage(workApi.changes.list, {
      ...applied.value, ...context.value, eventId: row.eventId,
      pageNum: number, pageSize: 1
    })
    if (request !== detailRequest) return
    detailPage.value = result.total ? result.pageNum : 1
    detailTotal.value = result.total
    const item = result.data[0]
    if (item) {
      detail.value = {
        ...item,
        objectLabel: changeOptions.value?.objects.find(option => option.value === item.objectType)?.label,
        fields: item.fields.map(field => ({
          ...field,
          before: displayChange(field.beforeValue),
          after: displayChange(field.afterValue)
        }))
      }
    }
  } catch (error) {
    if (request === detailRequest) detailFailed.value = loadFailure(error)
  } finally {
    if (request === detailRequest) detailLoading.value = false
  }
}

const menuLabels = {[menuType.directory]: '目录', [menuType.page]: '菜单', [menuType.button]: '按钮'}

// 保留首列作为记录标题，从用户选中的字段中生成窄屏摘要和详情。
const fields: Record<WorkPage, [string, string, string?][]> = {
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

const page = computed(() => workPages[type.value])
const api = computed(() => workApi[type.value])
const allColumns = computed(() => fields[type.value].map(([key, label, dict], index) => ({
  key, label, dict, visible: index === 0 || !hiddenColumns.value.includes(key)
})))
const columns = computed(() => allColumns.value.filter(column => column.visible))
const visibleKeys = computed(() => Object.fromEntries(columns.value.map(column => [column.key, true])))
const detailRecord = computed<WorkRow | undefined>(() => {
  const row = rows.value.find(item => item.rowKey === expanded.value)
  if (!detail.value || type.value === 'changes') return row
  return {...row, ...detail.value, parentName: detail.value.parentName || row?.parentName}
})
const detailColumns = computed(() => {
  if (detailLoading.value || detailFailed.value) return []
  if (type.value !== 'changes') return columns.value
  return columns.value.filter(({key}) => detailRecord.value?.[key] != null
      && !['actorName', 'actionName', 'objectName', 'createTime'].includes(key))
})
const columnKey = computed(() => 'ruoyi:columns:' + user.id + ':work-' + type.value)
const definitions = computed(() => authorized.value
    ? filterFields(type.value).filter(field => !Object.prototype.hasOwnProperty.call(context.value, field.key)) : [])
const filters = computed(() => definitions.value.map(field => {
  const {kind, end} = field
  const from = kind === 'dictTypes' ? dictType.value : filterValue(draft.value, field)
  const to = end ? filterValue(draft.value, field, true) : ''
  const options = dictionaries.value[kind] ?? field.options
  const radio = options.length > 0 && options.length <= 2
  return {
    ...field, value: from, range: end && from && to ? [from.slice(0, 10), to.slice(0, 10)] : [],
    active: kind !== 'dictTypes' && !!(from || to), radio, invalid: invalidInteger(draft.value, field),
    options: radio ? [...options, {text: '全部', value: ''}] : options
  }
}))
const quickFilters = computed(() => filters.value.filter(item => item.quick >= 0 && item.kind !== 'dictTypes')
    .sort((a, b) => a.quick - b.quick)
    .slice(0, windowWidth.value >= 800 ? 3 : windowWidth.value >= 560 ? 2 : 1))
const visibleFilters = computed(() => more.value ? filters.value : quickFilters.value)
const hiddenFilterCount = computed(() => filters.value.filter(field => field.active && !quickFilters.value.includes(field)).length)
// 已生效的条件与正在编辑的内容分开，避免收起面板后看不出哪些条件仍在限制结果。
const appliedFilters = computed(() => filters.value.filter(field =>
    field.kind !== 'dictTypes' && (filterValue(applied.value, field) || (field.end && filterValue(applied.value, field, true)))))
const hasApplied = computed(() => appliedFilters.value.length > 0)
const filterChips = computed(() => appliedFilters.value
    .filter(field => !quickFilters.value.includes(field) || !matchesDraft(field))
    .map(field => {
      const value = filterValue(applied.value, field)
      const text = field.end
          ? value.slice(0, 10) + ' 至 ' + filterValue(applied.value, field, true).slice(0, 10)
          : field.options.find(option => option.value === value)?.text || value
      return {field, caption: filterLabelOnly.has(field.key) ? field.label : field.label + ' · ' + text}
    }))

function matchesDraft(field: FilterField) {
  return filterValue(draft.value, field) === filterValue(applied.value, field)
      && (!field.end || filterValue(draft.value, field, true) === filterValue(applied.value, field, true))
}

const primary = computed(() => columns.value[0])
const summary = computed(() => columns.value.slice(1).filter(item => item.key !== 'status').slice(0, 2))
const status = computed(() => columns.value.find(item => item.key === 'status'))
const logs = computed(() => !changeSource.value && logPages.includes(type.value) ? logPages.filter(canOpen) : [])
const canQuery = computed(() => auth.hasPermi(page.value.permission + ':query'))
const canAdd = computed(() => 'add' in api.value && auth.hasPermi(page.value.permission + ':add')
    && (type.value !== 'user' || auth.hasPermi('system:user:query')))
const canEdit = computed(() => 'update' in api.value && auth.hasPermiAnd([
  page.value.permission + ':edit', page.value.permission + ':query'
]))
const canRemove = computed(() => auth.hasPermi(page.value.permission + ':remove'))

const keywords = computed(() => Object.fromEntries(definitions.value
    .filter(field => field.kind === 'text')
    .map(field => [field.key, filterValue(applied.value, field)])))

function parts(row: WorkRow, column: Column) {
  const term = keywords.value[column.key]
  const value = term && column.key === 'phonenumber' ? row[column.key] : valueOf(row, column)
  if (type.value === 'operlog' && column.key === 'errorMsg') return textParts(formatLogJson(String(value ?? '')), term)
  return textParts(value, term)
}

function canCopy(row: WorkRow, column: Column) {
  const value = valueOf(row, column)
  return value !== '-' && (String(value).length > 12 || ['phonenumber', 'email', 'userName'].includes(column.key))
}

function copyValue(row: WorkRow, column: Column) {
  const value = column.key === 'phonenumber' ? row[column.key] : valueOf(row, column)
  uni.setClipboardData({
    data: String(value), showToast: false,
    success: () => modal.msgSuccess('复制成功'), fail: () => modal.msgError('复制失败')
  })
}

function valueOf(row: WorkRow, column: Column) {
  const value = row[column.key]
  if (column.key === 'dept') return row.dept?.deptName || '-'
  if (column.key === 'clearable') return operLogClearable[value ? '1' : '0']
  if (column.key === 'logSource') return operLogSources[value as keyof typeof operLogSources] || '-'
  if (column.key === 'menuType') return menuLabels[String(value)] || '-'
  if (value == null || value === '') return '-'
  if (column.key === 'phonenumber') return formatPhone(value)
  if (column.key === 'createTime') return parseTime(String(value)) || value
  if (!column.dict) return value
  return dictionaries.value[column.dict]?.find(item => item.value === String(value))?.text || value
}

function selectPage(key: string) {
  if (!canOpen(key)) return
  if (key === 'data' && !dictType.value) return
  type.value = key
  authorized.value = true
  const saved = uni.getStorageSync(columnKey.value)
  hiddenColumns.value = Array.isArray(saved) ? saved : []
  showColumns.value = false
  parents.clear()
  navigationTitle.value = recordId.value ? '变更历史' : logs.value.length > 1 ? '日志管理' : page.value.name
  uni.setNavigationBarTitle({title: navigationTitle.value})
}

function switchLog(key: WorkPage) {
  if (type.value === key || loading.value) return
  rows.value = []
  total.value = 0
  selectPage(key)
  resetSearch()
}

// 编辑后记录可能移出筛选结果。仅在页数缩小时向前补查，空结果无需重试。
async function loadAvailablePage<T>(list: (params: PageQuery) => Promise<PageRes<T>>, params: PageQuery) {
  let result = await list(params)
  while (result.pages > 0 && result.pages < params.pageNum) {
    params = {...params, pageNum: result.pages}
    result = await list(params)
  }
  return result
}

async function loadRows() {
  if (!authorized.value || loading.value) return
  loading.value = true
  failed.value = false
  expanded.value = undefined
  menuId.value = undefined
  ++detailRequest
  detail.value = undefined
  try {
    const key = type.value
    const query: Filters = {...applied.value, ...context.value}
    if (key === 'data') query.dictType = dictType.value
    const pageQuery = {...query, pageNum: current.value, pageSize}
    if (key === 'changes') {
      const [result, options] = await Promise.all([
        loadAvailablePage(workApi.changes.list, pageQuery),
        changeOptions.value ?? workApi.changes.options().then(response => response.data)
      ])
      changeOptions.value = options
      dictionaries.value = Object.fromEntries(Object.entries(options).map(([kind, entries]) =>
          [kind, entries.map(({value, label}) => ({value, text: label}))]))
      rows.value = result.data.map((row, i) => ({
        ...row, rowKey: row.eventId || 'deleted-' + i,
        objectName: row.recordCount > 1 ? row.recordCount + ' 条记录' : row.objectName,
        objectLabel: options.objects.find(option => option.value === row.objectType)?.label,
        actionTone: changeTone(row.actionName)
      }))
      current.value = result.total ? result.pageNum : 1
      total.value = result.total
      return
    }
    const names = new Set(allColumns.value.map(column => column.dict).filter((name): name is string => !!name))
    definitions.value.forEach(field => {
      if (field.kind.startsWith('sys_')) names.add(field.kind)
    })
    if (key === 'menu' || key === 'dept') {
      // 接口返回完整树。先生成连线再分页，筛选后沿用首次加载的上级名称。
      const [matches, labels] = await Promise.all([
        key === 'menu'
            ? workApi.menu.list(query).then(({data}) => listedTreeRows(data, 'menuId'))
            : workApi.dept.list(query).then(({data}) => listedTreeRows(data, 'deptId')),
        useDict(...names)
      ])
      dictionaries.value = labels
      if (!definitions.value.some(field => filterValue(query, field) !== '' || (field.end && filterValue(query, field, true) !== ''))) parents.clear()
      for (const {node} of matches) parents.set(String(node[page.value.id]), String(node[primary.value.key]))
      total.value = matches.length
      current.value = Math.min(current.value, Math.ceil(matches.length / pageSize) || 1)
      rows.value = matches.slice((current.value - 1) * pageSize, current.value * pageSize)
          .map(({node, lines, open}) => ({
            ...node, rowKey: String(node[page.value.id]), parentName: parents.get(node.parentId), branch: {lines, open}
          }))
      return
    }
    const [result, labels] = await Promise.all([loadAvailablePage(workApi[key].list, pageQuery), useDict(...names)])
    dictionaries.value = labels
    rows.value = result.data.map(row => ({...row, rowKey: String(row[page.value.id])}))
    current.value = result.total ? result.pageNum : 1
    total.value = result.total
  } catch (error) {
    rows.value = []
    total.value = 0
    failed.value = loadFailure(error)
  } finally {
    loading.value = false
  }
}

function changePage({current: number}: { current: number }) {
  if (loading.value) return
  // #ifdef H5
  // 从操作日志进入后，清除编号时同时更新当前地址，刷新和返回不会恢复旧条件。
  if (!changeSource.value && logPages.includes(type.value) && window.location.hash.includes('operationId=')) {
    const [path, search] = window.location.hash.split('?')
    const params = new URLSearchParams(search)
    params.set('type', type.value)
    if (applied.value.operationId) params.set('operationId', String(applied.value.operationId))
    else params.delete('operationId')
    window.history.replaceState(window.history.state, '', path + '?' + params)
  }
  // #endif
  current.value = number
  loadRows()
}

function setField(field: FilterField, value: string) {
  updateFilter(draft.value, field, value)
}

function setRange(field: FilterField, dates: string[]) {
  calendarOpen.value = ''
  const [start, end] = dates || []
  updateFilter(draft.value, field, start ? start + ' 00:00:00' : '')
  updateFilter(draft.value, field, end ? end + ' 23:59:59' : '', true)
}

// uni-easyinput 回车后触发失焦，待最终输入值同步后再查询。
function confirmSearch() {
  nextTick(search)
}

function search() {
  if (loading.value) return
  const invalid = filters.value.find(field => field.invalid)
  if (invalid) {
    more.value = true
    void locateField(invalid.key)
    return
  }
  applied.value = {...draft.value}
  more.value = false
  changePage({current: 1})
}

function removeApplied(field: FilterField) {
  if (loading.value) return
  if (matchesDraft(field)) clearFilters(draft.value, [field])
  clearFilters(applied.value, [field])
  changePage({current: 1})
}

function resetSearch() {
  if (loading.value) return
  draft.value = {}
  search()
}

function toggleMore() {
  more.value = !more.value
  showColumns.value = false
}

function toggleColumns() {
  showColumns.value = !showColumns.value
  more.value = false
}

function setColumns(event: { detail: { value: string[] } }) {
  const checked = event.detail.value
  saveColumns(allColumns.value.slice(1).filter(column => !checked.includes(column.key)).map(column => column.key))
}

function saveColumns(keys: string[]) {
  hiddenColumns.value = keys
  uni.setStorage({key: columnKey.value, data: keys})
}

function protectedRecord(row: ListRow) {
  return row.admin || (type.value === 'user' && row.userId === adminUserId)
      || (type.value === 'role' && row.roleId === adminRoleId)
}

const rowButtons = computed(() => rows.value.map(row => {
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
  const {visible, menu} = rowActionOrder(keys)
  const item = (key: ButtonAction) => ({key, ...buttonActions[key]})
  return {visible: visible.map(item), menu: menu.map(item)}
}))

function expandedState(row: ListRow, key: ButtonAction) {
  if (key === 'more') return menuId.value === row.rowKey
  if (key === 'detail') return expanded.value === row.rowKey
}

function runRowAction(row: ListRow, key: ButtonAction) {
  const id = row.rowKey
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

function toggle(row: ListRow) {
  menuId.value = undefined
  if (type.value === 'changes' && !row.eventId) return
  const id = row.rowKey
  expanded.value = expanded.value === id ? undefined : id
  ++detailRequest
  detail.value = undefined
  detailLoading.value = false
  detailFailed.value = false
  if (expanded.value === undefined) return
  if (type.value === 'changes' || ('get' in api.value && canQuery.value)) {
    return loadDetail(row)
  }
  if (type.value === 'operlog' && String(row.status) !== normalStatus
      && visibleKeys.value.errorMsg && row.errorMsg === undefined && canQuery.value) {
    // 列表只返回摘要，展开失败记录时仅把错误消息同步到页面。
    workApi.operlog.detail(id).then(result => {
      row.errorMsg = result.data?.errorMsg || null
    }).catch(() => {
      row.errorMsg = undefined
    })
  }
}

function openData(row: ListRow) {
  if (!row.dictType) return
  tab.navigateTo('/pages/work/list?type=data&dictType=' + encodeURIComponent(row.dictType))
}

function edit(row?: ListRow) {
  let url = '/pages/work/edit?type=' + type.value
  if (row) url += '&id=' + row.rowKey
  if (type.value === 'data') url += '&dictType=' + encodeURIComponent(dictType.value)
  tab.navigateTo(url)
}

function allowRemove(row: ListRow) {
  if (!('remove' in api.value) || !canRemove.value || protectedRecord(row)) return false
  if (type.value === 'dept' && row.parentId === rootId) return false
  if (type.value === 'operlog' && !row.clearable) return false
  if (type.value === 'user' && row.userId === user.id) return false
  return type.value !== 'config' || row.configType !== yesNo.yes
}

async function remove(row: ListRow) {
  if (!('remove' in api.value)) return
  if (removing.value || !allowRemove(row)) return
  const result = await showConfirm('是否确认删除“' + row[primary.value.key] + '”？', '删除')
  if (!result.confirm) return
  removing.value = true
  try {
    await api.value.remove(row.rowKey)
    if (rows.value.length === 1 && current.value > 1) current.value--
    await loadRows()
    modal.msgSuccess('删除成功')
  } catch {
    if (expanded.value !== row.rowKey && rows.value.includes(row)) toggle(row)
  } finally {
    removing.value = false
  }
}

onLoad((options = {}) => {
  standalone.value = getCurrentPages().length === 1
  dictType.value = options.dictType || ''
  if (options.type === 'changes' && changePages.includes(options.source)) {
    changeSource.value = options.source
    if (/^[0-9]+$/.test(options.id)) recordId.value = options.id
  }
  if (options.type === 'changes' && /^[0-9]{1,20}$/.test(options.operationId)) {
    draft.value = {operationId: options.operationId}
    applied.value = {...draft.value}
  }
  selectPage(options.type)
})
onShow(loadRows)
onPullDownRefresh(() => loadRows().finally(() => uni.stopPullDownRefresh()))

const {visible: showTop, scroll} = pageTop()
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
  background: transparent;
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
  border-radius: 12px;
  background: var(--control-pressed);
  padding: 3px;
}

.log-tabs button {
  display: grid;
  place-items: center;
  flex: 1;
  color: var(--admin-muted);
  font-weight: 500;
}

.log-tabs .selected {
  font-weight: 600;
}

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

.query-error {
  display: block;
  margin-top: 4px;
  font-size: 13px;
}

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
  gap: 2px;
}

@media (min-width: 560px) {
  .query-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .query-date {
    grid-column: span 2;
  }
  .column-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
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

  .record {
    visibility: visible;
  }

  .summary, .detail, .record-actions, .record-menu {
    visibility: hidden;
  }
}

.record.placeholder {
  min-height: 134px;
}

.record.placeholder, .refreshing .record {
  --line: linear-gradient(var(--glass-line), var(--glass-line));
  background: var(--line) 16px 18px / 30% 14px no-repeat,
  var(--line) 16px 47px / 63% 11px no-repeat,
  var(--line) right 16px bottom 18px / 42% 12px no-repeat,
  var(--glass-panel);
}

.record {
  background: var(--glass-panel);
  border: 1px solid var(--glass-edge);
  box-shadow: var(--glass-shadow);
  border-radius: 16px;
  overflow: hidden;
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

  .summary {
    border-radius: 16px;
  }

  &:first-child {
    --tree-top: -1px;
    --tree-join: 27px;
  }

  &:last-child {
    --tree-bottom: -1px;
  }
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
  --tag-tone: var(--btn-green);
  @include platinum.tag;
  flex: none;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  line-height: 1.5;
  padding: 2px 8px;

  &::before {
    @include platinum.status-dot;
  }

  &.inactive {
    --tag-tone: var(--btn-red);
  }

  &.audit-action {
    --tag-tone: var(--btn-blue);
  }

  &.audit-danger {
    --tag-tone: var(--btn-red);
  }

  &.audit-success {
    --tag-tone: var(--btn-green);
  }

  &.audit-warning {
    --tag-tone: var(--btn-yellow);
  }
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

  & + .detail-row {
    border-top: 1px solid var(--glass-line);
  }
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

.detail-value text {
  min-width: 0;
}

.detail-value .identifier {
  font-family: var(--data-font);
  font-size: 13px;
}

.detail-value .log-message {
  white-space: pre-wrap;
}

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

  .mobile-action {
    color: var(--action-tone);
  }
}

.record-actions .tone-red {
  margin-left: 3px;
}

.record-actions .mobile-action:only-child {
  flex: none;
  padding-inline: 12px;
}

.record-menu {
  margin: 0 10px 10px;
  padding: 6px;
  border: 1px solid var(--glass-line);
  background: var(--glass-dense);
  border-radius: 14px;
}

.record-menu .mobile-action {
  flex: 1 1 auto;
}

@media (max-width: 440px) {
  .record-actions .mobile-action {
    flex: 1 1 0;
    font-size: 14px;
    gap: 4px;
    padding: 0 4px;
  }
  .record-actions .button-label {
    white-space: nowrap;
  }
  .record-actions .mobile-action.tone-slate {
    flex-grow: 1.45;
  }
}

@media (max-width: 385px) {
  .record-actions .mobile-action {
    font-size: 13px;
    gap: 3px;
    padding-inline: 2px;
  }
  .list-toolbar .mobile-action, .query-actions .mobile-action {
    font-size: 14px;
    gap: 3px;
    padding-inline: 6px;
  }
}

@media (max-width: 345px) {
  .record-actions {
    gap: 5px;
    padding-inline: 6px;
  }
  .record-actions .mobile-action.tone-slate {
    flex-grow: 1.55;
  }
}

// 树缩进会占用操作栏宽度，窄屏改为上图下文，保留动作名称和触控面积。
@media (max-width: 499px) {
  .tree-record .record-actions {
    margin-inline: 6px;
    gap: 5px;
    padding-inline: 0;

    .mobile-action {
      flex: 1 1 0;
      gap: 4px;
      padding-inline: 0;
    }

    .mobile-action.tone-slate {
      flex-grow: 1.55;
    }
  }
}

@media (max-width: 385px) {
  .tree-record .record-actions {
    .mobile-action {
      flex-direction: column;
      min-height: 50px;
      gap: 2px;
    }

    .mobile-action.tone-slate {
      flex-grow: 1.32;
    }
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
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 4px 10px;
    max-width: 100%;
    font-size: 13px;
    color: var(--btn-blue);
    background: var(--glass-inset);
    border: 1px solid var(--glass-line);
    border-radius: 12px;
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
