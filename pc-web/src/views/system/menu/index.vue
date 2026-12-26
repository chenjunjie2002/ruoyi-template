<template>
  <div class="app-container">
    <table-filters :loading="loading" ref="queryRef" v-show="showSearch" resource="menu" :model="queryParams"
                   :dicts="{sys_normal_disable, sys_show_hide}"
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

    <virtual-table :reset-filters="queryRef?.resetApplied" :row-actions="rowActions" :failure="failure"
                   :keywords="keywords" @retry="getList"
                   table-id="system-menu" ref="grid" external-tools v-loading="loading" :data="menuList"
                   row-key="menuId" :columns="tableColumns"
                   tree-column="menuName" :expand-all="isExpandAll">
      <template #menuName="{ row }">
        <svg-icon :icon-class="row.icon"/>
        <span class="ml5"><match-text :text="row.menuName" :keyword="keywords.menuName"/></span>
      </template>
      <template #menuType="{ row }">
        <el-tag v-if="row.menuType === 'M' && row.isFrame === '0'" type="danger" size="small">外链
        </el-tag>
        <el-tag v-else-if="row.menuType === 'M'" type="primary" size="small">目录</el-tag>
        <el-tag v-else-if="row.menuType === 'C' && row.isFrame === '0'" type="danger" size="small">外链
        </el-tag>
        <el-tag v-else-if="row.menuType === 'C'" type="success" size="small">菜单</el-tag>
        <el-tag v-else-if="row.menuType === 'F'" type="warning" size="small">按钮</el-tag>
      </template>
      <template #orderNum="{ row }">
        <el-input-number v-model="row.orderNum" :disabled="savingSort || !checkPermi(['system:menu:edit'])"
                         controls-position="right" :min="0"/>
      </template>
      <template #status="{ row }">
        <dict-tag :options="sys_normal_disable" :value="row.status"/>
      </template>
    </virtual-table>

    <edit-dialog v-if="detailId" :model-value="true" title="菜单详情" detail="menu"
                 :detail-id="detailId" :load-detail="getMenu" :dicts="{sys_normal_disable, sys_show_hide}"
                 @cancel="detailId = undefined"/>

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
          <el-col :xs="24" :sm="12" v-if="form.menuType != 'F'">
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
                <el-radio value="M">目录</el-radio>
                <el-radio value="C">菜单</el-radio>
                <el-radio value="F">按钮</el-radio>
              </el-radio-group>
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <field-item label="显示排序" prop="orderNum">
              <el-input-number v-model="form.orderNum" controls-position="right" :min="0"/>
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12" v-if="form.menuType == 'C'">
            <field-item label="路由名称" prop="routeName"
                        hint="默认不填则和路由地址相同：如地址为：`user`，则名称为`User`（注意：因为router会删除名称相同路由，为避免名字的冲突，特殊情况下请自定义，保证唯一性）">
              <el-input v-model="form.routeName" placeholder="请输入路由名称"/>
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12" v-if="form.menuType != 'F'">
            <field-item label="是否外链"
                        hint="选择是外链则路由地址需要以`http(s)://`开头">
              <el-radio-group v-model="form.isFrame">
                <el-radio value="0">是</el-radio>
                <el-radio value="1">否</el-radio>
              </el-radio-group>
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12" v-if="form.menuType != 'F'">
            <field-item label="路由地址" prop="path"
                        hint="访问的路由地址，如：`user`，如外网地址需内链访问则以`http(s)://`开头">
              <el-input v-model="form.path" placeholder="请输入路由地址"/>
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12" v-if="form.menuType != 'M'">
            <field-item label="权限字符"
                        hint="控制器中定义的权限字符，如：@PreAuthorize(`@ss.hasPermi('system:user:list')`)">
              <el-input v-model="form.perms" placeholder="请输入权限标识" maxlength="100"/>
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12" v-if="form.menuType == 'C'">
            <field-item label="组件路径" prop="component"
                        hint="访问的组件路径，如：`system/user/index`，默认在`views`目录下">
              <el-input v-model="form.component" placeholder="请输入组件路径"/>
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12" v-if="form.menuType == 'C'">
            <field-item label="路由参数"
                        hint='访问路由的默认传递参数，如：`{"id": 1, "name": "ry"}`'>
              <el-input v-model="form.query" placeholder="请输入路由参数" maxlength="255"/>
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12" v-if="form.menuType == 'C'">
            <field-item label="是否缓存"
                        hint="选择是则会被`keep-alive`缓存，需要匹配组件的`name`和地址保持一致">
              <el-radio-group v-model="form.isCache">
                <el-radio value="0">缓存</el-radio>
                <el-radio value="1">不缓存</el-radio>
              </el-radio-group>
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12" v-if="form.menuType != 'F'">
            <field-item label="显示状态"
                        hint="选择隐藏则路由将不会出现在侧边栏，但仍然可以访问">
              <el-radio-group v-model="form.visible">
                <el-radio
                    v-for="dict in sys_show_hide"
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
                    v-for="dict in sys_normal_disable"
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
import {handleTree, useTableQuery} from '@/utils/ruoyi'
import type {FormInstance} from 'element-plus'
import {checkPermi} from '@/utils/permission'
import {isVersionConflict} from '@shared/error-code'
import {rootId} from '@shared/ui-fields'
import modal, {validForm} from '@/plugins/modal'
import type {TableColumnMenu} from '@/types/api/common'
import {addMenu, delMenu, getMenu, listMenu, updateMenu, updateMenuSort,} from "@/api/system/menu"
import SvgIcon from "@/components/SvgIcon/index.vue"
import IconSelect from "@/components/IconSelect/index.vue"
import type {MenuQueryParams, SysMenu} from '@/types/api/system/menu'

