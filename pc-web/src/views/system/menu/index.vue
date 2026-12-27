<template>
  <div class="app-container">
    <table-filters :loading="loading" ref="queryRef" v-show="showSearch" resource="menu" :model="queryParams" :dicts="{sys_normal_disable, sys_show_hide}"
                   @search="handleQuery" @reset="resetQuery"/>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5" v-hasPermi="['system:menu:add']">
        <async-button kind="add" :action="handleAdd"/>
      </el-col>
      <el-col :span="1.5" v-hasPermi="['system:menu:edit']">
        <async-button kind="saveOrder" v-model:busy="savingSort" :disabled="loading" :action="handleSaveSort"/>
      </el-col>
      <el-col :span="1.5">
        <async-button kind="expand" @click="toggleExpandAll"/>
      </el-col>
      <el-col :span="1.5" v-hasPermi="['system:menu:query']">
        <async-button kind="changes" @click="router.push('/system/menu-changes/index')"/>
      </el-col>
      <right-toolbar :columns="grid?.columnMenu" v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <virtual-table :reset-filters="queryRef?.resetApplied" :row-actions="rowActions" :failure="failure" :keywords="keywords" @retry="getList"
                   table-id="system-menu" ref="grid" external-tools v-loading="loading" :data="menuList" row-key="menuId" :columns="tableColumns"
                   tree-column="menuName" :expand-all="isExpandAll">
      <template #menuName="{ row }">
        <svg-icon :icon-class="row.icon"/>
        <span class="ml5"><match-text :text="row.menuName" :keyword="keywords.menuName"/></span>
      </template>
      <template #menuType="{ row }">
        <el-tag v-if="row.menuType === menuType.directory && row.isFrame === menuSwitch.yes" type="danger" size="small">外链
        </el-tag>
        <el-tag v-else-if="row.menuType === menuType.directory" type="primary" size="small">目录</el-tag>
        <el-tag v-else-if="row.menuType === menuType.page && row.isFrame === menuSwitch.yes" type="danger" size="small">外链
        </el-tag>
        <el-tag v-else-if="row.menuType === menuType.page" type="success" size="small">菜单</el-tag>
        <el-tag v-else-if="row.menuType === menuType.button" type="warning" size="small">按钮</el-tag>
      </template>
      <template #orderNum="{ row }">
        <el-input-number v-model="row.orderNum" :disabled="savingSort || !checkPermi(['system:menu:edit'])" controls-position="right"/>
      </template>
      <template #status="{ row }">
        <dict-tag :options="sys_normal_disable" :value="row.status"/>
      </template>
    </virtual-table>

    <edit-dialog v-if="detailId" :model-value="true" title="菜单详情" detail="menu"
                 :detail-id="detailId" :load-detail="getMenu" :dicts="{sys_normal_disable, sys_show_hide}" @cancel="detailId = undefined"/>

    <!-- 添加或修改菜单对话框 -->
    <edit-dialog :title="title" v-model="open" :record="form" :submit="submitForm" @cancel="cancel">
      <el-form ref="menuRef" :model="form" :rules="rules" label-width="100px">
        <el-row :gutter="16">
          <el-col :span="24">
            <field-item label="上级菜单">
              <el-tree-select
                  v-model="form.parentId"
                  :data="menuOptions"
                  :props="{ label: 'menuName', children: 'children' }"
                  value-key="menuId"
                  placeholder="选择上级菜单"
                  check-strictly
              />
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <field-item label="菜单名称" prop="menuName">
              <el-input v-model="form.menuName" placeholder="请输入菜单名称"/>
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12" v-if="form.menuType !== menuType.button">
            <field-item label="菜单图标" prop="icon">
              <el-popover
                  placement="bottom-start"
                  width="min(90vw, 34rem)"
                  trigger="click"
              >
                <template #reference>
                  <el-input v-model="form.icon" placeholder="点击选择图标" @blur="showSelectIcon" readonly>
                    <template #prefix>
                      <svg-icon
                          v-if="form.icon"
                          :icon-class="form.icon"
                          class="el-input__icon"
                          style="height: 32px;width: 16px;"
                      />
                      <el-icon v-else style="height: 32px;width: 16px;">
                        <search/>
                      </el-icon>
                    </template>
                  </el-input>
                </template>
                <icon-select ref="iconSelectRef" @selected="selected" :active-icon="form.icon"/>
              </el-popover>
            </field-item>
          </el-col>
          <el-col :span="24">
            <field-item label="菜单类型" prop="menuType">
              <el-radio-group v-model="form.menuType">
                <el-radio :value="menuType.directory" :disabled="parentIsPage">目录</el-radio>
                <el-radio :value="menuType.page" :disabled="parentIsPage || hasRoutes">菜单</el-radio>
                <el-radio :value="menuType.button" :disabled="children.length > 0">按钮</el-radio>
              </el-radio-group>
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <field-item label="显示排序" prop="orderNum">
              <el-input-number v-model="form.orderNum" controls-position="right"/>
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12" v-if="form.menuType === menuType.page">
            <field-item label="路由名称" prop="routeName"
                        hint="默认不填则和路由地址相同：如地址为：`user`，则名称为`User`（注意：因为router会删除名称相同路由，为避免名字的冲突，特殊情况下请自定义，保证唯一性）">
              <el-input v-model="form.routeName" placeholder="请输入路由名称"/>
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12" v-if="form.menuType !== menuType.button">
            <field-item label="是否外链"
                        hint="选择是外链则路由地址需要以`http(s)://`开头">
              <el-radio-group v-model="form.isFrame">
                <el-radio :value="menuSwitch.yes" class="tone-green">是</el-radio>
                <el-radio :value="menuSwitch.no" class="tone-red">否</el-radio>
              </el-radio-group>
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12" v-if="form.menuType !== menuType.button">
            <field-item label="路由地址" prop="path"
                        hint="访问的路由地址，如：`user`，如外网地址需内链访问则以`http(s)://`开头">
              <el-input v-model="form.path" placeholder="请输入路由地址"/>
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12" v-if="form.menuType !== menuType.directory">
            <field-item label="权限字符"
                        hint="控制器中定义的权限字符，如：@PreAuthorize(`@ss.hasPermi('system:user:list')`)">
              <el-input v-model="form.perms" placeholder="请输入权限标识" maxlength="100"/>
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12" v-if="form.menuType === menuType.page">
            <field-item label="组件路径" prop="component"
                        hint="访问的组件路径，如：`system/user/index`，默认在`views`目录下">
              <el-input v-model="form.component" placeholder="请输入组件路径"/>
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12" v-if="form.menuType === menuType.page">
            <field-item label="路由参数" prop="query"
                        hint='路由参数请填写 JSON 对象，例如 {"tab":"1"}'>
              <el-input v-model="form.query" placeholder="请输入路由参数" maxlength="255"/>
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12" v-if="form.menuType === menuType.page">
            <field-item label="是否缓存"
                        hint="选择是则会被`keep-alive`缓存，需要匹配组件的`name`和地址保持一致">
              <el-radio-group v-model="form.isCache">
                <el-radio :value="menuSwitch.yes" class="tone-green">缓存</el-radio>
                <el-radio :value="menuSwitch.no" class="tone-red">不缓存</el-radio>
              </el-radio-group>
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12" v-if="form.menuType !== menuType.button">
            <field-item label="显示状态"
                        hint="选择隐藏则路由将不会出现在侧边栏，但仍然可以访问">
              <el-radio-group v-model="form.visible">
                <el-radio
                    v-for="dict in sys_show_hide" :class="statusTone(dict.label)"
                    :key="dict.value"
                    :value="dict.value"
                >{{ dict.label }}
                </el-radio>
              </el-radio-group>
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <field-item label="菜单状态"
                        hint="选择停用则路由将不会出现在侧边栏，也不能被访问">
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
        </el-row>
      </el-form>
    </edit-dialog>
  </div>
