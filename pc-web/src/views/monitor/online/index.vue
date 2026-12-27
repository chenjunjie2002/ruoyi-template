<template>
  <div class="app-container">
    <table-filters :loading="loading" ref="queryRef" resource="online" :model="queryParams"
                   @search="handleQuery" @reset="resetQuery"/>
    <virtual-table :reset-filters="queryRef?.resetApplied" :row-actions="rowActions" :failure="failure" :keywords="keywords" @retry="getList"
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

    <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize"
                @pagination="getList"/>
  </div>
</template>

<script setup lang="ts" name="Online">
import type {PageRes, R, TableColumn, RowActions, FilterControls} from '@/types'
import type {Ref, TemplateRef} from 'vue'
import modal from '@/plugins/modal'
import {DEFAULT_PAGINATION, FIRST_PAGE} from '@shared/constants/pagination'
import {parseTime, useTableQuery} from '@/utils/ruoyi'
import {checkPermi} from '@/utils/permission'
import {forceLogout, list as initData} from "@/api/monitor/online"
import type {OnlineQueryParams, SysUserOnline} from '@/types/api/monitor/online'

const inspection: Ref<SysUserOnline | undefined> = ref<SysUserOnline>()
function rowActions(row: SysUserOnline): RowActions {
  return {
    detail: checkPermi(['monitor:online:query']) && ((): void => { inspection.value = row }),
    logout: checkPermi(['monitor:online:forceLogout']) && ((): Promise<void> => handleForceLogout(row))
  }
}

const tableColumns: TableColumn[] = [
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

const queryRef: TemplateRef<FilterControls> = useTemplateRef<FilterControls>('queryRef')

const onlineList: Ref<SysUserOnline[]> = ref<SysUserOnline[]>([])
const {loading, failure, keywords, loadTable}: ReturnType<typeof useTableQuery> = useTableQuery()
const total: Ref<number> = ref<number>(0)

const queryParams: Ref<OnlineQueryParams> = ref<OnlineQueryParams>({
  ...DEFAULT_PAGINATION,
  ipaddr: undefined,
  userName: undefined
})

/** 查询在线用户列表 */
function getList(): Promise<void> {
  return loadTable<PageRes<SysUserOnline>>(queryParams.value, (): Promise<PageRes<SysUserOnline>> => initData(queryParams.value), (response: PageRes<SysUserOnline>): void => {
    onlineList.value = response.data
    total.value = response.total
  }, (): void => {
    onlineList.value = []
    total.value = 0
  })
}

/** 搜索按钮操作 */
function handleQuery(): void {
  queryParams.value.pageNum = FIRST_PAGE
  getList()
}

/** 重置按钮操作 */
function resetQuery(): void {
  queryRef.value?.resetFields()
  handleQuery()
}

/** 强退按钮操作 */
function handleForceLogout(row: SysUserOnline): Promise<void> {
  return modal.confirm('是否确认强退名称为"' + row.userName + '"的用户?', '强退').then(function (): Promise<R<void>> {
    return forceLogout(row.tokenId!)
  }).then((): void => {
    getList()
    modal.msgSuccess("强退成功")
  }).catch((): void => {
  })
}

getList()
</script>
