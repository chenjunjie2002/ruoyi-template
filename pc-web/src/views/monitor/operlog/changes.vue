<template>
  <div class="app-container changes-page">
    <table-filters :loading="loading" ref="filters" v-show="showSearch" resource="changes" :model="query"
                   :dicts="options" :exclude="Object.keys(context)" @search="search" @reset="reset"/>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5" class="change-scope">
        <async-button kind="back" v-if="source" @click="router.push(backPath)">返回</async-button>
        <strong>{{ objectId ? '变更历史' : '变更日志' }}</strong>
        <el-tag v-if="source && options" round effect="light">
          {{ objectId ? optionLabel('objects', source) + ' #' + objectId : source === 'data' ? optionLabel('objects', 'data') : optionLabel('sources', source) }}
        </el-tag>
        <el-tag v-if="applied.actorId" round closable @close="removeFilter('actorId')">
          操作人编号 {{ applied.actorId }}
        </el-tag>
        <el-tag v-if="applied.operationId" round closable @close="removeFilter('operationId')">
          操作编号 {{ applied.operationId }}
        </el-tag>
      </el-col>
      <right-toolbar :columns="grid?.columnMenu" v-model:showSearch="showSearch" @queryTable="getList"/>
    </el-row>

    <virtual-table :reset-filters="filters?.resetApplied" ref="grid" table-id="monitor-changes" :failure="failure" :keywords="applied" @retry="getList" external-tools v-loading="loading"
                   :data="rows" row-key="rowKey" :columns="columns">
      <template #actorName="{ row }">
        <el-button v-if="row.actorId" link type="primary" :title="'操作人编号 ' + row.actorId" @click="byActor(row)">
          <match-text :text="row.actorName" :keyword="applied.actorName"/>
        </el-button>
        <span v-else><match-text :text="row.actorName" :keyword="applied.actorName"/></span>
      </template>
      <template #actionName="{ row }">
        <el-tag round :type="actionTone(row.actionName)">{{ row.actionName }}</el-tag>
      </template>
      <template #objectName="{ row }">
        <span v-if="row.recordCount > 1">{{ row.recordCount }} 条记录</span>
        <span v-else>{{ row.objectName || '—' }}</span>
      </template>
      <template #objectType="{ row }">{{ optionLabel('objects', row.objectType) || '—' }}</template>
      <template #actions="{ row }">
        <async-button kind="detail" v-if="row.eventId" aria-label="变更明细" @click="openEvent(row)">详情</async-button>
        <span v-else>—</span>
      </template>
    </virtual-table>
    <pagination v-show="total > 0" :total="total" v-model:page="query.pageNum"
                v-model:limit="query.pageSize" @pagination="getList"/>

    <el-dialog v-model="visible" append-to-body destroy-on-close class="change-dialog"
               width="min(94vw, clamp(38rem, 58vw, 56rem))" title="变更明细" @close="clearDetail">
      <div v-loading="detailLoading" class="change-detail">
        <template v-if="detail">
          <header class="event-summary">
            <el-tag round :type="actionTone(detail.actionName)">{{ detail.actionName }}</el-tag>
            <strong>{{ detail.actorName }}</strong>
            <span>#{{ detail.actorId }}</span>
            <span>{{ detail.sourceName }}</span>
            <time>{{ detail.createTime }}</time>
          </header>
          <div class="record-heading">
            <div>
              <strong>{{ detail.objectName }}</strong>
              <span>{{ optionLabel('objects', detail.objectType) }} #{{ detail.objectId }}</span>
            </div>
            <el-pagination v-if="detailTotal > 1" size="small" layout="prev, pager, next"
                           :total="detailTotal" :page-size="1" :pager-count="5" :current-page="detailPage"
                           @current-change="loadDetail"/>
          </div>
          <el-scrollbar v-if="detail.fields?.length" max-height="min(48dvh, 32rem)">
            <dl class="changes">
              <div v-for="(field, index) in detail.fields" :key="index" class="field-change">
                <dt><field-label :label="field.label"/><el-icon v-if="field.masked" aria-label="已脱敏"><Lock/></el-icon></dt>
                <dd class="value-before"><span>原值</span>{{ display(field.beforeValue) }}</dd>
                <dd class="value-after"><span>新值</span>{{ display(field.afterValue) }}</dd>
              </div>
            </dl>
          </el-scrollbar>
          <footer>操作编号 {{ detail.eventId }}</footer>
        </template>
        <el-empty v-else-if="!detailLoading" role="status"
                  :description="detailFailure === 'forbidden' ? '无权限访问' : detailFailure ? '加载失败' : '暂无数据'">
          <async-button v-if="detailFailure === 'failed'" kind="retry" :action="(): Promise<void> => loadDetail(detailPage)"/>
        </el-empty>
      </div>
      <template #footer><async-button kind="close" @click="visible = false"/></template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts" name="ChangeLog">
