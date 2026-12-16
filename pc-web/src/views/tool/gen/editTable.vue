<template>
  <el-card>
    <el-tabs v-model="activeName">
      <el-tab-pane label="基本信息" name="basic">
        <basic-info-form ref="basicInfo" :info="info"/>
      </el-tab-pane>
      <el-tab-pane label="字段信息" name="columnInfo">
        <virtual-table table-id="tool-gen-editTable" :data="columns" row-key="columnId" :columns="tableColumns" wide
                       :row-props="dragRowProps">
          <template #index="{ row, index }">
            <span class="drag-handle" tabindex="0" draggable="true" @dragstart="startDrag($event, row)"
                  @dragend="endDrag" @keydown.alt.up.prevent="moveColumn(row, index - 1)"
                  @keydown.alt.down.prevent="moveColumn(row, index + 1)">
              {{ index + 1 }}
            </span>
          </template>
          <template #columnName="{ row }">
            <span class="drag-handle" draggable="true" :title="row.columnName"
                  @dragstart="startDrag($event, row)" @dragend="endDrag">{{ row.columnName }}</span>
          </template>
          <template #columnComment="{ row }">
            <el-input v-model="row.columnComment"></el-input>
          </template>
          <template #javaType="{ row }">
            <el-select v-model="row.javaType">
              <el-option label="Long" value="Long"/>
              <el-option label="String" value="String"/>
              <el-option label="Integer" value="Integer"/>
              <el-option label="Double" value="Double"/>
              <el-option label="BigDecimal" value="BigDecimal"/>
              <el-option label="Date" value="Date"/>
              <el-option label="Boolean" value="Boolean"/>
            </el-select>
          </template>
          <template #javaField="{ row }">
            <el-input v-model="row.javaField"></el-input>
          </template>
          <template #isInsert="{ row }">
            <el-radio-group v-model="row.isInsert" aria-label="插入" class="table-status">
              <el-radio value="1">是</el-radio>
              <el-radio value="0">否</el-radio>
            </el-radio-group>
          </template>
          <template #isEdit="{ row }">
            <el-radio-group v-model="row.isEdit" aria-label="编辑" class="table-status">
              <el-radio value="1">是</el-radio>
              <el-radio value="0">否</el-radio>
            </el-radio-group>
          </template>
          <template #isList="{ row }">
            <el-radio-group v-model="row.isList" aria-label="列表" class="table-status">
              <el-radio value="1">是</el-radio>
              <el-radio value="0">否</el-radio>
            </el-radio-group>
          </template>
          <template #isQuery="{ row }">
            <el-radio-group v-model="row.isQuery" aria-label="查询" class="table-status">
              <el-radio value="1">是</el-radio>
              <el-radio value="0">否</el-radio>
            </el-radio-group>
          </template>
          <template #queryType="{ row }">
            <el-select v-model="row.queryType">
              <el-option label="=" value="EQ"/>
              <el-option label="!=" value="NE"/>
              <el-option label=">" value="GT"/>
              <el-option label=">=" value="GTE"/>
              <el-option label="<" value="LT"/>
              <el-option label="<=" value="LTE"/>
              <el-option label="LIKE" value="LIKE"/>
              <el-option label="BETWEEN" value="BETWEEN"/>
            </el-select>
          </template>
          <template #isRequired="{ row }">
            <el-radio-group v-model="row.isRequired" aria-label="必填" class="table-status">
              <el-radio value="1">是</el-radio>
              <el-radio value="0">否</el-radio>
            </el-radio-group>
          </template>
          <template #htmlType="{ row }">
            <el-select v-model="row.htmlType">
              <el-option label="文本框" value="input"/>
              <el-option label="文本域" value="textarea"/>
              <el-option label="下拉框" value="select"/>
              <el-option label="单选框" value="radio"/>
              <el-option label="复选框" value="checkbox"/>
              <el-option label="日期控件" value="datetime"/>
              <el-option label="图片上传" value="imageUpload"/>
              <el-option label="文件上传" value="fileUpload"/>
              <el-option label="富文本控件" value="editor"/>
            </el-select>
          </template>
          <template #dictType="{ row }">
            <el-select v-model="row.dictType" clearable filterable placeholder="请选择">
              <el-option
                  v-for="dict in dictOptions"
                  :key="dict.dictType"
                  :label="dict.dictName"
                  :value="dict.dictType">
                <span style="float: left">{{ dict.dictName }}</span>
                <span style="float: right; color: var(--admin-muted); font-size: 13px">{{ dict.dictType }}</span>
              </el-option>
            </el-select>
          </template>
        </virtual-table>
      </el-tab-pane>
      <el-tab-pane label="生成信息" name="genInfo">
        <gen-info-form ref="genInfo" :info="info" :tables="tables"/>
      </el-tab-pane>
    </el-tabs>
    <el-row class="table-footer" justify="center">
      <el-button type="primary" @click="submitForm()">提交</el-button>
      <el-button @click="close()">返回</el-button>
    </el-row>
  </el-card>
</template>

