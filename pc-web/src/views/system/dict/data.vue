<template>
  <div class="app-container">
    <table-filters :loading="loading" ref="queryRef" v-show="showSearch" resource="data" :model="queryParams" :types="typeOptions" :dicts="{sys_normal_disable, sys_yes_no}"
                   @search="handleQuery" @reset="resetQuery"/>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5" v-hasPermi="['system:dict:add']">
        <async-button kind="add" :disabled="!dictStore.typeOptions || !queryParams.dictType" @click="handleAdd"/>
      </el-col>
      <el-col :span="1.5" v-hasPermi="['system:dict:export']">
        <async-button kind="export" :disabled="!dictStore.typeOptions || !queryParams.dictType" :action="handleExport"/>
      </el-col>
      <el-col :span="1.5">
        <async-button kind="close" @click="handleClose"/>
      </el-col>
      <el-col :span="1.5" v-hasPermi="['system:dict:query']">
        <async-button kind="changes" @click="router.push({path: '/system/data-changes/index', query: {dictId: route.params.dictId}})"/>
      </el-col>
      <el-col :span="1.5" v-hasPermi="['system:dict:remove']">
        <async-button kind="batchRemove" :disabled="!dictStore.typeOptions || multiple" :action="(): Promise<void> => handleDelete([...ids])"/>
      </el-col>
      <right-toolbar :columns="grid?.columnMenu" v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <virtual-table :reset-filters="queryRef?.resetApplied" :row-actions="rowActions" :failure="dictStore.typesFailure ?? failure" :keywords="keywords" @retry="getList"
                   table-id="system-dict-data" ref="grid" external-tools v-loading="loading" :data="dataList" row-key="dictCode" :columns="tableColumns"
                   @update:selection="handleSelectionChange">
      <template #dictLabel="{ row }">
        <span
            v-if="(!row.listClass || row.listClass === 'default') && !row.cssClass && !statusTone(row.dictLabel)">{{
            row.dictLabel
          }}</span>
        <el-tag v-else :type="row.listClass === 'default' ? undefined : row.listClass || undefined"
                :class="[row.cssClass, statusTone(row.dictLabel)]">{{ row.dictLabel }}
        </el-tag>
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

    <edit-dialog v-if="detailId" :model-value="true" title="字典数据详情" detail="data"
                 :detail-id="detailId" :load-detail="getData" :dicts="{sys_normal_disable, sys_yes_no, dictTypes: dictNames}" @cancel="detailId = undefined"/>

    <!-- 添加或修改参数配置对话框 -->
    <edit-dialog :title="title" v-model="open" :record="form" :submit="submitForm" @cancel="cancel">
      <el-form ref="dataRef" :model="form" :rules="rules" label-width="80px">
        <field-item label="字典类型">
          <el-input v-model="form.dictType" :disabled="true"/>
        </field-item>
        <field-item label="数据标签" prop="dictLabel">
          <el-input v-model="form.dictLabel" placeholder="请输入数据标签"/>
        </field-item>
        <field-item label="数据键值" prop="dictValue">
          <el-input v-model="form.dictValue" placeholder="请输入数据键值"/>
        </field-item>
        <field-item label="显示排序" prop="dictSort">
          <el-input-number v-model="form.dictSort" controls-position="right"/>
        </field-item>
        <field-item label="样式属性" prop="cssClass">
          <el-input v-model="form.cssClass" placeholder="请输入样式属性"/>
        </field-item>
        <field-item label="回显样式" prop="listClass">
          <el-select v-model="form.listClass">
            <el-option
                v-for="item in listClassOptions"
                :key="item.value"
                :label="item.label + '(' + item.value + ')'"
                :value="item.value"
            ></el-option>
          </el-select>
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
  </div>
</template>