import type {RouteLocationNormalizedLoaded, Router} from 'vue-router'
import type {PageRes, R, FilterControls, ChangeLog, ChangeLogQuery, ChangeOption, ChangeOptions, TableColumnMenu} from '@/types'
import type {Ref, TemplateRef} from 'vue'
import {DEFAULT_PAGINATION, FIRST_PAGE} from '@shared/constants/pagination'
import {queryFailure, type QueryFailure} from '@shared/utils/query'
import {useTableQuery, type TableQuery} from '@shared/hooks/useTableQuery'
import {Lock} from '@element-plus/icons-vue'
import {changeOptions, listChanges} from '@/api/monitor/operlog'

const route: RouteLocationNormalizedLoaded = useRoute()
const router: Router = useRouter()
/** 路由指定的变更来源或对象类型。 */
const source: string | undefined = route.meta.changeSource as string | undefined
/** 由业务详情页传入的对象编号。 */
const objectId: string | undefined = route.params.objectId as string | undefined
/** 退出变更记录时返回的业务页面路径。 */
const backPath: string = source === 'data' && typeof route.query.dictId === 'string' && /^\d+$/.test(route.query.dictId)
    ? '/system/dict-data/index/' + route.query.dictId : String(route.meta.activeMenu || '/system/dict')
/** 由入口路由固定的来源或业务对象筛选条件。 */
const context: Partial<ChangeLogQuery> = objectId ? {objectType: source, objectId}
    : source === 'data' ? {sourceKey: 'dict', objectType: 'data'} : source ? {sourceKey: source} : {}
const query: ChangeLogQuery = reactive<ChangeLogQuery>({...DEFAULT_PAGINATION})
if (!source && typeof route.query.operationId === 'string' && /^\d{1,20}$/.test(route.query.operationId)) {
  query.operationId = route.query.operationId
}
const filters: TemplateRef<FilterControls> = useTemplateRef<FilterControls>('filters')
const grid: Ref<{columnMenu: TableColumnMenu} | undefined> = ref<{columnMenu: TableColumnMenu}>()
const options: Ref<ChangeOptions | undefined> = ref<ChangeOptions>()
const showSearch: Ref<boolean> = ref<boolean>(true)
const loading: Ref<boolean> = ref<boolean>(false)
const failure: Ref<QueryFailure | undefined> = ref<QueryFailure>()
const rows: Ref<(ChangeLog & {rowKey: string})[]> = ref<(ChangeLog & {rowKey: string})[]>([])
const total: Ref<number> = ref<number>(0)
/** 变更事件列表中操作人、动作和业务对象等列配置。 */
const columns: ({ key: string; title: string; weight: number } | { key: string; title: string; weight?: undefined })[] = [
  {key: 'actorName', title: '操作人员', weight: 1.08},
  {key: 'actionName', title: '变更动作', weight: 1.05},
  {key: 'sourceName', title: '发起功能'},
  {key: 'objectName', title: '记录名称', weight: 1.35},
  {key: 'objectType', title: '对象类型', weight: .85},
  {key: 'objectId', title: '记录编号', weight: .9},
  {key: 'createTime', title: '操作时间', weight: 1.84},
  {key: 'actions', title: '操作', weight: .9}
]

