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
        <async-button kind="batchRemove" :disabled="multiple" :action="(): Promise<void> => handleDelete([...ids])"/>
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
import type {Router, NavigationFailure} from 'vue-router'
import type {FormRules, FormInstance} from 'element-plus'
import type {PageRes, R, TableColumn, RowActions, FilterControls} from '@/types'
import type {Ref, ComputedRef, ToRefs, TemplateRef} from 'vue'
import type {DictOption} from '@/store/modules/dict'
import {statusTone} from '@shared/button-actions'
import {download} from '@/utils/request'
import {DEFAULT_PAGINATION, FIRST_PAGE} from '@shared/constants/pagination'
import {parseTime, useTableQuery} from '@/utils/ruoyi'
import {sortOrderRule} from '@/utils/validate'
import {checkPermi} from '@/utils/permission'
import modal, {validForm} from '@/plugins/modal'
import type {TableColumnMenu} from '@/types/api/common'
import {addPost, delPost, getPost, listPost, updatePost} from "@/api/system/post"
import type {PostQueryParams, SysPost} from '@/types/api/system/post'

const router: Router = useRouter()
const detailId: Ref<string | undefined> = ref<string>()
const canQuery: ComputedRef<boolean> = computed<boolean>((): boolean => checkPermi(['system:post:query']))
/**
 * 按当前权限和记录状态生成岗位行操作。
 *
 * @param row - 当前岗位记录
 * @returns 可用的操作及对应的处理函数
 */
function rowActions(row: SysPost): RowActions {
  return {
    detail: canQuery.value && ((): void => {
      reset()
      detailId.value = row.postId
    }),
    edit: canQuery.value && checkPermi(['system:post:edit']) && ((): Promise<void> => handleUpdate(row)),
    history: canQuery.value && ((): Promise<void | NavigationFailure | undefined> => router.push('/system/post-changes/index/' + row.postId)),
    remove: checkPermi(['system:post:remove']) && ((): Promise<void> => handleDelete([row.postId!]))
  }
}

const grid: Ref<{columnMenu: TableColumnMenu} | undefined> = ref<{columnMenu: TableColumnMenu}>()
/** 岗位列表的列定义及行操作布局。 */
const tableColumns: TableColumn[] = [
  ...(checkPermi(['system:post:remove']) ? [{key: 'selection', weight: 0.46}] : []),
  {key: 'postId', title: '岗位编号'},
  {key: 'postCode', title: '岗位编码', weight: 1.3},
  {key: 'postName', icon: 'post', title: '岗位名称', weight: 1.3},
  {key: 'postSort', title: '岗位排序'},
  {key: 'status', title: '状态', weight: 0.78},
  {key: 'createTime', title: '创建时间', weight: 1.65},
  {key: 'actions', title: '操作', weight: 1.84}
]

const postRef: TemplateRef<FormInstance> = useTemplateRef<FormInstance>('postRef')
const queryRef: TemplateRef<FilterControls> = useTemplateRef<FilterControls>('queryRef')
const {sys_normal_disable}: Record<"sys_normal_disable", ComputedRef<DictOption[]>> = useDict("sys_normal_disable")

const postList: Ref<SysPost[]> = ref<SysPost[]>([])
const open: Ref<boolean> = ref<boolean>(false)
const {loading, failure, keywords, loadTable}: ReturnType<typeof useTableQuery> = useTableQuery()
const showSearch: Ref<boolean> = ref<boolean>(true)
const ids: Ref<string[]> = ref<string[]>([])
const multiple: Ref<boolean> = ref<boolean>(true)
const total: Ref<number> = ref<number>(0)
const title: Ref<string> = ref<string>("")

/** 岗位管理页的表单与筛选状态。 */
type FormState = {
  /** 正在编辑的岗位资料 */
  form: SysPost,
  /** 岗位表单校验规则 */
  rules: FormRules,
  /** 岗位列表筛选条件 */
  queryParams: PostQueryParams
}
const data: FormState = reactive<FormState>({
  form: {} as SysPost,
  queryParams: {
    ...DEFAULT_PAGINATION,
    postCode: undefined,
    postName: undefined,
    status: undefined
  } as PostQueryParams,
  rules: {
    postName: [{required: true, whitespace: true, message: "岗位名称不能为空", trigger: 'blur'}],
    postCode: [{required: true, whitespace: true, message: "岗位编码不能为空", trigger: 'blur'}],
    postSort: [sortOrderRule],
  }
})

