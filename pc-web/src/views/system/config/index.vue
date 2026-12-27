<template>
  <div class="app-container">
    <table-filters :loading="loading" ref="queryRef" v-show="showSearch" resource="config" :model="queryParams" :dicts="{sys_yes_no}"
                   @search="handleQuery" @reset="resetQuery"/>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5" v-hasPermi="['system:config:add']">
        <async-button kind="add" @click="handleAdd"/>
      </el-col>
      <el-col :span="1.5" v-hasPermi="['system:config:export']">
        <async-button kind="export" :action="handleExport"/>
      </el-col>
      <el-col :span="1.5" v-hasPermi="['system:config:remove']">
        <async-button kind="refresh" :action="handleRefreshCache">刷新缓存</async-button>
      </el-col>
      <el-col :span="1.5" v-hasPermi="['system:config:query']">
        <async-button kind="changes" @click="router.push('/system/config-changes/index')"/>
      </el-col>
      <el-col :span="1.5" v-hasPermi="['system:config:remove']">
        <async-button kind="batchRemove" :disabled="multiple" :action="(): Promise<void> => handleDelete([...ids])"/>
      </el-col>
      <right-toolbar :columns="grid?.columnMenu" v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <virtual-table :reset-filters="queryRef?.resetApplied" :row-actions="rowActions" :failure="failure" :keywords="keywords" @retry="getList"
                   table-id="system-config" ref="grid" external-tools v-loading="loading" :data="configList" row-key="configId" :columns="tableColumns"
                   :selectable="canDelete" @update:selection="handleSelectionChange">
      <template #configType="{ row }">
        <dict-tag :options="sys_yes_no" :value="row.configType"/>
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

    <edit-dialog v-if="detailId" :model-value="true" title="参数详情" detail="config"
                 :detail-id="detailId" :load-detail="getConfig" :dicts="{sys_yes_no}" @cancel="detailId = undefined"/>

    <!-- 添加或修改参数配置对话框 -->
    <edit-dialog :title="title" v-model="open" :record="form" :submit="submitForm" @cancel="cancel">
      <el-form ref="configRef" :model="form" :rules="rules" label-width="80px">
        <field-item label="参数名称" prop="configName">
          <el-input v-model="form.configName" placeholder="请输入参数名称"/>
        </field-item>
        <field-item label="参数键名" prop="configKey">
          <el-input v-model="form.configKey" placeholder="请输入参数键名"/>
        </field-item>
        <field-item label="参数键值" prop="configValue">
          <el-input v-model="form.configValue" type="textarea" placeholder="请输入参数键值"/>
        </field-item>
        <field-item label="系统内置" prop="configType">
          <el-radio-group v-model="form.configType">
            <el-radio
                v-for="dict in sys_yes_no" :class="statusTone(dict.label)"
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

<script setup lang="ts" name="Config">
import type {Router, NavigationFailure} from 'vue-router'
import type {FormRules, FormInstance} from 'element-plus'
import type {PageRes, R, TableColumn, RowActions, FilterControls} from '@/types'
import type {Ref, ComputedRef, ToRefs, TemplateRef} from 'vue'
import type {DictOption} from '@/store/modules/dict'
import {statusTone} from '@shared/button-actions'
import {download} from '@/utils/request'
import {DEFAULT_PAGINATION, FIRST_PAGE} from '@shared/constants/pagination'
import {parseTime, useTableQuery} from '@/utils/ruoyi'
import {checkPermi} from '@/utils/permission'
import {yesNo} from '@shared/ui-fields'
import modal, {validForm} from '@/plugins/modal'
import type {TableColumnMenu} from '@/types/api/common'
import type {ConfigQueryParams, SysConfig} from '@/types/api/system/config'
import {addConfig, delConfig, getConfig, listConfig, refreshCache, updateConfig} from "@/api/system/config"

const router: Router = useRouter()
const canDelete: (row: SysConfig) => boolean = (row: SysConfig): boolean => row.configType !== yesNo.yes
const detailId: Ref<string | undefined> = ref<string>()
const canQuery: ComputedRef<boolean> = computed<boolean>((): boolean => checkPermi(['system:config:query']))
function rowActions(row: SysConfig): RowActions {
  return {
    detail: canQuery.value && ((): void => {
      reset()
      detailId.value = row.configId
    }),
    edit: canQuery.value && checkPermi(['system:config:edit']) && ((): Promise<void> => handleUpdate(row)),
    history: canQuery.value && ((): Promise<void | NavigationFailure | undefined> => router.push('/system/config-changes/index/' + row.configId)),
    remove: canDelete(row) && checkPermi(['system:config:remove']) && ((): Promise<void> => handleDelete([row.configId!]))
  }
}

