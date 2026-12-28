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
        <async-button kind="batchRemove" :disabled="multiple" :action="(): Promise<void> => handleDelete([...ids])"/>
      </el-col>
      <right-toolbar :columns="grid?.columnMenu" v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <!-- 表格数据 -->
    <virtual-table :reset-filters="queryRef?.resetApplied" :row-actions="rowActions" :failure="failure" :keywords="keywords" @retry="getList"
                   table-id="system-role" ref="grid" external-tools v-loading="loading" :data="roleList" row-key="roleId" :columns="tableColumns"
                   :selectable="canDelete" @update:selection="handleSelectionChange">
      <template #status="{ row }">
        <el-radio-group
            :model-value="row.status"
            :aria-label="row.roleName"
            class="table-status"
            :disabled="changingStatus || loading || row.roleId === adminRoleId || !checkPermi(['system:role:edit'])"
            @change="handleStatusChange(row, String($event))"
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
    <edit-dialog :title="title" v-model="open" :record="form" :submit="submitForm" :selection="(): (number | string)[] => menuRef?.getCheckedKeys() ?? []" @cancel="cancel">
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
    <edit-dialog :title="title" v-model="openDataScope" :record="form" :submit="submitDataScope" :selection="(): (number | string)[] => deptRef?.getCheckedKeys() ?? []" @cancel="cancelDataScope">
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
import type {Router, NavigationFailure} from 'vue-router'
import type {RoleMenuTreeselectResult, RoleDeptTreeResult, PageRes, R, TableColumn, RowActions, FilterControls} from '@/types'
import type {FormRules, FormInstance, TreeInstance} from 'element-plus'
import type {Ref, ShallowRef, ComputedRef, ToRefs, TemplateRef} from 'vue'
import type {DictOption} from '@/store/modules/dict'
import {statusTone} from '@shared/button-actions'
import TreeFinder from './TreeFinder.vue'
import {download} from '@/utils/request'
import {DEFAULT_PAGINATION, FIRST_PAGE} from '@shared/constants/pagination'
import {parseTime, useTableQuery} from '@/utils/ruoyi'
import {checkPermi} from '@/utils/permission'
import {adminRoleId, normalStatus} from '@shared/ui-fields'
import {requiredInput, sortOrderRule} from '@/utils/validate'
import {isNotified, isVersionConflict} from '@shared/error-code'
import modal, {validForm} from '@/plugins/modal'
import type {TableColumnMenu, TreeSelect} from '@/types/api/common'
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

/**
 * 判断当前角色是否可以删除。
 *
 * @param row - 目标角色
 * @returns 非内置管理员角色返回 true
 */
const canDelete: (row: SysRole) => boolean = (row: SysRole): boolean => row.roleId !== adminRoleId
const detailId: Ref<string | undefined> = ref<string>()
const canQuery: ComputedRef<boolean> = computed<boolean>((): boolean => checkPermi(['system:role:query']))
/**
 * 按当前权限和记录状态生成角色行操作。
 *
 * @param row - 当前角色记录
 * @returns 可用的操作及对应的处理函数
 */
function rowActions(row: SysRole): RowActions {
  return {
    detail: canQuery.value && ((): void => {
      reset()
      detailId.value = row.roleId
    }),
    edit: row.roleId !== adminRoleId && canQuery.value && checkPermi(['system:role:edit']) && ((): Promise<void> => handleUpdate(row)),
    scope: row.roleId !== adminRoleId && canQuery.value && checkPermi(['system:role:edit']) && ((): Promise<void> => handleDataScope(row)),
    assignUser: row.roleId !== adminRoleId && checkPermi(['system:role:edit']) && ((): void => handleAuthUser(row)),
    history: canQuery.value && ((): Promise<void | NavigationFailure | undefined> => router.push('/system/role-changes/index/' + row.roleId)),
    remove: canDelete(row) && checkPermi(['system:role:remove']) && ((): Promise<void> => handleDelete([row.roleId!]))
  }
}

