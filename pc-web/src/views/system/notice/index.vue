<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch">
      <el-form-item label="公告标题" prop="noticeTitle">
        <el-input
            v-model="queryParams.noticeTitle"
            placeholder="请输入公告标题"
            clearable
            @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="类型" prop="noticeType">
        <el-radio-group v-if="sys_notice_type.length <= 2" :model-value="queryParams.noticeType ?? ''"
                        @change="queryParams.noticeType = $event">
          <el-radio
              v-for="dict in sys_notice_type"
              :key="dict.value"
              :value="dict.value">{{ dict.label }}
          </el-radio>
          <el-radio value="">全部</el-radio>
        </el-radio-group>
        <el-select v-else v-model="queryParams.noticeType" placeholder="公告类型" clearable>
          <el-option
              v-for="dict in sys_notice_type"
              :key="dict.value"
              :label="dict.label"
              :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="操作人员" prop="createBy">
        <el-input
            v-model="queryParams.createBy"
            placeholder="请输入操作人员"
            clearable
            @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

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
        <el-button
            type="success"
            plain
            icon="Edit"
            :disabled="single"
            @click="handleUpdate"
            v-hasPermi="['system:notice:edit']"
        >修改
        </el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
            type="danger"
            plain
            icon="Delete"
            :disabled="multiple"
            @click="handleDelete"
            v-hasPermi="['system:notice:remove']"
        >删除
        </el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <virtual-table v-loading="loading" :data="noticeList" row-key="noticeId" :columns="tableColumns"
                   @update:selection="handleSelectionChange">
      <template #noticeTitle="{ row }">
        <el-button link type="primary" @click="handleViewData(row)">{{ row.noticeTitle }}</el-button>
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
        <el-button aria-label="修改" title="修改" link type="primary" icon="Edit" @click="handleUpdate(row)"
                   v-hasPermi="['system:notice:edit']">修改
        </el-button>
        <el-button aria-label="删除" title="删除" link type="danger" icon="Delete" @click="handleDelete(row)"
                   v-hasPermi="['system:notice:remove']">删除
        </el-button>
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
    <el-dialog :title="title" v-model="open" append-to-body>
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
              <editor v-model="form.noticeContent" :min-height="192"/>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">确 定</el-button>
          <el-button @click="cancel">取 消</el-button>
        </div>
      </template>
    </el-dialog>
    <notice-detail-view ref="noticeViewRef"/>
    <read-users-dialog ref="readUsersRef"/>
  </div>
</template>

<script setup lang="ts" name="Notice">
import NoticeDetailView from "@/layout/components/HeaderNotice/DetailView.vue"
import ReadUsersDialog from "./ReadUsers.vue"
import {addNotice, delNotice, getNotice, listNotice, updateNotice} from "@/api/system/notice"
import type {NoticeQueryParams, SysNotice} from '@/types/api/system/notice'

const tableColumns = [
  {key: 'selection', weight: 0.46},
  {key: 'noticeId', title: '序号'},
  {key: 'noticeTitle', icon: 'message', title: '公告标题', weight: 2.25},
  {key: 'noticeType', title: '公告类型'},
  {key: 'status', title: '状态', weight: 0.78},
  {key: 'createBy', title: '创建者'},
  {key: 'createTime', title: '创建时间', weight: 1.65},
  {key: 'actions', title: '操作', weight: 1.6}
]

const {proxy} = getCurrentInstance()
const {sys_notice_status, sys_notice_type} = useDict("sys_notice_status", "sys_notice_type")

const noticeList = ref<SysNotice[]>([])
const open = ref<boolean>(false)
const loading = ref<boolean>(true)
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
  loading.value = true
  listNotice(queryParams.value).then(response => {
    noticeList.value = response.rows
    total.value = response.total
    loading.value = false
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
  getNotice(noticeId).then(response => {
    form.value = response.data!
    open.value = true
    title.value = "修改公告"
  })
}

/** 提交按钮 */
function submitForm() {
  proxy.$refs["noticeRef"].validate((valid: boolean) => {
    if (valid) {
      if (form.value.noticeId != undefined) {
        updateNotice(form.value).then(() => {
          proxy.$modal.msgSuccess("修改成功")
          open.value = false
          getList()
        })
      } else {
        addNotice(form.value).then(() => {
          proxy.$modal.msgSuccess("新增成功")
          open.value = false
          getList()
        })
      }
    }
  })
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
  proxy.$modal.confirm('是否确认删除公告编号为"' + noticeIds + '"的数据项？').then(function () {
    return delNotice(noticeIds)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("删除成功")
  }).catch(() => {
  })
}

getList()
</script>