</template>

<script setup lang="ts" name="Menu">
import type {Router, NavigationFailure} from 'vue-router'
import type {FormRules, FormInstance} from 'element-plus'
import type {R, TableColumn, RowActions, FilterControls} from '@/types'
import type {Ref, ShallowRef, ComputedRef, ToRefs, TemplateRef} from 'vue'
import type {DictOption} from '@/store/modules/dict'
import {statusTone} from '@shared/button-actions'
import {handleTree, useTableQuery} from '@/utils/ruoyi'
import {checkPermi} from '@/utils/permission'
import {isVersionConflict} from '@shared/error-code'
import {isMenuQuery, menuPayload, menuSwitch, menuType, rootId} from '@shared/ui-fields'
import {sortOrderRule, validSortOrder} from '@/utils/validate'
import modal, {validForm} from '@/plugins/modal'
import type {TableColumnMenu} from '@/types/api/common'
import {addMenu, delMenu, getMenu, listMenu, updateMenu, updateMenuSort,} from "@/api/system/menu"
import SvgIcon from "@/components/SvgIcon/index.vue"
import IconSelect from "@/components/IconSelect/index.vue"
import type {MenuQueryParams, SysMenu} from '@/types/api/system/menu'

const router: Router = useRouter()
const detailId: Ref<string | undefined> = ref<string>()
const canQuery: ComputedRef<boolean> = computed<boolean>((): boolean => checkPermi(['system:menu:query']))
/**
 * 按当前权限和记录状态生成菜单行操作。
 *
 * @param row - 当前菜单记录
 * @returns 可用的操作及对应的处理函数
 */