const grid: Ref<{columnMenu: TableColumnMenu} | undefined> = ref<{columnMenu: TableColumnMenu}>()
/** 角色列表的列定义及行操作布局。 */
const tableColumns: TableColumn[] = [
  ...(checkPermi(['system:role:remove']) ? [{key: 'selection', weight: 0.46}] : []),
  {key: 'roleId', title: '角色编号', align: 'left'},
  {key: 'roleName', icon: 'peoples', title: '角色名称', weight: 1.2, align: 'left'},
  {key: 'roleKey', title: '权限字符', weight: 1.3, align: 'left'},
  {key: 'roleSort', title: '显示顺序', align: 'left'},
  {key: 'status', title: '状态', weight: 1.4},
  {key: 'createTime', title: '创建时间', weight: 1.65},
  {key: 'actions', title: '操作', weight: 2.05}
]

const router: Router = useRouter()
const queryRef: TemplateRef<FilterControls> = useTemplateRef<FilterControls>('queryRef')
const roleRef: TemplateRef<FormInstance> = useTemplateRef<FormInstance>('roleRef')
const {sys_normal_disable}: Record<"sys_normal_disable", ComputedRef<DictOption[]>> = useDict("sys_normal_disable")

const roleList: Ref<SysRole[]> = ref<SysRole[]>([])
const open: Ref<boolean> = ref<boolean>(false)
const {loading, failure, keywords, loadTable}: ReturnType<typeof useTableQuery> = useTableQuery()
const showSearch: Ref<boolean> = ref<boolean>(true)
const ids: Ref<string[]> = ref<string[]>([])
const multiple: Ref<boolean> = ref<boolean>(true)
const total: Ref<number> = ref<number>(0)
const title: Ref<string> = ref<string>("")
const menuOptions: Ref<TreeSelect[]> = ref<TreeSelect[]>([])
const menuExpand: Ref<boolean> = ref<boolean>(false)
const deptExpand: Ref<boolean> = ref<boolean>(true)
const deptOptions: Ref<TreeSelect[]> = ref<TreeSelect[]>([])
const openDataScope: Ref<boolean> = ref<boolean>(false)
const menuRef: ShallowRef<TreeInstance | undefined> = shallowRef<TreeInstance>()
const deptRef: ShallowRef<TreeInstance | undefined> = shallowRef<TreeInstance>()

/**
 * 角色数据范围的编码与选项名称，涵盖全部、自定义、部门、部门及下级和仅本人。
 *
 * @see [DataScopeType.value](../../../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/DataScopeType.java)
 */
const dataScopeOptions: Ref<{ value: string; label: string }[]> = ref<{ value: string; label: string }[]>([
  {value: '1', label: "全部数据权限"},
  {value: '2', label: "自定数据权限"},
  {value: '3', label: "本部门数据权限"},
  {value: '4', label: "本部门及以下数据权限"},
  {value: '5', label: "仅本人数据权限"}
])

/** 角色管理页的表单与筛选状态。 */
type FormState = {
  /** 正在编辑的角色资料 */
  form: SysRole,
  /** 角色表单校验规则 */
  rules: FormRules,
  /** 角色列表筛选条件 */
  queryParams: RoleQueryParams
}
const data: FormState = reactive<FormState>({
  form: {} as SysRole,
  queryParams: {
    ...DEFAULT_PAGINATION,
    roleName: undefined,
    roleKey: undefined,
    status: undefined
  } as RoleQueryParams,
  rules: {
    roleName: [requiredInput('角色名称')],
    roleKey: [requiredInput('权限字符')],
    roleSort: [sortOrderRule]
  },
})

const {queryParams, form, rules}: ToRefs<typeof data> = toRefs(data)

/**
 * 按当前筛选和分页条件查询角色，同步列表和总数。
 *
 * @returns 本次角色列表加载任务
 */
