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
        <async-button kind="batchRemove" :disabled="multiple" :action="() => handleDelete([...ids])"/>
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
import {statusTone} from '@shared/button-actions'
import {useEventBus} from '@vueuse/core'
import type {FormInstance} from 'element-plus'
import {parseTime, useTableQuery} from '@/utils/ruoyi'
import {checkPermi} from '@/utils/permission'
import modal, {validForm} from '@/plugins/modal'
import type {TableColumnMenu} from '@/types/api/common'
import NoticeDetailView from "@/layout/components/HeaderNotice/DetailView.vue"
import ReadUsersDialog from "./ReadUsers.vue"
import {addNotice, delNotice, getNotice, listNotice, updateNotice} from "@/api/system/notice"
import type {NoticeQueryParams, SysNotice} from '@/types/api/system/notice'

const router = useRouter()
const canQuery = computed(() => checkPermi(['system:notice:query']))
const noticeChanges = useEventBus('notice-list-changed')

function rowActions(row: SysNotice) {
  return {
    detail: canQuery.value && (() => handleViewData(row)),
    edit: checkPermi(['system:notice:edit']) && (() => handleUpdate(row)),
    readers: checkPermi(['system:notice:list']) && (() => handleReadUsers(row)),
    history: canQuery.value && (() => router.push('/system/notice-changes/index/' + row.noticeId)),
    remove: checkPermi(['system:notice:remove']) && (() => handleDelete([row.noticeId!]))
  }
}

const grid = ref<{columnMenu: TableColumnMenu}>()
const tableColumns = [
  ...(checkPermi(['system:notice:remove']) ? [{key: 'selection', weight: 0.46}] : []),
  {key: 'noticeId', title: '序号'},
  {key: 'noticeTitle', icon: 'message', title: '公告标题', weight: 2.25},
  {key: 'noticeType', title: '公告类型'},
  {key: 'status', title: '状态', weight: 0.78},
  {key: 'createBy', title: '创建者'},
  {key: 'createTime', title: '创建时间', weight: 1.65},
  {key: 'actions', title: '操作', weight: 2.1}
]

const noticeRef = useTemplateRef<FormInstance>('noticeRef')
const queryRef = useTemplateRef('queryRef')
const noticeViewRef = useTemplateRef('noticeViewRef')
const readUsersRef = useTemplateRef('readUsersRef')
const {sys_notice_status, sys_notice_type} = useDict("sys_notice_status", "sys_notice_type")

const noticeList = ref<SysNotice[]>([])
const open = ref<boolean>(false)
const uploading = ref(false)
watch(open, () => { uploading.value = false })
const {loading, failure, keywords, loadTable} = useTableQuery()
const showSearch = ref<boolean>(true)
const ids = ref<string[]>([])
const multiple = ref<boolean>(true)
const total = ref<number>(0)
const title = ref<string>("")

const data = reactive({
  form: {} as SysNotice,
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    noticeTitle: undefined,
    createBy: undefined,
    status: undefined
  } as NoticeQueryParams,
  rules: {
    noticeTitle: [{required: true, whitespace: true, message: "公告标题不能为空", trigger: "blur"}],
    noticeType: [{required: true, message: "公告类型不能为空", trigger: "change"}]
  },
})

const {queryParams, form, rules} = toRefs(data)

/** 查询公告列表 */
function getList() {
  return loadTable(queryParams.value, () => listNotice(queryParams.value), response => {
    noticeList.value = response.data
    total.value = response.total
  }, () => {
    noticeList.value = []
    total.value = 0
  })
}

/** 取消按钮 */
function cancel() {
  open.value = false
  reset()
}

// 离开缓存页时更换表单对象，废弃尚未返回的编辑请求。
onDeactivated(cancel)

/** 表单重置 */
function reset() {
  form.value = {
    noticeId: undefined,
    noticeTitle: undefined,
    noticeType: undefined,
    noticeContent: undefined,
    status: "0"
  }
  noticeRef.value?.resetFields()
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  queryRef.value?.resetFields()
  handleQuery()
}

/** 多选框选中数据 */
function handleSelectionChange(selection: SysNotice[]) {
  ids.value = selection.map(item => item.noticeId!)
  multiple.value = !selection.length
}

/** 新增按钮操作 */
function handleAdd() {
  reset()
  open.value = true
  title.value = "添加公告"
}

/**修改按钮操作 */
function handleUpdate(row: SysNotice) {
  reset()
  const noticeId = row.noticeId!
  const draft = form.value
  return getNotice(noticeId).then(response => {
    if (draft !== form.value) return
    form.value = response.data!
    open.value = true
    title.value = "修改公告"
  })
}

/** 提交按钮 */
async function submitForm() {
  if (!await validForm(noticeRef.value)) return
  const editing = form.value.noticeId != null
  await (editing ? updateNotice : addNotice)(form.value)
  noticeChanges.emit()
  modal.msgSuccess(editing ? "修改成功" : "新增成功")
  open.value = false
  getList()
}

/** 查看公告详情 */
function handleViewData(row: SysNotice) {
  reset()
  if (row.noticeId) void noticeViewRef.value?.open(row.noticeId)
}

/** 查看已读用户 */
function handleReadUsers(row: SysNotice) {
  reset()
  readUsersRef.value?.open(row)
}

/** 删除按钮操作 */
function handleDelete(noticeIds: string[]) {
  reset()
  return modal.confirm('是否确认删除公告编号为"' + noticeIds + '"的数据项？', '删除').then(function () {
    return delNotice(noticeIds)
  }).then(() => {
    getList()
    noticeChanges.emit()
    modal.msgSuccess("删除成功")
  }).catch(() => {
  })
}

getList()
</script>
