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
        <async-button kind="batchRemove" :disabled="!dictStore.typeOptions || multiple" :action="() => handleDelete([...ids])"/>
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
import {statusTone} from '@shared/button-actions'
import tab from '@/plugins/tab'
import {download} from '@/utils/request'
import type {FormInstance} from 'element-plus'
import {parseTime, useTableQuery} from '@/utils/ruoyi'
import {sortOrderRule} from '@/utils/validate'
import {checkPermi} from '@/utils/permission'
import modal, {validForm} from '@/plugins/modal'
import type {TableColumnMenu} from '@/types/api/common'
import useDictStore from '@/store/modules/dict'
import {addData, delData, getData, listData, updateData} from "@/api/system/dict/data"
import type {DictDataQueryParams, SysDictData, SysDictType} from '@/types/api/system/dict'

interface ListClassOption {
  value: string
  label: string
}

const router = useRouter()
const detailId = ref<string>()
const canQuery = computed(() => checkPermi(['system:dict:query']))
function rowActions(row: SysDictData) {
  return {
    detail: canQuery.value && (() => {
      reset()
      detailId.value = row.dictCode
    }),
    edit: canQuery.value && checkPermi(['system:dict:edit']) && (() => handleUpdate(row)),
    history: canQuery.value && (() => router.push({path: '/system/data-changes/index/' + row.dictCode, query: {dictId: route.params.dictId}})),
    remove: checkPermi(['system:dict:remove']) && (() => handleDelete([row.dictCode!]))
  }
}

const grid = ref<{columnMenu: TableColumnMenu}>()
const tableColumns = [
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

const dataRef = useTemplateRef<FormInstance>('dataRef')
const queryRef = useTemplateRef('queryRef')
const {sys_normal_disable, sys_yes_no} = useDict("sys_normal_disable", "sys_yes_no")

const dataList = ref<SysDictData[]>([])
const open = ref<boolean>(false)
const {loading: listLoading, failure, keywords, loadTable} = useTableQuery()
const showSearch = ref<boolean>(true)
const ids = ref<string[]>([])
const multiple = ref<boolean>(true)
const total = ref<number>(0)
const title = ref<string>("")
const defaultDictType = ref<string>("")
const dictStore = useDictStore()
const loading = computed(() => listLoading.value || dictStore.typesLoading)
const typeOptions = computed(() => dictStore.typeOptions ?? [])
const dictNames = computed(() => typeOptions.value.map((item: SysDictType) => ({value: item.dictType, label: item.dictName})))
const route = useRoute()
const dictId = String(route.params.dictId)
const dataPage = {path: route.path, name: route.name, meta: route.meta}
// 数据标签回显样式
const listClassOptions = ref<ListClassOption[]>([
  {value: "default", label: "默认"},
  {value: "primary", label: "主要"},
  {value: "success", label: "成功"},
  {value: "info", label: "信息"},
  {value: "warning", label: "警告"},
  {value: "danger", label: "危险"}
])

const data = reactive({
  form: {} as SysDictData,
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    dictType: undefined,
    dictLabel: undefined,
    status: undefined
  } as DictDataQueryParams,
  rules: {
    dictLabel: [{required: true, whitespace: true, message: "数据标签不能为空", trigger: "blur"}],
    dictValue: [{required: true, whitespace: true, message: "数据键值不能为空", trigger: "blur"}],
    dictSort: [sortOrderRule]
  }
})

const {queryParams, form, rules} = toRefs(data)

// 路由和关联关系都使用稳定 ID，编码只用于查询和展示。
watch(() => dictStore.typeOptions, (options, previous) => {
  if (!options) {
    dataList.value = []
    total.value = 0
    return
  }
  const initial = options.find(item => item.dictId === dictId)
  if (!initial?.dictType) {
    if (route.path === dataPage.path) handleClose()
    else void tab.closePage(dataPage)
    return
  }
  defaultDictType.value = initial.dictType
  const currentId = previous?.find(item => item.dictType === queryParams.value.dictType)?.dictId
  const type = options.find(item => item.dictId === currentId)?.dictType ?? initial.dictType
  if (previous && queryParams.value.dictType === type) return
  queryParams.value.dictType = type
  handleQuery()
}, {immediate: true})

/** 查询字典数据列表 */
function getList() {
  if (!dictStore.typeOptions) return dictStore.loadTypes()
  return loadTable(queryParams.value, () => listData(queryParams.value), response => {
    dataList.value = response.data
    total.value = response.total
  }, () => {
    dataList.value = []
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
    dictCode: undefined,
    dictLabel: undefined,
    dictValue: undefined,
    cssClass: undefined,
    listClass: "default",
    dictSort: 0,
    status: "0",
    remark: undefined
  }
  dataRef.value?.resetFields()
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

/** 返回按钮操作 */
function handleClose() {
  const obj = {path: "/system/dict"}
  tab.closeOpenPage(obj)
}

/** 重置按钮操作 */
function resetQuery() {
  queryRef.value?.resetFields()
  queryParams.value.dictType = defaultDictType.value
  handleQuery()
}

/** 新增按钮操作 */
function handleAdd() {
  reset()
  open.value = true
  title.value = "添加字典数据"
  form.value.dictType = queryParams.value.dictType
}

/** 多选框选中数据 */
function handleSelectionChange(selection: SysDictData[]) {
  ids.value = selection.map(item => item.dictCode!)
  multiple.value = !selection.length
}

/** 修改按钮操作 */
function handleUpdate(row: SysDictData) {
  reset()
  const dictCode = row.dictCode!
  const draft = form.value
  return getData(dictCode).then(response => {
    if (draft !== form.value) return
    form.value = response.data!
    open.value = true
    title.value = "修改字典数据"
  })
}

/** 提交按钮 */
async function submitForm() {
  if (!await validForm(dataRef.value)) return
  const editing = form.value.dictCode != null
  await (editing ? updateData : addData)(form.value)
  void dictStore.refreshDict(queryParams.value.dictType!)
  modal.msgSuccess(editing ? "修改成功" : "新增成功")
  open.value = false
  getList()
}

/** 删除按钮操作 */
function handleDelete(dictCodes: string[]) {
  reset()
  return modal.confirm('是否确认删除字典编码为"' + dictCodes + '"的数据项？', '删除').then(function () {
    return delData(dictCodes)
  }).then(() => {
    getList()
    modal.msgSuccess("删除成功")
    void dictStore.refreshDict(queryParams.value.dictType!)
  }).catch(() => {
  })
}

/** 导出按钮操作 */
function handleExport() {
  return download("system/dict/data/export", {
    ...queryParams.value
  }, `dict_data_${new Date().getTime()}.xlsx`)
}

void dictStore.loadTypes()
</script>
