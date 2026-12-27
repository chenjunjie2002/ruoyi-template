<template>
  <div class="app-container">
    <table-filters :loading="loading" ref="queryRef" v-show="showSearch" resource="dict" :model="queryParams" :dicts="{sys_normal_disable}"
                   @search="handleQuery" @reset="resetQuery"/>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5" v-hasPermi="['system:dict:add']">
        <async-button kind="add" @click="handleAdd"/>
      </el-col>
      <el-col :span="1.5" v-hasPermi="['system:dict:export']">
        <async-button kind="export" :action="handleExport"/>
      </el-col>
      <el-col :span="1.5" v-hasPermi="['system:dict:remove']">
        <async-button kind="refresh" :action="handleRefreshCache">刷新缓存</async-button>
      </el-col>
      <el-col :span="1.5" v-hasPermi="['system:dict:query']">
        <async-button kind="changes" @click="router.push('/system/dict-changes/index')"/>
      </el-col>
      <el-col :span="1.5" v-hasPermi="['system:dict:remove']">
        <async-button kind="batchRemove" :disabled="multiple" :action="(): Promise<void> => handleDelete([...ids])"/>
      </el-col>
      <right-toolbar :columns="grid?.columnMenu" v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <virtual-table :reset-filters="queryRef?.resetApplied" :row-actions="rowActions" :failure="failure" :keywords="keywords" @retry="getList"
                   table-id="system-dict" ref="grid" external-tools v-loading="loading" :data="typeList" row-key="dictId" :columns="tableColumns"
                   @update:selection="handleSelectionChange">
      <template #dictType="{ row }">
        <el-button link type="primary" @click="handleViewData(row)"><match-text :text="row.dictType" :keyword="keywords.dictType"/></el-button>
      </template>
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

    <edit-dialog v-if="detailId" :model-value="true" title="字典类型详情" detail="dict"
                 :detail-id="detailId" :load-detail="getType" :dicts="{sys_normal_disable}" @cancel="detailId = undefined"/>

    <!-- 添加或修改参数配置对话框 -->
    <edit-dialog :title="title" v-model="open" :record="form" :submit="submitForm" @cancel="cancel">
      <el-form ref="dictRef" :model="form" :rules="rules" label-width="100px">
        <field-item label="字典名称" prop="dictName">
          <el-input v-model="form.dictName" placeholder="请输入字典名称"/>
        </field-item>
        <field-item label="字典类型" prop="dictType"
                    hint='数据存储中的Key值，如：sys_user_sex'>
          <el-input v-model="form.dictType" placeholder="请输入字典类型"/>
        </field-item>
        <field-item label="状态" prop="status">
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
          <el-input v-model="form.remark" type="textarea" placeholder="请输入内容"></el-input>
        </field-item>
      </el-form>
    </edit-dialog>

    <dict-data-drawer v-model:visible="drawerVisible" :row="drawerRow"/>
  </div>
</template>

<script setup lang="ts" name="Dict">
import type {Router, NavigationFailure} from 'vue-router'
import type {FormRules, FormInstance} from 'element-plus'
import type {PageRes, R, TableColumn, RowActions, FilterControls} from '@/types'
import type {Ref, ComputedRef, ToRefs, TemplateRef} from 'vue'
import type {DictOption} from '@/store/modules/dict'
import {statusTone} from '@shared/button-actions'
import tab from '@/plugins/tab'
import {download} from '@/utils/request'
import {DEFAULT_PAGINATION, FIRST_PAGE} from '@shared/constants/pagination'
import {parseTime, useTableQuery} from '@/utils/ruoyi'
import {checkPermi} from '@/utils/permission'
import modal, {validForm} from '@/plugins/modal'
import type {TableColumnMenu} from '@/types/api/common'
import DictDataDrawer from './detail.vue'
import useDictStore from '@/store/modules/dict'
import {addType, delType, getType, listType, refreshCache, updateType} from "@/api/system/dict/type"
import type {DictTypeQueryParams, SysDictType} from '@/types/api/system/dict'

