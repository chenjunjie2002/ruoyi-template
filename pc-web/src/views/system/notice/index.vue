<template>
  <div class="app-container">
    <table-filters :loading="loading" ref="queryRef" v-show="showSearch" resource="notice" :model="queryParams" :dicts="{sys_notice_type, sys_notice_status}"
                   @search="handleQuery" @reset="resetQuery"/>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5" v-hasPermi="['system:notice:add']">
        <async-button kind="add" @click="handleAdd"/>
      </el-col>
      <el-col :span="1.5" v-hasPermi="['system:notice:query']">
        <async-button kind="changes" @click="router.push('/system/notice-changes/index')"/>
      </el-col>
      <el-col :span="1.5" v-hasPermi="['system:notice:remove']">
        <async-button kind="batchRemove" :disabled="multiple" :action="(): Promise<void> => handleDelete([...ids])"/>
      </el-col>
      <right-toolbar :columns="grid?.columnMenu" v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <virtual-table :reset-filters="queryRef?.resetApplied" :row-actions="rowActions" :failure="failure" :keywords="keywords" @retry="getList"
                   table-id="system-notice" ref="grid" external-tools v-loading="loading" :data="noticeList" row-key="noticeId" :columns="tableColumns"
                   @update:selection="handleSelectionChange">
      <template #noticeTitle="{ row }">
        <el-button v-if="canQuery" link type="primary" @click="handleViewData(row)"><match-text :text="row.noticeTitle" :keyword="keywords.noticeTitle"/></el-button>
        <match-text v-else :text="row.noticeTitle" :keyword="keywords.noticeTitle"/>
      </template>
      <template #noticeType="{ row }">
        <dict-tag :options="sys_notice_type" :value="row.noticeType"/>
      </template>
      <template #status="{ row }">
        <dict-tag :options="sys_notice_status" :value="row.status"/>
      </template>
      <template #createTime="{ row }">
        <span>{{ parseTime(row.createTime, '{y}-{m}-{d}') }}</span>
      </template>
    </virtual-table>

    <pagination
        v-show="total > 0"
        :total="total"
        v-model:page="queryParams.pageNum"
        v-model:limit="queryParams.pageSize"
        @pagination="getList"
    />

    <!-- 添加或修改公告对话框 -->
    <edit-dialog :title="title" v-model="open" :record="form" :submit="submitForm" :busy="uploading" @cancel="cancel">
      <el-form ref="noticeRef" :model="form" :rules="rules" label-width="80px">
        <el-row :gutter="16">
          <el-col :xs="24" :sm="12">
            <field-item label="公告标题" prop="noticeTitle">
              <el-input v-model="form.noticeTitle" placeholder="请输入公告标题"/>
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <field-item label="公告类型" prop="noticeType">
              <el-radio-group v-if="sys_notice_type.length <= 2" v-model="form.noticeType">
                <el-radio
                    v-for="dict in sys_notice_type" :class="statusTone(dict.label)"
                    :key="dict.value"
                    :value="dict.value!">{{ dict.label }}
                </el-radio>
              </el-radio-group>
              <el-select v-else v-model="form.noticeType" placeholder="请选择">
                <el-option
                    v-for="dict in sys_notice_type"
                    :key="dict.value"
                    :label="dict.label"
                    :value="dict.value!"
                ></el-option>
              </el-select>
            </field-item>
          </el-col>
          <el-col :span="24">
            <field-item label="状态">
              <el-radio-group v-model="form.status">
                <el-radio
                    v-for="dict in sys_notice_status" :class="statusTone(dict.label)"
                    :key="dict.value"
                    :value="dict.value!"
                >{{ dict.label }}
                </el-radio>
              </el-radio-group>
            </field-item>
          </el-col>
          <el-col :span="24">
            <field-item label="内容">
              <editor v-if="open" v-model="form.noticeContent" :min-height="192" @uploading="uploading = $event"/>
            </field-item>
          </el-col>
        </el-row>
      </el-form>
    </edit-dialog>
    <notice-detail-view ref="noticeViewRef"/>
    <read-users-dialog ref="readUsersRef"/>
  </div>
