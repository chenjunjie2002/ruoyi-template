<template>
  <div class="app-container">
    <table-filters :loading="loading" ref="queryRef" resource="online" :model="queryParams"
                   @search="handleQuery" @reset="resetQuery"/>
    <virtual-table :reset-filters="queryRef?.resetApplied" :row-actions="rowActions" :failure="failure"
                   :keywords="keywords" @retry="getList"
                   table-id="monitor-online" v-loading="loading" :data="onlineList"
                   row-key="tokenId" :columns="tableColumns">
      <template #index="{ index }">
        <span>{{ (queryParams.pageNum - 1) * queryParams.pageSize + index + 1 }}</span>
      </template>
      <template #loginTime="{ row }">
        <span>{{ parseTime(row.loginTime) }}</span>
      </template>
    </virtual-table>

    <edit-dialog v-if="inspection" :model-value="true" title="在线用户详情" detail="online"
                 :record="inspection" @cancel="inspection = undefined"/>

    <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum"
                v-model:limit="queryParams.pageSize"
                @pagination="getList"/>
  </div>
</template>

<script setup lang="ts" name="Online">
import modal from '@/plugins/modal'
import {useTableQuery} from '@/utils/ruoyi'
import {checkPermi} from '@/utils/permission'
import {forceLogout, list as initData} from "@/api/monitor/online"
import type {OnlineQueryParams, SysUserOnline} from '@/types/api/monitor/online'

const inspection = ref<SysUserOnline>()

function rowActions(row: SysUserOnline) {
  return {
    detail: checkPermi(['monitor:online:query']) && (() => {
      inspection.value = row
    }),
    logout: checkPermi(['monitor:online:forceLogout']) && (() => handleForceLogout(row))
  }
}

const tableColumns = [
  {key: 'index', title: '序号', weight: 0.62},
  {key: 'tokenId', title: '会话编号', weight: 1.35},
  {key: 'userName', icon: 'online', title: '登录名称'},
  {key: 'deptName', title: '所属部门', weight: 1.12},
  {key: 'ipaddr', title: '主机', weight: 1.25},
  {key: 'loginLocation', title: '登录地点', weight: 1.22},
  {key: 'os', title: '操作系统'},
  {key: 'browser', title: '浏览器'},
  {key: 'loginTime', title: '登录时间', weight: 1.65},
  {key: 'actions', title: '操作', weight: 0.85}
]

const queryRef = useTemplateRef('queryRef')

const onlineList = ref<SysUserOnline[]>([])
const {loading, failure, keywords, loadTable} = useTableQuery()
const total = ref<number>(0)

const queryParams = ref<OnlineQueryParams>({
  pageNum: 1,
  pageSize: 10,
  ipaddr: undefined,
  userName: undefined
})

/** 查询在线用户列表 */
function getList() {
  return loadTable(queryParams.value, () => initData(queryParams.value), response => {
    onlineList.value = response.data
    total.value = response.total
  }, () => {
    onlineList.value = []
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
  handleQuery()
}

/** 强退按钮操作 */
function handleForceLogout(row: SysUserOnline) {
  return modal.confirm('是否确认强退名称为"' + row.userName + '"的用户?', '强退').then(function () {
    return forceLogout(row.tokenId!)
  }).then(() => {
    getList()
    modal.msgSuccess("强退成功")
  }).catch(() => {
  })
}

getList()
</script>