const router: Router = useRouter()
const detailId: Ref<string | undefined> = ref<string>()
const canQuery: ComputedRef<boolean> = computed<boolean>((): boolean => checkPermi(['system:dict:query']))
/**
 * 按当前权限和记录状态生成字典类型行操作。
 *
 * @param row - 当前字典类型记录
 * @returns 可用的操作及对应的处理函数
 */
function rowActions(row: SysDictType): RowActions {
  return {
    detail: canQuery.value && ((): void => {
      reset()
      detailId.value = row.dictId
    }),
    edit: canQuery.value && checkPermi(['system:dict:edit']) && ((): Promise<void> => handleUpdate(row)),
    dictData: canQuery.value && ((): void => handleDataList(row)),
    history: canQuery.value && ((): Promise<void | NavigationFailure | undefined> => router.push('/system/dict-changes/index/' + row.dictId)),
    remove: checkPermi(['system:dict:remove']) && ((): Promise<void> => handleDelete([row.dictId!]))
  }
}

const grid: Ref<{columnMenu: TableColumnMenu} | undefined> = ref<{columnMenu: TableColumnMenu}>()
/** 字典类型列表的列定义及行操作布局。 */
const tableColumns: TableColumn[] = [
  ...(checkPermi(['system:dict:remove']) ? [{key: 'selection', weight: 0.46}] : []),
  {key: 'dictId', title: '字典编号'},
  {key: 'dictName', icon: 'dict', title: '字典名称'},
  {key: 'dictType', title: '字典类型', weight: 1.45},
  {key: 'status', title: '状态', weight: 0.78},
  {key: 'remark', title: '备注', weight: 1.3},
  {key: 'createTime', title: '创建时间', weight: 1.65},
  {key: 'actions', title: '操作', weight: 2.12}
]

const dictRef: TemplateRef<FormInstance> = useTemplateRef<FormInstance>('dictRef')
const queryRef: TemplateRef<FilterControls> = useTemplateRef<FilterControls>('queryRef')
const {sys_normal_disable}: Record<"sys_normal_disable", ComputedRef<DictOption[]>> = useDict("sys_normal_disable")

const typeList: Ref<SysDictType[]> = ref<SysDictType[]>([])
const open: Ref<boolean> = ref<boolean>(false)
const {loading, failure, keywords, loadTable}: ReturnType<typeof useTableQuery> = useTableQuery()
const showSearch: Ref<boolean> = ref<boolean>(true)
const ids: Ref<string[]> = ref<string[]>([])
const multiple: Ref<boolean> = ref<boolean>(true)
const total: Ref<number> = ref<number>(0)
const title: Ref<string> = ref<string>("")
const drawerVisible: Ref<boolean> = ref<boolean>(false)
const drawerRow: Ref<SysDictType> = ref<SysDictType>({})

/** 字典类型管理页的表单与筛选状态。 */
type FormState = {
  /** 正在编辑的字典类型资料 */
  form: SysDictType,
  /** 字典类型表单校验规则 */
  rules: FormRules,
  /** 字典类型列表筛选条件 */
  queryParams: DictTypeQueryParams
}
const data: FormState = reactive<FormState>({
  form: {} as SysDictType,
  queryParams: {
    ...DEFAULT_PAGINATION,
    dictName: undefined,
    dictType: undefined,
    status: undefined
  } as DictTypeQueryParams,
  rules: {
    dictName: [{required: true, whitespace: true, message: "字典名称不能为空", trigger: 'blur'}],
    dictType: [{required: true, whitespace: true, message: "字典类型不能为空", trigger: 'blur'}]
  },
})

const {queryParams, form, rules}: ToRefs<typeof data> = toRefs(data)

/**
 * 按当前筛选和分页条件查询字典类型，同步列表和总数。
 *
 * @returns 本次字典类型列表加载任务
 */
function getList(): Promise<void> {
  return loadTable<PageRes<SysDictType>>(queryParams.value, (): Promise<PageRes<SysDictType>> => listType(queryParams.value), (response: PageRes<SysDictType>): void => {
    typeList.value = response.data
    total.value = response.total
  }, (): void => {
    typeList.value = []
    total.value = 0
  })
}

