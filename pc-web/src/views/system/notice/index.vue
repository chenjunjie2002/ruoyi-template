<template>
  <div class="app-container">
    <table-filters :loading="loading" ref="queryRef" v-show="showSearch" resource="notice" :model="queryParams" :dicts="{sys_notice_type, sys_notice_status}"
                   @search="handleQuery" @reset="resetQuery"/>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
            type="primary"
            plain
            icon="Plus"
            @click="handleAdd"
            v-hasPermi="['system:notice:add']"
        >新增
        </el-button>
      </el-col>
      <el-col :span="1.5">
        <async-button
            type="success"
            plain
            icon="Edit"
            :disabled="single"
            :action="handleUpdate"
            v-hasPermi="['system:notice:edit']"
        >修改
        </async-button>
      </el-col>
      <el-col :span="1.5">
        <async-button
            type="danger"
            plain
            icon="Delete"
            :disabled="multiple"
            :action="handleDelete"
            v-hasPermi="['system:notice:remove']"
        >删除
        </async-button>
      </el-col>
      <el-col :span="1.5" v-hasPermi="['system:notice:query']">
        <el-button type="primary" plain icon="Clock" @click="router.push('/system/notice-changes/index')">变更日志</el-button>
      </el-col>
      <right-toolbar :columns="grid?.columnMenu" v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <virtual-table :failure="failure" :keywords="keywords" @retry="getList"
                   table-id="system-notice" ref="grid" external-tools v-loading="loading" :data="noticeList" row-key="noticeId" :columns="tableColumns"
                   @update:selection="handleSelectionChange">
      <template #noticeTitle="{ row }">
        <el-button link type="primary" @click="handleViewData(row)"><match-text :text="row.noticeTitle" :keyword="keywords.noticeTitle"/></el-button>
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
      <template #actions="{ row }">
        <el-button aria-label="阅读用户" title="阅读用户" link type="success" icon="User" @click="handleReadUsers(row)"
                   v-hasPermi="['system:notice:list']">阅读用户
        </el-button>
        <async-button aria-label="修改" title="修改" link type="primary" icon="Edit" :action="() => handleUpdate(row)"
                   v-hasPermi="['system:notice:edit']">修改
        </async-button>
        <async-button aria-label="删除" title="删除" link type="danger" icon="Delete" :action="() => handleDelete(row)"
                   v-hasPermi="['system:notice:remove']">删除
        </async-button>
        <el-tooltip content="变更历史" placement="top">
          <el-button aria-label="变更历史" link type="primary" icon="Clock" v-hasPermi="['system:notice:query']"
                     @click="router.push('/system/notice-changes/index/' + row.noticeId)"/>
        </el-tooltip>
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
            <el-form-item label="公告标题" prop="noticeTitle">
              <el-input v-model="form.noticeTitle" placeholder="请输入公告标题"/>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="公告类型" prop="noticeType">
              <el-radio-group v-if="sys_notice_type.length <= 2" v-model="form.noticeType">
                <el-radio
                    v-for="dict in sys_notice_type"
                    :key="dict.value"
                    :value="dict.value">{{ dict.label }}
                </el-radio>
              </el-radio-group>
              <el-select v-else v-model="form.noticeType" placeholder="请选择">
                <el-option
                    v-for="dict in sys_notice_type"
                    :key="dict.value"
                    :label="dict.label"
                    :value="dict.value"
                ></el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="状态">
              <el-radio-group v-model="form.status">
                <el-radio
                    v-for="dict in sys_notice_status"
                    :key="dict.value"
                    :value="dict.value"
                >{{ dict.label }}
                </el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="内容">
              <editor v-if="open" v-model="form.noticeContent" :min-height="192" @uploading="uploading = $event"/>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
    </edit-dialog>
    <notice-detail-view ref="noticeViewRef"/>
    <read-users-dialog ref="readUsersRef"/>
  </div>
</template>

