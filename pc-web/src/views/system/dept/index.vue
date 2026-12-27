<template>
  <div class="app-container">
    <table-filters :loading="loading" ref="queryRef" v-show="showSearch" resource="dept" :model="queryParams" :dicts="{sys_normal_disable}"
                   @search="handleQuery" @reset="resetQuery"/>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5" v-hasPermi="['system:dept:add']">
        <async-button kind="add" :action="handleAdd"/>
      </el-col>
      <el-col :span="1.5" v-hasPermi="['system:dept:edit']">
        <async-button kind="saveOrder" v-model:busy="savingSort" :disabled="loading" :action="handleSaveSort"/>
      </el-col>
      <el-col :span="1.5">
        <async-button kind="expand" @click="toggleExpandAll"/>
      </el-col>
      <el-col :span="1.5" v-hasPermi="['system:dept:query']">
        <async-button kind="changes" @click="router.push('/system/dept-changes/index')"/>
      </el-col>
      <right-toolbar :columns="grid?.columnMenu" v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <virtual-table :reset-filters="queryRef?.resetApplied" :row-actions="rowActions" :failure="failure" :keywords="keywords" @retry="getList"
                   table-id="system-dept" ref="grid" external-tools v-loading="loading" :data="deptList" row-key="deptId" :columns="tableColumns"
                   tree-column="deptName" :expand-all="isExpandAll">
      <template #orderNum="{ row }">
        <el-input-number v-model="row.orderNum" :disabled="savingSort || !checkPermi(['system:dept:edit'])" controls-position="right"/>
      </template>
      <template #status="{ row }">
        <dict-tag :options="sys_normal_disable" :value="row.status"/>
      </template>
      <template #createTime="{ row }">
        <span>{{ parseTime(row.createTime) }}</span>
      </template>
    </virtual-table>

    <edit-dialog v-if="detailId" :model-value="true" title="部门详情" detail="dept"
                 :detail-id="detailId" :load-detail="getDept" :dicts="{sys_normal_disable}" @cancel="detailId = undefined"/>

    <!-- 添加或修改部门对话框 -->
    <edit-dialog :title="title" v-model="open" :record="form" :submit="submitForm" @cancel="cancel">
      <el-form ref="deptRef" :model="form" :rules="rules" label-width="80px">
        <el-row :gutter="16">
          <el-col :span="24" v-if="form.parentId !== rootId">
            <field-item label="上级部门" prop="parentId">
              <el-tree-select
                  v-model="form.parentId"
                  :data="deptOptions"
                  :props="{ label: 'deptName', children: 'children', disabled: deptDisabled }"
                  value-key="deptId"
                  placeholder="选择上级部门"
                  check-strictly
              />
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <field-item label="部门名称" prop="deptName">
              <el-input v-model="form.deptName" placeholder="请输入部门名称"/>
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <field-item label="显示排序" prop="orderNum">
              <el-input-number v-model="form.orderNum" controls-position="right"/>
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <field-item label="部门状态">
              <el-radio-group v-model="form.status">
                <el-radio
                    v-for="dict in sys_normal_disable" :class="statusTone(dict.label)"
                    :key="dict.value"
                    :value="dict.value"
                >{{ dict.label }}
                </el-radio>
              </el-radio-group>
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <field-item label="负责人" prop="leader">
              <el-input v-model="form.leader" placeholder="请输入负责人" maxlength="20"/>
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <field-item label="联系电话" prop="phone">
              <el-input v-model="form.phone" placeholder="请输入联系电话" maxlength="11"/>
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <field-item label="邮箱" prop="email">
              <el-input v-model="form.email" placeholder="请输入邮箱" maxlength="50"/>
            </field-item>
          </el-col>
        </el-row>
      </el-form>
    </edit-dialog>
  </div>
</template>

<script setup lang="ts" name="Dept">
import {statusTone} from '@shared/button-actions'
import {handleTree, parseTime, useTableQuery} from '@/utils/ruoyi'
import type {FormInstance} from 'element-plus'
import {checkPermi} from '@/utils/permission'
import {isVersionConflict} from '@shared/error-code'
import {rootId, mobilePattern, emailPattern} from '@shared/ui-fields'
import {sortOrderRule, validSortOrder} from '@/utils/validate'
import modal, {validForm} from '@/plugins/modal'
import type {TableColumnMenu} from '@/types/api/common'
import {addDept, delDept, getDept, listDept, listDeptExcludeChild, updateDept, updateDeptSort} from "@/api/system/dept"
import type {DeptQueryParams, SysDept} from '@/types/api/system/dept'

const router = useRouter()
const detailId = ref<string>()
const canQuery = computed(() => checkPermi(['system:dept:query']))
const normalStatus = '0'
const deptDisabled = (row: SysDept) => row.status !== normalStatus
function rowActions(row: SysDept) {
  return {
    detail: canQuery.value && (() => {
      reset()
      detailId.value = row.deptId
    }),
    edit: canQuery.value && checkPermi(['system:dept:edit']) && (() => handleUpdate(row)),
    add: checkPermi(['system:dept:add']) && (deptDisabled(row) ? null : () => handleAdd(row)),
    history: canQuery.value && (() => router.push('/system/dept-changes/index/' + row.deptId)),
    remove: row.parentId !== rootId && checkPermi(['system:dept:remove']) && (() => handleDelete(row))
  }
}

