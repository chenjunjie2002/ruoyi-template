<template>
  <div class="app-container auth-role">
    <h4 class="form-header"><el-icon aria-hidden="true"><User/></el-icon>基本信息</h4>
    <el-form :model="form" label-width="80px">
      <el-row :gutter="16">
        <el-col :xs="24" :sm="12">
          <el-form-item label="用户昵称" prop="nickName">
            <el-input v-model="form.nickName" disabled/>
          </el-form-item>
        </el-col>
        <el-col :xs="24" :sm="12">
          <el-form-item label="登录账号" prop="userName">
            <el-input v-model="form.userName" disabled/>
          </el-form-item>
        </el-col>
      </el-row>
    </el-form>

    <h4 class="form-header"><el-icon aria-hidden="true"><UserFilled/></el-icon>角色信息</h4>
    <virtual-table table-id="system-user-authRole" v-loading="loading" :data="pageRoles"
                   row-key="roleId" :columns="tableColumns" v-model:selection="selectedRoles" reserve-selection
                   :selectable="checkSelectable" select-on-click>
      <template #index="{ index }">
        <span>{{ (pageNum - 1) * pageSize + index + 1 }}</span>
      </template>
      <template #createTime="{ row }">
        <span>{{ parseTime(row.createTime) }}</span>
      </template>
    </virtual-table>

    <pagination v-show="total > 0" :total="total" v-model:page="pageNum" v-model:limit="pageSize"/>

    <el-row class="table-footer" justify="center">
      <el-button type="primary" icon="Check" @click="submitForm()">提交</el-button>
      <el-button icon="ArrowLeft" @click="close()">返回</el-button>
    </el-row>
  </div>
</template>

<script setup lang="ts" name="AuthRole">
import {getAuthRole, updateAuthRole} from "@/api/system/user"
import type {SysRole} from '@/types/api/system/role'
import type {SysUser} from '@/types/api/system/user'

const tableColumns = [
  {key: 'index', title: '序号', weight: 0.62},
  {key: 'selection', weight: 0.46},
  {key: 'roleId', title: '角色编号'},
  {key: 'roleName', icon: 'peoples', title: '角色名称', weight: 1.2},
  {key: 'roleKey', title: '权限字符', weight: 1.3},
  {key: 'createTime', title: '创建时间', weight: 1.65}
]

const route = useRoute()
const {proxy} = getCurrentInstance()

interface SysRoleWithFlag extends SysRole {
  /** 用户是否存在此角色标识 */
  flag: boolean;
}

const loading = ref<boolean>(true)
const total = ref<number>(0)
const pageNum = ref<number>(1)
const pageSize = ref<number>(10)
const selectedRoles = ref<SysRole[]>([])
const roleIds = computed(() => selectedRoles.value.map((row: SysRole) => row.roleId!))
const roles = ref<SysRoleWithFlag[]>([])
const pageRoles = computed(() => roles.value.slice((pageNum.value - 1) * pageSize.value, pageNum.value * pageSize.value))
const form = ref<SysUser>({
  nickName: undefined,
  userName: undefined,
  userId: undefined
})

// 检查角色状态
function checkSelectable(row: SysRole): boolean {
  return row.status === "0"
}

/** 关闭按钮 */
function close() {
  const obj = {path: "/system/user"}
  proxy.$tab.closeOpenPage(obj)
}

/** 提交按钮 */
function submitForm() {
  const userId = form.value.userId
  const rIds = roleIds.value.join(",")
  updateAuthRole({userId: userId!, roleIds: rIds}).then(() => {
    proxy.$modal.msgSuccess("授权成功")
    close()
  })
}

(() => {
  const userId = route.params && Number(route.params.userId)
  if (userId) {
    loading.value = true
    getAuthRole(userId).then(response => {
      form.value = response.user
      roles.value = response.roles
      total.value = roles.value.length
      selectedRoles.value = roles.value.filter((row: SysRoleWithFlag) => row.flag)
      loading.value = false
    })
  }
})()
</script>

<style scoped lang="scss">
.auth-role > .el-form {
  padding: var(--admin-space-4);
  margin-bottom: var(--admin-gap);
  background: var(--glass-sheen), var(--glass-panel);
  border: 1px solid var(--glass-edge);
  border-radius: var(--admin-panel-radius);
  backdrop-filter: var(--glass-panel-filter);
  box-shadow: var(--glass-rim), var(--admin-shadow-lighter);

  .el-row { row-gap: var(--admin-space-3); }
  .el-form-item { margin: 0; }
  :deep(.el-input.is-disabled .el-input__wrapper) {
    background: var(--glass-inset);
    .el-input__inner {
      color: var(--admin-body);
      -webkit-text-fill-color: var(--admin-body);
    }
  }
}
</style>
