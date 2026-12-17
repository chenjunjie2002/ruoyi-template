<template>
  <div class="app-container">
    <table-filters :loading="loading" ref="queryRef" v-show="showSearch" resource="jobLog" :model="queryParams" :dicts="{sys_job_group, sys_common_status}"
                   @search="handleQuery" @reset="resetQuery"/>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <async-button
            type="danger"
            plain
            icon="Delete"
            :disabled="multiple"
            :action="handleDelete"
            v-hasPermi="['monitor:job:remove']"
        >删除
        </async-button>
      </el-col>
      <el-col :span="1.5">
        <async-button
            type="danger"
            plain
            icon="Delete"
            :action="handleClean"
            v-hasPermi="['monitor:job:remove']"
        >清空
        </async-button>
      </el-col>
      <el-col :span="1.5">
        <async-button
            type="warning"
            plain
            icon="Download"
            :action="handleExport"
            v-hasPermi="['monitor:job:export']"
        >导出
        </async-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
            type="warning"
            plain
            icon="Close"
            @click="handleClose"
        >关闭
        </el-button>
      </el-col>
      <right-toolbar :columns="grid?.columnMenu" v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <virtual-table :failure="failure" :keywords="keywords" @retry="getList"
                   table-id="monitor-job-log" ref="grid" external-tools v-loading="loading" :data="jobLogList" row-key="jobLogId" :columns="tableColumns"
                   @update:selection="handleSelectionChange">
      <template #jobGroup="{ row }">
        <dict-tag :options="sys_job_group" :value="row.jobGroup"/>
      </template>
      <template #status="{ row }">
        <dict-tag :options="sys_common_status" :value="row.status"/>
      </template>
      <template #createTime="{ row }">
        <span>{{ parseTime(row.createTime) }}</span>
      </template>
      <template #actions="{ row }">
        <el-button aria-label="详细" title="详细" link type="primary" icon="View" @click="handleView(row)" v-hasPermi="['monitor:job:query']">
          详细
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

    <!-- 调度日志详细 -->
    <job-detail v-model:visible="open" :row="form" type="log"/>
  </div>
</template>

<script setup lang="ts" name="JobLog">
import {useTableQuery} from '@/utils/ruoyi'
import type {TableColumnMenu} from '@/types/api/common'
import JobDetail from './detail.vue'
import {getJob} from "@/api/monitor/job"
import {cleanJobLog, delJobLog, listJobLog} from "@/api/monitor/jobLog"
import type {JobLogQueryParams, SysJobLog} from '@/types/api/monitor/jobLog'

const grid = ref<{columnMenu: TableColumnMenu}>()
const tableColumns = [
  {key: 'selection', weight: 0.46},
  {key: 'jobLogId', title: '日志编号'},
  {key: 'jobName', icon: 'job', title: '任务名称', weight: 1.4},
  {key: 'jobGroup', title: '任务组名'},
  {key: 'invokeTarget', title: '调用目标字符串', weight: 1.4},
  {key: 'jobMessage', title: '日志信息', weight: 1.4},
  {key: 'status', title: '执行状态', weight: 0.78},
  {key: 'createTime', title: '执行时间', weight: 1.65},
  {key: 'actions', title: '操作', weight: 0.86}
]

const {proxy} = getCurrentInstance()
const {sys_common_status, sys_job_group} = useDict("sys_common_status", "sys_job_group")

const jobLogList = ref<SysJobLog[]>([])
const open = ref<boolean>(false)
const {loading, failure, keywords, loadTable} = useTableQuery()
const showSearch = ref<boolean>(true)
const ids = ref<number[]>([])
const multiple = ref<boolean>(true)
const total = ref<number>(0)
const route = useRoute()

const data = reactive({
  form: {} as SysJobLog,
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    jobName: undefined,
    jobGroup: undefined,
    status: undefined
  } as JobLogQueryParams
})

const {queryParams, form} = toRefs(data)

/** 查询调度日志列表 */
function getList() {
  return loadTable(queryParams.value, () => listJobLog(queryParams.value), response => {
    jobLogList.value = response.rows
    total.value = response.total
  }, () => {
    jobLogList.value = []
    total.value = 0
  })
}

// 返回按钮
function handleClose() {
  const obj = {path: "/monitor/job"}
  proxy.$tab.closeOpenPage(obj)
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  proxy.resetForm("queryRef")
  handleQuery()
}

// 多选框选中数据
function handleSelectionChange(selection: SysJobLog[]) {
  ids.value = selection.map(item => item.jobLogId!)
  multiple.value = !selection.length
}

/** 详细按钮操作 */
function handleView(row: SysJobLog) {
  open.value = true
  form.value = row
}

/** 删除按钮操作 */
function handleDelete() {
  return proxy.$modal.confirm('是否确认删除调度日志编号为"' + ids.value + '"的数据项?').then(function () {
    return delJobLog(ids.value)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("删除成功")
  }).catch(() => {
  })
}

/** 清空按钮操作 */
function handleClean() {
  return proxy.$modal.confirm("是否确认清空所有调度日志数据项?").then(function () {
    return cleanJobLog()
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("清空成功")
  }).catch(() => {
  })
}

/** 导出按钮操作 */
function handleExport() {
  return proxy.download("monitor/jobLog/export", {
    ...queryParams.value,
  }, `job_log_${new Date().getTime()}.xlsx`)
}

(() => {
  const jobId = route.params && Number(route.params.jobId)
  if (jobId !== undefined && jobId != 0) {
    getJob(jobId).then(response => {
      queryParams.value.jobName = response.data!.jobName
      queryParams.value.jobGroup = response.data!.jobGroup
      getList()
    })
  } else {
    getList()
  }
})()
</script>
