<template>
  <el-dialog v-model="visible" :title="`「${noticeTitle}」已读用户`" append-to-body @close="handleClose">
    <table-filters :loading="loading" ref="queryRef" resource="read" :model="queryParams"
                   @search="handleQuery" @reset="resetQuery">
      <span class="read-stat">共 <strong>{{ total }}</strong> 人已读</span>
    </table-filters>
    <virtual-table :reset-filters="queryRef?.resetApplied" :failure="failure" :keywords="keywords" @retry="getList"
                   table-id="system-notice-ReadUsers" v-loading="loading" :data="userList" row-key="userId" :columns="tableColumns">
      <template #readTime="{ row }">
        <span>{{ parseTime(row.readTime) }}</span>
      </template>
    </virtual-table>
    <pagination
        v-show="total > 0"
        :total="total"
        v-model:page="queryParams.pageNum"
        v-model:limit="queryParams.pageSize"
        @pagination="getList"
        style="padding: 6px 0px;"
    />
    <template #footer><async-button kind="close" @click="visible = false"/></template>
  </el-dialog>
</template>

<script setup lang="ts" name="ReadUsers">
import type {PageRes, TableColumn, FilterControls} from '@/types'
import type {Ref, TemplateRef} from 'vue'
import {DEFAULT_PAGINATION, FIRST_PAGE} from '@shared/constants/pagination'
import {parseTime, useTableQuery} from '@/utils/ruoyi'
import {listNoticeReadUsers} from "@/api/system/notice"
import type {NoticeReadUser, NoticeReadUserQueryParams, SysNotice} from "@/types/api/system/notice"

const tableColumns: TableColumn[] = [
  {key: 'index', title: '序号', weight: 0.62},
  {key: 'userName', icon: 'user', title: '登录名称'},
  {key: 'nickName', title: '用户名称'},
  {key: 'deptName', title: '所属部门', weight: 1.12},
  {key: 'phonenumber', title: '手机号码', weight: 1.24},
  {key: 'readTime', title: '阅读时间', weight: 1.65}
]

const queryRef: TemplateRef<FilterControls> = useTemplateRef<FilterControls>('queryRef')

const visible: Ref<boolean> = ref<boolean>(false)
const {loading, failure, keywords, loadTable}: ReturnType<typeof useTableQuery> = useTableQuery()
const noticeTitle: Ref<string> = ref<string>("")
const total: Ref<number> = ref<number>(0)
const userList: Ref<NoticeReadUser[]> = ref<NoticeReadUser[]>([])

const queryParams: NoticeReadUserQueryParams = reactive<NoticeReadUserQueryParams>({
  ...DEFAULT_PAGINATION,
  noticeId: undefined,
  keyword: undefined
})

function open(row: SysNotice): void {
  queryParams.noticeId = row.noticeId
  noticeTitle.value = row.noticeTitle ?? ""
  queryRef.value?.resetFields()
  queryParams.pageNum = FIRST_PAGE
  visible.value = true
  getList()
}

function getList(): Promise<void> {
  return loadTable<PageRes<NoticeReadUser>>(queryParams, (): Promise<PageRes<NoticeReadUser>> => listNoticeReadUsers(queryParams), (res: PageRes<NoticeReadUser>): void => {
    userList.value = res.data
    total.value = res.total
  }, (): void => {
    userList.value = []
    total.value = 0
  })
}

function handleQuery(): void {
  queryParams.pageNum = FIRST_PAGE
  getList()
}

function resetQuery(): void {
  queryRef.value?.resetFields()
  handleQuery()
}

function handleClose(): void {
  userList.value = []
  total.value = 0
  queryRef.value?.resetFields()
}

defineExpose({
  open
})
</script>

<style scoped>
.read-stat {
  font-size: 13px;
  color: var(--admin-muted);
  line-height: 28px;
}

.read-stat strong {
  color: var(--mac-blue);
  font-size: 15px;
  margin: 0 2px;
}
</style>
