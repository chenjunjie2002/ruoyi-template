<template>
  <div class="app-container">
    <table-filters :loading="loading" ref="queryRef" v-show="showSearch" resource="logininfor" :model="queryParams" :dicts="{sys_common_status}"
                   @search="handleQuery" @reset="resetQuery"/>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <async-button
            type="danger"
            plain
            icon="Delete"
            :disabled="multiple"
            :action="handleDelete"
            v-hasPermi="['monitor:logininfor:remove']"
        >删除
        </async-button>
      </el-col>
      <el-col :span="1.5">
        <async-button
            type="danger"
            plain
            icon="Delete"
            :action="handleClean"
            v-hasPermi="['monitor:logininfor:remove']"
        >清空
        </async-button>
      </el-col>
      <el-col :span="1.5">
        <async-button
            type="primary"
            plain
            icon="Unlock"
            :disabled="single"
            :action="handleUnlock"
            v-hasPermi="['monitor:logininfor:unlock']"
        >解锁
        </async-button>
      </el-col>
      <el-col :span="1.5">
        <async-button
            type="warning"
            plain
            icon="Download"
            :action="handleExport"
            v-hasPermi="['monitor:logininfor:export']"
        >导出
        </async-button>
      </el-col>
      <right-toolbar :columns="grid?.columnMenu" v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <virtual-table :failure="failure" :keywords="keywords" @retry="getList"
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
import {useTableQuery} from '@/utils/ruoyi'
import type {TableColumnMenu} from '@/types/api/common'
import {cleanLogininfor, delLogininfor, list, unlockLogininfor} from "@/api/monitor/logininfor"
import type {LogininforQueryParams, SysLogininfor} from '@/types/api/monitor/logininfor'

const grid = ref<{columnMenu: TableColumnMenu}>()
const tableColumns = [
  {key: 'selection', weight: 0.46},
  {key: 'infoId', title: '访问编号'},
  {key: 'userName', icon: 'logininfor', title: '用户名称', sortable: true},
  {key: 'ipaddr', title: '地址', weight: 1.25},
  {key: 'loginLocation', title: '登录地点', weight: 1.22},
  {key: 'os', title: '操作系统'},
  {key: 'browser', title: '浏览器'},
  {key: 'status', title: '登录状态', weight: 0.78},
  {key: 'msg', title: '描述'},
  {key: 'loginTime', title: '访问时间', weight: 1.65, sortable: true}
]

const {proxy} = getCurrentInstance()
const {sys_common_status} = useDict("sys_common_status")

const logininforList = ref<SysLogininfor[]>([])
const {loading, failure, keywords, loadTable} = useTableQuery()
const showSearch = ref<boolean>(true)
const ids = ref<string[]>([])
const single = ref<boolean>(true)
const multiple = ref<boolean>(true)
const selectName = ref<string[]>([])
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
    logininforList.value = response.rows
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
  proxy.resetForm("queryRef")
  queryParams.value.pageNum = 1
  handleSortChange(defaultSort.value)
}

/** 多选框选中数据 */
function handleSelectionChange(selection: SysLogininfor[]) {
  ids.value = selection.map(item => item.infoId!)
  multiple.value = !selection.length
  single.value = selection.length != 1
  selectName.value = selection.map(item => item.userName!)
}

/** 排序触发事件 */
function handleSortChange(column: any) {
  queryParams.value.orderByColumn = column.prop
  queryParams.value.isAsc = column.order
  getList()
}

/** 删除按钮操作 */
function handleDelete(row?: SysLogininfor) {
  const infoIds = row?.infoId || ids.value
  return proxy.$modal.confirm('是否确认删除访问编号为"' + infoIds + '"的数据项?').then(function () {
    return delLogininfor(infoIds)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("删除成功")
  }).catch(() => {
  })
}

/** 清空按钮操作 */
function handleClean() {
  return proxy.$modal.confirm("是否确认清空所有登录日志数据项?").then(function () {
    return cleanLogininfor()
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("清空成功")
  }).catch(() => {
  })
}

/** 解锁按钮操作 */
function handleUnlock() {
  const username = selectName.value
  return proxy.$modal.confirm('是否确认解锁用户"' + username + '"数据项?').then(function () {
    return unlockLogininfor(username)
  }).then(() => {
    proxy.$modal.msgSuccess("用户" + username + "解锁成功")
  }).catch(() => {
  })
}

/** 导出按钮操作 */
function handleExport() {
  return proxy.download("monitor/logininfor/export", {
    ...queryParams.value,
  }, `logininfor_${new Date().getTime()}.xlsx`)
}

getList()
</script>