</template>

<script setup lang="ts" name="Notice">
import type {Router, NavigationFailure} from 'vue-router'
import type {FormRules, FormInstance} from 'element-plus'
import type {PageRes, R, TableColumn, RowActions, FilterControls} from '@/types'
import type {Ref, ComputedRef, ToRefs, TemplateRef} from 'vue'
import type {DictOption} from '@/store/modules/dict'
import {statusTone} from '@shared/button-actions'
import {useEventBus} from '@vueuse/core'
import {DEFAULT_PAGINATION, FIRST_PAGE} from '@shared/constants/pagination'
import {parseTime, useTableQuery} from '@/utils/ruoyi'
import {checkPermi} from '@/utils/permission'
import modal, {validForm} from '@/plugins/modal'
import type {TableColumnMenu} from '@/types/api/common'
import NoticeDetailView from "@/layout/components/HeaderNotice/DetailView.vue"
import ReadUsersDialog from "./ReadUsers.vue"
import {addNotice, delNotice, getNotice, listNotice, updateNotice} from "@/api/system/notice"
import type {NoticeQueryParams, SysNotice} from '@/types/api/system/notice'

const router: Router = useRouter()
const canQuery: ComputedRef<boolean> = computed<boolean>((): boolean => checkPermi(['system:notice:query']))
const noticeChanges: import('@vueuse/core').UseEventBusReturn<void, void> = useEventBus<void, void>('notice-list-changed')

function rowActions(row: SysNotice): RowActions {
  return {
    detail: canQuery.value && ((): void => handleViewData(row)),
    edit: checkPermi(['system:notice:edit']) && ((): Promise<void> => handleUpdate(row)),
    readers: checkPermi(['system:notice:list']) && ((): void => handleReadUsers(row)),
    history: canQuery.value && ((): Promise<void | NavigationFailure | undefined> => router.push('/system/notice-changes/index/' + row.noticeId)),
    remove: checkPermi(['system:notice:remove']) && ((): Promise<void> => handleDelete([row.noticeId!]))
  }
}

const grid: Ref<{columnMenu: TableColumnMenu} | undefined> = ref<{columnMenu: TableColumnMenu}>()
const tableColumns: TableColumn[] = [
  ...(checkPermi(['system:notice:remove']) ? [{key: 'selection', weight: 0.46}] : []),
  {key: 'noticeId', title: '序号'},
  {key: 'noticeTitle', icon: 'message', title: '公告标题', weight: 2.25},
  {key: 'noticeType', title: '公告类型'},
  {key: 'status', title: '状态', weight: 0.78},
  {key: 'createBy', title: '创建者'},
  {key: 'createTime', title: '创建时间', weight: 1.65},
  {key: 'actions', title: '操作', weight: 2.1}
]

const noticeRef: TemplateRef<FormInstance> = useTemplateRef<FormInstance>('noticeRef')
const queryRef: TemplateRef<FilterControls> = useTemplateRef<FilterControls>('queryRef')
const noticeViewRef: TemplateRef<InstanceType<typeof NoticeDetailView>> = useTemplateRef<InstanceType<typeof NoticeDetailView>>('noticeViewRef')
const readUsersRef: TemplateRef<InstanceType<typeof ReadUsersDialog>> = useTemplateRef<InstanceType<typeof ReadUsersDialog>>('readUsersRef')
const {sys_notice_status, sys_notice_type}: Record<"sys_notice_type" | "sys_notice_status", ComputedRef<DictOption[]>> = useDict("sys_notice_status", "sys_notice_type")

