<template>
  <div class="app-container">
    <table-filters :loading="loading" ref="queryRef" v-show="showSearch" resource="user" :model="queryParams"
                   :dicts="{sys_normal_disable, sys_user_sex}"
                   @search="handleQuery" @reset="resetQuery"/>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5" v-if="canAssign">
        <async-button kind="add" @click="openSelectUser">添加用户</async-button>
      </el-col>
      <el-col :span="1.5">
        <async-button kind="close" @click="handleClose"/>
      </el-col>
      <el-col :span="1.5" v-if="canAssign">
        <async-button kind="revoke" :disabled="multiple" :action="cancelAuthUserAll">批量取消授权</async-button>
      </el-col>
      <right-toolbar :columns="grid?.columnMenu" v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <virtual-table :reset-filters="queryRef?.resetApplied" :row-actions="rowActions" :failure="failure"
                   :keywords="keywords" @retry="getList"
                   table-id="system-role-authUser" ref="grid" external-tools v-loading="loading" :data="userList"
                   row-key="userId" :columns="tableColumns"
                   @update:selection="handleSelectionChange">
      <template #status="{ row }">
        <dict-tag :options="sys_normal_disable" :value="row.status"/>
      </template>
      <template #createTime="{ row }">
        <span>{{ parseTime(row.createTime) }}</span>
      </template>
    </virtual-table>

    <pagination
        v-show="total > 0"
        :total="total"
        v-model:page="queryParams.pageNum"
        v-model:limit="queryParams.pageSize"
        @pagination="getList"
    />
    <select-user ref="selectRef" :roleId="queryParams.roleId" @ok="handleGranted"/>
  </div>
</template>

<script setup lang="ts" name="AuthUser">
import modal from '@/plugins/modal'
import {useEventBus} from '@vueuse/core'
import {isVersionConflict} from '@shared/error-code'
import tab from '@/plugins/tab'
import {useTableQuery} from '@/utils/ruoyi'
import {checkPermi} from '@/utils/permission'
import type {TableColumnMenu} from '@/types/api/common'
import selectUser from "./selectUser.vue"
import {allocatedUserList, authUserCancel, authUserCancelAll} from "@/api/system/role"
import type {AuthUserQueryParams, SysUser} from '@/types/api/system/user'

const roleChanges = useEventBus('user-roles-changed')
const canAssign = checkPermi(['system:role:edit'])

function rowActions(row: SysUser) {
  return {
    revoke: canAssign && (() => cancelAuthUser(row))
  }
}

const grid = ref<{ columnMenu: TableColumnMenu }>()
const tableColumns = [
  ...(canAssign ? [{key: 'selection', weight: 0.46}] : []),
  {key: 'userName', icon: 'user', title: '用户名称', align: 'left'},
  {key: 'nickName', title: '用户昵称', align: 'left'},
  {key: 'email', title: '邮箱', weight: 1.7, align: 'left'},
  {key: 'phonenumber', title: '手机', weight: 1.24, align: 'left'},
  {key: 'status', title: '状态', weight: 0.78},
  {key: 'createTime', title: '创建时间', weight: 1.65},
  {key: 'actions', title: '操作', weight: 1.6}
]

const route = useRoute()
const queryRef = useTemplateRef('queryRef')
const selectRef = useTemplateRef('selectRef')
const {sys_normal_disable, sys_user_sex} = useDict("sys_normal_disable", "sys_user_sex")

const userList = ref<SysUser[]>([])
const {loading, failure, keywords, loadTable} = useTableQuery()
const showSearch = ref<boolean>(true)
const multiple = ref<boolean>(true)
const total = ref<number>(0)
const userIds = ref<string[]>([])

const queryParams = reactive<AuthUserQueryParams & { roleId: string }>({
  pageNum: 1,
  pageSize: 10,
  roleId: String(route.params.roleId),
  userName: undefined,
  phonenumber: undefined,
})

/** 查询授权用户列表 */
function getList() {
  return loadTable(queryParams, () => allocatedUserList(queryParams), response => {
    userList.value = response.data
    total.value = response.total
  }, () => {
    userList.value = []
    total.value = 0
  })
}

/** 返回按钮 */
function handleClose() {
  const obj = {path: "/system/role"}
  tab.closeOpenPage(obj)
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.pageNum = 1
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  queryRef.value?.resetFields()
  handleQuery()
}

/** 多选框选中数据 */
function handleSelectionChange(selection: SysUser[]) {
  userIds.value = selection.map(item => item.userId!)
  multiple.value = !selection.length
}

/** 打开授权用户表弹窗 */
function openSelectUser() {
  selectRef.value?.show()
}

function handleGranted() {
  roleChanges.emit()
  handleQuery()
}

function handleRevoked() {
  roleChanges.emit()
  modal.msgSuccess("取消授权成功")
  return getList()
}

function handleRevokeError(error: unknown) {
  if (isVersionConflict(error)) return getList()
}

/** 取消授权按钮操作 */
function cancelAuthUser(row: SysUser) {
  return modal.confirm('确认要取消该用户"' + row.userName + '"角色吗？').then(function () {
    return authUserCancel({userId: row.userId!, roleId: queryParams.roleId})
  }).then(handleRevoked).catch(handleRevokeError)
}

/** 批量取消授权按钮操作 */
function cancelAuthUserAll() {
  const roleId = queryParams.roleId
  const uIds = userIds.value
  return modal.confirm("是否取消选中用户授权数据项?").then(function () {
    return authUserCancelAll({roleId: roleId, userIds: uIds})
  }).then(handleRevoked).catch(handleRevokeError)
}

getList()
</script>