<script setup lang="ts" name="Notice">
import {validForm} from '@/plugins/modal'
import {useTableQuery} from '@/utils/ruoyi'
import type {TableColumnMenu} from '@/types/api/common'
import NoticeDetailView from "@/layout/components/HeaderNotice/DetailView.vue"
import ReadUsersDialog from "./ReadUsers.vue"
import {addNotice, delNotice, getNotice, listNotice, updateNotice} from "@/api/system/notice"
import type {NoticeQueryParams, SysNotice} from '@/types/api/system/notice'

const router = useRouter()
const grid = ref<{columnMenu: TableColumnMenu}>()
const tableColumns = [
  {key: 'selection', weight: 0.46},
  {key: 'noticeId', title: '序号'},
  {key: 'noticeTitle', icon: 'message', title: '公告标题', weight: 2.25},
  {key: 'noticeType', title: '公告类型'},
  {key: 'status', title: '状态', weight: 0.78},
  {key: 'createBy', title: '创建者'},
  {key: 'createTime', title: '创建时间', weight: 1.65},
  {key: 'actions', title: '操作', weight: 2.1}
]

const {proxy} = getCurrentInstance()
const {sys_notice_status, sys_notice_type} = useDict("sys_notice_status", "sys_notice_type")

const noticeList = ref<SysNotice[]>([])
const open = ref<boolean>(false)
const uploading = ref(false)
watch(open, () => { uploading.value = false })
const {loading, failure, keywords, loadTable} = useTableQuery()
const showSearch = ref<boolean>(true)
const ids = ref<number[]>([])
const single = ref<boolean>(true)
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
    noticeTitle: [{required: true, message: "公告标题不能为空", trigger: "blur"}],
    noticeType: [{required: true, message: "公告类型不能为空", trigger: "change"}]
  },
})

const {queryParams, form, rules} = toRefs(data)

/** 查询公告列表 */
function getList() {
  return loadTable(queryParams.value, () => listNotice(queryParams.value), response => {
    noticeList.value = response.rows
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

/** 表单重置 */
function reset() {
  form.value = {
    noticeId: undefined,
    noticeTitle: undefined,
    noticeType: undefined,
    noticeContent: undefined,
    status: "0"
  }
  proxy.resetForm("noticeRef")
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  proxy.resetForm("queryRef")
  handleQuery()
}

/** 多选框选中数据 */
function handleSelectionChange(selection: SysNotice[]) {
  ids.value = selection.map(item => item.noticeId!)
  single.value = selection.length != 1
  multiple.value = !selection.length
}

/** 新增按钮操作 */
function handleAdd() {
  reset()
  open.value = true
  title.value = "添加公告"
}

/**修改按钮操作 */
function handleUpdate(row?: SysNotice) {
  reset()
  const noticeId = row?.noticeId || ids.value[0]
  return getNotice(noticeId).then(response => {
    form.value = response.data!
    open.value = true
    title.value = "修改公告"
  })
}

/** 提交按钮 */
async function submitForm() {
  if (!await validForm(proxy.$refs.noticeRef)) return
  const editing = form.value.noticeId != null
  await (editing ? updateNotice : addNotice)(form.value)
  proxy.$modal.msgSuccess(editing ? "修改成功" : "新增成功")
  open.value = false
  getList()
}

/** 查看公告详情 */
function handleViewData(row: SysNotice) {
  proxy.$refs["noticeViewRef"].open(row)
}

/** 查看已读用户 */
function handleReadUsers(row: SysNotice) {
  proxy.$refs["readUsersRef"].open(row)
}

/** 删除按钮操作 */
function handleDelete(row?: SysNotice) {
  const noticeIds = row?.noticeId || ids.value
  return proxy.$modal.confirm('是否确认删除公告编号为"' + noticeIds + '"的数据项？').then(function () {
    return delNotice(noticeIds)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("删除成功")
  }).catch(() => {
  })
}

getList()
</script>