function getList(): Promise<void> {
  return loadTable<PageRes<SysRole>>(queryParams.value, (): Promise<PageRes<SysRole>> => listRole(queryParams.value), (response: PageRes<SysRole>): void => {
    roleList.value = response.data
    total.value = response.total
  }, (): void => {
    roleList.value = []
    total.value = 0
  })
}

/** 将角色查询切回第一页并应用当前筛选条件。 */
function handleQuery(): void {
  queryParams.value.pageNum = FIRST_PAGE
  getList()
}

/** 重置角色筛选表单并从第一页重新查询。 */
function resetQuery(): void {
  queryRef.value?.resetFields()
  handleQuery()
}

/**
 * 确认后删除指定角色，成功后重新查询列表。
 *
 * @param roleIds - 单个角色编号或批量选中的编号数组
 * @returns 删除确认和请求处理任务
 */
function handleDelete(roleIds: string[]): Promise<void> {
  reset()
  return modal.confirm('是否确认删除角色编号为"' + roleIds + '"的数据项?', '删除').then(function (): Promise<R<void>> {
    return delRole(roleIds)
  }).then((): void => {
    getList()
    modal.msgSuccess("删除成功")
  }).catch((): void => {
  })
}

/**
 * 按当前筛选条件导出角色并下载 Excel 文件。
 *
 * @returns 角色文件下载任务
 */
function handleExport(): Promise<void> {
  return download("system/role/export", {
    ...queryParams.value,
  }, `role_${new Date().getTime()}.xlsx`)
}

/**
 * 收集勾选的角色编号并更新批量操作按钮状态。
 *
 * @param selection - 表格当前选中的角色记录
 */
function handleSelectionChange(selection: SysRole[]): void {
  ids.value = selection.map((item: SysRole): string => item.roleId!)
  multiple.value = !selection.length
}

const changingStatus: Ref<boolean> = ref<boolean>(false)

/**
 * 确认后提交角色状态，等待列表刷新前保持原选项。
 *
 * @param row - 带原状态及版本号的角色
 * @param status - 字典中选定的目标状态
 * @returns 确认、写入及列表刷新完成
 */
async function handleStatusChange(row: SysRole, status: string): Promise<void> {
  if (changingStatus.value || loading.value || row.status === status || row.roleId === adminRoleId) return
  reset()
  changingStatus.value = true
  try {
    const text: string = status === normalStatus ? "启用" : "停用"
    if (!await modal.confirm('确认要' + text + '角色“' + row.roleName + '”吗？').then((): boolean => true, (): boolean => false)) return
    await changeRoleStatus(row.roleId!, status, row.version!)
    modal.msgSuccess(text + "成功")
    await getList()
  } catch (error: unknown) {
    if (isVersionConflict(error)) await getList()
    if (!isNotified(error)) throw error
  } finally {
    changingStatus.value = false
  }
}

/**
 * 打开所选角色的用户分配页。
 *
 * @param row - 目标角色
 */
function handleAuthUser(row: SysRole): void {
  router.push("/system/role-auth/user/" + row.roleId)
}

/** 重置角色表单、菜单和部门勾选状态及树展开状态。 */
function reset(): void {
  menuRef.value?.setCheckedKeys([])
  deptRef.value?.setCheckedKeys([])
  menuExpand.value = false
  deptExpand.value = true
  form.value = {
    roleId: undefined,
    roleName: undefined,
    roleKey: undefined,
    roleSort: 0,
    status: '0',
    menuIds: [],
    deptIds: [],
    menuCheckStrictly: true,
    deptCheckStrictly: true,
    remark: undefined
  }
  roleRef.value?.resetFields()
}

/**
 * 加载完整菜单选择树并初始化新增角色表单。
 *
 * @returns 角色新增表单初始化任务
 */
async function handleAdd(): Promise<void> {
  reset()
  const draft: typeof form.value = form.value
  const {data}: R<TreeSelect[]> = await menuTreeselect()
  if (draft !== form.value) return
  menuOptions.value = data
  open.value = true
  title.value = "添加角色"
}

