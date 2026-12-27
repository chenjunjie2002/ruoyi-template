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

function rowActions(row: SysOperLog): RowActions {
  return {
    detail: checkPermi(['monitor:operlog:query']) && ((): void => handleDetail(row)),
    topology: checkPermi(['monitor:operlog:query']) && ((): void => handleDetail(row, 'topology')),
    remove: canDelete(row) && checkPermi(['monitor:operlog:remove']) && ((): Promise<void> => handleDelete([row.operId!]))
  }
}

const grid: Ref<{columnMenu: TableColumnMenu} | undefined> = ref<{columnMenu: TableColumnMenu}>()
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
const defaultSort: Ref<{ prop: string; order: string }> = ref<{ prop: string; order: string }>({prop: 'operTime', order: 'descending'})

type FormState = {queryParams: OperlogQueryParams}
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

/** 查询操作日志 */
function getList(): Promise<void> {
  return loadTable<PageRes<SysOperLog>>(queryParams.value, (): Promise<PageRes<SysOperLog>> => list(queryParams.value), (response: PageRes<SysOperLog>): void => {
    operlogList.value = response.data
    total.value = response.total
  }, (): void => {
    operlogList.value = []
    total.value = 0
  })
}

/** 搜索按钮操作 */
function handleQuery(): void {
  queryParams.value.pageNum = FIRST_PAGE
  getList()
}

/** 重置按钮操作 */
function resetQuery(): void {
  queryRef.value?.resetFields()
  queryParams.value.pageNum = FIRST_PAGE
  handleSortChange(defaultSort.value)
}

const canDelete: (row: SysOperLog) => boolean = (row: SysOperLog): boolean => row.clearable === true

/** 多选框选中数据 */
function handleSelectionChange(selection: SysOperLog[]): void {
  ids.value = selection.filter((item: SysOperLog): boolean | undefined => item.clearable).map((item: SysOperLog): string => item.operId!)
  multiple.value = !ids.value.length
}

/** 排序触发事件 */
function handleSortChange(column: {prop: string, order: string}): void {
  queryParams.value.orderByColumn = column.prop
  queryParams.value.isAsc = column.order
  getList()
}

/** 详细按钮操作 */
function handleDetail(row: SysOperLog, tab: 'overview' | 'topology' = 'overview'): void {
  detailTab.value = tab
  detailRow.value = row
  detailVisible.value = true
}

/** 删除按钮操作 */
function handleDelete(operIds: string[]): Promise<void> {
  return modal.confirm('是否确认删除日志编号为"' + operIds + '"的数据项?', '删除').then(function (): Promise<R<number>> {
    return delOperlog(operIds)
  }).then(({data}: R<number>): void => {
    getList()
    modal.msgSuccess(`已删除 ${data} 条操作日志`)
  }).catch((): void => {
  })
}

/** 清空按钮操作 */
function handleClean(): Promise<void> {
  return modal.confirm("是否确认清空所有可清除的操作日志？", "清空").then(function (): Promise<R<number>> {
    return cleanOperlog()
  }).then(({data}: R<number>): void => {
    getList()
    modal.msgSuccess(`已清除 ${data} 条操作日志`)
  }).catch((): void => {
  })
}

/** 导出按钮操作 */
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