const visible: Ref<boolean> = ref<boolean>(false)
const detailLoading: Ref<boolean> = ref<boolean>(false)
const detailFailure: Ref<QueryFailure | undefined> = ref<QueryFailure>()
const detail: Ref<ChangeLog | undefined> = ref<ChangeLog>()
const detailPage: Ref<number> = ref<number>(FIRST_PAGE)
const detailTotal: Ref<number> = ref<number>(0)
const applied: Ref<ChangeLogQuery> = ref<ChangeLogQuery>({...query})
// 从操作日志进入时，清除或更换操作编号也同步到地址和页签，刷新后沿用当前条件。
watch((): string | undefined => applied.value.operationId, (operationId?: string): void => {
  if (!source && route.query.operationId && route.query.operationId !== operationId) {
    router.replace({path: route.path, query: {...route.query, operationId: operationId || undefined}})
  }
})

let selectedId: string | undefined
let listRequest: number = 0
const detailQuery: TableQuery = useTableQuery({loading: detailLoading, failure: detailFailure})

/**
 * 在指定分组中查找变更筛选项的显示名称。
 *
 * @param kind - 筛选选项分组
 * @param key - 选项编码
 * @returns 对应的显示名称，未匹配时返回 undefined
 */
function optionLabel(kind: 'objects' | 'sources', key?: string): string | undefined {
  return options.value?.[kind].find((item: ChangeOption): boolean => item.value === key)?.label
}

/**
 * 根据动作显示名称反查编码并确定标签色调。
 *
 * @param label - 变更动作的中文名称
 * @returns 用于区分动作类别的标签类型
 */
function actionTone(label: string): 'warning' | 'primary' | 'success' | 'danger' {
  const key: string | undefined = options.value?.actions.find((item: ChangeOption): boolean => item.label === label)?.value
  if (key === 'delete' || key === 'revoke') return 'danger'
  if (key === 'create' || key === 'grant') return 'success'
  if (key === 'resetPassword' || key === 'scope') return 'warning'
  return 'primary'
}

/**
 * 区分展示未设置的字段值和空字符串。
 *
 * @param value - 变更前或变更后的字段值
 * @returns 字段显示文本
 */
function display(value: string | null): string {
  if (value === null) return '—'
  return value === '' ? '""' : value
}

/**
 * 按当前行的操作人编号筛选并清除姓名条件。
 *
 * @param row - 选中的变更事件
 */
function byActor(row: ChangeLog): void {
  query.actorName = undefined
  query.actorId = row.actorId
  showSearch.value = true
  search()
}

/** 将当前筛选草稿与固定业务条件合并，从第一页查询。 */
function search(): void {
  query.pageNum = FIRST_PAGE
  applied.value = {...query, ...context}
  getList()
}

/**
 * 仅移除指定的已应用条件并保留其他未提交的筛选输入。
 *
 * @param key - 需要移除的筛选字段名
 */
function removeFilter(key: 'actorId' | 'operationId'): void {
  delete query[key]
  delete applied.value[key]
  query.pageNum = FIRST_PAGE
  getList()
}

/** 恢复变更日志筛选表单默认值并重新查询。 */
function reset(): void {
  filters.value?.resetFields()
  search()
}

/**
 * 按需加载筛选选项并读取变更事件列表，忽略过期请求的响应。
 *
 * @returns 筛选选项及事件列表加载任务
 */
async function getList(): Promise<void> {
  const request: number = ++listRequest
  failure.value = undefined
  loading.value = true
  try {
    if (!options.value) {
      const response: R<ChangeOptions> = await changeOptions()
      if (request !== listRequest) return
      options.value = response.data
    }
    const result: PageRes<ChangeLog> = await listChanges({...applied.value, pageNum: query.pageNum, pageSize: query.pageSize})
    if (request !== listRequest) return
    rows.value = result.data.map((row: ChangeLog, i: number): ChangeLog & {rowKey: string} => ({...row, rowKey: row.eventId || 'deleted-' + i}))
    total.value = result.total
  } catch (error: unknown) {
    if (request !== listRequest) return
    failure.value = queryFailure(error)
    rows.value = []
    total.value = 0
  } finally {
    if (request === listRequest) loading.value = false
  }
}

