<template>
  <div class="app-container">
    <table-filters ref="filters" v-show="showSearch" resource="region" :model="query" :loading="loading"
                   :dicts="{sys_normal_disable, regionLevel: levels}" @search="search" @reset="reset"/>
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5" v-hasPermi="['system:region:add']">
        <async-button kind="add" @click="add()"/>
      </el-col>
      <el-col :span="1.5">
        <async-button kind="expand" @click="expanded = !expanded"/>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" :columns="grid?.columnMenu" @queryTable="getList"/>
    </el-row>

    <virtual-table :reset-filters="filters?.resetApplied" :row-actions="rowActions" ref="grid" table-id="system-region" row-key="regionCode" tree-column="regionName"
                   :expand-all="expanded" :data="tree" :columns="columns" external-tools v-loading="loading"
                   :keywords="applied" :failure="failure" @retry="getList">
      <template #regionLevel="{row}">{{ levelName.get(row.regionLevel) }}</template>
      <template #parentCode="{row}">{{ index.byCode.get(row.parentCode)?.regionName || '—' }}</template>
      <template #center="{row}">{{ centerValue(row) }}</template>
      <template #status="{row}">
        <el-switch v-if="canChange" :model-value="row.status" active-value="0" inactive-value="1"
                   :aria-label="row.regionName + '状态'" :loading="changing === row.regionCode"
                   :disabled="!!changing || loading" @change="changeStatus(row, String($event))"/>
        <dict-tag v-else :options="sys_normal_disable" :value="row.status"/>
      </template>
    </virtual-table>

    <edit-dialog v-model="open" :title="editing ? '修改地区' : '新增地区'" :record="form" :selection="(): string[] => [longitude, latitude]" :submit="save">
      <el-form ref="editor" :model="form" :rules="rules" label-position="top" @submit.prevent>
        <el-row :gutter="16">
          <el-col :xs="24" :sm="12">
            <field-item label="地区名称" prop="regionName">
              <el-input v-model="form.regionName" maxlength="100" placeholder="请输入地区名称"/>
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <field-item label="行政区划代码" prop="regionCode">
              <el-input v-model="form.regionCode" inputmode="numeric" maxlength="6" :disabled="editing" placeholder="请输入行政区划代码"/>
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <field-item label="行政级别" prop="regionLevel">
              <el-radio-group v-model="form.regionLevel" @change="resetParent">
                <el-radio v-for="item in regionLevels" :key="item.value" :value="item.value">{{ item.label }}</el-radio>
              </el-radio-group>
            </field-item>
          </el-col>
          <el-col v-if="form.regionLevel !== PROVINCE" :xs="24" :sm="12">
            <field-item label="上级地区" prop="parentCode">
              <el-select-v2 v-model="form.parentCode" filterable :options="parents" placeholder="请选择上级地区"/>
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <field-item label="地区简称" prop="regionAbbr">
              <el-input v-model.trim="form.regionAbbr" maxlength="8" clearable/>
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <field-item label="默认邮编" prop="postalCode">
              <el-input v-model.trim="form.postalCode" inputmode="numeric" maxlength="6" clearable/>
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <field-item label="中心经度（GCJ-02）" prop="centerLongitude">
              <el-input v-model.trim="longitude" inputmode="decimal" placeholder="-180 ~ 180" clearable/>
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <field-item label="中心纬度（GCJ-02）" prop="centerLatitude">
              <el-input v-model.trim="latitude" inputmode="decimal" placeholder="-90 ~ 90" clearable/>
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <field-item label="显示顺序" prop="orderNum">
              <el-input-number v-model="form.orderNum" controls-position="right"/>
            </field-item>
          </el-col>
          <el-col v-if="!editing" :xs="24" :sm="12">
            <field-item label="状态" prop="status">
              <el-radio-group v-model="form.status">
                <el-radio v-for="item in sys_normal_disable" :class="statusTone(item.label)" :key="item.value" :value="item.value">{{ item.label }}</el-radio>
              </el-radio-group>
            </field-item>
          </el-col>
        </el-row>
        <field-item label="备注" prop="remark"><el-input v-model="form.remark" type="textarea" maxlength="500"/></field-item>
      </el-form>
    </edit-dialog>
    <el-dialog v-model="showDetail" append-to-body title="地区详情">
      <el-descriptions :column="1" border>
        <el-descriptions-item v-for="col in columns.slice(0, -1)" :key="col.key">
          <template #label><field-label :label="col.title"/></template>
          {{ detailValue(col.key) }}
        </el-descriptions-item>
      </el-descriptions>
      <template #footer><async-button kind="close" @click="showDetail = false"/></template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts" name="Region">
