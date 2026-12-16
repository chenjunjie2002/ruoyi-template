<template>
  <!-- #ifdef MP-WEIXIN -->
  <page-meta :page-style="$appearance.pageStyle" :background-color="$appearance.navigationColor">
    <navigation-bar :background-color="$appearance.navigationColor" :front-color="$appearance.dark ? '#ffffff' : '#000000'"/>
  </page-meta>
  <!-- #endif -->
  <view class="work-list">
    <view v-if="!page" class="page-state">{{ errorCode[403] }}</view>
    <template v-else>
      <view v-if="logs.length > 1" class="log-tabs">
        <button v-for="key in logs" :key="key" :class="{ selected: type === key }"
                @click="switchLog(key)">{{ workPages[key].name }}
        </button>
      </view>
      <view class="search-line">
        <view class="query-grid">
          <view v-for="field in visibleFilters" :key="field.key"
                class="query-field" :class="{ 'query-date': field.end }">
            <text class="query-label" :class="{ 'is-active': field.active, 'is-invalid': field.invalid }">{{ field.label }}</text>
            <view v-if="field.end" class="time-range">
              <picker mode="date" :value="field.value" :end="field.to || undefined" @change="setField(field, $event.detail.value)">
                <view class="time-value">{{ field.value || '开始时间' }}</view>
              </picker>
              <text>–</text>
              <picker mode="date" :value="field.to" :start="field.value || undefined" @change="setField(field, $event.detail.value, true)">
                <view class="time-value">{{ field.to || '结束时间' }}</view>
              </picker>
              <button v-if="field.active" aria-label="清空" class="range-clear" @click="resetRange(field)">
                <uni-icons type="clear" size="16" color="var(--admin-muted)"/>
              </button>
            </view>
            <uni-easyinput v-else-if="field.kind === 'text' || field.kind === 'integer' || field.kind === 'dictTypes'"
                           :model-value="field.value" :placeholder="field.label" confirm-type="search"
                           :type="field.kind === 'integer' ? 'number' : 'text'"
                           :disabled="field.kind === 'dictTypes'" @update:model-value="setField(field, $event)"
                           @confirm="search"/>
            <uni-data-checkbox v-else-if="field.radio" mode="tag" :localdata="field.options"
                               :model-value="field.value" @update:model-value="setField(field, $event)"/>
            <uni-data-select v-else :localdata="field.options" :model-value="field.value"
                             :placeholder="field.label" @update:model-value="setField(field, $event)"/>
          </view>
        </view>
        <view class="query-actions">
          <button class="action" :aria-expanded="more" @click="toggleMore">
            <uni-icons :type="more ? 'up' : 'settings'" size="16" color="inherit"/>
            {{ more ? '收起' : '更多筛选' }}{{ !more && hiddenFilterCount ? ' ' + hiddenFilterCount : '' }}
          </button>
          <button class="action" :disabled="loading" @click="search">
            <uni-icons type="search" size="17" color="inherit"/>搜索
          </button>
          <button class="action" :disabled="loading" @click="resetSearch">
            <uni-icons type="refresh" size="17" color="inherit"/>重置
          </button>
        </view>
      </view>
      <view class="list-toolbar">
        <button v-if="canAdd" class="action" @click="edit()">
          <uni-icons type="plusempty" size="17" color="inherit"/>新增
        </button>
        <button class="action column-button" :aria-expanded="showColumns" @click="toggleColumns">
          <uni-icons type="list" size="17" color="inherit"/>显隐列
        </button>
      </view>
      <view v-if="showColumns" class="column-settings">
        <view class="column-settings-header">
          <text>{{ columns.length }} / {{ allColumns.length }}</text>
          <button :disabled="!hiddenColumns.length" @click="saveColumns([])">恢复默认</button>
        </view>
        <checkbox-group class="column-grid" @change="setColumns">
          <label v-for="column in allColumns" :key="column.key" class="column-choice">
            <checkbox :value="column.key" :checked="column.visible" :disabled="column.key === primary.key"/>
            {{ column.label }}
          </label>
        </checkbox-group>
      </view>
      <view v-if="loading" class="page-state">加载中</view>
      <button v-else-if="failed" class="page-retry" @click="loadRows">重新加载</button>
      <view v-else-if="!rows.length" class="page-state">暂无数据</view>
      <view v-else class="result-list">
        <view v-for="row in rows" :key="row[page.id]" class="record" :class="{ expanded: expanded === row[page.id] }">
          <button class="summary" :aria-expanded="expanded === row[page.id]" @click="toggle(row)">
            <view class="record-info">
              <view class="record-heading">
                <text class="record-title">{{ row[primary.key] }}</text>
                <text v-if="status" class="record-status"
                      :class="{ inactive: String(row[status.key]) !== normalStatus }">{{ valueOf(row, status) }}
                </text>
              </view>
              <view class="record-description">
                <text v-for="column in summary" :key="column.key">{{ valueOf(row, column) }}</text>
              </view>
            </view>
            <uni-icons :type="expanded === row[page.id] ? 'up' : 'down'" size="17" color="var(--admin-muted)"/>
          </button>
          <view v-if="expanded === row[page.id]" class="detail">
            <view v-for="column in columns" :key="column.key" class="detail-row">
              <text class="detail-label">{{ column.label }}</text>
              <text selectable>{{ valueOf(row, column) }}</text>
            </view>
            <rich-text v-if="type === 'notice'" class="article" :nodes="row.noticeContent || ''"/>
            <view class="record-actions">
              <button v-if="type === 'dict'" class="action dict-action" @click="openData(row)">
                <uni-icons type="list" size="17" color="inherit"/>字典数据
              </button>
              <button v-if="canEdit && !row.admin" class="action" @click="edit(row)">
                <uni-icons type="compose" size="17" color="inherit"/>修改
              </button>
              <button v-if="allowRemove(row)"
                      class="action danger" :disabled="removing" @click="remove(row)">
                <uni-icons type="trash" size="17" color="inherit"/>删除
              </button>
            </view>
          </view>
        </view>
      </view>
      <uni-pagination v-if="!loading && total > pageSize" :current="current" :total="total"
                      :page-size="pageSize" @change="changePage"/>
    </template>
    <button v-if="standalone" class="page-retry" @click="tab.switchTab('/pages/work/index')">工作台</button>
  </view>