const grid: Ref<{columnMenu: TableColumnMenu} | undefined> = ref<{columnMenu: TableColumnMenu}>()
const tableColumns: TableColumn[] = [
  ...(checkPermi(['system:config:remove']) ? [{key: 'selection', weight: 0.46}] : []),
  {key: 'configId', title: '参数主键'},
  {key: 'configName', icon: 'edit', title: '参数名称', weight: 1.32},
  {key: 'configKey', title: '参数键名', weight: 1.46},
  {key: 'configValue', title: '参数键值', weight: 1.3},
  {key: 'configType', title: '系统内置'},
  {key: 'remark', title: '备注', weight: 1.3},
  {key: 'createTime', title: '创建时间', weight: 1.65},
  {key: 'actions', title: '操作', weight: 1.86}
]

const configRef: TemplateRef<FormInstance> = useTemplateRef<FormInstance>('configRef')
const queryRef: TemplateRef<FilterControls> = useTemplateRef<FilterControls>('queryRef')
const {sys_yes_no}: Record<"sys_yes_no", ComputedRef<DictOption[]>> = useDict("sys_yes_no")

const configList: Ref<SysConfig[]> = ref<SysConfig[]>([])
const open: Ref<boolean> = ref<boolean>(false)
const {loading, failure, keywords, loadTable}: ReturnType<typeof useTableQuery> = useTableQuery()
const showSearch: Ref<boolean> = ref<boolean>(true)
const ids: Ref<string[]> = ref<string[]>([])
const multiple: Ref<boolean> = ref<boolean>(true)
const total: Ref<number> = ref<number>(0)
const title: Ref<string> = ref<string>("")

type FormState = {form: SysConfig, rules: FormRules, queryParams: ConfigQueryParams}
const data: FormState = reactive<FormState>({
  form: {} as SysConfig,
  queryParams: {
    ...DEFAULT_PAGINATION,
    configName: undefined,
    configKey: undefined,
    configType: undefined
  } as ConfigQueryParams,
  rules: {
    configName: [{required: true, whitespace: true, message: "参数名称不能为空", trigger: 'blur'}],
    configKey: [{required: true, whitespace: true, message: "参数键名不能为空", trigger: 'blur'}],
    configValue: [{required: true, whitespace: true, message: "参数键值不能为空", trigger: 'blur'}]
  }
})

const {queryParams, form, rules}: ToRefs<typeof data> = toRefs(data)

/** 查询参数列表 */
function getList(): Promise<void> {
  return loadTable<PageRes<SysConfig>>(queryParams.value, (): Promise<PageRes<SysConfig>> => listConfig(queryParams.value), (response: PageRes<SysConfig>): void => {
    configList.value = response.data
    total.value = response.total
  }, (): void => {
    configList.value = []
    total.value = 0
  })
}

/** 取消按钮 */
function cancel(): void {
  open.value = false
  reset()
}

// 离开缓存页时更换表单对象，废弃尚未返回的编辑请求。
onDeactivated(cancel)

/** 表单重置 */
function reset(): void {
  form.value = {
    configId: undefined,
    configName: undefined,
    configKey: undefined,
    configValue: undefined,
    configType: yesNo.yes,
    remark: undefined
  }
  configRef.value?.resetFields()
}

/** 搜索按钮操作 */
function handleQuery(): void {
  queryParams.value.pageNum = FIRST_PAGE
  getList()
}

/** 重置按钮操作 */
function resetQuery(): void {
  queryRef.value?.resetFields()
  handleQuery()
}

/** 多选框选中数据 */
function handleSelectionChange(selection: SysConfig[]): void {
  ids.value = selection.map((item: SysConfig): string => item.configId!)
  multiple.value = !selection.length
}

/** 新增按钮操作 */
function handleAdd(): void {
  reset()
  open.value = true
  title.value = "添加参数"
}

/** 修改按钮操作 */
function handleUpdate(row: SysConfig): Promise<void> {
  reset()
  const configId: string = row.configId!
  const draft: typeof form.value = form.value
  return getConfig(configId).then((response: R<SysConfig>): void => {
    if (draft !== form.value) return
    form.value = response.data
    open.value = true
    title.value = "修改参数"
  })
}

/** 提交按钮 */
async function submitForm(): Promise<void> {
  if (!await validForm(configRef.value)) return
  const editing: boolean = form.value.configId != null
  await (editing ? updateConfig : addConfig)(form.value)
  modal.msgSuccess(editing ? "修改成功" : "新增成功")
  open.value = false
  getList()
}

/** 删除按钮操作 */
function handleDelete(configIds: string[]): Promise<void> {
  reset()
  return modal.confirm('是否确认删除参数编号为"' + configIds + '"的数据项？', '删除').then(function (): Promise<R<void>> {
    return delConfig(configIds)
  }).then((): void => {
    getList()
    modal.msgSuccess("删除成功")
  }).catch((): void => {
  })
}

/** 导出按钮操作 */
function handleExport(): Promise<void> {
  return download("system/config/export", {
    ...queryParams.value
  }, `config_${new Date().getTime()}.xlsx`)
}

/** 刷新缓存按钮操作 */
function handleRefreshCache(): Promise<void> {
  return refreshCache().then((): void => {
    modal.msgSuccess("刷新缓存成功")
  })
}

getList()
</script>