/**
 * 先读取角色版本，再获取菜单授权，避免旧授权覆盖并发修改。
 *
 * @param row - 待编辑的角色
 * @returns 角色详情及菜单授权回填任务
 */
async function handleUpdate(row: SysRole): Promise<void> {
  reset()
  const draft: typeof form.value = form.value
  const roleId: string = row.roleId!
  // 先取版本，再读授权。期间有其他窗口保存时，当前版本会在提交时触发冲突。
  const response: R<SysRole> = await getRole(roleId)
  if (draft !== form.value) return
  const {data: tree}: R<RoleMenuTreeselectResult> = await roleMenuTreeselect(roleId)
  if (draft !== form.value) return
  form.value = response.data!
  form.value.roleSort = Number(form.value.roleSort)
  menuOptions.value = tree.menus
  title.value = "修改角色"
  open.value = true
  nextTick((): void => restoreChecked(menuRef.value, tree.checkedKeys))
}

// 父子联动关闭时只设置根节点不会影响子项。展开和全选都必须遍历完整的授权树。
/**
 * 递归展开完整授权树，供展开和全选操作遍历每个节点。
 *
 * @param nodes - 授权树根节点列表
 * @returns 按父节点优先顺序排列的全部节点
 */
function treeNodes(nodes: TreeSelect[]): TreeSelect[] {
  return nodes.flatMap((node: TreeSelect): TreeSelect[] => [node, ...treeNodes(node.children ?? [])])
}

// 从实际节点推导全选状态，单独取消、恢复和切换数据范围会同步更新。
/**
 * 基于可用节点的实际勾选状态判断全选，联动模式计入半选节点。
 *
 * @param tree - 授权树实例
 * @param nodes - 完整授权节点列表
 * @param linked - 是否启用父子勾选联动
 * @returns 至少有一个可用节点且全部满足选中条件时为 true
 */
function allChecked(tree: TreeInstance | undefined, nodes: TreeSelect[], linked?: boolean): boolean {
  if (!tree) return false
  const enabled: TreeSelect[] = treeNodes(nodes).filter((node: TreeSelect): boolean => !node.disabled)
  return enabled.length > 0 && enabled.every((item: TreeSelect): boolean | undefined => {
    const node: ReturnType<TreeInstance['getNode']> = tree.getNode(item.id!)
    return node?.checked || linked && node?.indeterminate
  })
}
const menuNodeAll: ComputedRef<boolean> = computed<boolean>((): boolean => allChecked(menuRef.value, menuOptions.value, form.value.menuCheckStrictly))
const deptNodeAll: ComputedRef<boolean> = computed<boolean>((): boolean => allChecked(deptRef.value, deptOptions.value, form.value.deptCheckStrictly))

/**
 * 将指定授权树的全部节点展开或折叠。
 *
 * @param value - 目标展开状态
 * @param type - 树类型，区分菜单与部门
 */
function handleCheckedTreeExpand(value: boolean, type: 'menu' | 'dept'): void {
  const tree: TreeInstance | undefined = type === 'menu' ? menuRef.value : deptRef.value
  if (!tree) return
  for (const node of treeNodes(type === 'menu' ? menuOptions.value : deptOptions.value)) {
    if (node.children?.length) tree.getNode(node.id!).expanded = value
  }
}

/**
 * 为指定授权树执行全选或取消全选。
 *
 * @param value - 目标勾选状态
 * @param type - 树类型，区分菜单与部门
 */
function handleCheckedTreeNodeAll(value: boolean, type: 'menu' | 'dept'): void {
  const tree: TreeInstance | undefined = type === 'menu' ? menuRef.value : deptRef.value
  if (!tree) return
  const nodes: TreeSelect[] = treeNodes(type === 'menu' ? menuOptions.value : deptOptions.value)
  const selected: TreeSelect[] = nodes.filter((node: TreeSelect): boolean => node.disabled ? tree.getNode(node.id!).checked : value)
  restoreChecked(tree, selected.map((node: TreeSelect): string => node.id!))
}