function rowActions(row: SysMenu): RowActions {
  return {
    detail: canQuery.value && ((): void => {
      reset()
      detailId.value = row.menuId
    }),
    edit: canQuery.value && checkPermi(['system:menu:edit']) && ((): Promise<void> => handleUpdate(row)),
    add: row.menuType !== menuType.button && checkPermi(['system:menu:add']) && ((): Promise<void> => handleAdd(row)),
    history: canQuery.value && ((): Promise<void | NavigationFailure | undefined> => router.push('/system/menu-changes/index/' + row.menuId)),
    remove: checkPermi(['system:menu:remove']) && ((): Promise<void> => handleDelete(row))
  }
}

const grid: Ref<{columnMenu: TableColumnMenu} | undefined> = ref<{columnMenu: TableColumnMenu}>()
/** 菜单列表的列定义及行操作布局。 */
const tableColumns: TableColumn[] = [
  {key: 'menuName', title: '菜单名称', weight: 2.4, align: 'left'},
  {key: 'menuType', title: '类型', weight: 0.88},
  {key: 'orderNum', title: '排序', weight: 1.12},
  {key: 'perms', title: '权限标识', weight: 1.45, align: 'left'},
  {key: 'component', title: '组件路径', weight: 1.55, align: 'left'},
  {key: 'status', title: '状态', weight: 0.78},
  {key: 'actions', title: '操作', weight: 2.36}
]

const menuRef: TemplateRef<FormInstance> = useTemplateRef<FormInstance>('menuRef')
const queryRef: TemplateRef<FilterControls> = useTemplateRef<FilterControls>('queryRef')
const {sys_show_hide, sys_normal_disable}: Record<"sys_normal_disable" | "sys_show_hide", ComputedRef<DictOption[]>> = useDict("sys_show_hide", "sys_normal_disable")

const menuList: Ref<SysMenu[]> = ref<SysMenu[]>([])
const open: Ref<boolean> = ref<boolean>(false)
const {loading, failure, keywords, loadTable}: ReturnType<typeof useTableQuery> = useTableQuery()
const showSearch: Ref<boolean> = ref<boolean>(true)
const title: Ref<string> = ref<string>("")
const allMenus: ShallowRef<SysMenu[]> = shallowRef<SysMenu[]>([])
let originalMenu: SysMenu | undefined
const isExpandAll: Ref<boolean> = ref<boolean>(false)
const iconSelectRef: Ref<{reset: () => void} | null> = ref<{reset: () => void} | null>(null)
const originalOrders: Ref<Record<string, number>> = ref<Record<string, number>>({})
const savingSort: Ref<boolean> = ref<boolean>(false)

/** 菜单管理页的表单与筛选状态。 */
type FormState = {
  /** 正在编辑的菜单资料 */
  form: SysMenu,
  /** 菜单表单校验规则 */
  rules: FormRules,
  /** 菜单列表筛选条件 */
  queryParams: MenuQueryParams
}
const data: FormState = reactive<FormState>({
  form: {} as SysMenu,
  queryParams: {
    menuName: undefined,
    visible: undefined
  } as MenuQueryParams,
  rules: {
    menuName: [{required: true, whitespace: true, message: "菜单名称不能为空", trigger: 'blur'}],
    orderNum: [sortOrderRule],
    path: [{required: true, whitespace: true, message: "路由地址不能为空", trigger: 'blur'}],
    query: [{
      /**
       * 检查菜单预设路由参数是否满足查询对象格式。
       *
       * @param _rule - 表单校验器传入的规则
       * @param value - 待保存的路由参数文本
       * @returns 参数是否符合路由查询格式
       */
      validator: (_rule: unknown, value: unknown): boolean => isMenuQuery(value),
      message: '路由参数必须为 JSON 对象，例如 {"tab":"1"}',
      trigger: 'blur'
    }]
  },
})

