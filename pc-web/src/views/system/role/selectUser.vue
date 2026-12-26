<template>
  <!-- 授权用户 -->
  <edit-dialog title="选择用户" v-model="visible" :record="userIds" :submit="handleSelectUser" destroy-on-close>
    <table-filters :loading="loading" ref="queryRef" resource="user" :model="queryParams"
                   :dicts="{sys_normal_disable, sys_user_sex}"
                   @search="handleQuery" @reset="resetQuery"/>
    <el-row>
      <virtual-table :reset-filters="queryRef?.resetApplied" :failure="failure" :keywords="keywords" @retry="getList"
                     v-loading="loading" table-id="system-role-selectUser" :data="userList" row-key="userId"
                     :columns="tableColumns"
                     v-model:selection="selected" reserve-selection select-on-click>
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
    </el-row>
  </edit-dialog>
</template>

<script setup lang="ts" name="SelectUser">
import modal from '@/plugins/modal'
import {useTableQuery} from '@/utils/ruoyi'
import {authUserSelectAll, unallocatedUserList} from "@/api/system/role"
import type {AuthUserQueryParams, SysUser} from '@/types/api/system/user'

const {loading, failure, keywords, loadTable} = useTableQuery()

const tableColumns = [
  {key: 'selection', weight: 0.46},
  {key: 'userName', icon: 'user', title: '用户名称', align: 'left'},
  {key: 'nickName', title: '用户昵称', align: 'left'},
  {key: 'email', title: '邮箱', weight: 1.7, align: 'left'},
  {key: 'phonenumber', title: '手机', weight: 1.24, align: 'left'},
  {key: 'status', title: '状态', weight: 0.78},
  {key: 'createTime', title: '创建时间', weight: 1.65}
]

const props = defineProps({
  roleId: {
    type: String
  }
})

const queryRef = useTemplateRef('queryRef')
const {sys_normal_disable, sys_user_sex} = useDict("sys_normal_disable", "sys_user_sex")

const userList = ref<SysUser[]>([])
const visible = ref<boolean>(false)
const total = ref<number>(0)
const selected = ref<SysUser[]>([])
const userIds = computed(() => selected.value.map((item: SysUser) => item.userId!))

const queryParams = reactive<AuthUserQueryParams>({
  pageNum: 1,
  pageSize: 10,
  roleId: undefined,
  userName: undefined,
  phonenumber: undefined
})

// 显示弹框
function show() {
  selected.value = []
  queryParams.roleId = props.roleId
  getList()
  visible.value = true
}

// 查询表数据
function getList() {
  return loadTable(queryParams, () => unallocatedUserList(queryParams), res => {
    userList.value = res.data
    total.value = res.total
  }, () => {
    userList.value = []
    total.value = 0
  })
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

const emit = defineEmits(["ok"])

/** 选择授权用户操作 */
function handleSelectUser() {
  const roleId = queryParams.roleId
  const uIds = userIds.value
  if (!uIds.length) {
    modal.msgError("请选择要分配的用户")
    return
  }
  return authUserSelectAll({roleId: roleId!, userIds: uIds}).then(res => {
    modal.msgSuccess(res.msg)
    visible.value = false
    emit("ok")
  })
}

defineExpose({
  show,
})
</script>