</template>

<script setup>
import {computed, ref} from 'vue'
import {onLoad, onPullDownRefresh, onResize, onShow} from '@dcloudio/uni-app'
import {filterFields, filterValue, invalidInteger, updateFilter} from '../../../../table-filters.js'
import {useUserStore} from '@/store'
import {workApi} from '@/api/system/work'
import {logPages, menuType, normalStatus, workPages, yesNo} from '@/utils/constant'
import {showConfirm} from '@/utils/common'
import {useDict} from '@/utils/dict'
import errorCode from '@/utils/errorCode'
import auth from '@/plugins/auth'
import modal from '@/plugins/modal'
import tab from '@/plugins/tab'

const user = useUserStore()
const pageSize = 10
const type = ref('')
const dictType = ref('')
const rows = ref([])
const draft = ref({})
const applied = ref({})
const more = ref(false)
const showColumns = ref(false)
const hiddenColumns = ref([])
const windowWidth = ref(uni.getWindowInfo().windowWidth)
const parents = new Map()
onResize(({size}) => { windowWidth.value = size.windowWidth })
const current = ref(1)
const total = ref(0)
const loading = ref(false)
const failed = ref(false)
const removing = ref(false)
const expanded = ref()
const standalone = ref(false)
const dictionaries = ref({})
const menuLabels = {[menuType.directory]: '目录', [menuType.page]: '菜单', [menuType.button]: '按钮'}