const router = useRouter()
const detailId = ref<string>()
const canQuery = computed(() => checkPermi(['system:menu:query']))

function rowActions(row: SysMenu) {
  return {
    detail: canQuery.value && (() => {
      detailId.value = row.menuId
    }),
    edit: canQuery.value && checkPermi(['system:menu:edit']) && (() => handleUpdate(row)),
    add: checkPermi(['system:menu:add']) && (() => handleAdd(row)),
    history: canQuery.value && (() => router.push('/system/menu-changes/index/' + row.menuId)),
    remove: checkPermi(['system:menu:remove']) && (() => handleDelete(row))
  }
}

const grid = ref<{ columnMenu: TableColumnMenu }>()
const tableColumns = [
  {key: 'menuName', title: '菜单名称', weight: 2.4, align: 'left'},
  {key: 'menuType', title: '类型', weight: 0.88},
  {key: 'orderNum', title: '排序', weight: 1.12},
  {key: 'perms', title: '权限标识', weight: 1.45, align: 'left'},
  {key: 'component', title: '组件路径', weight: 1.55, align: 'left'},
  {key: 'status', title: '状态', weight: 0.78},
  {key: 'actions', title: '操作', weight: 2.36}
]

const menuRef = useTemplateRef<FormInstance>('menuRef')
const queryRef = useTemplateRef('queryRef')
const {sys_show_hide, sys_normal_disable} = useDict("sys_show_hide", "sys_normal_disable")

const menuList = ref<any[]>([])
const open = ref<boolean>(false)
const {loading, failure, keywords, loadTable} = useTableQuery()
const showSearch = ref<boolean>(true)
const title = ref<string>("")
const menuOptions = ref<any[]>([])
const isExpandAll = ref<boolean>(false)
const iconSelectRef = ref<any | null>(null)
const originalOrders = ref<Record<string, number>>({})
const savingSort = ref(false)

const data = reactive({
  form: {} as SysMenu,
  queryParams: {
    menuName: undefined,
    visible: undefined
  } as MenuQueryParams,
  rules: {
    menuName: [{required: true, message: "菜单名称不能为空", trigger: "blur"}],
    orderNum: [{required: true, message: "菜单顺序不能为空", trigger: "blur"}],
    path: [{required: true, message: "路由地址不能为空", trigger: "blur"}]
  },
})

const {queryParams, form, rules} = toRefs(data)

/** 查询菜单列表 */
function getList() {
  return loadTable(queryParams.value, () => listMenu(queryParams.value), response => {
    menuList.value = handleTree(response.data, "menuId")
    recordOriginalOrders(menuList.value)
  }, () => {
    menuList.value = []
  })
}

/** 查询菜单下拉树结构 */
function getTreeselect() {
  menuOptions.value = []
  return listMenu().then(response => {
    const menu: SysMenu = {menuId: rootId, menuName: "主类目", children: []}
    menu.children = handleTree(response.data, "menuId")
    menuOptions.value.push(menu)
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
    menuId: undefined,
    parentId: rootId,
    menuName: undefined,
    icon: undefined,
    menuType: "M",
    orderNum: undefined,
    isFrame: "1",
    isCache: "0",
    visible: "0",
    status: "0"
  }
  menuRef.value?.resetFields()
}

/** 展示下拉图标 */
function showSelectIcon() {
  iconSelectRef.value?.reset()
}

/** 选择图标 */
function selected(name: string) {
  form.value.icon = name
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
async function handleAdd(row?: SysMenu) {
  reset()
  await getTreeselect()
  if (row != null && row.menuId) {
    form.value.parentId = row.menuId
  } else {
    form.value.parentId = rootId
  }
  open.value = true
  title.value = "添加菜单"
}

/** 展开/折叠操作 */
function toggleExpandAll() {
  isExpandAll.value = !isExpandAll.value
}

/** 修改按钮操作 */
async function handleUpdate(row: SysMenu) {
  reset()
  await getTreeselect()
  return getMenu(row.menuId!).then(response => {
    form.value = response.data!
    open.value = true
    title.value = "修改菜单"
  })
}

/** 提交按钮 */
async function submitForm() {
  if (!await validForm(menuRef.value)) return
  const editing = form.value.menuId != null
  await (editing ? updateMenu : addMenu)(form.value)
  modal.msgSuccess(editing ? "修改成功" : "新增成功")
  open.value = false
  getList()
}

/** 递归记录原始排序 */
function recordOriginalOrders(list: SysMenu[]) {
  list.forEach(item => {
    if (item.menuId && item.orderNum != null) originalOrders.value[item.menuId] = item.orderNum
    if (item.children && item.children.length) {
      recordOriginalOrders(item.children)
    }
  })
}

/** 保存排序 */
async function handleSaveSort() {
  const changes: SysMenu[] = []
  const collectChanged = (list: SysMenu[]) => {
    list.forEach(item => {
      if (String(originalOrders.value[item.menuId!]) !== String(item.orderNum)) {
        changes.push(item)
      }
      if (item.children && item.children.length) {
        collectChanged(item.children)
      }
    })
  }
  collectChanged(menuList.value)
  if (changes.length === 0) {
    modal.msgWarning("未检测到排序修改")
    return
  }
  try {
    await updateMenuSort({
      menuIds: changes.map(item => item.menuId!),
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
function handleDelete(row: SysMenu) {
  return modal.confirm('是否确认删除名称为"' + row.menuName + '"的数据项?', '删除').then(function () {
    return delMenu(row.menuId!)
  }).then(() => {
    getList()
    modal.msgSuccess("删除成功")
  }).catch(() => {
  })
}

getList()
</script>