<script setup lang="ts" name="Data">
import type {RouteLocationNormalizedLoaded, Router, RouteRecordNameGeneric, RouteMeta, NavigationFailure} from 'vue-router'
import type {FormRules, FormInstance} from 'element-plus'
import type {PageRes, R, TableColumn, RowActions, FilterControls} from '@/types'
import type {Ref, ComputedRef, ToRefs, TemplateRef} from 'vue'
import type {DictOption} from '@/store/modules/dict'
import {statusTone} from '@shared/button-actions'
import tab from '@/plugins/tab'
import {download} from '@/utils/request'
import {DEFAULT_PAGINATION, FIRST_PAGE} from '@shared/constants/pagination'
import {parseTime, useTableQuery} from '@/utils/ruoyi'
import {sortOrderRule} from '@/utils/validate'
import {checkPermi} from '@/utils/permission'
import modal, {validForm} from '@/plugins/modal'
import type {TableColumnMenu} from '@/types/api/common'
import useDictStore from '@/store/modules/dict'
import {addData, delData, getData, listData, updateData} from "@/api/system/dict/data"
import type {DictDataQueryParams, SysDictData, SysDictType} from '@/types/api/system/dict'

/** 字典项的回显样式选项。 */
interface ListClassOption {
  /**
   * 标签样式标识。
   *
   * @see {@link listClassOptions}
   */
  value: string
  /** 样式的中文名称 */
  label: string
}

const router: Router = useRouter()
const detailId: Ref<string | undefined> = ref<string>()
const canQuery: ComputedRef<boolean> = computed<boolean>((): boolean => checkPermi(['system:dict:query']))
/**
 * 按当前权限和记录状态生成字典数据行操作。
 *
 * @param row - 当前字典数据记录
 * @returns 可用的操作及对应的处理函数
 */
function rowActions(row: SysDictData): RowActions {
  return {
    detail: canQuery.value && ((): void => {
      reset()
      detailId.value = row.dictCode
    }),
    edit: canQuery.value && checkPermi(['system:dict:edit']) && ((): Promise<void> => handleUpdate(row)),
    history: canQuery.value && ((): Promise<void | NavigationFailure | undefined> => router.push({path: '/system/data-changes/index/' + row.dictCode, query: {dictId: route.params.dictId}})),
    remove: checkPermi(['system:dict:remove']) && ((): Promise<void> => handleDelete([row.dictCode!]))
  }
}

const grid: Ref<{columnMenu: TableColumnMenu} | undefined> = ref<{columnMenu: TableColumnMenu}>()
/** 字典数据列表的列定义及行操作布局。 */
const tableColumns: TableColumn[] = [
  ...(checkPermi(['system:dict:remove']) ? [{key: 'selection', weight: 0.46}] : []),
  {key: 'dictCode', title: '字典编码'},
  {key: 'dictLabel', title: '字典标签', weight: 1.3},
  {key: 'dictValue', title: '字典键值'},
  {key: 'dictSort', title: '字典排序'},
  {key: 'status', title: '状态', weight: 0.78},
  {key: 'remark', title: '备注', weight: 1.3},
  {key: 'createTime', title: '创建时间', weight: 1.65},
  {key: 'actions', title: '操作', weight: 1.94}
]

const dataRef: TemplateRef<FormInstance> = useTemplateRef<FormInstance>('dataRef')
const queryRef: TemplateRef<FilterControls> = useTemplateRef<FilterControls>('queryRef')
const {sys_normal_disable, sys_yes_no}: Record<"sys_normal_disable" | "sys_yes_no", ComputedRef<DictOption[]>> = useDict("sys_normal_disable", "sys_yes_no")

