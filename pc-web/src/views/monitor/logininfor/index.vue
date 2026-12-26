<template>
  <div class="app-container">
    <table-filters :loading="loading" ref="queryRef" v-show="showSearch" resource="logininfor" :model="queryParams"
                   :dicts="{sys_common_status}"
                   @search="handleQuery" @reset="resetQuery"/>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5" v-hasPermi="['monitor:logininfor:export']">
        <async-button kind="export" :action="handleExport"/>
      </el-col>
      <el-col :span="1.5" v-hasPermi="['monitor:logininfor:remove']">
        <async-button kind="clear" :action="handleClean"/>
      </el-col>
      <el-col :span="1.5" v-hasPermi="['monitor:logininfor:remove']">
        <async-button kind="batchRemove" :disabled="multiple" :action="() => handleDelete([...ids])"/>
      </el-col>
      <right-toolbar :columns="grid?.columnMenu" v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <virtual-table :reset-filters="queryRef?.resetApplied" :row-actions="rowActions" :failure="failure"
                   :keywords="keywords" @retry="getList"
                   table-id="monitor-logininfor" ref="grid" external-tools v-loading="loading" :data="logininforList"
                   row-key="infoId" :columns="tableColumns"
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
import modal from '@/plugins/modal'
import {download} from '@/utils/request'
import {useTableQuery} from '@/utils/ruoyi'
import {checkPermi} from '@/utils/permission'
import type {TableColumnMenu} from '@/types/api/common'
import {cleanLogininfor, delLogininfor, list, unlockLogininfor} from "@/api/monitor/logininfor"
import type {LogininforQueryParams, SysLogininfor} from '@/types/api/monitor/logininfor'

const inspection = ref<SysLogininfor>()

function rowActions(row: SysLogininfor) {
  return {
    detail: checkPermi(['monitor:logininfor:query']) && (() => {
      inspection.value = row
    }),
    unlock: !!row.userName && checkPermi(['monitor:logininfor:unlock']) && (() => handleUnlock(row.userName!)),
    remove: checkPermi(['monitor:logininfor:remove']) && (() => handleDelete([row.infoId!]))
  }
}

const grid = ref<{ columnMenu: TableColumnMenu }>()
const tableColumns = [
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

const queryRef = useTemplateRef('queryRef')
const {sys_common_status} = useDict("sys_common_status")

const logininforList = ref<SysLogininfor[]>([])
const {loading, failure, keywords, loadTable} = useTableQuery()
const showSearch = ref<boolean>(true)
const ids = ref<string[]>([])
const multiple = ref<boolean>(true)
const total = ref<number>(0)
const defaultSort = ref({prop: "loginTime", order: "descending"})

// 查询参数
const queryParams = ref<LogininforQueryParams>({
  pageNum: 1,
  pageSize: 10,
  ipaddr: undefined,
  userName: undefined,
  status: undefined,
  orderByColumn: undefined,
  isAsc: undefined
})

/** 查询登录日志列表 */
function getList() {
  return loadTable(queryParams.value, () => list(queryParams.value), response => {
    logininforList.value = response.data
    total.value = response.total
  }, () => {
    logininforList.value = []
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
  queryRef.value?.resetFields()
  queryParams.value.pageNum = 1
  handleSortChange(defaultSort.value)
}

/** 多选框选中数据 */
function handleSelectionChange(selection: SysLogininfor[]) {
  ids.value = selection.map(item => item.infoId!)
  multiple.value = !selection.length
}

/** 排序触发事件 */
function handleSortChange(column: any) {
  queryParams.value.orderByColumn = column.prop
  queryParams.value.isAsc = column.order
  getList()
}

/** 删除按钮操作 */
function handleDelete(infoIds: string[]) {
  return modal.confirm('是否确认删除访问编号为"' + infoIds + '"的数据项?', '删除').then(function () {
    return delLogininfor(infoIds)
  }).then(() => {
    getList()
    modal.msgSuccess("删除成功")
  }).catch(() => {
  })
}

/** 清空按钮操作 */
function handleClean() {
  return modal.confirm("是否确认清空所有登录日志数据项?", "清空").then(function () {
    return cleanLogininfor()
  }).then(() => {
    getList()
    modal.msgSuccess("清空成功")
  }).catch(() => {
  })
}

/** 解锁按钮操作 */
function handleUnlock(username: string) {
  return modal.confirm('是否确认解锁用户"' + username + '"数据项?').then(function () {
    return unlockLogininfor(username)
  }).then(() => {
    modal.msgSuccess("用户" + username + "解锁成功")
  }).catch(() => {
  })
}

/** 导出按钮操作 */
function handleExport() {
  return download("monitor/logininfor/export", {
    ...queryParams.value,
  }, `logininfor_${new Date().getTime()}.xlsx`)
}

getList()
</script>