const {queryParams, form, rules}: ToRefs<typeof data> = toRefs(data)

/**
 * 查询菜单列表并构建树，记录各节点初始顺序供保存时比较。
 *
 * @returns 菜单树加载任务
 */
function getList(): Promise<void> {
  return loadTable<R<SysMenu[]>>(queryParams.value, (): Promise<R<SysMenu[]>> => listMenu(queryParams.value), (response: R<SysMenu[]>): void => {
    menuList.value = handleTree(response.data, "menuId")
    recordOriginalOrders(menuList.value)
  }, (): void => {
    menuList.value = []
  })
}

// 基于未筛选的全量菜单判断层级。目录可以嵌套路由，页面下只能挂按钮。
const children: ComputedRef<SysMenu[]> = computed<SysMenu[]>((): SysMenu[] => form.value.menuId ? allMenus.value.filter((node: SysMenu): boolean => node.parentId === form.value.menuId) : [])
const hasRoutes: ComputedRef<boolean> = computed<boolean>((): boolean => children.value.some((node: SysMenu): boolean => node.menuType !== menuType.button))
const parentIsPage: ComputedRef<boolean> = computed<boolean>((): boolean => allMenus.value.some((node: SysMenu): boolean =>
  node.menuId === form.value.parentId && node.menuType === menuType.page))
/** 带可选状态和下级节点的上级菜单候选项。 */
type MenuOption = SysMenu & {
  /** 该菜单是否禁止选作上级 */
  disabled: boolean,
  /** 可供选择的下级菜单 */
  children: MenuOption[]
}
/** 上级菜单选择器中的虚拟根节点。 */
type MenuRoot = {
  /** 顶层菜单的父节点标识 */
  menuId: typeof rootId,
  /** 根节点展示名称 */
  menuName: string,
  /** 可选的顶层菜单列表 */
  children: MenuOption[]
}
const menuOptions: ComputedRef<MenuRoot[]> = computed<MenuRoot[]>((): MenuRoot[] => {
  // 从完整菜单树排除当前分支和按钮，避免下级被提升到根层。
  function candidates(nodes: SysMenu[]): MenuOption[] {
    return nodes.filter((node: SysMenu): boolean => node.menuId !== form.value.menuId && node.menuType !== menuType.button)
      .map((node: SysMenu): MenuOption => ({
        ...node, children: candidates(node.children ?? []),
        disabled: node.menuType === menuType.page && form.value.menuType !== menuType.button
      }))
  }
  return [{menuId: rootId, menuName: "主类目", children: candidates(handleTree(allMenus.value, "menuId"))}]
})

/** 关闭菜单编辑对话框并重置表单。 */
function cancel(): void {
  open.value = false
  reset()
}

// 离开缓存页时更换表单对象，废弃尚未返回的编辑请求。
onDeactivated(cancel)

/** 恢复菜单表单默认值，更换草稿以作废未返回的详情请求。 */
function reset(): void {
  originalMenu = undefined
  form.value = {
    menuId: undefined,
    parentId: rootId,
    menuName: undefined,
    icon: undefined,
    menuType: menuType.directory,
    orderNum: undefined,
    isFrame: menuSwitch.no,
    isCache: menuSwitch.yes,
    visible: '0',
    status: '0'
  }
  menuRef.value?.resetFields()
}

/** 展开图标选择器前重置其中的搜索状态。 */
function showSelectIcon(): void {
  iconSelectRef.value?.reset()
}

/**
 * 将选中的图标名称写入菜单表单。
 *
 * @param name - 图标名称
 */
function selected(name: string): void {
  form.value.icon = name
}

/** 应用当前筛选条件并重新加载菜单树。 */
function handleQuery(): void {
  getList()
}

/** 重置筛选表单并重新加载菜单树。 */
function resetQuery(): void {
  queryRef.value?.resetFields()
  handleQuery()
}

