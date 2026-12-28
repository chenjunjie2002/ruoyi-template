<template>
  <!-- 授权用户 -->
  <edit-dialog title="选择用户" v-model="visible" :record="userIds" :submit="handleSelectUser" destroy-on-close>
    <table-filters :loading="loading" ref="queryRef" resource="user" :model="queryParams" :dicts="{sys_normal_disable, sys_user_sex}"
                   @search="handleQuery" @reset="resetQuery"/>
    <el-row>
      <virtual-table :reset-filters="queryRef?.resetApplied" :failure="failure" :keywords="keywords" @retry="getList"
                   v-loading="loading" table-id="system-role-selectUser" :data="userList" row-key="userId" :columns="tableColumns"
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
import type {PageRes, R, TableColumn, FilterControls} from '@/types'
import type {Ref, ComputedRef, TemplateRef} from 'vue'
import type {DictOption} from '@/store/modules/dict'
import modal from '@/plugins/modal'
import {DEFAULT_PAGINATION, FIRST_PAGE} from '@shared/constants/pagination'
import {parseTime, useTableQuery} from '@/utils/ruoyi'

const {loading, failure, keywords, loadTable, cancelQuery}: ReturnType<typeof useTableQuery> = useTableQuery()
import {authUserSelectAll, unallocatedUserList} from "@/api/system/role"
import type {SysUser, AuthUserQueryParams} from '@/types/api/system/user'

/** 待授权用户列表的列定义及行操作布局。 */
const tableColumns: TableColumn[] = [
  {key: 'selection', weight: 0.46},
  {key: 'userName', icon: 'user', title: '用户名称', align: 'left'},
  {key: 'nickName', title: '用户昵称', align: 'left'},
  {key: 'email', title: '邮箱', weight: 1.7, align: 'left'},
  {key: 'phonenumber', title: '手机', weight: 1.24, align: 'left'},
  {key: 'status', title: '状态', weight: 0.78},
  {key: 'createTime', title: '创建时间', weight: 1.65}
]

const props: { readonly roleId?: string | undefined } = defineProps({
  roleId: {
    type: String
  }
})

const queryRef: TemplateRef<FilterControls> = useTemplateRef<FilterControls>('queryRef')
const {sys_normal_disable, sys_user_sex}: Record<"sys_normal_disable" | "sys_user_sex", ComputedRef<DictOption[]>> = useDict("sys_normal_disable", "sys_user_sex")

const userList: Ref<SysUser[]> = ref<SysUser[]>([])
const visible: Ref<boolean> = ref<boolean>(false)
const total: Ref<number> = ref<number>(0)
const selected: Ref<SysUser[]> = ref<SysUser[]>([])
const userIds: ComputedRef<string[]> = computed<string[]>((): string[] => selected.value.map((item: SysUser): string => item.userId!))

const queryParams: AuthUserQueryParams = reactive<AuthUserQueryParams>({
  ...DEFAULT_PAGINATION,
  roleId: undefined,
  userName: undefined,
  phonenumber: undefined
})

watch(visible, (shown: boolean): void => {
  if (shown) return
  cancelQuery()
  userList.value = []
  total.value = 0
  selected.value = []
})

/** 清除上次选择并按目标角色加载尚未授权的用户。 */
function show(): void {
  selected.value = []
  queryParams.roleId = props.roleId
  getList()
  visible.value = true
}

// 查询表数据
/**
 * 按当前筛选和分页条件查询待授权用户，同步列表和总数。
 *
 * @returns 本次待授权用户列表加载任务
 */
function getList(): Promise<void> {
  return loadTable<PageRes<SysUser>>(queryParams, (): Promise<PageRes<SysUser>> => unallocatedUserList(queryParams), (res: PageRes<SysUser>): void => {
    userList.value = res.data
    total.value = res.total
  }, (): void => {
    userList.value = []
    total.value = 0
  })
}

/** 将待授权用户查询切回第一页并应用当前筛选条件。 */
function handleQuery(): void {
  queryParams.pageNum = FIRST_PAGE
  getList()
}

/** 重置待授权用户筛选表单并从第一页重新查询。 */
function resetQuery(): void {
  queryRef.value?.resetFields()
  handleQuery()
}

const emit: (event: 'ok') => void = defineEmits(["ok"])

/**
 * 将选中的用户分配给当前角色，成功后通知父页面刷新。
 *
 * @returns 授权请求任务，未选择用户时提示并返回 undefined
 */
function handleSelectUser(): Promise<void> | undefined {
  const roleId: string | undefined = queryParams.roleId
  const uIds: string[] = userIds.value
  if (!uIds.length) {
    modal.msgError("请选择要分配的用户")
    return
  }
  return authUserSelectAll({roleId: roleId!, userIds: uIds}).then((res: R<void>): void => {
    modal.msgSuccess(res.msg)
    visible.value = false
    emit("ok")
  })
}

defineExpose({
  show,
})
</script>
