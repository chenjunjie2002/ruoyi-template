<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryRef" :inline="true">
      <el-form-item label="用户名称" prop="userName">
        <el-input
            v-model="queryParams.userName"
            placeholder="请输入用户名称"
            clearable
            @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="登录地址" prop="ipaddr">
        <el-input
            v-model="queryParams.ipaddr"
            placeholder="请输入登录地址"
            clearable
            @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>
    <virtual-table v-loading="loading" :data="onlineList.slice((pageNum - 1) * pageSize, pageNum * pageSize)"
                   row-key="tokenId" :columns="tableColumns">
      <template #index="{ index }">
        <span>{{ (pageNum - 1) * pageSize + index + 1 }}</span>
      </template>
      <template #loginTime="{ row }">
        <span>{{ parseTime(row.loginTime) }}</span>
      </template>
      <template #actions="{ row }">
        <el-button aria-label="强退" title="强退" link type="danger" icon="Delete" @click="handleForceLogout(row)"
                   v-hasPermi="['monitor:online:forceLogout']">强退
        </el-button>
      </template>
    </virtual-table>

    <pagination v-show="total > 0" :total="total" v-model:page="pageNum" v-model:limit="pageSize"/>
  </div>
</template>

<script setup lang="ts" name="Online">
import {forceLogout, list as initData} from "@/api/monitor/online"
import type {OnlineQueryParams, SysUserOnline} from '@/types/api/monitor/online'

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

const {proxy} = getCurrentInstance()

const onlineList = ref<SysUserOnline[]>([])
const loading = ref<boolean>(true)
const total = ref<number>(0)
const pageNum = ref<number>(1)
const pageSize = ref<number>(10)

const queryParams = ref<OnlineQueryParams>({
  ipaddr: undefined,
  userName: undefined
})

/** 查询登录日志列表 */
function getList() {
  loading.value = true
  initData(queryParams.value).then(response => {
    onlineList.value = response.rows
    total.value = response.total
    loading.value = false
  })
}

/** 搜索按钮操作 */
function handleQuery() {
  pageNum.value = 1
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  proxy.resetForm("queryRef")
  handleQuery()
}

/** 强退按钮操作 */
function handleForceLogout(row: SysUserOnline) {
  proxy.$modal.confirm('是否确认强退名称为"' + row.userName + '"的用户?').then(function () {
    return forceLogout(row.tokenId!)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("删除成功")
  }).catch(() => {
  })
}

getList()
</script>
