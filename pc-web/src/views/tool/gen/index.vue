<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch">
      <el-form-item label="表名称" prop="tableName">
        <el-input
            v-model="queryParams.tableName"
            placeholder="请输入表名称"
            clearable
            @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="表描述" prop="tableComment">
        <el-input
            v-model="queryParams.tableComment"
            placeholder="请输入表描述"
            clearable
            @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="创建时间">
        <el-date-picker
            v-model="dateRange"
            value-format="YYYY-MM-DD"
            type="daterange"
            range-separator="-"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
        ></el-date-picker>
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
            icon="Download"
            :disabled="multiple"
            @click="handleGenTable"
            v-hasPermi="['tool:gen:code']"
        >生成
        </el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
            type="info"
            plain
            icon="Upload"
            @click="openImportTable"
            v-hasPermi="['tool:gen:import']"
        >导入
        </el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
            type="success"
            plain
            icon="Edit"
            :disabled="single"
            @click="handleEditTable"
            v-hasPermi="['tool:gen:edit']"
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
            v-hasPermi="['tool:gen:remove']"
        >删除
        </el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <virtual-table v-loading="loading" :data="tableList" row-key="tableId" :columns="tableColumns"
                   :sort-by="{key: queryParams.orderByColumn || defaultSort.prop, order: queryParams.isAsc === 'ascending' ? 'asc' : 'desc'}"
                   @sort-change="handleSortChange" @update:selection="handleSelectionChange">
      <template #index="{ index }">
        <span>{{ (queryParams.pageNum - 1) * queryParams.pageSize + index + 1 }}</span>
      </template>
      <template #actions="{ row }">
        <el-tooltip content="预览" placement="top">
          <el-button aria-label="预览" link type="primary" icon="View" @click="handlePreview(row)"
                     v-hasPermi="['tool:gen:preview']"></el-button>
        </el-tooltip>
        <el-tooltip content="编辑" placement="top">
          <el-button aria-label="编辑" link type="primary" icon="Edit" @click="handleEditTable(row)"
                     v-hasPermi="['tool:gen:edit']"></el-button>
        </el-tooltip>
        <el-tooltip content="删除" placement="top">
          <el-button aria-label="删除" link type="danger" icon="Delete" @click="handleDelete(row)"
                     v-hasPermi="['tool:gen:remove']"></el-button>
        </el-tooltip>
        <el-tooltip content="同步" placement="top">
          <el-button aria-label="同步" link type="success" icon="Refresh" @click="handleSynchDb(row)"
                     v-hasPermi="['tool:gen:edit']"></el-button>
        </el-tooltip>
        <el-tooltip content="生成代码" placement="top">
          <el-button aria-label="生成代码" link type="warning" icon="Download" @click="handleGenTable(row)"
                     v-hasPermi="['tool:gen:code']"></el-button>
        </el-tooltip>
      </template>
    </virtual-table>
    <pagination
        v-show="total>0"
        :total="total"
        v-model:page="queryParams.pageNum"
        v-model:limit="queryParams.pageSize"
        @pagination="getList"
    />
    <!-- 预览界面 -->
    <el-dialog :title="preview.title" v-model="preview.open" append-to-body class="scrollbar">
      <el-tabs v-model="preview.activeName">
        <el-tab-pane
            v-for="(value, key) in preview.data"
            :label="String(key).substring(String(key).lastIndexOf('/')+1,String(key).indexOf('.vm'))"
            :name="String(key).substring(String(key).lastIndexOf('/')+1,String(key).indexOf('.vm'))"
            :key="value"
        >
          <el-link underline="never" icon="DocumentCopy" v-copyText="value" v-copyText:callback="copyTextSuccess"
                   style="float:right">&nbsp;复制
          </el-link>
          <pre>{{ value }}</pre>
        </el-tab-pane>
      </el-tabs>
    </el-dialog>
    <import-table ref="importRef" @ok="handleQuery"/>
  </div>
</template>

<script setup lang="ts" name="Gen">
import {delTable, genCode, listTable, previewTable, synchDb} from "@/api/tool/gen"
import importTable from "./importTable.vue"
import type {GenQueryParams, GenTable} from '@/types/api/tool/gen'

const tableColumns = [
  {key: 'selection', weight: 0.46},
  {key: 'index', title: '序号', weight: 0.62},
  {key: 'tableName', icon: 'tree-table', title: '表名称'},
  {key: 'tableComment', title: '表描述'},
  {key: 'className', title: '实体'},
  {key: 'createTime', title: '创建时间', weight: 1.65, sortable: true},
  {key: 'updateTime', title: '更新时间', weight: 1.65, sortable: true},
  {key: 'actions', title: '操作', weight: 1.9}
]

