<template>
  <div class="app-container auth-role">
    <h4 class="form-header"><el-icon aria-hidden="true"><User/></el-icon>基本信息</h4>
    <el-form :model="form" label-width="80px">
      <el-row :gutter="16">
        <el-col :xs="24" :sm="12">
          <field-item label="用户昵称" prop="nickName">
            <el-input v-model="form.nickName" disabled/>
          </field-item>
        </el-col>
        <el-col :xs="24" :sm="12">
          <field-item label="登录账号" prop="userName">
            <el-input v-model="form.userName" disabled/>
          </field-item>
        </el-col>
      </el-row>
    </el-form>

    <h4 class="form-header"><el-icon aria-hidden="true"><UserFilled/></el-icon>角色信息</h4>
    <virtual-table table-id="system-user-authRole" v-loading="loading || saving" :failure="failure" @retry="getList" :data="pageRoles"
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
      <async-button kind="back" @click="close()" :disabled="saving">返回</async-button>
      <async-button kind="confirm" v-model:busy="saving" :disabled="loading || !!failure" :action="submitForm">提交</async-button>
    </el-row>
  </div>
</template>

<script setup lang="ts" name="AuthRole">
import type {RouteLocationNormalizedLoaded} from 'vue-router'
import type {UserAuthRoleResult, R, TableColumn} from '@/types'
import type {Ref, ComputedRef} from 'vue'
import tab from '@/plugins/tab'
import {useEventBus} from '@vueuse/core'
import {isVersionConflict} from '@shared/error-code'
import {DEFAULT_PAGINATION} from '@shared/constants/pagination'
import {localPage} from '@shared/utils/pagination'
import {parseTime, useTableQuery} from '@/utils/ruoyi'
import modal, {protectEditor} from '@/plugins/modal'
import {getAuthRole, updateAuthRole} from "@/api/system/user"
import type {SysRole} from '@/types/api/system/role'
import type {SysUser} from '@/types/api/system/user'

/** 可分配角色列表的列定义及行操作布局。 */
const tableColumns: TableColumn[] = [
  {key: 'index', title: '序号', weight: 0.62},
  {key: 'selection', weight: 0.46},
  {key: 'roleId', title: '角色编号'},
  {key: 'roleName', icon: 'peoples', title: '角色名称', weight: 1.2},
  {key: 'roleKey', title: '权限字符', weight: 1.3},
  {key: 'createTime', title: '创建时间', weight: 1.65}
]

const route: RouteLocationNormalizedLoaded = useRoute()
const roleChanges: import('@vueuse/core').UseEventBusReturn<void, void> = useEventBus<void, void>('user-roles-changed')

/** 分配角色时可回显已有授权的角色资料。 */
interface SysRoleWithFlag extends SysRole {
  /** 用户是否已获得该角色 */
  flag: boolean;
}

const {loading, failure, loadTable}: ReturnType<typeof useTableQuery> = useTableQuery()
const saving: Ref<boolean> = ref<boolean>(false)
const total: Ref<number> = ref<number>(0)
const pageNum: Ref<number> = ref<number>(DEFAULT_PAGINATION.pageNum)
const pageSize: Ref<number> = ref<number>(DEFAULT_PAGINATION.pageSize)
const selectedRoles: Ref<SysRole[]> = ref<SysRole[]>([])
const roleIds: ComputedRef<string[]> = computed<string[]>((): string[] => selectedRoles.value.map((row: SysRole): string => row.roleId!))
const roles: Ref<SysRoleWithFlag[]> = ref<SysRoleWithFlag[]>([])
const pageRoles: ComputedRef<SysRole[]> = computed<SysRole[]>((): SysRole[] => localPage<SysRole>(roles.value, pageNum.value, pageSize.value).data)
const form: Ref<SysUser> = ref<SysUser>({
  nickName: undefined,
  userName: undefined,
  userId: undefined
})

// 检查角色状态
/**
 * 仅允许选择已启用的角色。
 *
 * @param row - 候选角色
 * @returns 角色状态为正常时返回 true
 */
function checkSelectable(row: SysRole): boolean {
  return row.status === "0"
}

/** 关闭角色分配页签并返回用户列表。 */
function close(): void {
  const obj: { path: string } = {path: "/system/user"}
  tab.closeOpenPage(obj)
}

/**
 * 将选中角色编号排序后拼接，供比较授权集合是否变动。
 *
 * @returns 与勾选顺序无关的角色编号串
 */
const currentIds: () => string = (): string => [...roleIds.value].sort().join(',')
let original: string = ''
protectEditor((): boolean => currentIds() !== original, (): boolean => saving.value && currentIds() !== original, (): void => {
  selectedRoles.value = roles.value.filter((row: SysRoleWithFlag): boolean => row.flag)
})

/**
 * 使用用户原版本号提交完整角色集合，阻止加载失败时提交空授权。
 *
 * @returns 用户角色授权保存任务
 */
async function submitForm(): Promise<void> {
  if (!form.value.userId || loading.value || failure.value) return
  try {
    await updateAuthRole({userId: form.value.userId, roleIds: roleIds.value, version: form.value.version!})
  } catch (error: unknown) {
    if (!isVersionConflict(error)) throw error
    roleChanges.emit()
    return getList()
  }
  roleChanges.emit()
  original = currentIds()
  modal.msgSuccess("授权成功")
  close()
}

/**
 * 按路由中的用户编号加载用户资料和角色选项并恢复已有授权。
 *
 * @returns 用户及可选角色加载任务
 */
function getList(): Promise<void> {
  const userId: string = String(route.params.userId)
  return loadTable<R<UserAuthRoleResult>>({}, (): Promise<R<UserAuthRoleResult>> => getAuthRole(userId), ({data}: R<UserAuthRoleResult>): void => {
    form.value = data.user
    roles.value = data.roles
    total.value = roles.value.length
    selectedRoles.value = roles.value.filter((row: SysRoleWithFlag): boolean => row.flag)
    original = currentIds()
  }, (): void => {
    total.value = 0
    roles.value = []
    selectedRoles.value = []
    original = ''
  })
}
getList()
</script>

<style scoped lang="scss">
.auth-role > .el-form {
  padding: var(--admin-space-4);
  margin-bottom: var(--admin-gap);
  background: var(--glass-sheen), var(--glass-panel);
  border: 1px solid var(--glass-edge);
  border-radius: var(--admin-panel-radius);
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