import type {FilterField} from '@shared/table-filters'
import type {TableColumn, TableColumnMenu, R, RowActions, FilterControls} from '@/types'
import type {FormRules, FormInstance} from 'element-plus'
import type {RegionIndex} from '@shared/ui-fields'
import type {Ref, ShallowRef, ComputedRef, TemplateRef} from 'vue'
import type {DictOption} from '@/store/modules/dict'
import {statusTone} from '@shared/button-actions'
import {checkPermi} from '@/utils/permission'
import {listRegions, regionDetail, saveRegion, toggleRegion, type Region} from '@/api/system/region'
import {useTableQuery} from '@/utils/ruoyi'
import modal, {validForm} from '@/plugins/modal'
import {normalStatus, regionIndex, regionLevels, rootRegion} from '@shared/ui-fields'
import {sortOrderRule} from '@/utils/validate'
import {isVersionConflict} from '@shared/error-code'
import {filterFields, filterValue} from '@shared/table-filters'

/**
 * 省级行政区划对应的层级值。
 *
 * @see [RegionLevel.value](../../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/RegionLevel.java)
 */
const PROVINCE: number = regionLevels[0].value
/**
 * 区县级行政区划对应的最末层级值。
 *
 * @see [RegionLevel.value](../../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/RegionLevel.java)
 */
const COUNTY: number = regionLevels[2].value
const {sys_normal_disable}: Record<"sys_normal_disable", ComputedRef<DictOption[]>> = useDict('sys_normal_disable')
/**
 * 地区表单可选的行政层级和显示名称。
 *
 * @see [RegionLevel.value](../../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/RegionLevel.java)
 */
const levels: { value: string; label: string }[] = regionLevels.map((item: { value: number; label: string }): { value: string; label: string } => ({value: String(item.value), label: item.label}))
/**
 * 根据行政层级编码查找中文名称的映射。
 *
 * @see [RegionLevel.value](../../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/RegionLevel.java)
 */
const levelName: Map<number, string> = new Map<number, string>(regionLevels.map((item: { value: number; label: string }): [number, string] => [item.value, item.label]))
const canEdit: ComputedRef<boolean> = computed<boolean>((): boolean => checkPermi(['system:region:edit']))
const canQuery: ComputedRef<boolean> = computed<boolean>((): boolean => checkPermi(['system:region:query']))
const canChange: ComputedRef<boolean> = computed<boolean>((): boolean => checkPermi(['system:region:status']))
/** 行政区划树表的展示列和操作列。 */
const columns: TableColumn[] = [
  {key: 'regionName', title: '地区名称', icon: 'region', weight: 2.1, align: 'left'},
  {key: 'regionCode', title: '行政区划代码', weight: 1.58},
  {key: 'regionLevel', title: '行政级别'},
  {key: 'parentCode', title: '上级地区', weight: 1.09},
  {key: 'regionAbbr', title: '简称', weight: .7},
  {key: 'postalCode', title: '默认邮编', weight: 1.04},
  {key: 'center', title: '中心经纬度（GCJ-02）', weight: 2.6},
  {key: 'orderNum', title: '显示顺序'},
  {key: 'status', title: '状态', weight: 1.13},
  {key: 'remark', title: '备注', weight: .66},
  {key: 'actions', title: '操作', weight: 2.28}
]
const {loading, failure, loadTable}: ReturnType<typeof useTableQuery> = useTableQuery()
const filters: TemplateRef<FilterControls> = useTemplateRef<FilterControls>('filters')
/**
 * 按当前权限和记录状态生成地区行操作。
 *
 * @param row - 当前地区记录
 * @returns 可用的操作及对应的处理函数
 */
