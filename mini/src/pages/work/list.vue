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
        <view class="query-field">
          <uni-easyinput v-model="keyword" :placeholder="primary.label" confirmType="search" :disabled="loading"
                         @confirm="search" @clear="resetSearch"/>
        </view>
        <button class="action" :disabled="loading" @click="search">
          <uni-icons type="search" size="17" color="inherit"/>搜索
        </button>
        <button v-if="canAdd" class="action" @click="edit()">
          <uni-icons type="plusempty" size="17" color="inherit"/>新增
        </button>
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
import {onLoad, onPullDownRefresh, onShow} from '@dcloudio/uni-app'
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
const keyword = ref('')
const appliedKeyword = ref('')
const current = ref(1)
const total = ref(0)
const loading = ref(false)
const failed = ref(false)
const removing = ref(false)
const expanded = ref()
const standalone = ref(false)
const dictionaries = ref({})
const menuLabels = {[menuType.directory]: '目录', [menuType.page]: '菜单', [menuType.button]: '按钮'}

// 首列用于检索，第二、三列用于窄屏摘要。展开后按相同顺序显示全部字段。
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
const columns = computed(() => fields[type.value].map(([key, label, dict]) => ({key, label, dict})))
const primary = computed(() => columns.value[0])
const summary = computed(() => columns.value.slice(1, 3))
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
    const query = {[primary.value.key]: appliedKeyword.value}
    if (type.value === 'data') query.dictType = dictType.value
    const isTree = type.value === 'menu' || type.value === 'dept'
    const names = columns.value.map(column => column.dict).filter(Boolean)
    const [result, labels] = await Promise.all([
      api.value.list(isTree ? {} : {...query, pageNum: current.value, pageSize}),
      useDict(...names)
    ])
    dictionaries.value = labels
    if (isTree) {
      // 树形接口返回完整列表，保留上级名称再分页。
      const {data} = result
      const parents = new Map(data.map(item => [item[page.value.id], item[primary.value.key]]))
      const matches = data.filter(item => item[primary.value.key].includes(appliedKeyword.value))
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

function search() {
  appliedKeyword.value = keyword.value.trim()
  changePage({current: 1})
}

function resetSearch() {
  keyword.value = ''
  search()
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

.log-tabs, .search-line, .record-actions, .record-heading, .summary, .record-description {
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
  margin-bottom: 14px;
  padding: 12px;
}

.search-line .query-field {
  flex: 1;
  min-width: 0;
}

.search-line :deep(.uni-easyinput__content) {
  min-height: 44px;
  border-radius: 10px;
}

@media (max-width: 389px) {
  .search-line {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .search-line .query-field, .search-line .action:only-of-type {
    grid-column: 1 / -1;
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
