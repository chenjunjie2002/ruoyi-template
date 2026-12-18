<template>
  <div class="app-container">
    <table-filters :loading="loading" ref="queryRef" v-show="showSearch" resource="operlog" :model="queryParams" :dicts="{sys_oper_type, sys_common_status}"
                   @search="handleQuery" @reset="resetQuery"/>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <async-button
            type="danger"
            plain
            icon="Delete"
            :disabled="multiple"
            :action="handleDelete"
            v-hasPermi="['monitor:operlog:remove']"
        >删除
        </async-button>
      </el-col>
      <el-col :span="1.5">
        <async-button
            type="danger"
            plain
            icon="Delete"
            :action="handleClean"
            v-hasPermi="['monitor:operlog:remove']"
        >清空
        </async-button>
      </el-col>
      <el-col :span="1.5">
        <async-button
            type="warning"
            plain
            icon="Download"
            :action="handleExport"
            v-hasPermi="['monitor:operlog:export']"
        >导出
        </async-button>
      </el-col>
      <right-toolbar :columns="grid?.columnMenu" v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <virtual-table :failure="failure" :keywords="keywords" @retry="getList"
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
        <span class="log-source" :class="{ feign: row.logSource === 'FEIGN' }" :title="row.serviceName">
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
      <template #actions="{ row }">
        <el-button aria-label="调用拓扑" title="调用拓扑" link type="success" icon="Share" @click="handleDetail(row, 'topology')"
                   v-hasPermi="['monitor:operlog:query']">调用拓扑
        </el-button>
        <el-button aria-label="详细" title="详细" link type="primary" icon="View" @click="handleDetail(row)"
                   v-hasPermi="['monitor:operlog:query']">详细
        </el-button>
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
import {operLogSources} from '@shared/table-filters.js'
import {useTableQuery} from '@/utils/ruoyi'
import type {AjaxResult, TableColumnMenu} from '@/types/api/common'
import OperlogDetail from './detail.vue'
import {cleanOperlog, delOperlog, list} from "@/api/monitor/operlog"
import type {OperlogQueryParams, SysOperLog} from '@/types/api/monitor/operlog'

const grid = ref<{columnMenu: TableColumnMenu}>()
const tableColumns = [
  {key: 'selection', weight: 0.46},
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

const {proxy} = getCurrentInstance()
const {sys_oper_type, sys_common_status} = useDict("sys_oper_type", "sys_common_status")

const operlogList = ref<SysOperLog[]>([])
const detailVisible = ref<boolean>(false)
const detailRow = ref<SysOperLog>({})
const {loading, failure, keywords, loadTable} = useTableQuery()
const showSearch = ref<boolean>(true)
const ids = ref<string[]>([])
const detailTab = ref<'overview' | 'topology'>('overview')
const multiple = ref<boolean>(true)
const total = ref<number>(0)
const defaultSort = ref({prop: "operTime", order: "descending"})

const data = reactive({
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    operIp: undefined,
    title: undefined,
    operName: undefined,
    businessType: undefined,
    status: undefined
  } as OperlogQueryParams
})

const {queryParams} = toRefs(data)

/** 查询操作日志 */
function getList() {
  return loadTable(queryParams.value, () => list(queryParams.value), response => {
    operlogList.value = response.rows
    total.value = response.total
  }, () => {
    operlogList.value = []
    total.value = 0
  })
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  proxy.resetForm("queryRef")
  queryParams.value.pageNum = 1
  handleSortChange(defaultSort.value)
}

const canDelete = (row: SysOperLog) => row.clearable === true

/** 多选框选中数据 */
function handleSelectionChange(selection: SysOperLog[]) {
  ids.value = selection.filter(item => item.clearable).map(item => item.operId!)
  multiple.value = !ids.value.length
}

/** 排序触发事件 */
function handleSortChange(column: any) {
  queryParams.value.orderByColumn = column.prop
  queryParams.value.isAsc = column.order
  getList()
}

/** 详细按钮操作 */
function handleDetail(row: SysOperLog, tab: 'overview' | 'topology' = 'overview') {
  detailTab.value = tab
  detailRow.value = row
  detailVisible.value = true
}

/** 删除按钮操作 */
function handleDelete() {
  const operIds = ids.value
  return proxy.$modal.confirm('是否确认删除日志编号为"' + operIds + '"的数据项?').then(function () {
    return delOperlog(operIds)
  }).then(({data}: AjaxResult<number>) => {
    getList()
    proxy.$modal.msgSuccess(`已删除 ${data} 条操作日志`)
  }).catch(() => {
  })
}

/** 清空按钮操作 */
function handleClean() {
  return proxy.$modal.confirm("是否确认清空所有可清除的操作日志？").then(function () {
    return cleanOperlog()
  }).then(({data}: AjaxResult<number>) => {
    getList()
    proxy.$modal.msgSuccess(`已清除 ${data} 条操作日志`)
  }).catch(() => {
  })
}

/** 导出按钮操作 */
function handleExport() {
  return proxy.download("monitor/operlog/export", {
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
.log-source .el-icon { color: var(--mac-orange); }
</style>
