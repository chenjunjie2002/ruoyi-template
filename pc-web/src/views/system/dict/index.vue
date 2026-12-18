<template>
  <div class="app-container">
    <table-filters :loading="loading" ref="queryRef" v-show="showSearch" resource="dict" :model="queryParams" :dicts="{sys_normal_disable}"
                   @search="handleQuery" @reset="resetQuery"/>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
            type="primary"
            plain
            icon="Plus"
            @click="handleAdd"
            v-hasPermi="['system:dict:add']"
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
            v-hasPermi="['system:dict:edit']"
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
            v-hasPermi="['system:dict:remove']"
        >删除
        </async-button>
      </el-col>
      <el-col :span="1.5">
        <async-button
            type="warning"
            plain
            icon="Download"
            :action="handleExport"
            v-hasPermi="['system:dict:export']"
        >导出
        </async-button>
      </el-col>
      <el-col :span="1.5">
        <async-button
            type="danger"
            plain
            icon="Refresh"
            :action="handleRefreshCache"
            v-hasPermi="['system:dict:remove']"
        >刷新缓存
        </async-button>
      </el-col>
      <el-col :span="1.5" v-hasPermi="['system:dict:query']">
        <el-button type="primary" plain icon="Clock" @click="router.push('/system/dict-changes/index')">变更日志</el-button>
      </el-col>
      <right-toolbar :columns="grid?.columnMenu" v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <virtual-table :failure="failure" :keywords="keywords" @retry="getList"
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
      <template #actions="{ row }">
        <async-button aria-label="修改" title="修改" link type="primary" icon="Edit" :action="() => handleUpdate(row)" v-hasPermi="['system:dict:edit']">
          修改
        </async-button>
        <el-button aria-label="列表" title="列表" link type="info" icon="Operation" @click="handleDataList(row)"
                   v-hasPermi="['system:dict:edit']">列表
        </el-button>
        <async-button aria-label="删除" title="删除" link type="danger" icon="Delete" :action="() => handleDelete(row)"
                   v-hasPermi="['system:dict:remove']">删除
        </async-button>
        <el-tooltip content="变更历史" placement="top">
          <el-button aria-label="变更历史" link type="primary" icon="Clock" v-hasPermi="['system:dict:query']"
                     @click="router.push('/system/dict-changes/index/' + row.dictId)"/>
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

    <!-- 添加或修改参数配置对话框 -->
    <edit-dialog :title="title" v-model="open" :record="form" :submit="submitForm" @cancel="cancel">
      <el-form ref="dictRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="字典名称" prop="dictName">
          <el-input v-model="form.dictName" placeholder="请输入字典名称"/>
        </el-form-item>
        <el-form-item prop="dictType">
          <el-input v-model="form.dictType" placeholder="请输入字典类型"/>
          <template #label>
                 <span>
                   <el-tooltip content='数据存储中的Key值，如：sys_user_sex' placement="top">
                     <el-icon><question-filled/></el-icon>
                   </el-tooltip>
                   字典类型
                 </span>
          </template>
        </el-form-item>
        <el-form-item label="状态" prop="status">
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
          <el-input v-model="form.remark" type="textarea" placeholder="请输入内容"></el-input>
        </el-form-item>
      </el-form>
    </edit-dialog>

    <dict-data-drawer v-model:visible="drawerVisible" :row="drawerRow"/>
  </div>
</template>

<script setup lang="ts" name="Dict">
import {validForm} from '@/plugins/modal'
import {useTableQuery} from '@/utils/ruoyi'
import type {TableColumnMenu} from '@/types/api/common'
import DictDataDrawer from './detail.vue'
import useDictStore from '@/store/modules/dict'
import {addType, delType, getType, listType, refreshCache, updateType} from "@/api/system/dict/type"
import type {DictTypeQueryParams, SysDictType} from '@/types/api/system/dict'

const router = useRouter()
const grid = ref<{columnMenu: TableColumnMenu}>()
const tableColumns = [
  {key: 'selection', weight: 0.46},
  {key: 'dictId', title: '字典编号'},
  {key: 'dictName', icon: 'dict', title: '字典名称'},
  {key: 'dictType', title: '字典类型', weight: 1.45},
  {key: 'status', title: '状态', weight: 0.78},
  {key: 'remark', title: '备注', weight: 1.3},
  {key: 'createTime', title: '创建时间', weight: 1.65},
  {key: 'actions', title: '操作', weight: 2.12}
]

const {proxy} = getCurrentInstance()
const {sys_normal_disable} = useDict("sys_normal_disable")

const typeList = ref<SysDictType[]>([])
const open = ref<boolean>(false)
const {loading, failure, keywords, loadTable} = useTableQuery()
const showSearch = ref<boolean>(true)
const ids = ref<string[]>([])
const single = ref<boolean>(true)
const multiple = ref<boolean>(true)
const total = ref<number>(0)
const title = ref<string>("")
const drawerVisible = ref<boolean>(false)
const drawerRow = ref<SysDictType[]>([])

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
    dictName: [{required: true, message: "字典名称不能为空", trigger: "blur"}],
    dictType: [{required: true, message: "字典类型不能为空", trigger: "blur"}]
  },
})

const {queryParams, form, rules} = toRefs(data)

/** 查询字典类型列表 */
function getList() {
  return loadTable(queryParams.value, () => listType(queryParams.value), response => {
    typeList.value = response.rows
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

/** 表单重置 */
function reset() {
  form.value = {
    dictId: undefined,
    dictName: undefined,
    dictType: undefined,
    status: "0",
    remark: undefined
  }
  proxy.resetForm("dictRef")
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

/** 新增按钮操作 */
function handleAdd() {
  reset()
  open.value = true
  title.value = "添加字典类型"
}

/** 多选框选中数据 */
function handleSelectionChange(selection: SysDictType[]) {
  ids.value = selection.map(item => item.dictId!)
  single.value = selection.length != 1
  multiple.value = !selection.length
}

/** 字典数据抽屉 */
function handleViewData(row: SysDictType) {
  drawerRow.value = row
  drawerVisible.value = true
}

/** 字典数据列表页面 */
function handleDataList(row: SysDictType) {
  proxy.$tab.openPage("字典数据", '/system/dict-data/index/' + row.dictId)
}

/** 修改按钮操作 */
function handleUpdate(row?: SysDictType) {
  reset()
  const dictId = row?.dictId || ids.value[0]
  return getType(dictId).then(response => {
    form.value = response.data!
    open.value = true
    title.value = "修改字典类型"
  })
}

/** 提交按钮 */
async function submitForm() {
  if (!await validForm(proxy.$refs.dictRef)) return
  const editing = form.value.dictId != null
  await (editing ? updateType : addType)(form.value)
  proxy.$modal.msgSuccess(editing ? "修改成功" : "新增成功")
  open.value = false
  getList()
}

/** 删除按钮操作 */
function handleDelete(row?: SysDictType) {
  const dictIds = row?.dictId || ids.value
  return proxy.$modal.confirm('是否确认删除字典编号为"' + dictIds + '"的数据项？').then(function () {
    return delType(dictIds)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("删除成功")
  }).catch(() => {
  })
}

/** 导出按钮操作 */
function handleExport() {
  return proxy.download("system/dict/type/export", {
    ...queryParams.value
  }, `dict_${new Date().getTime()}.xlsx`)
}

/** 刷新缓存按钮操作 */
function handleRefreshCache() {
  return refreshCache().then(() => {
    proxy.$modal.msgSuccess("刷新成功")
    useDictStore().cleanDict()
  })
}

getList()
</script>