/**
 * 打开选中变更事件的详情并加载第一条记录。
 *
 * @param row - 带事件编号的变更记录
 */
function openEvent(row: ChangeLog): void {
  if (!row.eventId) return
  selectedId = row.eventId
  visible.value = true
  loadDetail(FIRST_PAGE)
}

/** 取消变更明细的回写并清除已选事件。 */
function clearDetail(): void {
  detailQuery.cancel()
  selectedId = undefined
  detail.value = undefined
}

/**
 * 按事件编号和已应用的条件逐条读取变更明细。
 *
 * @param page - 明细页码，每页一条记录
 * @returns 指定页的变更明细加载任务
 */
async function loadDetail(page: number): Promise<void> {
  if (!selectedId) return
  const params: ChangeLogQuery = {...applied.value, eventId: selectedId, pageNum: page, pageSize: 1}
  return detailQuery.load<PageRes<ChangeLog>>(
    (): Promise<PageRes<ChangeLog>> => listChanges(params),
    (result: PageRes<ChangeLog>): void => {
      detail.value = result.data[0]
      detailTotal.value = result.total
      detailPage.value = page
    }, (): void => {
      detail.value = undefined
      detailPage.value = page
    })
}

onMounted(search)
</script>

<style scoped lang="scss">
.change-scope, .event-summary, .record-heading, .record-heading > div {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: .5rem;
  min-width: 0;
}

.change-scope {
  flex: 1;
  gap: .7rem;
  font-size: var(--admin-font-md);
  strong { color: var(--admin-fg); }
  .el-tag { max-width: 100%; }
  :deep(.el-tag__content) {
    overflow: hidden;
    text-overflow: ellipsis;
  }
}

.change-detail {
  min-height: 7rem;
  color: var(--admin-fg);
  font-size: var(--admin-font-size);
  overflow-wrap: anywhere;

  strong { font-weight: 600; }
  footer, .event-summary, .record-heading span {
    color: var(--admin-muted);
    font-size: var(--admin-font-sm);
    font-variant-numeric: tabular-nums;
  }
  footer { margin-top: .8rem; }
}

.event-summary {
  strong { color: var(--admin-fg); }
  time { margin-inline-start: auto; }
}

.record-heading {
  margin-block: 1rem .8rem;
  justify-content: space-between;
  strong { font-size: var(--admin-font-lg); }
}

.changes {
  margin: 0;
  overflow: hidden;
  border: 1px solid var(--glass-edge);
  border-radius: var(--admin-radius);
  background: var(--admin-table-surface);
}

.field-change {
  display: grid;
  grid-template-columns: minmax(0, .75fr) repeat(2, minmax(0, 1.6fr));
  gap: .6rem;
  padding: .64rem .8rem;
  line-height: 1.55;

  & + & { border-top: 1px solid var(--glass-edge); }
  &:nth-child(even) { background: var(--admin-stripe); }

  dt {
    display: flex;
    gap: .25rem;
    align-items: center;
    font-weight: 550;
  }
  dd { margin: 0; white-space: pre-wrap; }
  dd span {
    display: block;
    color: var(--admin-muted);
    font-size: var(--admin-font-sm);
  }
  .value-after span { color: var(--mac-blue); }
}

@container (width < 30rem) {
  .changes-page :deep(.el-pagination) {
    .el-pager li, .btn-prev, .btn-next { min-width: clamp(28px, 7.5cqi, 38px); }
  }
}

@media (max-width: 640px) {
  .field-change {
    grid-template-columns: repeat(2, minmax(0, 1fr));
    dt { grid-column: 1 / -1; }
  }
  .event-summary time { margin-inline-start: 0; }
}
</style>
