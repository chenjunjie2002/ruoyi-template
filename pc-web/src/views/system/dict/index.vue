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
        <async-button kind="batchRemove" :disabled="multiple" :action="() => handleDelete([...ids])"/>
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
import {statusTone} from '@shared/button-actions'
import tab from '@/plugins/tab'
import {download} from '@/utils/request'
import type {FormInstance} from 'element-plus'
import {parseTime, useTableQuery} from '@/utils/ruoyi'
import {checkPermi} from '@/utils/permission'
import modal, {validForm} from '@/plugins/modal'
import type {TableColumnMenu} from '@/types/api/common'
import DictDataDrawer from './detail.vue'
import useDictStore from '@/store/modules/dict'
import {addType, delType, getType, listType, refreshCache, updateType} from "@/api/system/dict/type"
import type {DictTypeQueryParams, SysDictType} from '@/types/api/system/dict'

const router = useRouter()
const detailId = ref<string>()
const canQuery = computed(() => checkPermi(['system:dict:query']))
function rowActions(row: SysDictType) {
  return {
    detail: canQuery.value && (() => {
      reset()
      detailId.value = row.dictId
    }),
    edit: canQuery.value && checkPermi(['system:dict:edit']) && (() => handleUpdate(row)),
    dictData: canQuery.value && (() => handleDataList(row)),
    history: canQuery.value && (() => router.push('/system/dict-changes/index/' + row.dictId)),
    remove: checkPermi(['system:dict:remove']) && (() => handleDelete([row.dictId!]))
  }
}

const grid = ref<{columnMenu: TableColumnMenu}>()
const tableColumns = [
  ...(checkPermi(['system:dict:remove']) ? [{key: 'selection', weight: 0.46}] : []),
  {key: 'dictId', title: '字典编号'},
  {key: 'dictName', icon: 'dict', title: '字典名称'},
  {key: 'dictType', title: '字典类型', weight: 1.45},
  {key: 'status', title: '状态', weight: 0.78},
  {key: 'remark', title: '备注', weight: 1.3},
  {key: 'createTime', title: '创建时间', weight: 1.65},
  {key: 'actions', title: '操作', weight: 2.12}
]

const dictRef = useTemplateRef<FormInstance>('dictRef')
const queryRef = useTemplateRef('queryRef')
const {sys_normal_disable} = useDict("sys_normal_disable")

const typeList = ref<SysDictType[]>([])
const open = ref<boolean>(false)
const {loading, failure, keywords, loadTable} = useTableQuery()
const showSearch = ref<boolean>(true)
const ids = ref<string[]>([])
const multiple = ref<boolean>(true)
const total = ref<number>(0)
const title = ref<string>("")
const drawerVisible = ref<boolean>(false)
const drawerRow = ref<SysDictType>({})

const data = reactive({
  form: {} as SysDictType,
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    dictName: undefined,
    dictType: undefined,
    status: undefined
  } as DictTypeQueryParams,
  rules: {
    dictName: [{required: true, whitespace: true, message: "字典名称不能为空", trigger: "blur"}],
    dictType: [{required: true, whitespace: true, message: "字典类型不能为空", trigger: "blur"}]
  },
})

const {queryParams, form, rules} = toRefs(data)

/** 查询字典类型列表 */
function getList() {
  return loadTable(queryParams.value, () => listType(queryParams.value), response => {
    typeList.value = response.data
    total.value = response.total
  }, () => {
    typeList.value = []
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
    dictId: undefined,
    dictName: undefined,
    dictType: undefined,
    status: "0",
    remark: undefined
  }
  dictRef.value?.resetFields()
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

/** 新增按钮操作 */
function handleAdd() {
  reset()
  open.value = true
  title.value = "添加字典类型"
}

/** 多选框选中数据 */
function handleSelectionChange(selection: SysDictType[]) {
  ids.value = selection.map(item => item.dictId!)
  multiple.value = !selection.length
}

/** 字典数据抽屉 */
function handleViewData(row: SysDictType) {
  reset()
  drawerRow.value = row
  drawerVisible.value = true
}

/** 字典数据列表页面 */
function handleDataList(row: SysDictType) {
  tab.openPage("字典数据", '/system/dict-data/index/' + row.dictId)
}

/** 修改按钮操作 */
function handleUpdate(row: SysDictType) {
  reset()
  const dictId = row.dictId!
  const draft = form.value
  return getType(dictId).then(response => {
    if (draft !== form.value) return
    form.value = response.data!
    open.value = true
    title.value = "修改字典类型"
  })
}

/** 提交按钮 */
async function submitForm() {
  if (!await validForm(dictRef.value)) return
  const editing = form.value.dictId != null
  await (editing ? updateType : addType)(form.value)
  void useDictStore().refreshAll()
  modal.msgSuccess(editing ? "修改成功" : "新增成功")
  open.value = false
  getList()
}

/** 删除按钮操作 */
function handleDelete(dictIds: string[]) {
  reset()
  return modal.confirm('是否确认删除字典编号为"' + dictIds + '"的数据项？', '删除').then(function () {
    return delType(dictIds)
  }).then(() => {
    void useDictStore().refreshAll()
    getList()
    modal.msgSuccess("删除成功")
  }).catch(() => {
  })
}

/** 导出按钮操作 */
function handleExport() {
  return download("system/dict/type/export", {
    ...queryParams.value
  }, `dict_${new Date().getTime()}.xlsx`)
}

/** 刷新缓存按钮操作 */
function handleRefreshCache() {
  return refreshCache().then(() => {
    modal.msgSuccess("刷新成功")
    void useDictStore().refreshAll()
  })
}

getList()
</script>