function rowActions(row: Region): RowActions {
  return {
    detail: canQuery.value && ((): Promise<void> => viewRegion(row)),
    edit: canEdit.value && ((): Promise<void> => edit(row)),
    add: row.regionLevel < COUNTY && checkPermi(['system:region:add']) && (parentDisabled(row) ? null : (): void => add(row))
  }
}

const grid: Ref<{columnMenu: TableColumnMenu} | undefined> = ref<{columnMenu: TableColumnMenu}>()
const showSearch: Ref<boolean> = ref<boolean>(true)
const expanded: Ref<boolean> = ref<boolean>(false)
const query: Record<string, string> = reactive<Record<string, string>>({})
const applied: Ref<Record<string, string>> = ref<Record<string, string>>({})
const rows: ShallowRef<Region[]> = shallowRef<Region[]>([])
const index: ComputedRef<RegionIndex<Region>> = computed<RegionIndex<Region>>((): RegionIndex<Region> => regionIndex<Region>(rows.value))
/** 地区查询表单和本地筛选共用的字段定义。 */
const fields: FilterField[] = filterFields('region')

/**
 * 读取完整行政区划列表，供前端筛选并按层级组装。
 *
 * @returns 行政区划列表加载任务
 */
function getList(): Promise<void> {
  return loadTable<R<Region[]>>({}, listRegions, (result: R<Region[]>): void => { rows.value = result.data ?? [] }, (): void => { rows.value = [] })
}
/** 将当前地区筛选草稿应用到树表，有筛选条件时展开结果。 */
function search(): void {
  applied.value = {...query}
  expanded.value = Object.keys(applied.value).length > 0
}
/** 重置筛选表单并恢复地区树默认展示状态。 */
function reset(): void {
  filters.value?.resetFields()
  search()
}

/**
 * 逐项检查地区资料是否满足已应用的筛选条件。
 *
 * @param row - 待检查的行政区划记录
 * @returns 所有筛选条件均满足时为 true
 */
function matches(row: Region): boolean {
  return fields.every((field: FilterField): boolean => {
    const filter: string = filterValue(applied.value, field)
    const actual: string | number | Region[] | null | undefined = row[field.key as keyof Region]
    if (field.end) {
      const end: string = filterValue(applied.value, field, true)
      return (!filter || String(actual) >= filter) && (!end || String(actual) <= end)
    }
    if (filter === '') return true
    if (field.kind === 'decimal') return actual != null && Number(filter) === actual
    return field.kind === 'text' ? String(actual ?? '').toUpperCase().includes(filter.toUpperCase()) : String(actual) === filter
  })
}
const tree: ComputedRef<Region[]> = computed<Region[]>((): Region[] => {
  const visible: Set<string> = new Set<string>()
  for (const row of rows.value) {
    if (matches(row)) for (const part of index.value.path(row.regionCode)) visible.add(part.regionCode)
  }
  // 按上级代码递归组装可见的区划分支。
  function children(parent: string): Region[] {
    const result: Region[] = []
    for (const row of index.value.children.get(parent) ?? []) {
      if (!visible.has(row.regionCode)) continue
      const items: Region[] = children(row.regionCode)
      result.push(items.length ? {...row, children: items} : row)
    }
    return result
  }
  return children(rootRegion)
})

const open: Ref<boolean> = ref<boolean>(false)
const showDetail: Ref<boolean> = ref<boolean>(false)
const editing: Ref<boolean> = ref<boolean>(false)
const changing: Ref<string> = ref<string>('')
const editor: Ref<FormInstance | null> = ref<FormInstance | null>(null)
/**
 * 按所选上级初始化新区划的层级和父节点，未选时创建省级草稿。
 *
 * @param parent - 可选的上级地区
 * @returns 新增地区的表单初值
 */
function blank(parent?: Region): Region {
  return {regionCode: '', regionName: '', parentCode: parent?.regionCode ?? rootRegion,
    regionLevel: parent ? parent.regionLevel + 1 : PROVINCE, orderNum: 0, version: 0, status: normalStatus, remark: ''}
}
const form: Ref<Region> = ref<Region>(blank())
const longitude: Ref<string> = ref<string>('')
const latitude: Ref<string> = ref<string>('')