// 保留首列作为记录标题，从用户选中的字段中生成窄屏摘要和详情。
const fields = {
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
  operlog: [
    ['title', '系统模块'], ['operName', '操作人员'], ['operTime', '操作时间'],
    ['businessType', '操作类型', 'sys_oper_type'], ['operIp', '操作地址'], ['operLocation', '操作地点'],
    ['requestMethod', '请求方式'], ['operUrl', '请求地址'], ['method', '操作方法'],
    ['status', '操作状态', 'sys_common_status'], ['costTime', '消耗时间'], ['errorMsg', '错误消息']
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
const columnKey = computed(() => 'ruoyi:columns:' + user.id + ':work-' + type.value)
const definitions = computed(() => page.value ? filterFields(type.value) : [])
const filters = computed(() => definitions.value.map(field => {
  const {kind, end} = field
  const from = kind === 'dictTypes' ? dictType.value : filterValue(draft.value, field)
  const to = end ? filterValue(draft.value, field, true) : ''
  const options = kind.startsWith('sys_') ? (dictionaries.value[kind] ?? []) : field.options
  const radio = options.length > 0 && options.length <= 2
  return {
    ...field, value: end ? from.slice(0, 10) : from, to: to.slice(0, 10),
    active: kind !== 'dictTypes' && !!(from || to), radio, invalid: invalidInteger(draft.value, field),
    options: radio ? [...options, {text: '全部', value: ''}] : options
  }
}))
const quickFilters = computed(() => filters.value.filter(item => item.quick >= 0 && item.kind !== 'dictTypes')
    .sort((a, b) => a.quick - b.quick)
    .slice(0, windowWidth.value >= 800 ? 3 : windowWidth.value >= 560 ? 2 : 1))
const visibleFilters = computed(() => more.value ? filters.value : quickFilters.value)
const hiddenFilterCount = computed(() => filters.value.filter(field => field.active && !quickFilters.value.includes(field)).length)
const primary = computed(() => columns.value[0])
const summary = computed(() => columns.value.slice(1).filter(item => item.key !== 'status').slice(0, 2))
const status = computed(() => columns.value.find(item => item.key === 'status'))
const logs = computed(() => logPages.includes(type.value)
    ? logPages.filter(key => auth.hasPermi(workPages[key].permission + ':list')) : [])
const canAdd = computed(() => api.value.add && auth.hasPermi(page.value.permission + ':add')
    && (type.value !== 'user' || auth.hasPermi('system:user:query')))
const canEdit = computed(() => api.value.update && auth.hasPermiAnd([
  page.value.permission + ':edit', page.value.permission + ':query'
]))
const canRemove = computed(() => auth.hasPermi(page.value.permission + ':remove'))

function valueOf(row, column) {
  const value = row[column.key]
  if (column.key === 'dept') return value?.deptName || '-'
  if (column.key === 'menuType') return menuLabels[value] || '-'
  if (value == null || value === '') return '-'
  if (!column.dict) return value
  return dictionaries.value[column.dict]?.find(item => item.value === String(value))?.text || value
}

function selectPage(key) {
  if (!Object.prototype.hasOwnProperty.call(workPages, key) || !auth.hasPermi(workPages[key].permission + ':list')) return
  if (key === 'data' && !dictType.value) return
  type.value = key
  const saved = uni.getStorageSync(columnKey.value)
  hiddenColumns.value = Array.isArray(saved) ? saved : []
  showColumns.value = false
  parents.clear()
  uni.setNavigationBarTitle({title: logs.value.length > 1 ? '日志管理' : page.value.name})
}

function switchLog(key) {
  if (type.value === key || loading.value) return
  selectPage(key)
  resetSearch()
}

async function loadRows() {
  if (!page.value || loading.value) return
  loading.value = true
  failed.value = false
  expanded.value = undefined
  try {
    const query = {...applied.value}
    if (type.value === 'data') query.dictType = dictType.value
    const isTree = type.value === 'menu' || type.value === 'dept'
    const names = new Set(allColumns.value.map(column => column.dict).filter(Boolean))
    definitions.value.forEach(field => {
      if (field.kind.startsWith('sys_')) names.add(field.kind)
    })
    const [result, labels] = await Promise.all([
      api.value.list(isTree ? query : {...query, pageNum: current.value, pageSize}),
      useDict(...names)
    ])
    dictionaries.value = labels
    if (isTree) {
      // 由接口按权限和字段筛选。首次完整列表中的上级名称在筛选后仍可使用。
      const {data: matches} = result
      if (!definitions.value.some(field => filterValue(query, field) !== '' || (field.end && filterValue(query, field, true) !== ''))) parents.clear()
      matches.forEach(item => parents.set(item[page.value.id], item[primary.value.key]))
      total.value = matches.length
      current.value = Math.min(current.value, Math.ceil(matches.length / pageSize) || 1)
      rows.value = matches.slice((current.value - 1) * pageSize, current.value * pageSize)
          .map(item => ({...item, parentName: parents.get(item.parentId)}))
    } else {
      rows.value = result.rows
      total.value = result.total
    }
  } catch {
    rows.value = []
    total.value = 0
    failed.value = true
  } finally {
    loading.value = false
  }
}

function changePage({current: number}) {
  current.value = number
  loadRows()
  uni.pageScrollTo({scrollTop: 0, duration: 0})
}

function setField(field, value, end = false) {
  if (field.end && value) value += end ? ' 23:59:59' : ' 00:00:00'
  updateFilter(draft.value, field, value, end)
}

function resetRange(field) {
  setField(field, '')
  setField(field, '', true)
}

function search() {
  if (loading.value) return
  if (filters.value.some(field => field.invalid)) {
    more.value = true
    return
  }
  applied.value = {...draft.value, params: {...draft.value.params}}
  more.value = false
  changePage({current: 1})
}

function resetSearch() {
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

function setColumns(event) {
  const checked = event.detail.value
  saveColumns(allColumns.value.slice(1).filter(column => !checked.includes(column.key)).map(column => column.key))
}

function saveColumns(keys) {
  hiddenColumns.value = keys
  uni.setStorage({key: columnKey.value, data: keys})
}

function toggle(row) {
  const id = row[page.value.id]
  expanded.value = expanded.value === id ? undefined : id
}

function openData(row) {
  tab.navigateTo('/pages/work/list?type=data&dictType=' + encodeURIComponent(row.dictType))
}

function edit(row) {
  let url = '/pages/work/edit?type=' + type.value
  if (row) url += '&id=' + row[page.value.id]
  if (type.value === 'data') url += '&dictType=' + encodeURIComponent(dictType.value)
  tab.navigateTo(url)
}

function allowRemove(row) {
  if (!canRemove.value || row.admin) return false
  if (type.value === 'user' && row.userId === user.id) return false
  return type.value !== 'config' || row.configType !== yesNo.yes
}

async function remove(row) {
  if (removing.value || !allowRemove(row)) return
  const result = await showConfirm('是否确认删除“' + row[primary.value.key] + '”？')
  if (!result.confirm) return
  removing.value = true
  try {
    await api.value.remove(row[page.value.id])
    if (rows.value.length === 1 && current.value > 1) current.value--
    await loadRows()
    modal.msgSuccess('删除成功')
  } catch {
    expanded.value = row[page.value.id]
  } finally {
    removing.value = false
  }
}

onLoad(options => {
  standalone.value = getCurrentPages().length === 1
  dictType.value = options.dictType || ''
  selectPage(options.type)
})
onShow(loadRows)
onPullDownRefresh(() => loadRows().finally(() => uni.stopPullDownRefresh()))
</script>

<style scoped>
.work-list {
  max-width: 800px;
  margin: 0 auto;
  padding: 14px clamp(12px, 4vw, 24px) 32px;
  color: var(--admin-fg);
  font-size: 15px;
}

button {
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
  background: var(--control-fill);
  color: var(--mac-blue);
  font-weight: 550;
  border-radius: 9px;
  box-shadow: var(--control-shadow);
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

.query-label.is-invalid {
  color: var(--admin-danger);
}

.time-range, .query-actions, .list-toolbar, .column-settings-header, .column-choice {
  display: flex;
  align-items: center;
  gap: 8px;
}

.time-range picker {
  flex: 1;
  min-width: 0;
}

.time-value {
  font-size: 14px;
  text-align: center;
  line-height: 42px;
  border-radius: 10px;
  background: var(--control-fill);
  border: 1px solid var(--admin-border);
}

.range-clear {
  padding: 0 6px;
}

.query-actions {
  margin-top: 12px;
  flex-wrap: wrap;
}

.query-actions .action {
  flex: 1 1 auto;
  padding-inline: 6px;
  font-size: 14px;
}

.query-actions .action:first-child, .list-toolbar .column-button {
  background: var(--mac-violet-fill);
  color: var(--mac-violet);
  border-color: var(--admin-border);
}

.list-toolbar {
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
  .query-date { grid-column: span 2; }
  .column-grid { grid-template-columns: repeat(3, minmax(0, 1fr)); }
}

@media (min-width: 800px) {
  .query-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

.action, .page-retry {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
  flex: none;
  padding: 0 clamp(7px, 2vw, 14px);
  border-radius: 10px;
  background: var(--mac-blue-fill);
  color: var(--mac-blue);
  font-weight: 550;
  border: 1px solid rgba(30,124,230,.24);
  box-shadow: var(--control-shadow);
}

.page-retry {
  margin: 14px auto;
}

.action:active {
  background: var(--control-pressed);
  box-shadow: inset 0 1px 2px rgba(20,20,30,.08);
}

.action[disabled] {
  opacity: .52;
}

.dict-action {
  color: var(--mac-violet);
  background: var(--mac-violet-fill);
  border-color: rgba(118,80,204,.24);
}

.danger {
  color: var(--admin-danger);
  background: var(--mac-red-fill);
  border-color: rgba(213,64,70,.24);
}

.result-list {
  padding: 6px;
  background: var(--glass-sheen), var(--record-surface);
  margin-bottom: 14px;
}

.record:nth-child(even) {
  background: var(--record-stripe);
}

.record {
  background: var(--record-fill);
  box-shadow: inset 0 0 0 1px var(--glass-line);
  border-radius: 12px;
  overflow: hidden;
}

.record.expanded {
  background: var(--record-active);
  box-shadow: var(--control-shadow);
}

.record + .record {
  margin-top: 6px;
}

.summary {
  width: 100%;
  padding: 16px;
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
  flex-shrink: 0;
  font-size: 12px;
  padding: 3px 9px;
  font-weight: 550;
  color: var(--admin-success);
  background: var(--admin-success-bg);
  border-radius: 20px;
}

.inactive {
  background: var(--control-pressed);
  color: var(--admin-muted);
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
  grid-template-columns: minmax(5em, 28%) minmax(0, 1fr);
  gap: 10px;
  padding: 6px 0;
}

.detail-row text, .article {
  overflow-wrap: anywhere;
}

.detail-label {
  color: var(--admin-muted);
}

/* #ifdef H5 */
.article :deep(img) {
  max-width: 100%;
  height: auto;
}

/* #endif */
.record-actions {
  justify-content: flex-end;
  flex-wrap: wrap;
}

.record-actions button {
  margin-top: 12px;
}
</style>