const noticeList: Ref<SysNotice[]> = ref<SysNotice[]>([])
const open: Ref<boolean> = ref<boolean>(false)
const uploading: Ref<boolean> = ref<boolean>(false)
watch(open, (): void => { uploading.value = false })
const {loading, failure, keywords, loadTable}: ReturnType<typeof useTableQuery> = useTableQuery()
const showSearch: Ref<boolean> = ref<boolean>(true)
const ids: Ref<string[]> = ref<string[]>([])
const multiple: Ref<boolean> = ref<boolean>(true)
const total: Ref<number> = ref<number>(0)
const title: Ref<string> = ref<string>("")

type FormState = {form: SysNotice, rules: FormRules, queryParams: NoticeQueryParams}
const data: FormState = reactive<FormState>({
  form: {} as SysNotice,
  queryParams: {
    ...DEFAULT_PAGINATION,
    noticeTitle: undefined,
    createBy: undefined,
    status: undefined
  } as NoticeQueryParams,
  rules: {
    noticeTitle: [{required: true, whitespace: true, message: "公告标题不能为空", trigger: 'blur'}],
    noticeType: [{required: true, message: "公告类型不能为空", trigger: 'change'}]
  },
})

const {queryParams, form, rules}: ToRefs<typeof data> = toRefs(data)

/** 查询公告列表 */
function getList(): Promise<void> {
  return loadTable<PageRes<SysNotice>>(queryParams.value, (): Promise<PageRes<SysNotice>> => listNotice(queryParams.value), (response: PageRes<SysNotice>): void => {
    noticeList.value = response.data
    total.value = response.total
  }, (): void => {
    noticeList.value = []
    total.value = 0
  })
}

/** 取消按钮 */
function cancel(): void {
  open.value = false
  reset()
}

// 离开缓存页时更换表单对象，废弃尚未返回的编辑请求。
onDeactivated(cancel)

/** 表单重置 */
function reset(): void {
  form.value = {
    noticeId: undefined,
    noticeTitle: undefined,
    noticeType: undefined,
    noticeContent: undefined,
    status: '0'
  }
  noticeRef.value?.resetFields()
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

/** 多选框选中数据 */
function handleSelectionChange(selection: SysNotice[]): void {
  ids.value = selection.map((item: SysNotice): string => item.noticeId!)
  multiple.value = !selection.length
}

/** 新增按钮操作 */
function handleAdd(): void {
  reset()
  open.value = true
  title.value = "添加公告"
}

/**修改按钮操作 */
function handleUpdate(row: SysNotice): Promise<void> {
  reset()
  const noticeId: string = row.noticeId!
  const draft: typeof form.value = form.value
  return getNotice(noticeId).then((response: R<SysNotice>): void => {
    if (draft !== form.value) return
    form.value = response.data!
    open.value = true
    title.value = "修改公告"
  })
}

/** 提交按钮 */
async function submitForm(): Promise<void> {
  if (!await validForm(noticeRef.value)) return
  const editing: boolean = form.value.noticeId != null
  await (editing ? updateNotice : addNotice)(form.value)
  noticeChanges.emit()
  modal.msgSuccess(editing ? "修改成功" : "新增成功")
  open.value = false
  getList()
}

/** 查看公告详情 */
function handleViewData(row: SysNotice): void {
  reset()
  if (row.noticeId) void noticeViewRef.value?.open(row.noticeId)
}

/** 查看已读用户 */
function handleReadUsers(row: SysNotice): void {
  reset()
  readUsersRef.value?.open(row)
}

/** 删除按钮操作 */
function handleDelete(noticeIds: string[]): Promise<void> {
  reset()
  return modal.confirm('是否确认删除公告编号为"' + noticeIds + '"的数据项？', '删除').then(function (): Promise<R<void>> {
    return delNotice(noticeIds)
  }).then((): void => {
    getList()
    noticeChanges.emit()
    modal.msgSuccess("删除成功")
  }).catch((): void => {
  })
}

getList()
</script>
