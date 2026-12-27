<template>
  <div class="app-container">
    <table-filters :loading="loading" ref="queryRef" v-show="showSearch" resource="role" :model="queryParams" :dicts="{sys_normal_disable}"
                   @search="handleQuery" @reset="resetQuery"/>
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5" v-hasPermi="['system:role:add']">
        <async-button kind="add" :action="handleAdd"/>
      </el-col>
      <el-col :span="1.5" v-hasPermi="['system:role:export']">
        <async-button kind="export" :action="handleExport"/>
      </el-col>
      <el-col :span="1.5" v-hasPermi="['system:role:query']">
        <async-button kind="changes" @click="router.push('/system/role-changes/index')"/>
      </el-col>
      <el-col :span="1.5" v-hasPermi="['system:role:remove']">
        <async-button kind="batchRemove" :disabled="multiple" :action="() => handleDelete([...ids])"/>
      </el-col>
      <right-toolbar :columns="grid?.columnMenu" v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <!-- 表格数据 -->
    <virtual-table :reset-filters="queryRef?.resetApplied" :row-actions="rowActions" :failure="failure" :keywords="keywords" @retry="getList"
                   table-id="system-role" ref="grid" external-tools v-loading="loading" :data="roleList" row-key="roleId" :columns="tableColumns"
                   :selectable="canDelete" @update:selection="handleSelectionChange">
      <template #status="{ row }">
        <el-radio-group
            v-model="row.status"
            :aria-label="row.roleName"
            class="table-status"
            :disabled="row.roleId === adminRoleId || !checkPermi(['system:role:edit'])"
            @change="handleStatusChange(row)"
        >
          <el-radio v-for="dict in sys_normal_disable" :class="statusTone(dict.label)" :key="dict.value" :value="dict.value">{{
              dict.label
            }}
          </el-radio>
        </el-radio-group>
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

    <edit-dialog v-if="detailId" :model-value="true" title="角色详情" detail="role"
                 :detail-id="detailId" :load-detail="getRole" :dicts="{sys_normal_disable}" @cancel="detailId = undefined"/>

    <!-- 添加或修改角色配置对话框 -->
    <edit-dialog :title="title" v-model="open" :record="form" :submit="submitForm" :selection="() => menuRef?.getCheckedKeys() ?? []" @cancel="cancel">
      <el-form ref="roleRef" :model="form" :rules="rules" label-width="100px">
        <field-item label="角色名称" prop="roleName">
          <el-input v-model="form.roleName" placeholder="请输入角色名称"/>
        </field-item>
        <field-item label="权限字符" prop="roleKey"
                    hint="控制器中定义的权限字符，如：@PreAuthorize(`@ss.hasRole('admin')`)">
          <el-input v-model="form.roleKey" placeholder="请输入权限字符"/>
        </field-item>
        <field-item label="角色顺序" prop="roleSort">
          <el-input-number v-model="form.roleSort" controls-position="right"/>
        </field-item>
        <field-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio
                v-for="dict in sys_normal_disable" :class="statusTone(dict.label)"
                :key="dict.value"
                :value="dict.value"
            >{{ dict.label }}
            </el-radio>
          </el-radio-group>
        </field-item>
        <field-item label="菜单权限" class="permission-field">
          <el-checkbox v-model="menuExpand" @change="handleCheckedTreeExpand(Boolean($event), 'menu')">展开/折叠</el-checkbox>
          <el-checkbox :model-value="menuNodeAll" @change="handleCheckedTreeNodeAll(Boolean($event), 'menu')">全选/全不选
          </el-checkbox>
          <el-checkbox v-model="form.menuCheckStrictly" @change="handleCheckedTreeConnect(menuRef)">父子联动
          </el-checkbox>
          <tree-finder v-if="open" :tree="menuRef" :nodes="menuOptions" placeholder="查找菜单权限"/>
          <el-tree
              class="tree-border"
              :data="menuOptions"
              show-checkbox
              ref="menuRef"
              node-key="id"
              :check-strictly="!form.menuCheckStrictly"
              empty-text="加载中，请稍候"
              :props="{ label: 'label', children: 'children' }"
          ></el-tree>
        </field-item>
        <field-item label="备注">
          <el-input v-model="form.remark" type="textarea" placeholder="请输入内容"></el-input>
        </field-item>
      </el-form>
    </edit-dialog>

    <!-- 分配角色数据权限对话框 -->
    <edit-dialog :title="title" v-model="openDataScope" :record="form" :submit="submitDataScope" :selection="() => deptRef?.getCheckedKeys() ?? []" @cancel="cancelDataScope">
      <el-form :model="form" label-width="80px">
        <field-item label="角色名称">
          <el-input v-model="form.roleName" :disabled="true"/>
        </field-item>
        <field-item label="权限字符">
          <el-input v-model="form.roleKey" :disabled="true"/>
        </field-item>
        <field-item label="权限范围">
          <el-select v-model="form.dataScope" @change="dataScopeSelectChange">
            <el-option
                v-for="item in dataScopeOptions"
                :key="item.value"
                :label="item.label"
                :value="item.value"
            ></el-option>
          </el-select>
        </field-item>
        <field-item label="数据权限" class="permission-field" v-show="form.dataScope === '2'">
          <el-checkbox v-model="deptExpand" @change="handleCheckedTreeExpand(Boolean($event), 'dept')">展开/折叠</el-checkbox>
          <el-checkbox :model-value="deptNodeAll" @change="handleCheckedTreeNodeAll(Boolean($event), 'dept')">全选/全不选
          </el-checkbox>
          <el-checkbox v-model="form.deptCheckStrictly" @change="handleCheckedTreeConnect(deptRef)">父子联动
          </el-checkbox>
          <tree-finder v-if="openDataScope" :tree="deptRef" :nodes="deptOptions" placeholder="查找部门"/>
          <el-tree
              class="tree-border"
              :data="deptOptions"
              show-checkbox
              default-expand-all
              ref="deptRef"
              node-key="id"
              :check-strictly="!form.deptCheckStrictly"
              empty-text="加载中，请稍候"
              :props="{ label: 'label', children: 'children' }"
          ></el-tree>
        </field-item>
      </el-form>
    </edit-dialog>
  </div>