const dataList: Ref<SysDictData[]> = ref<SysDictData[]>([])
const open: Ref<boolean> = ref<boolean>(false)
const {loading: listLoading, failure, keywords, loadTable}: ReturnType<typeof useTableQuery> = useTableQuery()
const showSearch: Ref<boolean> = ref<boolean>(true)
const ids: Ref<string[]> = ref<string[]>([])
const multiple: Ref<boolean> = ref<boolean>(true)
const total: Ref<number> = ref<number>(0)
const title: Ref<string> = ref<string>("")
const defaultDictType: Ref<string> = ref<string>("")
const dictStore: ReturnType<typeof useDictStore> = useDictStore()
const loading: ComputedRef<boolean> = computed<boolean>((): boolean => listLoading.value || dictStore.typesLoading)
const typeOptions: ComputedRef<SysDictType[]> = computed<SysDictType[]>((): SysDictType[] => dictStore.typeOptions ?? [])
/** 字典类型选择器使用的选项。 */
type DictChoice = {
  /** 字典类型标识 */
  value?: string,
  /** 字典类型名称 */
  label?: string
}
const dictNames: ComputedRef<DictChoice[]> = computed<DictChoice[]>((): DictChoice[] => typeOptions.value.map((item: SysDictType): DictChoice => ({value: item.dictType, label: item.dictName})))
const route: RouteLocationNormalizedLoaded = useRoute()
/** 由路由传入的字典类型主键。 */
const dictId: string = String(route.params.dictId)
/** 进入字典数据页时保留的路由信息，供后续维护页签。 */
const dataPage: { path: string; name: RouteRecordNameGeneric; meta: RouteMeta } = {path: route.path, name: route.name, meta: route.meta}
// 数据标签回显样式
/**
 * 字典项可用的标签回显样式和显示名称。
 *
 * @see [DictListClass.value](../../../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/DictListClass.java)
 */
const listClassOptions: Ref<ListClassOption[]> = ref<ListClassOption[]>([
  {value: 'default', label: "默认"},
  {value: 'primary', label: "主要"},
  {value: 'success', label: "成功"},
  {value: 'info', label: "信息"},
  {value: 'warning', label: "警告"},
  {value: 'danger', label: "危险"}
])

/** 字典数据管理页的表单与筛选状态。 */
type FormState = {
  /** 正在编辑的字典数据资料 */
  form: SysDictData,
  /** 字典数据表单校验规则 */
  rules: FormRules,
  /** 字典数据列表筛选条件 */
  queryParams: DictDataQueryParams
}
const data: FormState = reactive<FormState>({
  form: {} as SysDictData,
  queryParams: {
    ...DEFAULT_PAGINATION,
    dictType: undefined,
    dictLabel: undefined,
    status: undefined
  } as DictDataQueryParams,
  rules: {
    dictLabel: [{required: true, whitespace: true, message: "数据标签不能为空", trigger: 'blur'}],
    dictValue: [{required: true, whitespace: true, message: "数据键值不能为空", trigger: 'blur'}],
    dictSort: [sortOrderRule]
  }
})

const {queryParams, form, rules}: ToRefs<typeof data> = toRefs(data)

// 路由和关联关系都使用稳定 ID，编码只用于查询和展示。
watch((): SysDictType[] | undefined => dictStore.typeOptions, (options: SysDictType[] | undefined, previous: SysDictType[] | undefined): void => {
  if (!options) {
    dataList.value = []
    total.value = 0
    return
  }
  const initial: SysDictType | undefined = options.find((item: SysDictType): boolean => item.dictId === dictId)
  if (!initial?.dictType) {
    if (route.path === dataPage.path) handleClose()
    else void tab.closePage(dataPage)
    return
  }
  defaultDictType.value = initial.dictType
  const currentId: string | undefined = previous?.find((item: SysDictType): boolean => item.dictType === queryParams.value.dictType)?.dictId
  const type: string = options.find((item: SysDictType): boolean => item.dictId === currentId)?.dictType ?? initial.dictType
  if (previous && queryParams.value.dictType === type) return
  queryParams.value.dictType = type
  handleQuery()
}, {immediate: true})

/**
 * 优先加载缺失的字典类型选项，选项就绪后按条件分页查询字典项。
 *
 * @returns 字典类型或数据列表加载任务
 */
function getList(): Promise<void> {
  if (!dictStore.typeOptions) return dictStore.loadTypes()
  return loadTable<PageRes<SysDictData>>(queryParams.value, (): Promise<PageRes<SysDictData>> => listData(queryParams.value), (response: PageRes<SysDictData>): void => {
    dataList.value = response.data
    total.value = response.total
  }, (): void => {
    dataList.value = []
    total.value = 0
  })
}

