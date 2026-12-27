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

    <edit-dialog v-model="open" :title="editing ? '修改地区' : '新增地区'" :record="form" :selection="() => [longitude, latitude]" :submit="save">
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
import {statusTone} from '@shared/button-actions'
import {checkPermi} from '@/utils/permission'
import {listRegions, regionDetail, saveRegion, toggleRegion, type Region} from '@/api/system/region'
import {useTableQuery} from '@/utils/ruoyi'
import modal, {validForm} from '@/plugins/modal'
import {regionIndex, regionLevels, rootRegion} from '@shared/ui-fields'
import {sortOrderRule} from '@/utils/validate'
import {isVersionConflict} from '@shared/error-code'
import {filterFields, filterValue} from '@shared/table-filters'

const PROVINCE = regionLevels[0].value
const COUNTY = regionLevels[2].value
const normalStatus = '0'
const {sys_normal_disable} = useDict('sys_normal_disable')
const levels = regionLevels.map(item => ({value: String(item.value), label: item.label}))
const levelName = new Map(regionLevels.map(item => [item.value, item.label]))
const canEdit = computed(() => checkPermi(['system:region:edit']))
const canQuery = computed(() => checkPermi(['system:region:query']))
const canChange = computed(() => checkPermi(['system:region:status']))
const columns = [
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
const {loading, failure, loadTable} = useTableQuery()
const filters = useTemplateRef('filters')
function rowActions(row: Region) {
  return {
    detail: canQuery.value && (() => viewRegion(row)),
    edit: canEdit.value && (() => edit(row)),
    add: row.regionLevel < COUNTY && checkPermi(['system:region:add']) && (parentDisabled(row) ? null : () => add(row))
  }
}

const grid = ref()
const showSearch = ref(true)
const expanded = ref(false)
const query = reactive<Record<string, string>>({})
const applied = ref<Record<string, string>>({})
const rows = shallowRef<Region[]>([])
const index = computed(() => regionIndex<Region>(rows.value))
const fields = filterFields('region')

function getList() {
  return loadTable({}, listRegions, result => { rows.value = result.data ?? [] }, () => { rows.value = [] })
}
function search() {
  applied.value = {...query}
  expanded.value = Object.keys(applied.value).length > 0
}
function reset() {
  filters.value.resetFields()
  search()
}

function matches(row: Region) {
  return fields.every(field => {
    const filter = filterValue(applied.value, field)
    const actual = row[field.key as keyof Region]
    if (field.end) {
      const end = filterValue(applied.value, field, true)
      return (!filter || String(actual) >= filter) && (!end || String(actual) <= end)
    }
    if (filter === '') return true
    if (field.kind === 'decimal') return actual != null && Number(filter) === actual
    return field.kind === 'text' ? String(actual ?? '').toUpperCase().includes(filter.toUpperCase()) : String(actual) === filter
  })
}
const tree = computed(() => {
  const visible = new Set<string>()
  for (const row of rows.value) {
    if (matches(row)) for (const part of index.value.path(row.regionCode)) visible.add(part.regionCode)
  }
  function children(parent: string): Region[] {
    const result: Region[] = []
    for (const row of index.value.children.get(parent) ?? []) {
      if (!visible.has(row.regionCode)) continue
      const items = children(row.regionCode)
      result.push(items.length ? {...row, children: items} : row)
    }
    return result
  }
  return children(rootRegion)
})

const open = ref(false)
const showDetail = ref(false)
const editing = ref(false)
const changing = ref('')
const editor = ref()
function blank(parent?: Region): Region {
  return {regionCode: '', regionName: '', parentCode: parent?.regionCode ?? rootRegion,
    regionLevel: parent ? parent.regionLevel + 1 : PROVINCE, orderNum: 0, version: 0, status: normalStatus, remark: ''}
}
const form = ref<Region>(blank())
const longitude = ref('')
const latitude = ref('')

// 坐标允许同时留空，清除最后一项时也要撤掉另一项上的成对填写提示。
watch([longitude, latitude], ([lng, lat]) => {
  if (!lng && !lat) editor.value?.clearValidate(['centerLongitude', 'centerLatitude'])
})

function coordinateText(value?: number | null) {
  return value == null ? '' : value.toFixed(8).replace(/\.?0+$/, '')
}

function centerValue(row: Region) {
  return row.centerLongitude == null || row.centerLatitude == null ? '—'
    : coordinateText(row.centerLongitude) + ', ' + coordinateText(row.centerLatitude)
}

function coordinateRule(isLongitude: boolean) {
  return {validator: (_rule: unknown, _value: unknown, done: (err?: Error) => void) => {
    const value = isLongitude ? longitude.value : latitude.value
    const limit = isLongitude ? 180 : 90
    if (!value && (longitude.value || latitude.value)) return done(new Error('请同时填写经度和纬度'))
    if (value && (!/^-?\d{1,3}(\.\d{1,8})?$/.test(value) || Math.abs(Number(value)) > limit)) {
      return done(new Error('范围为 -' + limit + ' 至 ' + limit + '，最多8位小数'))
    }
    done()
  }, trigger: 'blur'}
}

function startEditing(data: Region, existing: boolean) {
  form.value = data
  longitude.value = coordinateText(data.centerLongitude)
  latitude.value = coordinateText(data.centerLatitude)
  editing.value = existing
  open.value = true
  nextTick(() => editor.value?.clearValidate())
}
const rules = {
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
function parentDisabled(row: Region) {
  return index.value.path(row.regionCode).some(part => part.status !== normalStatus)
}
const parents = computed(() => rows.value
  .filter((row: Region) => row.regionLevel < form.value.regionLevel &&
    !index.value.path(row.regionCode).some((item: Region) => item.regionCode === form.value.regionCode))
  .map((row: Region) => ({
    value: row.regionCode, label: index.value.label(row.regionCode) + ' · ' + row.regionCode, disabled: parentDisabled(row)
  })))
function resetParent() {
  form.value.parentCode = form.value.regionLevel === PROVINCE ? rootRegion : ''
}
// 新增、修改和详情共用 form，只有最近一次打开操作可以回填。
let openRequest = 0
onDeactivated(() => {
  ++openRequest
  open.value = false
  showDetail.value = false
})
function add(parent?: Region) {
  ++openRequest
  startEditing(blank(parent), false)
}
async function viewRegion(row: Region) {
  const request = ++openRequest
  const {data} = await regionDetail(row.regionCode)
  if (request !== openRequest) return
  form.value = data!
  showDetail.value = true
}
async function edit(row: Region) {
  const request = ++openRequest
  const data = canQuery.value ? (await regionDetail(row.regionCode)).data! : row
  if (request !== openRequest) return
  startEditing({...data, children: undefined}, true)
}
function detailValue(key: string) {
  const data = form.value
  if (key === 'center') return centerValue(data)
  if (key === 'regionLevel') return levelName.get(data.regionLevel)
  if (key === 'parentCode') return index.value.byCode.get(data.parentCode)?.regionName || '—'
  if (key === 'status') return data.status === '0' ? '正常' : '停用'
  return data[key as keyof Region] || (key === 'orderNum' ? 0 : '—')
}
async function save() {
  if (!await validForm(editor.value)) return
  await saveRegion({...form.value,
    centerLongitude: longitude.value === '' ? null : Number(longitude.value),
    centerLatitude: latitude.value === '' ? null : Number(latitude.value)
  }, editing.value)
  open.value = false
  modal.msgSuccess(editing.value ? '修改成功' : '新增成功')
  await getList()
}
async function changeStatus(row: Region, state: string) {
  if (changing.value) return
  ++openRequest
  changing.value = row.regionCode
  try {
    const verb = state === '0' ? '启用' : '停用'
    if (!await modal.confirm('是否确认' + verb + '“' + row.regionName + '”？').then(() => true, () => false)) return
    await toggleRegion(row, state)
    modal.msgSuccess(verb + '成功')
    await getList()
  } catch (error: any) {
    if (isVersionConflict(error)) await getList()
    if (!error?.notified) throw error
  } finally {
    changing.value = ''
  }
}
getList()
</script>