</template>

<script setup lang="ts" name="Role">
import {statusTone} from '@shared/button-actions'
import TreeFinder from './TreeFinder.vue'
import {download} from '@/utils/request'
import type {FormInstance, TreeInstance} from 'element-plus'
import {parseTime, useTableQuery} from '@/utils/ruoyi'
import {checkPermi} from '@/utils/permission'
import {adminRoleId} from '@shared/ui-fields'
import {sortOrderRule} from '@/utils/validate'
import {isVersionConflict} from '@shared/error-code'
import modal, {validForm} from '@/plugins/modal'
import type {TableColumnMenu} from '@/types/api/common'
import {
  addRole,
  changeRoleStatus,
  dataScope,
  delRole,
  deptTreeSelect,
  getRole,
  listRole,
  updateRole
} from "@/api/system/role"
import {roleMenuTreeselect, treeselect as menuTreeselect} from "@/api/system/menu"
import type {RoleQueryParams, SysRole} from '@/types/api/system/role'
import type {TreeSelect} from '@/types/api/common'

const canDelete = (row: SysRole) => row.roleId !== adminRoleId
const detailId = ref<string>()
const canQuery = computed(() => checkPermi(['system:role:query']))
function rowActions(row: SysRole) {
  return {
    detail: canQuery.value && (() => {
      reset()
      detailId.value = row.roleId
    }),
    edit: row.roleId !== adminRoleId && canQuery.value && checkPermi(['system:role:edit']) && (() => handleUpdate(row)),
    scope: row.roleId !== adminRoleId && canQuery.value && checkPermi(['system:role:edit']) && (() => handleDataScope(row)),
    assignUser: row.roleId !== adminRoleId && checkPermi(['system:role:edit']) && (() => handleAuthUser(row)),
    history: canQuery.value && (() => router.push('/system/role-changes/index/' + row.roleId)),
    remove: canDelete(row) && checkPermi(['system:role:remove']) && (() => handleDelete([row.roleId!]))
  }
}

const grid = ref<{columnMenu: TableColumnMenu}>()
const tableColumns = [
  ...(checkPermi(['system:role:remove']) ? [{key: 'selection', weight: 0.46}] : []),
  {key: 'roleId', title: '角色编号', align: 'left'},
  {key: 'roleName', icon: 'peoples', title: '角色名称', weight: 1.2, align: 'left'},
  {key: 'roleKey', title: '权限字符', weight: 1.3, align: 'left'},
  {key: 'roleSort', title: '显示顺序', align: 'left'},
  {key: 'status', title: '状态', weight: 1.4},
  {key: 'createTime', title: '创建时间', weight: 1.65},
  {key: 'actions', title: '操作', weight: 2.05}
]

const router = useRouter()
const queryRef = useTemplateRef('queryRef')
const roleRef = useTemplateRef<FormInstance>('roleRef')
const {sys_normal_disable} = useDict("sys_normal_disable")

const roleList = ref<SysRole[]>([])
const open = ref<boolean>(false)
const {loading, failure, keywords, loadTable} = useTableQuery()
const showSearch = ref<boolean>(true)
const ids = ref<string[]>([])
const multiple = ref<boolean>(true)
const total = ref<number>(0)
const title = ref<string>("")
const menuOptions = ref<TreeSelect[]>([])
const menuExpand = ref<boolean>(false)
const deptExpand = ref<boolean>(true)
const deptOptions = ref<TreeSelect[]>([])
const openDataScope = ref<boolean>(false)
const menuRef = shallowRef<TreeInstance>()
const deptRef = shallowRef<TreeInstance>()