// 坐标允许同时留空，清除最后一项时也要撤掉另一项上的成对填写提示。
watch([longitude, latitude], ([lng, lat]: [string, string]): void => {
  if (!lng && !lat) editor.value?.clearValidate(['centerLongitude', 'centerLatitude'])
})

/**
 * 将坐标格式化到最多八位小数并去除末尾的零。
 *
 * @param value - 经度或纬度
 * @returns 可供输入框使用的坐标文本，空值显示为空字符串
 */
function coordinateText(value?: number | null): string {
  return value == null ? '' : value.toFixed(8).replace(/\.?0+$/, '')
}

/**
 * 拼接地区中心点的经度和纬度。
 *
 * @param row - 包含中心坐标的地区记录
 * @returns 经纬度文本，坐标不完整时返回占位符
 */
function centerValue(row: Region): string {
  return row.centerLongitude == null || row.centerLatitude == null ? '—'
    : coordinateText(row.centerLongitude) + ', ' + coordinateText(row.centerLatitude)
}

/**
 * 构造经纬度成对填写、取值范围和小数精度的校验规则。
 *
 * @param isLongitude - 为 true 时校验经度，否则校验纬度
 * @returns 包含校验器和触发时机的字段规则
 */
function coordinateRule(isLongitude: boolean): { validator: (_rule: unknown, _value: unknown, done: (err?: Error) => void) => void; trigger: string } {
  return {
    // 核对经纬度是否同时填写，检查经度在正负 180 度内、纬度在正负 90 度内且最多八位小数。
    validator: (_rule: unknown, _value: unknown, done: (err?: Error) => void): void => {
      const value: string = isLongitude ? longitude.value : latitude.value
      const limit: 90 | 180 = isLongitude ? 180 : 90
      if (!value && (longitude.value || latitude.value)) return done(new Error('请同时填写经度和纬度'))
      if (value && (!/^-?\d{1,3}(\.\d{1,8})?$/.test(value) || Math.abs(Number(value)) > limit)) {
        return done(new Error('范围为 -' + limit + ' 至 ' + limit + '，最多8位小数'))
      }
      done()
    },
    trigger: 'blur'
  }
}

/**
 * 将地区资料和经纬度文本填入表单并切换新增或编辑模式。
 *
 * @param data - 待编辑的地区资料
 * @param existing - 是否修改已有地区
 */
function startEditing(data: Region, existing: boolean): void {
  form.value = data
  longitude.value = coordinateText(data.centerLongitude)
  latitude.value = coordinateText(data.centerLatitude)
  editing.value = existing
  open.value = true
  nextTick((): void => editor.value?.clearValidate())
}
/** 行政区划代码、名称、中心坐标及上级地区等字段的校验规则。 */
const rules: FormRules = {
  postalCode: [{pattern: /^\d{6}$/, message: '默认邮编应为六位数字', trigger: 'blur'}],
  centerLongitude: [coordinateRule(true)],
  centerLatitude: [coordinateRule(false)],
  regionName: [{required: true, whitespace: true, message: '请输入地区名称'}],
  regionCode: [{required: true, pattern: /^[1-9]\d{5}$/, message: '行政区划代码应为六位数字'}],
  parentCode: [{required: true, message: '请选择上级地区'}],
  regionLevel: [{required: true, message: '请选择行政级别'}],
  orderNum: [sortOrderRule],
  status: [{required: true, message: '请选择状态'}]
}
// 允许回显历史关系，但不能再向停用地区或其下级添加子项。
/**
 * 允许回显历史关系，禁止选择已停用地区及其下级作为新上级。
 *
 * @param row - 候选上级地区
 * @returns 该地区或任一祖先停用时为 true
 */
