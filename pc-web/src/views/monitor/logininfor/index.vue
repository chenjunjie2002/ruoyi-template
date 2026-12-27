<template>
  <div class="app-container">
    <table-filters :loading="loading" ref="queryRef" v-show="showSearch" resource="logininfor" :model="queryParams" :dicts="{sys_common_status}"
                   @search="handleQuery" @reset="resetQuery"/>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5" v-hasPermi="['monitor:logininfor:export']">
        <async-button kind="export" :action="handleExport"/>
      </el-col>
      <el-col :span="1.5" v-hasPermi="['monitor:logininfor:remove']">
        <async-button kind="clear" :action="handleClean"/>
      </el-col>
      <el-col :span="1.5" v-hasPermi="['monitor:logininfor:remove']">
        <async-button kind="batchRemove" :disabled="multiple" :action="(): Promise<void> => handleDelete([...ids])"/>
      </el-col>
      <right-toolbar :columns="grid?.columnMenu" v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <virtual-table :reset-filters="queryRef?.resetApplied" :row-actions="rowActions" :failure="failure" :keywords="keywords" @retry="getList"
                   table-id="monitor-logininfor" ref="grid" external-tools v-loading="loading" :data="logininforList" row-key="infoId" :columns="tableColumns"
                   :sort-by="{key: queryParams.orderByColumn || defaultSort.prop, order: queryParams.isAsc === 'ascending' ? 'asc' : 'desc'}"
                   @sort-change="handleSortChange" @update:selection="handleSelectionChange">
      <template #status="{ row }">
        <dict-tag :options="sys_common_status" :value="row.status"/>
      </template>
      <template #loginTime="{ row }">
        <span>{{ parseTime(row.loginTime) }}</span>
      </template>
    </virtual-table>

    <edit-dialog v-if="inspection" :model-value="true" title="登录日志详情" detail="logininfor"
                 :record="inspection" :dicts="{sys_common_status}" @cancel="inspection = undefined"/>

    <pagination
        v-show="total > 0"
        :total="total"
        v-model:page="queryParams.pageNum"
        v-model:limit="queryParams.pageSize"
        @pagination="getList"
    />
  </div>
</template>

<script setup lang="ts" name="Logininfor">
import type {PageRes, R, TableColumn, RowActions, FilterControls} from '@/types'
import type {Ref, ComputedRef, TemplateRef} from 'vue'
import type {DictOption} from '@/store/modules/dict'
import modal from '@/plugins/modal'
import {download} from '@/utils/request'
import {DEFAULT_PAGINATION, FIRST_PAGE} from '@shared/constants/pagination'
import {parseTime, useTableQuery} from '@/utils/ruoyi'
import {checkPermi} from '@/utils/permission'
import type {TableColumnMenu} from '@/types/api/common'
import {cleanLogininfor, delLogininfor, list, unlockLogininfor} from "@/api/monitor/logininfor"
import type {LogininforQueryParams, SysLogininfor} from '@/types/api/monitor/logininfor'

const inspection: Ref<SysLogininfor | undefined> = ref<SysLogininfor>()
function rowActions(row: SysLogininfor): RowActions {
  return {
    detail: checkPermi(['monitor:logininfor:query']) && ((): void => { inspection.value = row }),
    unlock: !!row.userName && checkPermi(['monitor:logininfor:unlock']) && ((): Promise<void> => handleUnlock(row.userName!)),
    remove: checkPermi(['monitor:logininfor:remove']) && ((): Promise<void> => handleDelete([row.infoId!]))
  }
}

const grid: Ref<{columnMenu: TableColumnMenu} | undefined> = ref<{columnMenu: TableColumnMenu}>()
const tableColumns: TableColumn[] = [
  ...(checkPermi(['monitor:logininfor:remove']) ? [{key: 'selection', weight: 0.46}] : []),
  {key: 'infoId', title: '访问编号'},
  {key: 'userName', icon: 'logininfor', title: '用户名称', sortable: true},
  {key: 'ipaddr', title: '地址', weight: 1.25},
  {key: 'loginLocation', title: '登录地点', weight: 1.22},
  {key: 'os', title: '操作系统'},
  {key: 'browser', title: '浏览器'},
  {key: 'status', title: '登录状态', weight: 0.78},
  {key: 'msg', title: '描述'},
  {key: 'loginTime', title: '访问时间', weight: 1.65, sortable: true},
  {key: 'actions', title: '操作'}
]

const queryRef: TemplateRef<FilterControls> = useTemplateRef<FilterControls>('queryRef')
const {sys_common_status}: Record<"sys_common_status", ComputedRef<DictOption[]>> = useDict("sys_common_status")

const logininforList: Ref<SysLogininfor[]> = ref<SysLogininfor[]>([])
const {loading, failure, keywords, loadTable}: ReturnType<typeof useTableQuery> = useTableQuery()
const showSearch: Ref<boolean> = ref<boolean>(true)
const ids: Ref<string[]> = ref<string[]>([])
const multiple: Ref<boolean> = ref<boolean>(true)
const total: Ref<number> = ref<number>(0)
const defaultSort: Ref<{ prop: string; order: string }> = ref<{ prop: string; order: string }>({prop: 'loginTime', order: 'descending'})

// 查询参数
const queryParams: Ref<LogininforQueryParams> = ref<LogininforQueryParams>({
  ...DEFAULT_PAGINATION,
  ipaddr: undefined,
  userName: undefined,
  status: undefined,
  orderByColumn: undefined,
  isAsc: undefined
})

/** 查询登录日志列表 */
function getList(): Promise<void> {
  return loadTable<PageRes<SysLogininfor>>(queryParams.value, (): Promise<PageRes<SysLogininfor>> => list(queryParams.value), (response: PageRes<SysLogininfor>): void => {
    logininforList.value = response.data
    total.value = response.total
  }, (): void => {
    logininforList.value = []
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

/** 多选框选中数据 */
function handleSelectionChange(selection: SysLogininfor[]): void {
  ids.value = selection.map((item: SysLogininfor): string => item.infoId!)
  multiple.value = !selection.length
}

/** 排序触发事件 */
function handleSortChange(column: {prop: string, order: string}): void {
  queryParams.value.orderByColumn = column.prop
  queryParams.value.isAsc = column.order
  getList()
}

/** 删除按钮操作 */
function handleDelete(infoIds: string[]): Promise<void> {
  return modal.confirm('是否确认删除访问编号为"' + infoIds + '"的数据项?', '删除').then(function (): Promise<R<void>> {
    return delLogininfor(infoIds)
  }).then((): void => {
    getList()
    modal.msgSuccess("删除成功")
  }).catch((): void => {
  })
}

/** 清空按钮操作 */
function handleClean(): Promise<void> {
  return modal.confirm("是否确认清空所有登录日志数据项?", "清空").then(function (): Promise<R<void>> {
    return cleanLogininfor()
  }).then((): void => {
    getList()
    modal.msgSuccess("清空成功")
  }).catch((): void => {
  })
}

/** 解锁按钮操作 */
function handleUnlock(username: string): Promise<void> {
  return modal.confirm('是否确认解锁用户"' + username + '"数据项?').then(function (): Promise<R<void>> {
    return unlockLogininfor(username)
  }).then((): void => {
    modal.msgSuccess("用户" + username + "解锁成功")
  }).catch((): void => {
  })
}

/** 导出按钮操作 */
function handleExport(): Promise<void> {
  return download("monitor/logininfor/export", {
    ...queryParams.value,
  }, `logininfor_${new Date().getTime()}.xlsx`)
}

getList()
</script>
