<template>
  <!-- 授权用户 -->
  <el-dialog title="选择用户" v-model="visible" append-to-body>
    <el-form :model="queryParams" ref="queryRef" :inline="true">
      <el-form-item label="用户名称" prop="userName">
        <el-input
            v-model="queryParams.userName"
            placeholder="请输入用户名称"
            clearable
            @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="手机号码" prop="phonenumber">
        <el-input
            v-model="queryParams.phonenumber"
            placeholder="请输入手机号码"
            clearable
            @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>
    <el-row>
      <virtual-table :data="userList" row-key="userId" :columns="tableColumns"
                     @update:selection="handleSelectionChange" select-on-click>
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
    <template #footer>
      <div class="dialog-footer">
        <el-button type="primary" @click="handleSelectUser">确 定</el-button>
        <el-button @click="visible = false">取 消</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup lang="ts" name="SelectUser">
import {authUserSelectAll, unallocatedUserList} from "@/api/system/role"
import type {SysUser, UserQueryParams} from '@/types/api/system/user'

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
    type: [Number, String]
  }
})

const {proxy} = getCurrentInstance()
const {sys_normal_disable} = useDict("sys_normal_disable")

const userList = ref<SysUser[]>([])
const visible = ref<boolean>(false)
const total = ref<number>(0)
const userIds = ref<number[]>([])

const queryParams = reactive<UserQueryParams>({
  pageNum: 1,
  pageSize: 10,
  roleId: undefined,
  userName: undefined,
  phonenumber: undefined
})

// 显示弹框
function show() {
  queryParams.roleId = props.roleId
  getList()
  visible.value = true
}

// 多选框选中数据
function handleSelectionChange(selection: SysUser[]) {
  userIds.value = selection.map(item => item.userId!)
}

// 查询表数据
function getList() {
  unallocatedUserList(queryParams).then(res => {
    userList.value = res.rows
    total.value = res.total
  })
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.pageNum = 1
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  proxy.resetForm("queryRef")
  handleQuery()
}

const emit = defineEmits(["ok"])

/** 选择授权用户操作 */
function handleSelectUser() {
  const roleId = queryParams.roleId
  const uIds = userIds.value.join(",")
  if (uIds == "") {
    proxy.$modal.msgError("请选择要分配的用户")
    return
  }
  authUserSelectAll({roleId: roleId!, userIds: uIds}).then(res => {
    proxy.$modal.msgSuccess(res.msg)
    visible.value = false
    emit("ok")
  })
}

defineExpose({
  show,
})
</script>
