<template>
  <div class="app-container">
    <table-filters :loading="loading" ref="queryRef" v-show="showSearch" resource="dept" :model="queryParams" :dicts="{sys_normal_disable}"
                   @search="handleQuery" @reset="resetQuery"/>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <async-button
            type="primary"
            plain
            icon="Plus"
            :action="handleAdd"
            v-hasPermi="['system:dept:add']"
        >新增
        </async-button>
      </el-col>
      <el-col :span="1.5">
        <async-button
            type="success"
            plain
            icon="Check"
            :action="handleSaveSort"
            v-hasPermi="['system:dept:edit']"
        >保存排序
        </async-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
            type="info"
            plain
            icon="Sort"
            @click="toggleExpandAll"
        >展开/折叠
        </el-button>
      </el-col>
      <el-col :span="1.5" v-hasPermi="['system:dept:query']">
        <el-button type="primary" plain icon="Clock" @click="router.push('/system/dept-changes/index')">变更日志</el-button>
      </el-col>
      <right-toolbar :columns="grid?.columnMenu" v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <virtual-table :failure="failure" :keywords="keywords" @retry="getList"
                   table-id="system-dept" ref="grid" external-tools v-loading="loading" :data="deptList" row-key="deptId" :columns="tableColumns"
                   tree-column="deptName" :expand-all="isExpandAll">
      <template #orderNum="{ row }">
        <el-input-number v-model="row.orderNum" controls-position="right" :min="0"/>
      </template>
      <template #status="{ row }">
        <dict-tag :options="sys_normal_disable" :value="row.status"/>
      </template>
      <template #createTime="{ row }">
        <span>{{ parseTime(row.createTime) }}</span>
      </template>
      <template #actions="{ row }">
        <async-button aria-label="修改" title="修改" link type="primary" icon="Edit" :action="() => handleUpdate(row)" v-hasPermi="['system:dept:edit']">
          修改
        </async-button>
        <async-button aria-label="新增" title="新增" link type="success" icon="Plus" :action="() => handleAdd(row)" v-hasPermi="['system:dept:add']">
          新增
        </async-button>
        <async-button aria-label="删除" title="删除" v-if="row.parentId !== rootId" link type="danger" icon="Delete" :action="() => handleDelete(row)"
                   v-hasPermi="['system:dept:remove']">删除
        </async-button>
        <el-tooltip content="变更历史" placement="top">
          <el-button aria-label="变更历史" link type="primary" icon="Clock" v-hasPermi="['system:dept:query']"
                     @click="router.push('/system/dept-changes/index/' + row.deptId)"/>
        </el-tooltip>
      </template>
    </virtual-table>

    <!-- 添加或修改部门对话框 -->
    <edit-dialog :title="title" v-model="open" :record="form" :submit="submitForm" @cancel="cancel">
      <el-form ref="deptRef" :model="form" :rules="rules" label-width="80px">
        <el-row :gutter="16">
          <el-col :span="24" v-if="form.parentId !== rootId">
            <el-form-item label="上级部门" prop="parentId">
              <el-tree-select
                  v-model="form.parentId"
                  :data="deptOptions"
                  :props="{ value: 'deptId', label: 'deptName', children: 'children' }"
                  value-key="deptId"
                  placeholder="选择上级部门"
                  check-strictly
              />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="部门名称" prop="deptName">
              <el-input v-model="form.deptName" placeholder="请输入部门名称"/>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="显示排序" prop="orderNum">
              <el-input-number v-model="form.orderNum" controls-position="right" :min="0"/>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="部门状态">
              <el-radio-group v-model="form.status">
                <el-radio
                    v-for="dict in sys_normal_disable"
                    :key="dict.value"
                    :value="dict.value"
                >{{ dict.label }}
                </el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="负责人" prop="leader">
              <el-input v-model="form.leader" placeholder="请输入负责人" maxlength="20"/>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="联系电话" prop="phone">
              <el-input v-model="form.phone" placeholder="请输入联系电话" maxlength="11"/>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="邮箱" prop="email">
              <el-input v-model="form.email" placeholder="请输入邮箱" maxlength="50"/>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
    </edit-dialog>
  </div>
</template>

<script setup lang="ts" name="Dept">
import {rootId, mobilePattern, emailPattern} from '@shared/ui-fields.js'
import {validForm} from '@/plugins/modal'
import {useTableQuery} from '@/utils/ruoyi'
import type {TableColumnMenu} from '@/types/api/common'
import {addDept, delDept, getDept, listDept, listDeptExcludeChild, updateDept, updateDeptSort} from "@/api/system/dept"
import type {DeptQueryParams, SysDept} from '@/types/api/system/dept'
import type {TreeSelect} from '@/types/api/common'