const {queryParams, form, rules}: ToRefs<typeof data> = toRefs(data)

/**
 * 按当前筛选和分页条件查询岗位，同步列表和总数。
 *
 * @returns 本次岗位列表加载任务
 */
function getList(): Promise<void> {
  return loadTable<PageRes<SysPost>>(queryParams.value, (): Promise<PageRes<SysPost>> => listPost(queryParams.value), (response: PageRes<SysPost>): void => {
    postList.value = response.data
    total.value = response.total
  }, (): void => {
    postList.value = []
    total.value = 0
  })
}

/** 关闭岗位编辑对话框并重置表单。 */
function cancel(): void {
  open.value = false
  reset()
}

// 离开缓存页时更换表单对象，废弃尚未返回的编辑请求。
onDeactivated(cancel)

/** 恢复岗位表单默认值，更换草稿以作废未返回的详情请求。 */
function reset(): void {
  form.value = {
    postId: undefined,
    postCode: undefined,
    postName: undefined,
    postSort: 0,
    status: '0',
    remark: undefined
  }
  postRef.value?.resetFields()
}

/** 将岗位查询切回第一页并应用当前筛选条件。 */
function handleQuery(): void {
  queryParams.value.pageNum = FIRST_PAGE
  getList()
}

/** 重置岗位筛选表单并从第一页重新查询。 */
function resetQuery(): void {
  queryRef.value?.resetFields()
  handleQuery()
}

/**
 * 收集勾选的岗位编号并更新批量操作按钮状态。
 *
 * @param selection - 表格当前选中的岗位记录
 */
function handleSelectionChange(selection: SysPost[]): void {
  ids.value = selection.map((item: SysPost): string => item.postId!)
  multiple.value = !selection.length
}

/** 恢复默认值并打开新增岗位的表单。 */
function handleAdd(): void {
  reset()
  open.value = true
  title.value = "添加岗位"
}

/**
 * 读取岗位详情，草稿仍有效时回填并打开编辑表单。
 *
 * @param row - 选中的岗位记录
 * @returns 岗位详情加载和表单回填任务
 */
function handleUpdate(row: SysPost): Promise<void> {
  reset()
  const postId: string = row.postId!
  const draft: typeof form.value = form.value
  return getPost(postId).then((response: R<SysPost>): void => {
    if (draft !== form.value) return
    form.value = response.data!
    open.value = true
    title.value = "修改岗位"
  })
}

/**
 * 校验岗位表单，按编号区分新增和修改，保存成功后刷新列表。
 *
 * @returns 表单校验与岗位保存任务
 */
async function submitForm(): Promise<void> {
  if (!await validForm(postRef.value)) return
  const editing: boolean = form.value.postId != null
  await (editing ? updatePost : addPost)(form.value)
  modal.msgSuccess(editing ? "修改成功" : "新增成功")
  open.value = false
  getList()
}

/**
 * 确认后删除指定岗位，成功后重新查询列表。
 *
 * @param postIds - 单个岗位编号或批量选中的编号数组
 * @returns 删除确认和请求处理任务
 */
function handleDelete(postIds: string[]): Promise<void> {
  reset()
  return modal.confirm('是否确认删除岗位编号为"' + postIds + '"的数据项？', '删除').then(function (): Promise<R<void>> {
    return delPost(postIds)
  }).then((): void => {
    getList()
    modal.msgSuccess("删除成功")
  }).catch((): void => {
  })
}

/**
 * 按当前筛选条件导出岗位并下载 Excel 文件。
 *
 * @returns 岗位文件下载任务
 */
function handleExport(): Promise<void> {
  return download("system/post/export", {
    ...queryParams.value
  }, `post_${new Date().getTime()}.xlsx`)
}

getList()
</script>
