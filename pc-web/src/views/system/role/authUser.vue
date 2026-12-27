<template>
  <div class="app-container">
    <table-filters :loading="loading" ref="queryRef" v-show="showSearch" resource="user" :model="queryParams" :dicts="{sys_normal_disable, sys_user_sex}"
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

    <virtual-table :reset-filters="queryRef?.resetApplied" :row-actions="rowActions" :failure="failure" :keywords="keywords" @retry="getList"
                   table-id="system-role-authUser" ref="grid" external-tools v-loading="loading" :data="userList" row-key="userId" :columns="tableColumns"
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
import type {RouteLocationNormalizedLoaded} from 'vue-router'
import type {PageRes, R, TableColumn, RowActions, FilterControls} from '@/types'
import type {Ref, ComputedRef, TemplateRef} from 'vue'
import type {DictOption} from '@/store/modules/dict'
import modal from '@/plugins/modal'
import {useEventBus} from '@vueuse/core'
import {isVersionConflict} from '@shared/error-code'
import tab from '@/plugins/tab'
import {DEFAULT_PAGINATION, FIRST_PAGE} from '@shared/constants/pagination'
import {parseTime, useTableQuery} from '@/utils/ruoyi'
import {checkPermi} from '@/utils/permission'
import type {TableColumnMenu} from '@/types/api/common'
import selectUser from "./selectUser.vue"
import {allocatedUserList, authUserCancel, authUserCancelAll} from "@/api/system/role"
import type {AuthUserQueryParams, SysUser} from '@/types/api/system/user'

const roleChanges: import('@vueuse/core').UseEventBusReturn<void, void> = useEventBus<void, void>('user-roles-changed')
/** 当前账号是否有权维护角色的用户分配。 */
const canAssign: boolean = checkPermi(['system:role:edit'])

/**
 * 按当前权限和记录状态生成已授权用户行操作。
 *
 * @param row - 当前已授权用户记录
 * @returns 可用的操作及对应的处理函数
 */
function rowActions(row: SysUser): RowActions {
  return {
    revoke: canAssign && ((): Promise<void | undefined> => cancelAuthUser(row))
  }
}

const grid: Ref<{columnMenu: TableColumnMenu} | undefined> = ref<{columnMenu: TableColumnMenu}>()
/** 已授权用户列表的列定义及行操作布局。 */
const tableColumns: TableColumn[] = [
  ...(canAssign ? [{key: 'selection', weight: 0.46}] : []),
  {key: 'userName', icon: 'user', title: '用户名称', align: 'left'},
  {key: 'nickName', title: '用户昵称', align: 'left'},
  {key: 'email', title: '邮箱', weight: 1.7, align: 'left'},
  {key: 'phonenumber', title: '手机', weight: 1.24, align: 'left'},
  {key: 'status', title: '状态', weight: 0.78},
  {key: 'createTime', title: '创建时间', weight: 1.65},
  {key: 'actions', title: '操作', weight: 1.6}
]

const route: RouteLocationNormalizedLoaded = useRoute()
const queryRef: TemplateRef<FilterControls> = useTemplateRef<FilterControls>('queryRef')
const selectRef: TemplateRef<InstanceType<typeof selectUser>> = useTemplateRef<InstanceType<typeof selectUser>>('selectRef')
const {sys_normal_disable, sys_user_sex}: Record<"sys_normal_disable" | "sys_user_sex", ComputedRef<DictOption[]>> = useDict("sys_normal_disable", "sys_user_sex")

const userList: Ref<SysUser[]> = ref<SysUser[]>([])
const {loading, failure, keywords, loadTable}: ReturnType<typeof useTableQuery> = useTableQuery()
const showSearch: Ref<boolean> = ref<boolean>(true)
const multiple: Ref<boolean> = ref<boolean>(true)
const total: Ref<number> = ref<number>(0)
const userIds: Ref<string[]> = ref<string[]>([])

const queryParams: AuthUserQueryParams & {roleId: string} = reactive<AuthUserQueryParams & {roleId: string}>({
  ...DEFAULT_PAGINATION,
  roleId: String(route.params.roleId),
  userName: undefined,
  phonenumber: undefined,
})

/**
 * 按当前筛选和分页条件查询已授权用户，同步列表和总数。
 *
 * @returns 本次已授权用户列表加载任务
 */
function getList(): Promise<void> {
  return loadTable<PageRes<SysUser>>(queryParams, (): Promise<PageRes<SysUser>> => allocatedUserList(queryParams), (response: PageRes<SysUser>): void => {
    userList.value = response.data
    total.value = response.total
  }, (): void => {
    userList.value = []
    total.value = 0
  })
}

/** 关闭角色用户分配页签并返回角色列表。 */
function handleClose(): void {
  const obj: { path: string } = {path: "/system/role"}
  tab.closeOpenPage(obj)
}

/** 将已授权用户查询切回第一页并应用当前筛选条件。 */
function handleQuery(): void {
  queryParams.pageNum = FIRST_PAGE
  getList()
}

/** 重置已授权用户筛选表单并从第一页重新查询。 */
function resetQuery(): void {
  queryRef.value?.resetFields()
  handleQuery()
}

/**
 * 收集勾选的已授权用户编号并更新批量操作按钮状态。
 *
 * @param selection - 表格当前选中的已授权用户记录
 */
function handleSelectionChange(selection: SysUser[]): void {
  userIds.value = selection.map((item: SysUser): string => item.userId!)
  multiple.value = !selection.length
}

/** 打开待授权用户选择弹窗。 */
function openSelectUser(): void {
  selectRef.value?.show()
}

/** 通知角色授权已变化并从第一页重新查询已授权用户。 */
function handleGranted(): void {
  roleChanges.emit()
  handleQuery()
}

/**
 * 通知角色授权已撤销并刷新当前页的已授权用户。
 *
 * @returns 授权用户列表刷新任务
 */
function handleRevoked(): Promise<void> {
  roleChanges.emit()
  modal.msgSuccess("取消授权成功")
  return getList()
}

/**
 * 取消授权遇到版本冲突时重新获取已授权用户。
 *
 * @param error - 取消授权请求抛出的错误
 * @returns 版本冲突时的刷新任务，其他错误返回 undefined
 */
function handleRevokeError(error: unknown): Promise<void> | undefined {
  if (isVersionConflict(error)) return getList()
}

/**
 * 确认后移除单个用户的当前角色，遇到版本冲突时重新加载授权列表。
 *
 * @param row - 待取消授权的用户
 * @returns 取消授权确认及列表刷新任务
 */
function cancelAuthUser(row: SysUser): Promise<void | undefined> {
  return modal.confirm('确认要取消该用户"' + row.userName + '"角色吗？').then(function (): Promise<R<void>> {
    return authUserCancel({userId: row.userId!, roleId: queryParams.roleId})
  }).then(handleRevoked).catch(handleRevokeError)
}

/**
 * 确认后批量移除选中用户的当前角色，保留用户其他授权。
 *
 * @returns 批量取消授权及列表刷新任务
 */
function cancelAuthUserAll(): Promise<void | undefined> {
  const roleId: string = queryParams.roleId
  const uIds: string[] = userIds.value
  return modal.confirm("是否取消选中用户授权数据项?").then(function (): Promise<R<void>> {
    return authUserCancelAll({roleId: roleId, userIds: uIds})
  }).then(handleRevoked).catch(handleRevokeError)
}

getList()
</script>