<script setup lang="ts" name="GenEdit">
import {getGenTable, updateGenTable} from "@/api/tool/gen"
import {optionselect as getDictOptionselect} from "@/api/system/dict/type"
import type {GenTableInfoResult} from '@/types/api/tool/gen'
import BasicInfoForm from "./basicInfoForm.vue"
import GenInfoForm from "./genInfoForm.vue"

const tableColumns = [
  {key: 'index', title: '序号', weight: 0.62, class: 'allowDrag'},
  {key: 'columnName', title: '字段列名', weight: 1.35, align: 'left', class: 'allowDrag'},
  {key: 'columnComment', title: '字段描述', weight: 1.5},
  {key: 'columnType', title: '物理类型', weight: 1.05},
  {key: 'javaType', title: 'Java类型', weight: 1.55},
  {key: 'javaField', title: 'java属性', weight: 1.4},
  {key: 'isInsert', title: '插入'},
  {key: 'isEdit', title: '编辑'},
  {key: 'isList', title: '列表'},
  {key: 'isQuery', title: '查询'},
  {key: 'queryType', title: '查询方式', weight: 1.24},
  {key: 'isRequired', title: '必填'},
  {key: 'htmlType', title: '显示类型', weight: 1.42},
  {key: 'dictType', title: '字典类型', weight: 1.45}
]

const route = useRoute()
const {proxy} = getCurrentInstance()

const activeName = ref<string>("columnInfo")
const tables = ref<any[]>([])
const columns = ref<any[]>([])
const dictOptions = ref<any[]>([])
const info = ref<Record<string, any>>({})

/** 提交按钮 */
function submitForm(): void {
  const basicForm = proxy.$refs.basicInfo.$refs.basicInfoForm
  const genForm = proxy.$refs.genInfo.$refs.genInfoForm
  Promise.all([basicForm, genForm].map(getFormPromise)).then(res => {
    const validateResult = res.every(item => !!item)
    if (validateResult) {
      const genTable = Object.assign({}, info.value)
      genTable.columns = columns.value
      genTable.params = {
        genView: info.value.view ? '1' : '0',
        treeCode: info.value.treeCode,
        treeName: info.value.treeName,
        treeParentCode: info.value.treeParentCode,
        parentMenuId: info.value.parentMenuId
      }
      updateGenTable(genTable).then(res => {
        proxy.$modal.msgSuccess(res.msg)
        if (res.code === 200) {
          close()
        }
      })
    } else {
      proxy.$modal.msgError("表单校验未通过，请重新检查提交内容")
    }
  })
}

function getFormPromise(form: any): Promise<boolean> {
  return new Promise(resolve => {
    form.validate((res: boolean) => {
      resolve(res)
    })
  })
}

function close(): void {
  const obj = {path: "/tool/gen", query: {t: Date.now(), pageNum: route.query.pageNum}}
  proxy.$tab.closeOpenPage(obj)
}

(() => {
  const tableId = route.params && route.params.tableId
  if (tableId) {
    // 获取表详细信息
    getGenTable(Number(tableId)).then(res => {
      const data = res.data as GenTableInfoResult
      columns.value = data.rows
      info.value = data.info
      tables.value = data.tables
    })
    /** 查询字典下拉列表 */
    getDictOptionselect().then(response => {
      dictOptions.value = response.data
    })
  }
})()

// 虚拟列表只渲染可见行。以字段对象标识拖动来源，使用数据索引而非 DOM 顺序。
const dragging = ref()
const dropIndex = ref(-1)

function startDrag(event: DragEvent, row: Record<string, any>) {
  dragging.value = row
  if (event.dataTransfer) {
    event.dataTransfer.effectAllowed = 'move'
    event.dataTransfer.setData('text/plain', row.columnName)
  }
}

function endDrag() {
  dragging.value = undefined
  dropIndex.value = -1
}

function moveColumn(row: Record<string, any>, index: number) {
  const from = columns.value.indexOf(row)
  if (from < 0 || from === index || index < 0 || index >= columns.value.length) return
  columns.value.splice(index, 0, columns.value.splice(from, 1)[0])
  columns.value.forEach((column: {sort: number}, i: number) => column.sort = i + 1)
}

function dragRowProps({rowIndex}: { rowIndex: number }) {
  return {
    class: rowIndex === dropIndex.value ? 'sortable-ghost' : '',
    onDragover(event: DragEvent) {
      if (!dragging.value) return
      event.preventDefault()
      dropIndex.value = rowIndex
      const viewport = (event.currentTarget as HTMLElement).closest('.el-table-v2__body')?.firstElementChild
      if (!viewport) return
      const bounds = viewport.getBoundingClientRect()
      if (event.clientY < bounds.top + 32) viewport.scrollTop -= 32
      if (event.clientY > bounds.bottom - 32) viewport.scrollTop += 32
    },
    onDrop(event: DragEvent) {
      if (!dragging.value) return
      event.preventDefault()
      moveColumn(dragging.value, rowIndex)
      endDrag()
    }
  }
}
</script>

<style scoped>
.drag-handle {
  display: block;
  cursor: grab;
  padding-block: .5rem;
  overflow: hidden;
  text-overflow: ellipsis;
}
</style>