const router = useRouter()
const grid = ref<{columnMenu: TableColumnMenu}>()
const tableColumns = [
  {key: 'deptName', icon: 'tree', title: '部门名称', weight: 2.1, align: 'left'},
  {key: 'orderNum', title: '排序', weight: 1.24},
  {key: 'status', title: '状态', weight: 0.78},
  {key: 'createTime', title: '创建时间', weight: 1.65},
  {key: 'actions', title: '操作', weight: 2.2}
]

const {proxy} = getCurrentInstance()
const {sys_normal_disable} = useDict("sys_normal_disable")

const deptList = ref<any[]>([])
const open = ref<boolean>(false)
const {loading, failure, keywords, loadTable} = useTableQuery()
const showSearch = ref<boolean>(true)
const title = ref<string>("")
const deptOptions = ref<TreeSelect[]>([])
const isExpandAll = ref<boolean>(true)
const originalOrders = ref<Record<number, number>>({})

const data = reactive({
  form: {} as SysDept,
  queryParams: {
    deptName: undefined,
    status: undefined
  } as DeptQueryParams,
  rules: {
    parentId: [{required: true, message: "上级部门不能为空", trigger: "blur"}],
    deptName: [{required: true, message: "部门名称不能为空", trigger: "blur"}],
    orderNum: [{required: true, message: "显示排序不能为空", trigger: "blur"}],
    email: [{pattern: emailPattern, message: "请输入正确的邮箱地址", trigger: ["blur", "change"]}],
    phone: [{pattern: mobilePattern, message: "请输入正确的手机号码", trigger: "blur"}]
  },
})

const {queryParams, form, rules} = toRefs(data)

/** 查询部门列表 */
function getList() {
  return loadTable(queryParams.value, () => listDept(queryParams.value), response => {
    deptList.value = proxy.handleTree(response.data, "deptId")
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
    status: "0"
  }
  proxy.resetForm("deptRef")
}

/** 搜索按钮操作 */
function handleQuery() {
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  proxy.resetForm("queryRef")
  handleQuery()
}

/** 新增按钮操作 */
async function handleAdd(row?: SysDept) {
  reset()
  const options = await listDept()
  deptOptions.value = proxy.handleTree(options.data, "deptId")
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
  const [options, response] = await Promise.all([listDeptExcludeChild(row.deptId!), getDept(row.deptId!)])
  deptOptions.value = proxy.handleTree(options.data, "deptId")
  form.value = response.data!
  title.value = "修改部门"
  open.value = true
}

/** 提交按钮 */
async function submitForm() {
  if (!await validForm(proxy.$refs.deptRef)) return
  const editing = form.value.deptId != null
  await (editing ? updateDept : addDept)(form.value)
  proxy.$modal.msgSuccess(editing ? "修改成功" : "新增成功")
  open.value = false
  getList()
}

/** 递归记录原始排序 */
function recordOriginalOrders(list: SysDept[]) {
  list.forEach(item => {
    originalOrders.value[item.deptId] = item.orderNum
    if (item.children && item.children.length) {
      recordOriginalOrders(item.children)
    }
  })
}

/** 保存排序 */
function handleSaveSort() {
  const changedDeptIds: string[] = []
  const changedOrderNums: number[] = []
  const collectChanged = (list: SysDept[]) => {
    list.forEach(item => {
      if (String(originalOrders.value[item.deptId!]) !== String(item.orderNum)) {
        changedDeptIds.push(item.deptId!)
        changedOrderNums.push(item.orderNum!)
      }
      if (item.children && item.children.length) {
        collectChanged(item.children)
      }
    })
  }
  collectChanged(deptList.value)
  if (changedDeptIds.length === 0) {
    proxy.$modal.msgWarning("未检测到排序修改")
    return
  }
  return updateDeptSort({deptIds: changedDeptIds.join(","), orderNums: changedOrderNums.join(",")}).then(() => {
    proxy.$modal.msgSuccess("排序保存成功")
    recordOriginalOrders(deptList.value)
  })
}

/** 删除按钮操作 */
function handleDelete(row: SysDept) {
  return proxy.$modal.confirm('是否确认删除名称为"' + row.deptName + '"的数据项?').then(function () {
    return delDept(row.deptId!)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("删除成功")
  }).catch(() => {
  })
}

getList()
</script>