/** 数据范围选项*/
const dataScopeOptions = ref([
  {value: "1", label: "全部数据权限"},
  {value: "2", label: "自定数据权限"},
  {value: "3", label: "本部门数据权限"},
  {value: "4", label: "本部门及以下数据权限"},
  {value: "5", label: "仅本人数据权限"}
])

const data = reactive({
  form: {} as SysRole,
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    roleName: undefined,
    roleKey: undefined,
    status: undefined
  } as RoleQueryParams,
  rules: {
    roleName: [{required: true, whitespace: true, message: "角色名称不能为空", trigger: "blur"}],
    roleKey: [{required: true, whitespace: true, message: "权限字符不能为空", trigger: "blur"}],
    roleSort: [sortOrderRule]
  },
})

const {queryParams, form, rules} = toRefs(data)

/** 查询角色列表 */
function getList() {
  return loadTable(queryParams.value, () => listRole(queryParams.value), response => {
    roleList.value = response.data
    total.value = response.total
  }, () => {
    roleList.value = []
    total.value = 0
  })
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

/** 删除按钮操作 */
function handleDelete(roleIds: string[]) {
  reset()
  return modal.confirm('是否确认删除角色编号为"' + roleIds + '"的数据项?', '删除').then(function () {
    return delRole(roleIds)
  }).then(() => {
    getList()
    modal.msgSuccess("删除成功")
  }).catch(() => {
  })
}

/** 导出按钮操作 */
function handleExport() {
  return download("system/role/export", {
    ...queryParams.value,
  }, `role_${new Date().getTime()}.xlsx`)
}

/** 多选框选中数据 */
function handleSelectionChange(selection: SysRole[]) {
  ids.value = selection.map(item => item.roleId!)
  multiple.value = !selection.length
}

/** 角色状态修改 */
function handleStatusChange(row: SysRole) {
  reset()
  const text = row.status === "0" ? "启用" : "停用"
  modal.confirm('确认要"' + text + '""' + row.roleName + '"角色吗?').then(function () {
    return changeRoleStatus(row.roleId!, row.status!, row.version!)
  }).then(() => {
    getList()
    modal.msgSuccess(text + "成功")
  }).catch(error => {
    row.status = row.status === "0" ? "1" : "0"
    if (isVersionConflict(error)) return getList()
  })
}

/** 分配用户 */
function handleAuthUser(row: SysRole) {
  router.push("/system/role-auth/user/" + row.roleId)
}

/** 重置新增的表单以及其他数据  */
function reset() {
  menuRef.value?.setCheckedKeys([])
  deptRef.value?.setCheckedKeys([])
  menuExpand.value = false
  deptExpand.value = true
  form.value = {
    roleId: undefined,
    roleName: undefined,
    roleKey: undefined,
    roleSort: 0,
    status: "0",
    menuIds: [],
    deptIds: [],
    menuCheckStrictly: true,
    deptCheckStrictly: true,
    remark: undefined
  }
  roleRef.value?.resetFields()
}

/** 添加角色 */
async function handleAdd() {
  reset()
  const draft = form.value
  const {data} = await menuTreeselect()
  if (draft !== form.value) return
  menuOptions.value = data
  open.value = true
  title.value = "添加角色"
}

/** 修改角色 */
async function handleUpdate(row: SysRole) {
  reset()
  const draft = form.value
  const roleId = row.roleId!
  // 先取版本，再读授权。期间有其他窗口保存时，当前版本会在提交时触发冲突。
  const response = await getRole(roleId)
  if (draft !== form.value) return
  const {data: tree} = await roleMenuTreeselect(roleId)
  if (draft !== form.value) return
  form.value = response.data!
  form.value.roleSort = Number(form.value.roleSort)
  menuOptions.value = tree.menus
  title.value = "修改角色"
  open.value = true
  nextTick(() => restoreChecked(menuRef.value, tree.checkedKeys))
}

// 父子联动关闭时只设置根节点不会影响子项。展开和全选都必须遍历完整的授权树。
function treeNodes(nodes: TreeSelect[]): TreeSelect[] {
  return nodes.flatMap(node => [node, ...treeNodes(node.children ?? [])])
}

// 从实际节点推导全选状态，单独取消、恢复和切换数据范围会同步更新。
function allChecked(tree: TreeInstance | undefined, nodes: TreeSelect[], linked?: boolean) {
  if (!tree) return false
  const enabled = treeNodes(nodes).filter(node => !node.disabled)
  return enabled.length > 0 && enabled.every(item => {
    const node = tree.getNode(item.id!)
    return node?.checked || linked && node?.indeterminate
  })
}
const menuNodeAll = computed(() => allChecked(menuRef.value, menuOptions.value, form.value.menuCheckStrictly))
const deptNodeAll = computed(() => allChecked(deptRef.value, deptOptions.value, form.value.deptCheckStrictly))

/** 树权限（展开/折叠）*/
function handleCheckedTreeExpand(value: boolean, type: 'menu' | 'dept') {
  const tree = type === 'menu' ? menuRef.value : deptRef.value
  if (!tree) return
  for (const node of treeNodes(type === 'menu' ? menuOptions.value : deptOptions.value)) {
    if (node.children?.length) tree.getNode(node.id!).expanded = value
  }
}

/** 树权限（全选/全不选） */
function handleCheckedTreeNodeAll(value: boolean, type: 'menu' | 'dept') {
  const tree = type === 'menu' ? menuRef.value : deptRef.value
  if (!tree) return
  const nodes = treeNodes(type === 'menu' ? menuOptions.value : deptOptions.value)
  const selected = nodes.filter(node => node.disabled ? tree.getNode(node.id!).checked : value)
  restoreChecked(tree, selected.map(node => node.id!))
}

// 清除旧模式的半选，再按新模式计算父节点。回填父项不能顺带选中所有下级。
function restoreChecked(tree: TreeInstance | undefined, keys: (number | string)[]) {
  if (!tree) return
  tree.setCheckedKeys([])
  for (const key of keys) tree.setChecked(key, true, false)
}

function handleCheckedTreeConnect(tree?: TreeInstance) {
  if (!tree) return
  const selected = tree.getCheckedKeys()
  nextTick(() => restoreChecked(tree, selected))
}

function checkedKeys(tree: TreeInstance, linked?: boolean) {
  const selected = tree.getCheckedKeys()
  return (linked ? [...tree.getHalfCheckedKeys(), ...selected] : selected).map(String)
}

/** 提交按钮 */
async function submitForm() {
  if (!await validForm(roleRef.value) || !menuRef.value) return
  const editing = form.value.roleId != null
  const payload = {...form.value, menuIds: checkedKeys(menuRef.value, form.value.menuCheckStrictly)}
  await (editing ? updateRole : addRole)(payload)
  modal.msgSuccess(editing ? "修改成功" : "新增成功")
  open.value = false
  getList()
}

/** 取消按钮 */
function cancel() {
  open.value = false
  reset()
}

// 离开缓存页时更换表单对象，废弃尚未返回的编辑请求。
onDeactivated(cancel)

/** 选择角色权限范围触发 */
function dataScopeSelectChange(value: string) {
  if (value !== "2") {
    deptRef.value?.setCheckedKeys([])
  }
}

/** 分配数据权限操作 */
async function handleDataScope(row: SysRole) {
  reset()
  const draft = form.value
  const response = await getRole(row.roleId!)
  if (draft !== form.value) return
  const {data: tree} = await deptTreeSelect(row.roleId!)
  if (draft !== form.value) return
  form.value = response.data!
  deptOptions.value = tree.depts
  title.value = "分配数据权限"
  openDataScope.value = true
  nextTick(() => restoreChecked(deptRef.value, tree.checkedKeys))
}

/** 提交按钮（数据权限） */
async function submitDataScope() {
  if (form.value.roleId == null || !deptRef.value) return
  await dataScope({...form.value, deptIds: checkedKeys(deptRef.value, form.value.deptCheckStrictly)})
  modal.msgSuccess("修改成功")
  openDataScope.value = false
  getList()
}

/** 取消按钮（数据权限）*/
function cancelDataScope() {
  openDataScope.value = false
  reset()
}

getList()
</script>

<style lang="scss" scoped>
@use '../../../../../shared/platinum';

.permission-field {
  :deep(.el-form-item__label) { align-self: flex-start; }
  :deep(.el-form-item__content) { min-width: 0; }
  :deep(.el-checkbox) { margin-inline-end: .9rem; }
  .tree-border {
    max-height: clamp(9rem, 30dvh, 19rem);
    overflow: auto;
    padding-block: .25rem;
    --el-tree-node-content-height: var(--admin-control-height);
  }
  // 连续定位时直接展开路径，避免滚动距离被展开动画中间帧截断。
  .tree-finder.has-result + .tree-border :deep(.el-tree-node__children) {
    max-height: none !important;
    transition: none !important;
    overflow-anchor: none;
  }
  .tree-finder.has-result + .tree-border :deep(.el-tree-node.is-current > .el-tree-node__content) {
    @include platinum.liquid-row;
    color: var(--btn-blue);
  }
}
</style>
