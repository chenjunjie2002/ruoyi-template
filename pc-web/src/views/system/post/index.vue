<template>
  <div class="app-container">
    <table-filters :loading="loading" ref="queryRef" v-show="showSearch" resource="post" :model="queryParams" :dicts="{sys_normal_disable}"
                   @search="handleQuery" @reset="resetQuery"/>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
            type="primary"
            plain
            icon="Plus"
            @click="handleAdd"
            v-hasPermi="['system:post:add']"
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
            v-hasPermi="['system:post:edit']"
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
            v-hasPermi="['system:post:remove']"
        >删除
        </async-button>
      </el-col>
      <el-col :span="1.5">
        <async-button
            type="warning"
            plain
            icon="Download"
            :action="handleExport"
            v-hasPermi="['system:post:export']"
        >导出
        </async-button>
      </el-col>
      <el-col :span="1.5" v-hasPermi="['system:post:query']">
        <el-button type="primary" plain icon="Clock" @click="router.push('/system/post-changes/index')">变更日志</el-button>
      </el-col>
      <right-toolbar :columns="grid?.columnMenu" v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <virtual-table :failure="failure" :keywords="keywords" @retry="getList"
                   table-id="system-post" ref="grid" external-tools v-loading="loading" :data="postList" row-key="postId" :columns="tableColumns"
                   @update:selection="handleSelectionChange">
      <template #status="{ row }">
        <dict-tag :options="sys_normal_disable" :value="row.status"/>
      </template>
      <template #createTime="{ row }">
        <span>{{ parseTime(row.createTime) }}</span>
      </template>
      <template #actions="{ row }">
        <async-button aria-label="修改" title="修改" link type="primary" icon="Edit" :action="() => handleUpdate(row)" v-hasPermi="['system:post:edit']">
          修改
        </async-button>
        <async-button aria-label="删除" title="删除" link type="danger" icon="Delete" :action="() => handleDelete(row)"
                   v-hasPermi="['system:post:remove']">删除
        </async-button>
        <el-tooltip content="变更历史" placement="top">
          <el-button aria-label="变更历史" link type="primary" icon="Clock" v-hasPermi="['system:post:query']"
                     @click="router.push('/system/post-changes/index/' + row.postId)"/>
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

    <!-- 添加或修改岗位对话框 -->
    <edit-dialog :title="title" v-model="open" :record="form" :submit="submitForm" @cancel="cancel">
      <el-form ref="postRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="岗位编码" prop="postCode">
          <el-input v-model="form.postCode" placeholder="请输入编码名称"/>
        </el-form-item>
        <el-form-item label="岗位名称" prop="postName">
          <el-input v-model="form.postName" placeholder="请输入岗位名称"/>
        </el-form-item>
        <el-form-item label="岗位顺序" prop="postSort">
          <el-input-number v-model="form.postSort" controls-position="right" :min="0"/>
        </el-form-item>
        <el-form-item label="岗位状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio
                v-for="dict in sys_normal_disable"
                :key="dict.value"
                :value="dict.value"
            >{{ dict.label }}
            </el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" type="textarea" placeholder="请输入内容"/>
        </el-form-item>
      </el-form>
    </edit-dialog>
  </div>
</template>

<script setup lang="ts" name="Post">
import {validForm} from '@/plugins/modal'
import {useTableQuery} from '@/utils/ruoyi'
import type {TableColumnMenu} from '@/types/api/common'
import {addPost, delPost, getPost, listPost, updatePost} from "@/api/system/post"
import type {PostQueryParams, SysPost} from '@/types/api/system/post'

const router = useRouter()
const grid = ref<{columnMenu: TableColumnMenu}>()
const tableColumns = [
  {key: 'selection', weight: 0.46},
  {key: 'postId', title: '岗位编号'},
  {key: 'postCode', title: '岗位编码', weight: 1.3},
  {key: 'postName', icon: 'post', title: '岗位名称', weight: 1.3},
  {key: 'postSort', title: '岗位排序'},
  {key: 'status', title: '状态', weight: 0.78},
  {key: 'createTime', title: '创建时间', weight: 1.65},
  {key: 'actions', title: '操作', weight: 1.84}
]

const {proxy} = getCurrentInstance()
const {sys_normal_disable} = useDict("sys_normal_disable")

const postList = ref<SysPost[]>([])
const open = ref<boolean>(false)
const {loading, failure, keywords, loadTable} = useTableQuery()
const showSearch = ref<boolean>(true)
const ids = ref<string[]>([])
const single = ref<boolean>(true)
const multiple = ref<boolean>(true)
const total = ref<number>(0)
const title = ref<string>("")

const data = reactive({
  form: {} as SysPost,
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    postCode: undefined,
    postName: undefined,
    status: undefined
  } as PostQueryParams,
  rules: {
    postName: [{required: true, message: "岗位名称不能为空", trigger: "blur"}],
    postCode: [{required: true, message: "岗位编码不能为空", trigger: "blur"}],
    postSort: [{required: true, message: "岗位顺序不能为空", trigger: "blur"}],
  }
})

const {queryParams, form, rules} = toRefs(data)

/** 查询岗位列表 */
function getList() {
  return loadTable(queryParams.value, () => listPost(queryParams.value), response => {
    postList.value = response.rows
    total.value = response.total
  }, () => {
    postList.value = []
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
    postId: undefined,
    postCode: undefined,
    postName: undefined,
    postSort: 0,
    status: "0",
    remark: undefined
  }
  proxy.resetForm("postRef")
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
function handleSelectionChange(selection: SysPost[]) {
  ids.value = selection.map(item => item.postId!)
  single.value = selection.length != 1
  multiple.value = !selection.length
}

/** 新增按钮操作 */
function handleAdd() {
  reset()
  open.value = true
  title.value = "添加岗位"
}

/** 修改按钮操作 */
function handleUpdate(row?: SysPost) {
  reset()
  const postId = row?.postId || ids.value[0]
  return getPost(postId).then(response => {
    form.value = response.data!
    open.value = true
    title.value = "修改岗位"
  })
}

/** 提交按钮 */
async function submitForm() {
  if (!await validForm(proxy.$refs.postRef)) return
  const editing = form.value.postId != null
  await (editing ? updatePost : addPost)(form.value)
  proxy.$modal.msgSuccess(editing ? "修改成功" : "新增成功")
  open.value = false
  getList()
}

/** 删除按钮操作 */
function handleDelete(row?: SysPost) {
  const postIds = row?.postId || ids.value
  return proxy.$modal.confirm('是否确认删除岗位编号为"' + postIds + '"的数据项？').then(function () {
    return delPost(postIds)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("删除成功")
  }).catch(() => {
  })
}

/** 导出按钮操作 */
function handleExport() {
  return proxy.download("system/post/export", {
    ...queryParams.value
  }, `post_${new Date().getTime()}.xlsx`)
}

getList()
</script>
