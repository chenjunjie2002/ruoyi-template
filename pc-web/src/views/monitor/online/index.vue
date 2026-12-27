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
/**
 * 按当前权限和记录状态生成在线用户行操作。
 *
 * @param row - 当前在线用户记录
 * @returns 可用的操作及对应的处理函数
 */
function rowActions(row: SysUserOnline): RowActions {
  return {
    detail: checkPermi(['monitor:online:query']) && ((): void => { inspection.value = row }),
    logout: checkPermi(['monitor:online:forceLogout']) && ((): Promise<void> => handleForceLogout(row))
  }
}

/** 在线用户列表的列定义及行操作布局。 */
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

/**
 * 按当前筛选和分页条件查询在线用户，同步列表和总数。
 *
 * @returns 本次在线用户列表加载任务
 */
function getList(): Promise<void> {
  return loadTable<PageRes<SysUserOnline>>(queryParams.value, (): Promise<PageRes<SysUserOnline>> => initData(queryParams.value), (response: PageRes<SysUserOnline>): void => {
    onlineList.value = response.data
    total.value = response.total
  }, (): void => {
    onlineList.value = []
    total.value = 0
  })
}

/** 将在线用户查询切回第一页并应用当前筛选条件。 */
function handleQuery(): void {
  queryParams.value.pageNum = FIRST_PAGE
  getList()
}

/** 重置在线用户筛选表单并从第一页重新查询。 */
function resetQuery(): void {
  queryRef.value?.resetFields()
  handleQuery()
}

/**
 * 确认后按会话编号强制退出选中会话并刷新在线列表。
 *
 * @param row - 待强制退出的在线会话
 * @returns 强制退出确认及请求任务
 */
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