// 清除旧模式的半选，再按新模式计算父节点。回填父项不能顺带选中所有下级。
/**
 * 清除旧勾选状态后逐项恢复，避免选中父项时自动勾选所有下级。
 *
 * @param tree - 待恢复的授权树实例
 * @param keys - 需要回填的节点编号
 */
function restoreChecked(tree: TreeInstance | undefined, keys: (number | string)[]): void {
  if (!tree) return
  tree.setCheckedKeys([])
  for (const key of keys) tree.setChecked(key, true, false)
}

/**
 * 切换父子联动模式时保留已选节点，并在视图更新后重新计算勾选状态。
 *
 * @param tree - 切换联动模式的授权树
 */
function handleCheckedTreeConnect(tree?: TreeInstance): void {
  if (!tree) return
  const selected: (string | number)[] = tree.getCheckedKeys()
  nextTick((): void => restoreChecked(tree, selected))
}

/**
 * 汇总提交所需的授权节点编号，联动模式额外包含半选父节点。
 *
 * @param tree - 授权树实例
 * @param linked - 是否启用父子勾选联动
 * @returns 字符串形式的授权编号列表
 */
function checkedKeys(tree: TreeInstance, linked?: boolean): string[] {
  const selected: (string | number)[] = tree.getCheckedKeys()
  return (linked ? [...tree.getHalfCheckedKeys(), ...selected] : selected).map(String)
}

/**
 * 校验角色表单，连同选中的菜单授权一起保存。
 *
 * @returns 角色资料和菜单授权保存任务
 */
async function submitForm(): Promise<void> {
  if (!await validForm(roleRef.value) || !menuRef.value) return
  const editing: boolean = form.value.roleId != null
  const payload: SysRole = {...form.value, menuIds: checkedKeys(menuRef.value, form.value.menuCheckStrictly)}
  await (editing ? updateRole : addRole)(payload)
  modal.msgSuccess(editing ? "修改成功" : "新增成功")
  open.value = false
  getList()
}

/** 关闭角色编辑对话框并重置表单。 */
function cancel(): void {
  open.value = false
  openDataScope.value = false
  reset()
}

// 离开缓存页时更换表单对象，废弃尚未返回的编辑请求。
onDeactivated(cancel)

/**
 * 当数据范围切离自定义时清空已选部门。
 *
 * @param value - 新的数据范围编码，2 表示自定义
 */
function dataScopeSelectChange(value: string): void {
  if (value !== "2") {
    deptRef.value?.setCheckedKeys([])
  }
}

/**
 * 读取角色版本和部门授权，打开数据权限表单并恢复已选部门。
 *
 * @param row - 待配置数据范围的角色
 * @returns 角色及部门授权加载任务
 */
async function handleDataScope(row: SysRole): Promise<void> {
  reset()
  const draft: typeof form.value = form.value
  const response: R<SysRole> = await getRole(row.roleId!)
  if (draft !== form.value) return
  const {data: tree}: R<RoleDeptTreeResult> = await deptTreeSelect(row.roleId!)
  if (draft !== form.value) return
  form.value = response.data!
  deptOptions.value = tree.depts
  title.value = "分配数据权限"
  openDataScope.value = true
  nextTick((): void => restoreChecked(deptRef.value, tree.checkedKeys))
}

/**
 * 按角色版本保存数据范围和部门授权。
 *
 * @returns 数据权限保存任务
 */
async function submitDataScope(): Promise<void> {
  if (form.value.roleId == null || !deptRef.value) return
  await dataScope({...form.value, deptIds: checkedKeys(deptRef.value, form.value.deptCheckStrictly)})
  modal.msgSuccess("修改成功")
  openDataScope.value = false
  getList()
}

/** 关闭角色数据权限弹窗并清空授权草稿。 */
function cancelDataScope(): void {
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
