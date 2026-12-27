<template>
  <div class="app-container">
    <table-filters :loading="loading" ref="queryRef" v-show="showSearch" resource="post" :model="queryParams" :dicts="{sys_normal_disable}"
                   @search="handleQuery" @reset="resetQuery"/>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5" v-hasPermi="['system:post:add']">
        <async-button kind="add" @click="handleAdd"/>
      </el-col>
      <el-col :span="1.5" v-hasPermi="['system:post:export']">
        <async-button kind="export" :action="handleExport"/>
      </el-col>
      <el-col :span="1.5" v-hasPermi="['system:post:query']">
        <async-button kind="changes" @click="router.push('/system/post-changes/index')"/>
      </el-col>
      <el-col :span="1.5" v-hasPermi="['system:post:remove']">
        <async-button kind="batchRemove" :disabled="multiple" :action="() => handleDelete([...ids])"/>
      </el-col>
      <right-toolbar :columns="grid?.columnMenu" v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <virtual-table :reset-filters="queryRef?.resetApplied" :row-actions="rowActions" :failure="failure" :keywords="keywords" @retry="getList"
                   table-id="system-post" ref="grid" external-tools v-loading="loading" :data="postList" row-key="postId" :columns="tableColumns"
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

    <edit-dialog v-if="detailId" :model-value="true" title="岗位详情" detail="post"
                 :detail-id="detailId" :load-detail="getPost" :dicts="{sys_normal_disable}" @cancel="detailId = undefined"/>

    <!-- 添加或修改岗位对话框 -->
    <edit-dialog :title="title" v-model="open" :record="form" :submit="submitForm" @cancel="cancel">
      <el-form ref="postRef" :model="form" :rules="rules" label-width="80px">
        <field-item label="岗位编码" prop="postCode">
          <el-input v-model="form.postCode" placeholder="请输入编码名称"/>
        </field-item>
        <field-item label="岗位名称" prop="postName">
          <el-input v-model="form.postName" placeholder="请输入岗位名称"/>
        </field-item>
        <field-item label="岗位顺序" prop="postSort">
          <el-input-number v-model="form.postSort" controls-position="right"/>
        </field-item>
        <field-item label="岗位状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio
                v-for="dict in sys_normal_disable" :class="statusTone(dict.label)"
                :key="dict.value"
                :value="dict.value"
            >{{ dict.label }}
            </el-radio>
          </el-radio-group>
        </field-item>
        <field-item label="备注" prop="remark">
          <el-input v-model="form.remark" type="textarea" placeholder="请输入内容"/>
        </field-item>
      </el-form>
    </edit-dialog>
  </div>
</template>

<script setup lang="ts" name="Post">
import {statusTone} from '@shared/button-actions'
import {download} from '@/utils/request'
import type {FormInstance} from 'element-plus'
import {parseTime, useTableQuery} from '@/utils/ruoyi'
import {sortOrderRule} from '@/utils/validate'
import {checkPermi} from '@/utils/permission'
import modal, {validForm} from '@/plugins/modal'
import type {TableColumnMenu} from '@/types/api/common'
import {addPost, delPost, getPost, listPost, updatePost} from "@/api/system/post"
import type {PostQueryParams, SysPost} from '@/types/api/system/post'

const router = useRouter()
const detailId = ref<string>()
const canQuery = computed(() => checkPermi(['system:post:query']))
function rowActions(row: SysPost) {
  return {
    detail: canQuery.value && (() => {
      reset()
      detailId.value = row.postId
    }),
    edit: canQuery.value && checkPermi(['system:post:edit']) && (() => handleUpdate(row)),
    history: canQuery.value && (() => router.push('/system/post-changes/index/' + row.postId)),
    remove: checkPermi(['system:post:remove']) && (() => handleDelete([row.postId!]))
  }
}

const grid = ref<{columnMenu: TableColumnMenu}>()
const tableColumns = [
  ...(checkPermi(['system:post:remove']) ? [{key: 'selection', weight: 0.46}] : []),
  {key: 'postId', title: '岗位编号'},
  {key: 'postCode', title: '岗位编码', weight: 1.3},
  {key: 'postName', icon: 'post', title: '岗位名称', weight: 1.3},
  {key: 'postSort', title: '岗位排序'},
  {key: 'status', title: '状态', weight: 0.78},
  {key: 'createTime', title: '创建时间', weight: 1.65},
  {key: 'actions', title: '操作', weight: 1.84}
]

const postRef = useTemplateRef<FormInstance>('postRef')
const queryRef = useTemplateRef('queryRef')
const {sys_normal_disable} = useDict("sys_normal_disable")

const postList = ref<SysPost[]>([])
const open = ref<boolean>(false)
const {loading, failure, keywords, loadTable} = useTableQuery()
const showSearch = ref<boolean>(true)
const ids = ref<string[]>([])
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
    postName: [{required: true, whitespace: true, message: "岗位名称不能为空", trigger: "blur"}],
    postCode: [{required: true, whitespace: true, message: "岗位编码不能为空", trigger: "blur"}],
    postSort: [sortOrderRule],
  }
})

const {queryParams, form, rules} = toRefs(data)

/** 查询岗位列表 */
function getList() {
  return loadTable(queryParams.value, () => listPost(queryParams.value), response => {
    postList.value = response.data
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

// 离开缓存页时更换表单对象，废弃尚未返回的编辑请求。
onDeactivated(cancel)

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
  postRef.value?.resetFields()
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
function handleSelectionChange(selection: SysPost[]) {
  ids.value = selection.map(item => item.postId!)
  multiple.value = !selection.length
}

/** 新增按钮操作 */
function handleAdd() {
  reset()
  open.value = true
  title.value = "添加岗位"
}

/** 修改按钮操作 */
function handleUpdate(row: SysPost) {
  reset()
  const postId = row.postId!
  const draft = form.value
  return getPost(postId).then(response => {
    if (draft !== form.value) return
    form.value = response.data!
    open.value = true
    title.value = "修改岗位"
  })
}

/** 提交按钮 */
async function submitForm() {
  if (!await validForm(postRef.value)) return
  const editing = form.value.postId != null
  await (editing ? updatePost : addPost)(form.value)
  modal.msgSuccess(editing ? "修改成功" : "新增成功")
  open.value = false
  getList()
}

/** 删除按钮操作 */
function handleDelete(postIds: string[]) {
  reset()
  return modal.confirm('是否确认删除岗位编号为"' + postIds + '"的数据项？', '删除').then(function () {
    return delPost(postIds)
  }).then(() => {
    getList()
    modal.msgSuccess("删除成功")
  }).catch(() => {
  })
}

/** 导出按钮操作 */
function handleExport() {
  return download("system/post/export", {
    ...queryParams.value
  }, `post_${new Date().getTime()}.xlsx`)
}

getList()
</script>