const route = useRoute()
const {proxy} = getCurrentInstance()

const tableList = ref<GenTable[]>([])
const loading = ref<boolean>(true)
const showSearch = ref<boolean>(true)
const ids = ref<number[]>([])
const single = ref<boolean>(true)
const multiple = ref<boolean>(true)
const total = ref<number>(0)
const tableNames = ref<string[]>([])
const dateRange = ref<string[]>([])
const uniqueId = ref<string>("")
const defaultSort = ref({prop: "createTime", order: "descending"})

const data = reactive({
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    tableName: undefined,
    tableComment: undefined,
    orderByColumn: defaultSort.value.prop,
    isAsc: defaultSort.value.order
  } as GenQueryParams,
  preview: {
    open: false,
    title: "代码预览",
    data: {},
    activeName: "domain.java"
  }
})

const {queryParams, preview} = toRefs(data)

onActivated(() => {
  const time = route.query.t
  if (time != null && time != uniqueId.value) {
    uniqueId.value = time
    queryParams.value.pageNum = Number(route.query.pageNum)
    dateRange.value = []
    proxy.resetForm("queryForm")
    getList()
  }
})

/** 查询表集合 */
function getList() {
  loading.value = true
  listTable(proxy.addDateRange(queryParams.value, dateRange.value)).then(response => {
    tableList.value = response.rows
    total.value = response.total
    loading.value = false
  })
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

/** 生成代码操作 */
function handleGenTable(row: GenTable) {
  const tbNames = row.tableName || tableNames.value
  if (tbNames == "") {
    proxy.$modal.msgError("请选择要生成的数据")
    return
  }
  if (row.genType === "1") {
    genCode(row.tableName!).then(() => {
      proxy.$modal.msgSuccess("成功生成到自定义路径：" + row.genPath)
    })
  } else {
    const zipName = Array.isArray(tbNames) ? "ruoyi.zip" : tbNames + ".zip"
    proxy.$download.zip("/tool/gen/batchGenCode?tables=" + tbNames, zipName)
  }
}

/** 同步数据库操作 */
function handleSynchDb(row: GenTable) {
  const tableName = row.tableName
  proxy.$modal.confirm('确认要强制同步"' + tableName + '"表结构吗？').then(function () {
    return synchDb(tableName!)
  }).then(() => {
    proxy.$modal.msgSuccess("同步成功")
  }).catch(() => {
  })
}

/** 打开导入表弹窗 */
function openImportTable() {
  proxy.$refs["importRef"].show()
}

/** 重置按钮操作 */
function resetQuery() {
  dateRange.value = []
  proxy.resetForm("queryRef")
  queryParams.value.pageNum = 1
  handleSortChange(defaultSort.value)
}

/** 预览按钮 */
function handlePreview(row: GenTable) {
  previewTable(row.tableId!).then(response => {
    preview.value.data = response.data
    preview.value.open = true
    preview.value.activeName = "domain.java"
  })
}

/** 复制代码成功 */
function copyTextSuccess() {
  proxy.$modal.msgSuccess("复制成功")
}

// 多选框选中数据
function handleSelectionChange(selection: GenTable[]) {
  ids.value = selection.map(item => item.tableId)
  tableNames.value = selection.map(item => item.tableName)
  single.value = selection.length != 1
  multiple.value = !selection.length
}

/** 排序触发事件 */
function handleSortChange(column: any) {
  queryParams.value.orderByColumn = column.prop
  queryParams.value.isAsc = column.order
  getList()
}

/** 修改按钮操作 */
function handleEditTable(row?: GenTable) {
  const tableId = row?.tableId || ids.value[0]
  const tableName = row?.tableName || tableNames.value[0]
  const params = {pageNum: queryParams.value.pageNum}
  proxy.$tab.openPage("修改[" + tableName + "]生成配置", '/tool/gen-edit/index/' + tableId, params)
}

/** 删除按钮操作 */
function handleDelete(row?: GenTable) {
  const tableIds = row?.tableId || ids.value
  proxy.$modal.confirm('是否确认删除表编号为"' + tableIds + '"的数据项？').then(function () {
    return delTable(tableIds)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("删除成功")
  }).catch(() => {
  })
}

getList()
</script>