/** 关闭字典类型编辑对话框并重置表单。 */
function cancel(): void {
  open.value = false
  reset()
}

// 离开缓存页时更换表单对象，废弃尚未返回的编辑请求。
onDeactivated(cancel)

/** 恢复字典类型表单默认值，更换草稿以作废未返回的详情请求。 */
function reset(): void {
  form.value = {
    dictId: undefined,
    dictName: undefined,
    dictType: undefined,
    status: '0',
    remark: undefined
  }
  dictRef.value?.resetFields()
}

/** 将字典类型查询切回第一页并应用当前筛选条件。 */
function handleQuery(): void {
  queryParams.value.pageNum = FIRST_PAGE
  getList()
}

/** 重置字典类型筛选表单并从第一页重新查询。 */
function resetQuery(): void {
  queryRef.value?.resetFields()
  handleQuery()
}

/** 恢复默认值并打开新增字典类型的表单。 */
function handleAdd(): void {
  reset()
  open.value = true
  title.value = "添加字典类型"
}

/**
 * 收集勾选的字典类型编号并更新批量操作按钮状态。
 *
 * @param selection - 表格当前选中的字典类型记录
 */
function handleSelectionChange(selection: SysDictType[]): void {
  ids.value = selection.map((item: SysDictType): string => item.dictId!)
  multiple.value = !selection.length
}

/**
 * 查看指定字典类型及其数据预览。
 *
 * @param row - 当前字典类型
 */
function handleViewData(row: SysDictType): void {
  reset()
  drawerRow.value = row
  drawerVisible.value = true
}

/**
 * 打开所选类型的字典数据管理页签。
 *
 * @param row - 包含类型主键的字典记录
 */
function handleDataList(row: SysDictType): void {
  tab.openPage("字典数据", '/system/dict-data/index/' + row.dictId)
}

/**
 * 读取字典类型详情，草稿仍有效时回填并打开编辑表单。
 *
 * @param row - 选中的字典类型记录
 * @returns 字典类型详情加载和表单回填任务
 */
function handleUpdate(row: SysDictType): Promise<void> {
  reset()
  const dictId: string = row.dictId!
  const draft: typeof form.value = form.value
  return getType(dictId).then((response: R<SysDictType>): void => {
    if (draft !== form.value) return
    form.value = response.data!
    open.value = true
    title.value = "修改字典类型"
  })
}

/**
 * 校验并保存字典类型，刷新字典缓存和列表。
 *
 * @returns 字典类型校验和保存任务
 */
async function submitForm(): Promise<void> {
  if (!await validForm(dictRef.value)) return
  const editing: boolean = form.value.dictId != null
  await (editing ? updateType : addType)(form.value)
  void useDictStore().refreshAll()
  modal.msgSuccess(editing ? "修改成功" : "新增成功")
  open.value = false
  getList()
}

/**
 * 确认后删除指定字典类型，成功后重新查询列表。
 *
 * @param dictIds - 单个字典类型编号或批量选中的编号数组
 * @returns 删除确认和请求处理任务
 */
function handleDelete(dictIds: string[]): Promise<void> {
  reset()
  return modal.confirm('是否确认删除字典编号为"' + dictIds + '"的数据项？', '删除').then(function (): Promise<R<void>> {
    return delType(dictIds)
  }).then((): void => {
    void useDictStore().refreshAll()
    getList()
    modal.msgSuccess("删除成功")
  }).catch((): void => {
  })
}

/**
 * 按当前筛选条件导出字典类型并下载 Excel 文件。
 *
 * @returns 字典类型文件下载任务
 */
function handleExport(): Promise<void> {
  return download("system/dict/type/export", {
    ...queryParams.value
  }, `dict_${new Date().getTime()}.xlsx`)
}

/**
 * 重建服务端字典缓存并触发前端字典选项刷新。
 *
 * @returns 服务端字典缓存刷新任务
 */
function handleRefreshCache(): Promise<void> {
  return refreshCache().then((): void => {
    modal.msgSuccess("刷新成功")
    void useDictStore().refreshAll()
  })
}

getList()
</script>
