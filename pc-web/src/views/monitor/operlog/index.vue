<template>
  <div class="app-container">
    <table-filters :loading="loading" ref="queryRef" v-show="showSearch" resource="operlog" :model="queryParams" :dicts="{sys_oper_type, sys_common_status}"
                   @search="handleQuery" @reset="resetQuery"/>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5" v-hasPermi="['monitor:operlog:export']">
        <async-button kind="export" :action="handleExport"/>
      </el-col>
      <el-col :span="1.5" v-hasPermi="['monitor:operlog:remove']">
        <async-button kind="clear" :action="handleClean"/>
      </el-col>
      <el-col :span="1.5" v-hasPermi="['monitor:operlog:remove']">
        <async-button kind="batchRemove" :disabled="multiple" :action="(): Promise<void> => handleDelete([...ids])"/>
      </el-col>
      <right-toolbar :columns="grid?.columnMenu" v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <virtual-table :reset-filters="queryRef?.resetApplied" :row-actions="rowActions" :failure="failure" :keywords="keywords" @retry="getList"
                   table-id="monitor-operlog" ref="grid" external-tools v-loading="loading" :data="operlogList" row-key="operId" :selectable="canDelete" :columns="tableColumns"
                   :sort-by="{key: queryParams.orderByColumn || defaultSort.prop, order: queryParams.isAsc === 'ascending' ? 'asc' : 'desc'}"
                   @sort-change="handleSortChange" @update:selection="handleSelectionChange">
      <template #operId="{ row }">
        <span class="log-id" :title="row.operId">{{ row.operId }}</span>
      </template>
      <template #businessType="{ row }">
        <dict-tag :options="sys_oper_type" :value="row.businessType"/>
      </template>
      <template #logSource="{ row }">
        <span class="log-source" :class="{ feign: row.logSource === 'FEIGN', job: row.logSource === 'XXL_JOB' }" :title="row.serviceName">
          {{ operLogSources[row.logSource as keyof typeof operLogSources] }}
          <el-icon v-if="!row.clearable" title="不可清除" aria-label="不可清除"><Lock/></el-icon>
        </span>
      </template>
      <template #status="{ row }">
        <dict-tag :options="sys_common_status" :value="row.status"/>
      </template>
      <template #operTime="{ row }">
        <span>{{ parseTime(row.operTime) }}</span>
      </template>
      <template #costTime="{ row }">
        <span>{{ row.costTime }}毫秒</span>
      </template>
    </virtual-table>

    <pagination
        v-show="total > 0"
        :total="total"
        v-model:page="queryParams.pageNum"
        v-model:limit="queryParams.pageSize"
        @pagination="getList"
    />

    <operlog-detail v-model:visible="detailVisible" :row="detailRow" :initial-tab="detailTab"/>
  </div>
</template>

<script setup lang="ts" name="Operlog">
import type {PageRes, TableColumn, RowActions, FilterControls} from '@/types'
import type {Ref, ComputedRef, ToRefs, TemplateRef} from 'vue'
import type {DictOption} from '@/store/modules/dict'
import modal from '@/plugins/modal'
import {download} from '@/utils/request'
import {DEFAULT_PAGINATION, FIRST_PAGE} from '@shared/constants/pagination'
import {parseTime, useTableQuery} from '@/utils/ruoyi'
import {checkPermi} from '@/utils/permission'
import {operLogSources} from '@shared/table-filters'
import type {R, TableColumnMenu} from '@/types/api/common'
import OperlogDetail from './detail.vue'
import {cleanOperlog, delOperlog, list} from "@/api/monitor/operlog"
import type {OperlogQueryParams, SysOperLog} from '@/types/api/monitor/operlog'

/**
 * 按当前权限和记录状态生成操作日志行操作。
 *
 * @param row - 当前操作日志记录
 * @returns 可用的操作及对应的处理函数
 */
function rowActions(row: SysOperLog): RowActions {
  return {
    detail: checkPermi(['monitor:operlog:query']) && ((): void => handleDetail(row)),
    topology: checkPermi(['monitor:operlog:query']) && ((): void => handleDetail(row, 'topology')),
    remove: canDelete(row) && checkPermi(['monitor:operlog:remove']) && ((): Promise<void> => handleDelete([row.operId!]))
  }
}

const grid: Ref<{columnMenu: TableColumnMenu} | undefined> = ref<{columnMenu: TableColumnMenu}>()
/** 操作日志列表的列定义及行操作布局。 */
const tableColumns: TableColumn[] = [
  ...(checkPermi(['monitor:operlog:remove']) ? [{key: 'selection', weight: 0.46}] : []),
  {key: 'operId', title: '日志编号', weight: 1.3},
  {key: 'title', icon: 'form', title: '系统模块'},
  {key: 'businessType', title: '操作类型', weight: .8},
  {key: 'logSource', title: '日志来源', weight: 1.1},
  {key: 'operName', title: '操作人员', sortable: true},
  {key: 'operIp', title: '操作地址'},
  {key: 'status', title: '操作状态', weight: 0.78},
  {key: 'operTime', title: '操作日期', weight: 1.65, sortable: true},
  {key: 'costTime', title: '消耗时间', sortable: true},
  {key: 'actions', title: '操作', weight: .95}
]

const queryRef: TemplateRef<FilterControls> = useTemplateRef<FilterControls>('queryRef')
const {sys_oper_type, sys_common_status}: Record<"sys_oper_type" | "sys_common_status", ComputedRef<DictOption[]>> = useDict("sys_oper_type", "sys_common_status")