/**
 * 加载可用的上级菜单并打开新增表单，丢弃过期请求的结果。
 *
 * @param row - 预选的上级菜单，未指定时使用默认值
 * @returns 上级选项加载和新增表单初始化任务
 */
async function handleAdd(row?: SysMenu): Promise<void> {
  reset()
  const draft: typeof form.value = form.value
  const {data}: R<SysMenu[]> = await listMenu()
  if (draft !== form.value) return
  allMenus.value = data
  form.value.parentId = row?.menuId ?? rootId
  if (parentIsPage.value) form.value.menuType = menuType.button
  open.value = true
  title.value = "添加菜单"
}

/** 在全部展开和全部折叠之间切换菜单树。 */
function toggleExpandAll(): void {
  isExpandAll.value = !isExpandAll.value
}

/**
 * 并行加载菜单详情与上级候选项，草稿仍有效时打开编辑表单。
 *
 * @param row - 待修改的菜单节点
 * @returns 详情及上级选项加载任务
 */
async function handleUpdate(row: SysMenu): Promise<void> {
  reset()
  const draft: typeof form.value = form.value
  const [menus, response]: [R<SysMenu[]>, R<SysMenu>] = await Promise.all([listMenu(), getMenu(row.menuId!)])
  if (draft !== form.value) return
  allMenus.value = menus.data
  form.value = response.data!
  originalMenu = {...form.value}
  open.value = true
  title.value = "修改菜单"
}

/**
 * 按节点类型整理路由字段并校验保存菜单，成功后刷新菜单树。
 *
 * @returns 菜单表单校验和保存任务
 */
async function submitForm(): Promise<void> {
  if (!await validForm(menuRef.value)) return
  const editing: boolean = form.value.menuId != null
  await (editing ? updateMenu : addMenu)(menuPayload(form.value, originalMenu))
  modal.msgSuccess(editing ? "修改成功" : "新增成功")
  open.value = false
  getList()
}

/**
 * 递归记录各菜单节点的原显示顺序。
 *
 * @param list - 本层及下级菜单节点
 */
function recordOriginalOrders(list: SysMenu[]): void {
  list.forEach((item: SysMenu): void => {
    if (item.menuId && item.orderNum != null) originalOrders.value[item.menuId] = item.orderNum
    if (item.children && item.children.length) {
      recordOriginalOrders(item.children)
    }
  })
}

/**
 * 校验顺序变化的菜单节点，按编号、目标顺序和原版本批量保存。
 *
 * @returns 菜单排序校验和保存任务
 */
async function handleSaveSort(): Promise<void> {
  const changes: SysMenu[] = []
  // 逐层比较菜单显示顺序，仅收集相对初始值有变化的节点。
  const collectChanged: (list: SysMenu[]) => void = (list: SysMenu[]): void => {
    list.forEach((item: SysMenu): void => {
      if (String(originalOrders.value[item.menuId!]) !== String(item.orderNum)) {
        changes.push(item)
      }
      if (item.children && item.children.length) {
        collectChanged(item.children)
      }
    })
  }
  collectChanged(menuList.value)
  if (changes.some((item: SysMenu): boolean => !validSortOrder(item.orderNum))) {
    modal.msgWarning(sortOrderRule.message)
    return
  }
  if (changes.length === 0) {
    modal.msgWarning("未检测到排序修改")
    return
  }
  try {
    await updateMenuSort({
      menuIds: changes.map((item: SysMenu): string => item.menuId!),
      orderNums: changes.map((item: SysMenu): string => String(item.orderNum)),
      versions: changes.map((item: SysMenu): number => item.version!)
    })
    modal.msgSuccess("排序保存成功")
  } catch (error: unknown) {
    if (!isVersionConflict(error)) throw error
  }
  await getList()
}

/**
 * 按名称确认删除单个菜单，成功后刷新树。
 *
 * @param row - 待删除的菜单节点
 * @returns 菜单删除确认及请求任务
 */
function handleDelete(row: SysMenu): Promise<void> {
  reset()
  return modal.confirm('是否确认删除名称为"' + row.menuName + '"的数据项?', '删除').then(function (): Promise<R<void>> {
    return delMenu(row.menuId!)
  }).then((): void => {
    getList()
    modal.msgSuccess("删除成功")
  }).catch((): void => {
  })
}

getList()
</script>
