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
/**
 * 按当前权限和记录状态生成登录日志行操作。
 *
 * @param row - 当前登录日志记录
 * @returns 可用的操作及对应的处理函数
 */
function rowActions(row: SysLogininfor): RowActions {
  return {
    detail: checkPermi(['monitor:logininfor:query']) && ((): void => { inspection.value = row }),
    unlock: !!row.userName && checkPermi(['monitor:logininfor:unlock']) && ((): Promise<void> => handleUnlock(row.userName!)),
    remove: checkPermi(['monitor:logininfor:remove']) && ((): Promise<void> => handleDelete([row.infoId!]))
  }
}

const grid: Ref<{columnMenu: TableColumnMenu} | undefined> = ref<{columnMenu: TableColumnMenu}>()
/** 登录日志列表的列定义及行操作布局。 */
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
/** 登录日志重置筛选时恢复的默认排序。 */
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

/**
 * 按当前筛选和分页条件查询登录日志，同步列表和总数。
 *
 * @returns 本次登录日志列表加载任务
 */
function getList(): Promise<void> {
  return loadTable<PageRes<SysLogininfor>>(queryParams.value, (): Promise<PageRes<SysLogininfor>> => list(queryParams.value), (response: PageRes<SysLogininfor>): void => {
    logininforList.value = response.data
    total.value = response.total
  }, (): void => {
    logininforList.value = []
    total.value = 0
  })
}

/** 将登录日志查询切回第一页并应用当前筛选条件。 */
function handleQuery(): void {
  queryParams.value.pageNum = FIRST_PAGE
  getList()
}

/** 重置登录日志筛选条件、页码和默认排序并重新加载。 */
function resetQuery(): void {
  queryRef.value?.resetFields()
  queryParams.value.pageNum = FIRST_PAGE
  handleSortChange(defaultSort.value)
}

/**
 * 收集勾选的登录日志编号并更新批量操作按钮状态。
 *
 * @param selection - 表格当前选中的登录日志记录
 */
function handleSelectionChange(selection: SysLogininfor[]): void {
  ids.value = selection.map((item: SysLogininfor): string => item.infoId!)
  multiple.value = !selection.length
}

/**
 * 根据表头排序事件更新登录日志查询的排序字段和方向。
 *
 * @param column - 表头列名和排序方向
 */
function handleSortChange(column: {prop: string, order: string}): void {
  queryParams.value.orderByColumn = column.prop
  queryParams.value.isAsc = column.order
  getList()
}

/**
 * 确认后删除指定登录日志，成功后重新查询列表。
 *
 * @param infoIds - 单个登录日志编号或批量选中的编号数组
 * @returns 删除确认和请求处理任务
 */
function handleDelete(infoIds: string[]): Promise<void> {
  return modal.confirm('是否确认删除访问编号为"' + infoIds + '"的数据项?', '删除').then(function (): Promise<R<void>> {
    return delLogininfor(infoIds)
  }).then((): void => {
    getList()
    modal.msgSuccess("删除成功")
  }).catch((): void => {
  })
}

/**
 * 确认后清空全部登录日志并刷新列表。
 *
 * @returns 日志清空确认及请求任务
 */
function handleClean(): Promise<void> {
  return modal.confirm("是否确认清空所有登录日志数据项?", "清空").then(function (): Promise<R<void>> {
    return cleanLogininfor()
  }).then((): void => {
    getList()
    modal.msgSuccess("清空成功")
  }).catch((): void => {
  })
}

/**
 * 确认后解除登录账号的登录失败锁定。
 *
 * @param username - 需要解锁的登录名
 * @returns 账号解锁确认及请求任务
 */
function handleUnlock(username: string): Promise<void> {
  return modal.confirm('是否确认解锁用户"' + username + '"数据项?').then(function (): Promise<R<void>> {
    return unlockLogininfor(username)
  }).then((): void => {
    modal.msgSuccess("用户" + username + "解锁成功")
  }).catch((): void => {
  })
}

/**
 * 按当前筛选条件导出登录日志并下载 Excel 文件。
 *
 * @returns 登录日志文件下载任务
 */
function handleExport(): Promise<void> {
  return download("monitor/logininfor/export", {
    ...queryParams.value,
  }, `logininfor_${new Date().getTime()}.xlsx`)
}

getList()
</script>