/** 关闭字典数据编辑对话框并重置表单。 */
function cancel(): void {
  open.value = false
  reset()
}

// 离开缓存页时更换表单对象，废弃尚未返回的编辑请求。
onDeactivated(cancel)

/** 恢复字典数据表单默认值，更换草稿以作废未返回的详情请求。 */
function reset(): void {
  form.value = {
    dictCode: undefined,
    dictLabel: undefined,
    dictValue: undefined,
    cssClass: undefined,
    listClass: 'default',
    dictSort: 0,
    status: '0',
    remark: undefined
  }
  dataRef.value?.resetFields()
}

/** 将字典数据查询切回第一页并应用当前筛选条件。 */
function handleQuery(): void {
  queryParams.value.pageNum = FIRST_PAGE
  getList()
}

/** 关闭字典数据页签并返回字典类型列表。 */
function handleClose(): void {
  const obj: { path: string } = {path: "/system/dict"}
  tab.closeOpenPage(obj)
}

/** 重置筛选并恢复进入页面时的字典类型，从第一页查询。 */
function resetQuery(): void {
  queryRef.value?.resetFields()
  queryParams.value.dictType = defaultDictType.value
  handleQuery()
}

/** 打开新增字典项表单并沿用当前筛选的字典类型。 */
function handleAdd(): void {
  reset()
  open.value = true
  title.value = "添加字典数据"
  form.value.dictType = queryParams.value.dictType
}

/**
 * 收集勾选的字典数据编号并更新批量操作按钮状态。
 *
 * @param selection - 表格当前选中的字典数据记录
 */
function handleSelectionChange(selection: SysDictData[]): void {
  ids.value = selection.map((item: SysDictData): string => item.dictCode!)
  multiple.value = !selection.length
}

/**
 * 读取字典数据详情，草稿仍有效时回填并打开编辑表单。
 *
 * @param row - 选中的字典数据记录
 * @returns 字典数据详情加载和表单回填任务
 */
function handleUpdate(row: SysDictData): Promise<void> {
  reset()
  const dictCode: string = row.dictCode!
  const draft: typeof form.value = form.value
  return getData(dictCode).then((response: R<SysDictData>): void => {
    if (draft !== form.value) return
    form.value = response.data!
    open.value = true
    title.value = "修改字典数据"
  })
}

/**
 * 校验并保存字典项，刷新字典选项缓存和列表。
 *
 * @returns 字典项校验和保存任务
 */
async function submitForm(): Promise<void> {
  if (!await validForm(dataRef.value)) return
  const editing: boolean = form.value.dictCode != null
  await (editing ? updateData : addData)(form.value)
  void dictStore.refreshDict(queryParams.value.dictType!)
  modal.msgSuccess(editing ? "修改成功" : "新增成功")
  open.value = false
  getList()
}

/**
 * 确认后删除指定字典数据，成功后重新查询列表。
 *
 * @param dictCodes - 单个字典数据编号或批量选中的编号数组
 * @returns 删除确认和请求处理任务
 */
function handleDelete(dictCodes: string[]): Promise<void> {
  reset()
  return modal.confirm('是否确认删除字典编码为"' + dictCodes + '"的数据项？', '删除').then(function (): Promise<R<void>> {
    return delData(dictCodes)
  }).then((): void => {
    getList()
    modal.msgSuccess("删除成功")
    void dictStore.refreshDict(queryParams.value.dictType!)
  }).catch((): void => {
  })
}

/**
 * 按当前筛选条件导出字典数据并下载 Excel 文件。
 *
 * @returns 字典数据文件下载任务
 */
function handleExport(): Promise<void> {
  return download("system/dict/data/export", {
    ...queryParams.value
  }, `dict_data_${new Date().getTime()}.xlsx`)
}

void dictStore.loadTypes()
</script>