const operlogList: Ref<SysOperLog[]> = ref<SysOperLog[]>([])
const detailVisible: Ref<boolean> = ref<boolean>(false)
const detailRow: Ref<SysOperLog> = ref<SysOperLog>({})
const {loading, failure, keywords, loadTable}: ReturnType<typeof useTableQuery> = useTableQuery()
const showSearch: Ref<boolean> = ref<boolean>(true)
const ids: Ref<string[]> = ref<string[]>([])
const detailTab: Ref<'overview' | 'topology'> = ref<'overview' | 'topology'>('overview')
const multiple: Ref<boolean> = ref<boolean>(true)
const total: Ref<number> = ref<number>(0)
/** 操作日志重置筛选时恢复的默认排序。 */
const defaultSort: Ref<{ prop: string; order: string }> = ref<{ prop: string; order: string }>({prop: 'operTime', order: 'descending'})

/** 操作日志列表的查询状态。 */
type FormState = {
  /** 操作日志筛选条件和分页参数 */
  queryParams: OperlogQueryParams
}
const data: FormState = reactive<FormState>({
  queryParams: {
    ...DEFAULT_PAGINATION,
    operIp: undefined,
    title: undefined,
    operName: undefined,
    businessType: undefined,
    status: undefined
  } as OperlogQueryParams
})

const {queryParams}: ToRefs<typeof data> = toRefs(data)

/**
 * 按当前筛选和分页条件查询操作日志，同步列表和总数。
 *
 * @returns 本次操作日志列表加载任务
 */
function getList(): Promise<void> {
  return loadTable<PageRes<SysOperLog>>(queryParams.value, (): Promise<PageRes<SysOperLog>> => list(queryParams.value), (response: PageRes<SysOperLog>): void => {
    operlogList.value = response.data
    total.value = response.total
  }, (): void => {
    operlogList.value = []
    total.value = 0
  })
}

/** 将操作日志查询切回第一页并应用当前筛选条件。 */
function handleQuery(): void {
  queryParams.value.pageNum = FIRST_PAGE
  getList()
}

/** 重置操作日志筛选条件、页码和默认排序并重新加载。 */
function resetQuery(): void {
  queryRef.value?.resetFields()
  queryParams.value.pageNum = FIRST_PAGE
  handleSortChange(defaultSort.value)
}

/**
 * 判断操作日志是否允许清除。
 *
 * @param row - 当前操作日志
 * @returns 仅当清除标记明确为 true 时允许删除
 */
const canDelete: (row: SysOperLog) => boolean = (row: SysOperLog): boolean => row.clearable === true

/**
 * 从勾选项中保留可清除的操作日志编号并更新批量操作状态。
 *
 * @param selection - 表格当前选中的日志
 */
function handleSelectionChange(selection: SysOperLog[]): void {
  ids.value = selection.filter((item: SysOperLog): boolean | undefined => item.clearable).map((item: SysOperLog): string => item.operId!)
  multiple.value = !ids.value.length
}

/**
 * 根据表头排序事件更新操作日志查询的排序字段和方向。
 *
 * @param column - 表头列名和排序方向
 */
function handleSortChange(column: {prop: string, order: string}): void {
  queryParams.value.orderByColumn = column.prop
  queryParams.value.isAsc = column.order
  getList()
}

/**
 * 打开指定日志的详情并定位初始页签。
 *
 * @param row - 待查看的操作日志
 * @param tab - 初始页签，默认显示概览
 */
function handleDetail(row: SysOperLog, tab: 'overview' | 'topology' = 'overview'): void {
  detailTab.value = tab
  detailRow.value = row
  detailVisible.value = true
}

/**
 * 确认后删除指定操作日志，成功后重新查询列表。
 *
 * @param operIds - 单个操作日志编号或批量选中的编号数组
 * @returns 删除确认和请求处理任务
 */
function handleDelete(operIds: string[]): Promise<void> {
  return modal.confirm('是否确认删除日志编号为"' + operIds + '"的数据项?', '删除').then(function (): Promise<R<number>> {
    return delOperlog(operIds)
  }).then(({data}: R<number>): void => {
    getList()
    modal.msgSuccess(`已删除 ${data} 条操作日志`)
  }).catch((): void => {
  })
}

/**
 * 确认后清除允许删除的操作日志并显示实际清除数。
 *
 * @returns 日志清理及结果提示任务
 */
function handleClean(): Promise<void> {
  return modal.confirm("是否确认清空所有可清除的操作日志？", "清空").then(function (): Promise<R<number>> {
    return cleanOperlog()
  }).then(({data}: R<number>): void => {
    getList()
    modal.msgSuccess(`已清除 ${data} 条操作日志`)
  }).catch((): void => {
  })
}

/**
 * 按当前筛选条件导出操作日志并下载 Excel 文件。
 *
 * @returns 操作日志文件下载任务
 */
function handleExport(): Promise<void> {
  return download("monitor/operlog/export", {
    ...queryParams.value,
  }, `operlog_${new Date().getTime()}.xlsx`)
}

getList()
</script>

<style scoped>
.log-id {
  display: block;
  direction: rtl;
  text-overflow: ellipsis;
  overflow: hidden;
}
.log-source {
  display: inline-flex;
  align-items: center;
  gap: .28em;
  font-size: .84rem;
  font-weight: 600;
  color: var(--mac-blue);
}
.log-source.feign { color: var(--mac-violet); }
.log-source.job { color: var(--mac-teal); }
.log-source .el-icon { color: var(--mac-orange); }
</style>