const grid = ref<{columnMenu: TableColumnMenu}>()
const tableColumns = [
  {key: 'deptName', icon: 'tree', title: '部门名称', weight: 2.1, align: 'left'},
  {key: 'orderNum', title: '排序', weight: 1.24},
  {key: 'status', title: '状态', weight: 0.78},
  {key: 'createTime', title: '创建时间', weight: 1.65},
  {key: 'actions', title: '操作', weight: 2.2}
]

const deptRef = useTemplateRef<FormInstance>('deptRef')
const queryRef = useTemplateRef('queryRef')
const {sys_normal_disable} = useDict("sys_normal_disable")

const deptList = ref<any[]>([])
const open = ref<boolean>(false)
const {loading, failure, keywords, loadTable} = useTableQuery()
const showSearch = ref<boolean>(true)
const title = ref<string>("")
const deptOptions = ref<SysDept[]>([])
const isExpandAll = ref<boolean>(true)
const originalOrders = ref<Record<string, number>>({})
const savingSort = ref(false)

const data = reactive({
  form: {} as SysDept,
  queryParams: {
    deptName: undefined,
    status: undefined
  } as DeptQueryParams,
  rules: {
    parentId: [{required: true, message: "上级部门不能为空", trigger: "blur"}],
    deptName: [{required: true, whitespace: true, message: "部门名称不能为空", trigger: "blur"}],
    orderNum: [sortOrderRule],
    email: [{pattern: emailPattern, message: "请输入正确的邮箱地址", trigger: ["blur", "change"]}],
    phone: [{pattern: mobilePattern, message: "请输入正确的手机号码", trigger: "blur"}]
  },
})

const {queryParams, form, rules} = toRefs(data)

/** 查询部门列表 */
function getList() {
  return loadTable(queryParams.value, () => listDept(queryParams.value), response => {
    deptList.value = handleTree(response.data, "deptId")
    recordOriginalOrders(deptList.value)
  }, () => {
    deptList.value = []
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
    deptId: undefined,
    parentId: undefined,
    deptName: undefined,
    orderNum: 0,
    leader: undefined,
    phone: undefined,
    email: undefined,
    status: normalStatus
  }
  deptRef.value?.resetFields()
}

/** 搜索按钮操作 */
function handleQuery() {
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  queryRef.value?.resetFields()
  handleQuery()
}

/** 新增按钮操作 */
async function handleAdd(row?: SysDept) {
  reset()
  const draft = form.value
  const options = await listDept()
  if (draft !== form.value) return
  deptOptions.value = handleTree(options.data, "deptId")
  if (row) form.value.parentId = row.deptId
  title.value = "添加部门"
  open.value = true
}

function toggleExpandAll() {
  isExpandAll.value = !isExpandAll.value
}

/** 修改按钮操作 */
async function handleUpdate(row: SysDept) {
  reset()
  const draft = form.value
  const [options, response] = await Promise.all([listDeptExcludeChild(row.deptId!), getDept(row.deptId!)])
  if (draft !== form.value) return
  deptOptions.value = handleTree(options.data, "deptId")
  form.value = response.data!
  title.value = "修改部门"
  open.value = true
}

/** 提交按钮 */
async function submitForm() {
  if (!await validForm(deptRef.value)) return
  const editing = form.value.deptId != null
  await (editing ? updateDept : addDept)(form.value)
  modal.msgSuccess(editing ? "修改成功" : "新增成功")
  open.value = false
  getList()
}

/** 递归记录原始排序 */
function recordOriginalOrders(list: SysDept[]) {
  list.forEach(item => {
    if (item.deptId && item.orderNum != null) originalOrders.value[item.deptId] = item.orderNum
    if (item.children && item.children.length) {
      recordOriginalOrders(item.children)
    }
  })
}

/** 保存排序 */
async function handleSaveSort() {
  const changes: SysDept[] = []
  const collectChanged = (list: SysDept[]) => {
    list.forEach(item => {
      if (String(originalOrders.value[item.deptId!]) !== String(item.orderNum)) {
        changes.push(item)
      }
      if (item.children && item.children.length) {
        collectChanged(item.children)
      }
    })
  }
  collectChanged(deptList.value)
  if (changes.some(item => !validSortOrder(item.orderNum))) {
    modal.msgWarning(sortOrderRule.message)
    return
  }
  if (changes.length === 0) {
    modal.msgWarning("未检测到排序修改")
    return
  }
  try {
    await updateDeptSort({
      deptIds: changes.map(item => item.deptId!),
      orderNums: changes.map(item => String(item.orderNum)),
      versions: changes.map(item => item.version!)
    })
    modal.msgSuccess("排序保存成功")
  } catch (error) {
    if (!isVersionConflict(error)) throw error
  }
  await getList()
}

/** 删除按钮操作 */
function handleDelete(row: SysDept) {
  reset()
  return modal.confirm('是否确认删除名称为"' + row.deptName + '"的数据项?', '删除').then(function () {
    return delDept(row.deptId!)
  }).then(() => {
    getList()
    modal.msgSuccess("删除成功")
  }).catch(() => {
  })
}

getList()
</script>