function parentDisabled(row: Region): boolean {
  return index.value.path(row.regionCode).some((part: Region): boolean => part.status !== normalStatus)
}
/** 地区表单中的上级区划选项。 */
type ParentChoice = {
  /** 行政区划代码 */
  value: string,
  /** 上级地区的展示名称 */
  label: string,
  /** 当前选项是否禁止选取 */
  disabled: boolean
}
const parents: ComputedRef<ParentChoice[]> = computed<ParentChoice[]>((): ParentChoice[] => rows.value
  .filter((row: Region): boolean => row.regionLevel < form.value.regionLevel &&
    !index.value.path(row.regionCode).some((item: Region): boolean => item.regionCode === form.value.regionCode))
  .map((row: Region): ParentChoice => ({
    value: row.regionCode, label: index.value.label(row.regionCode) + ' · ' + row.regionCode, disabled: parentDisabled(row)
  })))
/** 切换层级后重置上级代码，省级使用根代码，其他层级等待重新选择。 */
function resetParent(): void {
  form.value.parentCode = form.value.regionLevel === PROVINCE ? rootRegion : ''
}
// 新增、修改和详情共用 form，只有最近一次打开操作可以回填。
let openRequest: number = 0
onDeactivated((): void => {
  ++openRequest
  open.value = false
  showDetail.value = false
})
/**
 * 使在途详情请求失效并按上级初始化新增表单。
 *
 * @param parent - 可选的上级地区
 */
function add(parent?: Region): void {
  ++openRequest
  startEditing(blank(parent), false)
}
/**
 * 按区划代码加载最新详情并打开只读视图，忽略过期响应。
 *
 * @param row - 需要查看的地区记录
 * @returns 区划详情加载任务
 */
async function viewRegion(row: Region): Promise<void> {
  const request: number = ++openRequest
  const {data}: R<Region> = await regionDetail(row.regionCode)
  if (request !== openRequest) return
  form.value = data!
  showDetail.value = true
}
/**
 * 有查询权限时读取最新资料，否则使用当前行初始化编辑表单。
 *
 * @param row - 需要编辑的地区记录
 * @returns 编辑资料加载及表单初始化任务
 */
async function edit(row: Region): Promise<void> {
  const request: number = ++openRequest
  const data: Region = canQuery.value ? (await regionDetail(row.regionCode)).data! : row
  if (request !== openRequest) return
  startEditing({...data, children: undefined}, true)
}
/**
 * 将地区详情的中心点、行政级别等字段转换为展示值。
 *
 * @param key - 详情字段名，center 表示中心坐标
 * @returns 格式化文本或对应的原字段值
 */
function detailValue(key: string): Region[keyof Region] | string | number {
  const data: typeof form.value = form.value
  if (key === 'center') return centerValue(data)
  if (key === 'regionLevel') return levelName.get(data.regionLevel)
  if (key === 'parentCode') return index.value.byCode.get(data.parentCode)?.regionName || '—'
  if (key === 'status') return data.status === '0' ? '正常' : '停用'
  return data[key as keyof Region] || (key === 'orderNum' ? 0 : '—')
}
/**
 * 校验地区表单并转换坐标文本后保存，清空的坐标提交为 null。
 *
 * @returns 地区保存及列表更新任务
 */
async function save(): Promise<void> {
  if (!await validForm(editor.value)) return
  await saveRegion({...form.value,
    centerLongitude: longitude.value === '' ? null : Number(longitude.value),
    centerLatitude: latitude.value === '' ? null : Number(latitude.value)
  }, editing.value)
  open.value = false
  modal.msgSuccess(editing.value ? '修改成功' : '新增成功')
  await getList()
}
/**
 * 确认后按版本启用或停用地区，操作期间阻止重复切换。
 *
 * @param row - 目标地区
 * @param state - 目标状态，0 表示启用，1 表示停用
 * @returns 启停确认及状态更新任务
 */
async function changeStatus(row: Region, state: string): Promise<void> {
  if (changing.value) return
  ++openRequest
  changing.value = row.regionCode
  try {
    const verb: string = state === '0' ? '启用' : '停用'
    if (!await modal.confirm('是否确认' + verb + '“' + row.regionName + '”？').then((): boolean => true, (): boolean => false)) return
    await toggleRegion(row, state)
    modal.msgSuccess(verb + '成功')
    await getList()
  } catch (error: unknown) {
    if (isVersionConflict(error)) await getList()
    if (!(error && typeof error === 'object' && 'notified' in error && error.notified)) throw error
  } finally {
    changing.value = ''
  }
}
getList()
</script>
