<template>
  <!-- #ifdef MP-WEIXIN -->
  <page-meta :page-style="$appearance.pageStyle" :background-color="$appearance.navigationColor">
    <navigation-bar :background-color="$appearance.navigationColor" :front-color="$appearance.dark ? '#ffffff' : '#000000'"/>
  </page-meta>
  <!-- #endif -->
  <mobile-navigation :title="navigationTitle" back fallback-tab="/pages/work/index" :before-back="editorGuard.leave" :modified="editorGuard.dirty.value">
    <!-- 保存的数据已确定，成功退页前不再接收输入或更改权限。 -->
    <view class="edit-page mobile-panel" :inert="saving || undefined">
      <view v-if="!authorized" class="page-state">{{ forbiddenMessage }}</view>
      <view v-else-if="loading" class="page-state">加载中</view>
      <view v-else-if="failed === 'forbidden'" class="page-state">{{ forbiddenMessage }}</view>
      <button v-else-if="failed" class="page-retry mobile-action" :class="buttonActions.refresh.tone" @click="loadForm">
        <uni-icons :type="buttonActions.refresh.mobileIcon" size="18" color="var(--action-tone)"/>重新加载
      </button>
      <template v-else>
        <uni-segmented-control style-type="text" active-color="var(--mac-blue)" v-if="type === 'role'" :current="activeTab"
                               :values="['基本信息', '菜单权限']" @clickItem="activeTab = $event.currentIndex"/>
        <uni-forms v-show="!activeTab" :model="form" label-position="top">
          <uni-forms-item v-for="item in visibleFields" :id="'field-' + item.key" :key="item.key" :name="item.key"
                          :class="{'is-invalid': !!fieldErrors[item.key]}"
                          :label="item.label" :required="!!item.required" :error-message="fieldErrors[item.key]">
            <template #label><field-label :label="item.label" :required="!!item.required" form/></template>
            <view v-if="item.multiple && options[item.key].length" class="selection-actions">
              <button v-for="command in selectionButtons" :key="command.key" class="mobile-action"
                      :class="command.tone" @click="selectOptions(item.key, command.key)">
                <uni-icons :type="command.mobileIcon" size="17" color="var(--action-tone)"/>{{ command.label }}
              </button>
            </view>
            <template v-if="item.multiple && options[item.key].length <= 2">
              <view v-for="choice in options[item.key]" :key="choice.value" class="assignment">
                <text>{{ choice.text }}</text>
                <uni-data-checkbox class="mac-options" mode="tag" :disabled="choice.disabled" :localdata="assignmentChoices"
                                   :model-value="assigned(item.key).includes(choice.value) ? yesNo.yes : yesNo.no"
                                   @change="setAssignment(item.key, choice.value, $event.detail.value)"/>
              </view>
            </template>
            <uni-data-checkbox v-else-if="item.multiple" v-model="form[item.key]" multiple
                               :localdata="options[item.key]"/>
            <uni-data-select v-else-if="item.select && (options[item.key].length > 2 || options[item.key].some(hasParent))"
                             v-model="form[item.key]" :localdata="options[item.key]" :clear="!item.required"/>
            <uni-data-checkbox class="mac-options" mode="tag" v-else-if="item.select || item.dict || item.radio" v-model="form[item.key]"
                               :localdata="options[item.key]"/>
            <template v-else-if="item.key === 'noticeContent'">
              <!-- #ifdef H5 -->
              <button class="image-button mobile-action" :class="buttonActions.upload.tone"
                      :loading="uploading" :disabled="uploading || saving" @click="chooseImage">
                <uni-icons :type="buttonActions.upload.mobileIcon" color="var(--action-tone)" size="18"/>
                上传图片
              </button>
              <view id="noticeEditor" class="notice-editor"></view>
              <!-- #endif -->
              <!-- #ifndef H5 -->
              <editor id="noticeEditor" class="notice-editor" :class="{'is-focused': editorFocused}"
                      @focus="editorFocused = true" @blur="editorFocused = false"
                      @ready="initEditor" @input="form.noticeContent = $event.detail.html"/>
              <!-- #endif -->
            </template>
            <uni-easyinput v-else v-model="form[item.key]" :type="item.input || 'text'"
                           :error-message="fieldErrors[item.key]" :focus="focusKey === item.key" :cursor-spacing="88"
                           @blur="finishInput(item.key, $event.detail.value)"
                           :maxlength="item.max || -1" :disabled="saving || item.readonly || (item.key === 'userName' && !!id)"
                           :clearable="!item.readonly"/>
          </uni-forms-item>
        </uni-forms>
        <view v-if="activeTab" class="permissions">
          <uni-easyinput v-if="menuNodes.length" v-model="menuSearch" name="permissionSearch" class="permission-search" prefix-icon="search"
                         confirm-type="search" placeholder="查找菜单权限" aria-label="查找菜单权限"/>
          <view v-if="!menuSearch.trim() && menuNodes.length" class="selection-actions">
            <button v-for="command in selectionButtons" :key="command.key" class="mobile-action"
                    :class="command.tone" @click="selectMenus(command.key)">
              <uni-icons :type="command.mobileIcon" size="17" color="var(--action-tone)"/>{{ command.label }}
            </button>
          </view>
          <view v-if="!visibleMenus.length" class="page-state" role="status">{{ menuSearch.trim() ? '没有找到相关权限' : '暂无数据' }}</view>
          <label v-for="node in visibleMenus" :key="node.value" class="permission" :class="{'is-disabled': node.disabled}"
                 :style="{'--tree-depth': node.branch.lines.length}">
            <tree-guides :branch="node.branch" :active="selectedMenus.has(node.value) && !node.disabled"/>
            <!-- 点击图标和文字都由原生勾选事件触发，避免 H5 的 checkbox 拦截行点击。 -->
            <checkbox-group class="choice-check" :class="{'is-checked': selectedMenus.has(node.value)}" @change="toggleMenu(node)">
              <uni-icons v-if="selectedMenus.has(node.value)" type="checkmarkempty" size="18" color="var(--liquid-ink)" aria-hidden="true"/>
              <checkbox class="native-check" :value="node.value" :checked="selectedMenus.has(node.value)"
                        :disabled="node.disabled" :aria-label="node.text"/>
            </checkbox-group>
            <text>{{ node.text }}</text>
          </label>
        </view>
        <view class="actions">
          <button :disabled="saving || uploading" @click="cancel">取消</button>
          <button class="primary" :loading="saving" :disabled="saving || uploading" @click="submit">确定</button>
        </view>
      </template>
    </view>
    <page-feedback :show-top="showTop" above-actions/>
  </mobile-navigation>
</template>

<script setup lang="ts">
import type {R} from '@/utils/request'
import type {DictOption} from '@/store/modules/dict'
import TreeGuides from '@/components/TreeGuides.vue'
import {listedTreeRows, treeRows, type TreeRow} from '@shared/tree-branches'
import FieldLabel from '@/components/FieldLabel.vue'
import MobileNavigation from '@/components/MobileNavigation.vue'
import PageFeedback from '@/components/PageFeedback.vue'
import {onPageScroll} from '@dcloudio/uni-app'
import {pageTop, loadFailure, locateField, protectEditor} from '@/utils/common'
import {isMenuQuery, maxSortOrder, menuPayload, pageSelection} from '@shared/ui-fields'
import {buttonActions, statusTone} from '@shared/button-actions'
import {mobilePattern, emailPattern} from '@/utils/validate'
import {computed, nextTick, ref, shallowRef, type Ref, type ComputedRef, type ShallowRef} from 'vue'
import {onLoad} from '@dcloudio/uni-app'
// #ifdef H5
import Quill, {type Range} from 'quill'
import 'quill/dist/quill.core.css'
import {uploadFile} from '@/api/common'
// #endif
import {
  imageMimeTypes,
  menuSwitch,
  menuType,
  normalStatus,
  passwordLength,
  rootId,
  workPages,
  yesNo
} from '@/utils/constant'
import type {Menu, TreeOption, UserDetail, WorkForm, WorkRow, Department} from '@/api/system/work'
import type {EditablePage, WorkPageConfig} from '@/utils/constant'
import {getDeptParents, getDeptTree, getMenuTree, getRoleMenuTree, workApi} from '@/api/system/work'
import {useDict} from '@/utils/dict'
import useDictStore from '@/store/modules/dict'
import auth from '@/plugins/auth'
import modal from '@/plugins/modal'
import tab from '@/plugins/tab'
import {forbiddenMessage} from '@shared/error-code'

interface FormField {
  key: string
  label: string
  dict?: string
  initial?: string | number
  input?: string
  max?: number
  required?: boolean
  multiple?: boolean
  select?: boolean
  radio?: boolean
  readonly?: boolean
}
interface Choice {
  value: string
  text: string
  disabled?: boolean
  menuType?: string
  branch?: WorkRow['branch']
}
interface MenuNode extends Choice {
  disabled: boolean
  parentIds: string[]
  branch: NonNullable<Choice['branch']>
}
type Selection = 'all' | 'invert' | 'clear'

const navigationTitle: Ref<string> = ref<string>('系统管理')
const type: Ref<EditablePage> = ref<EditablePage>('user')
const authorized: Ref<boolean> = ref<boolean>(false)
const id: Ref<string> = ref<string>('')
const dictType: Ref<string> = ref<string>('')
const loading: Ref<boolean> = ref<boolean>(true)
const failed: Ref<false | ReturnType<typeof loadFailure>> = ref<false | ReturnType<typeof loadFailure>>(false)
const saving: Ref<boolean> = ref<boolean>(false)
// #ifndef H5
const editorFocused: Ref<boolean> = ref<boolean>(false)
// #endif
const uploading: Ref<boolean> = ref<boolean>(false)
const form: Ref<WorkForm> = ref<WorkForm>({})
let originalMenu: WorkForm | undefined
const touched: Ref<Set<string>> = ref<Set<string>>(new Set<string>())
const submitted: Ref<boolean> = ref<boolean>(false)
const focusKey: Ref<string> = ref<string>('')
const loadedOptions: Ref<Record<string, Choice[]>> = ref<Record<string, Choice[]>>({})
const options: ComputedRef<Record<string, Choice[]>> = computed<Record<string, Choice[]>>((): Record<string, Choice[]> => {
  const choices: Record<string, Choice[]> = loadedOptions.value
  if (type.value !== 'menu' || !choices.parentId) return choices
  // 菜单页下只能挂按钮。保留完整树和当前选择，改选目录或主类目后恢复其他类型。
  if (form.value.menuType !== menuType.button) {
    return {...choices, parentId: choices.parentId.map((parent: Choice): Choice =>
        parent.menuType === menuType.page ? {...parent, disabled: true} : parent)}
  }
  const parent: Choice | undefined = choices.parentId.find((item: Choice): boolean => item.value === form.value.parentId)
  if (parent?.menuType !== menuType.page) return choices
  return {...choices, menuType: choices.menuType.map((item: Choice): Choice =>
      item.value === menuType.button ? item : {...item, disabled: true})}
})
const menuTree: ShallowRef<TreeOption[]> = shallowRef<TreeOption[]>([])
const menuNodes: ComputedRef<MenuNode[]> = computed<MenuNode[]>((): MenuNode[] => flattenTree(menuTree.value))
const menuSearch: Ref<string> = ref<string>('')
const selectedMenus: Ref<Set<string>> = ref<Set<string>>(new Set<string>())
const activeTab: Ref<number> = ref<number>(0)
const editorGuard: ReturnType<typeof protectEditor> = protectEditor((): string => JSON.stringify([
  {...form.value, postIds: form.value.postIds?.slice().sort(), roleIds: form.value.roleIds?.slice().sort()},
  [...selectedMenus.value].sort()
]), (): boolean => saving.value || uploading.value)
const page: ComputedRef<WorkPageConfig> = computed<WorkPageConfig>((): WorkPageConfig => workPages[type.value])

const assignmentChoices: (Choice & {tagClass: string})[] = [{text: '是', value: yesNo.yes}, {text: '否', value: yesNo.no}].map(withTone)
const status: FormField = {key: 'status', label: '状态', dict: 'sys_normal_disable', initial: normalStatus}
const remark: FormField = {key: 'remark', label: '备注', input: 'textarea', max: 500}
const order: FormField = {key: 'orderNum', label: '显示排序', input: 'number', initial: 0, required: true}
const email: FormField = {key: 'email', label: '邮箱', max: 50}
const fields: Record<EditablePage, FormField[]> = {
  user: [
    {key: 'userName', label: '用户名称', required: true, max: 20},
    {key: 'nickName', label: '用户昵称', required: true, max: 30},
    {key: 'phonenumber', label: '手机号码', max: 11},
    {key: 'deptId', label: '部门名称', select: true},
    email,
    {key: 'sex', label: '用户性别', dict: 'sys_user_sex'},
    status,
    {key: 'password', label: '用户密码', input: 'password', required: true, max: passwordLength.max},
    {key: 'postIds', label: '岗位', multiple: true},
    {key: 'roleIds', label: '角色', multiple: true},
    remark
  ],
  role: [
    {key: 'roleName', label: '角色名称', required: true, max: 30},
    {key: 'roleKey', label: '权限字符', required: true, max: 100},
    {...order, key: 'roleSort', label: '显示顺序'},
    status, remark
  ],
  dept: [
    {key: 'deptName', label: '部门名称', required: true, max: 30},
    {key: 'parentId', label: '上级部门', select: true, required: true},
    {key: 'leader', label: '负责人', max: 20},
    order, status,
    {key: 'phone', label: '联系电话', max: 11},
    email
  ],
  menu: [
    {key: 'menuName', label: '菜单名称', required: true, max: 50},
    {key: 'menuType', label: '菜单类型', required: true, radio: true, initial: menuType.directory},
    {key: 'parentId', label: '上级菜单', select: true, required: true, initial: rootId},
    order,
    {key: 'path', label: '路由地址', max: 200, required: true},
    {key: 'perms', label: '权限标识', max: 100},
    {key: 'component', label: '组件路径', max: 200},
    {key: 'visible', label: '显示状态', dict: 'sys_show_hide', initial: normalStatus},
    status,
    {key: 'icon', label: '菜单图标', max: 100},
    {key: 'routeName', label: '路由名称', max: 50},
    {key: 'query', label: '路由参数', max: 255},
    {key: 'isFrame', label: '是否外链', radio: true, initial: menuSwitch.no},
    {key: 'isCache', label: '是否缓存', radio: true, initial: menuSwitch.yes}
  ],
  post: [
    {key: 'postName', label: '岗位名称', required: true, max: 50},
    {key: 'postCode', label: '岗位编码', required: true, max: 64},
    {...order, key: 'postSort', label: '显示顺序'},
    status, remark
  ],
  dict: [
    {key: 'dictName', label: '字典名称', required: true, max: 100},
    {key: 'dictType', label: '字典类型', required: true, max: 100},
    status, remark
  ],
  data: [
    {key: 'dictLabel', label: '数据标签', required: true, max: 100},
    {key: 'dictValue', label: '数据键值', required: true, max: 100},
    {...order, key: 'dictSort', label: '数据排序'},
    status,
    {key: 'dictType', label: '字典类型', readonly: true, required: true},
    {key: 'cssClass', label: '样式属性', max: 100},
    {key: 'listClass', label: '回显样式', select: true, initial: 'default'},
    {key: 'isDefault', label: '是否默认', dict: 'sys_yes_no', initial: yesNo.no},
    remark
  ],
  config: [
    {key: 'configName', label: '参数名称', required: true, max: 100},
    {key: 'configKey', label: '参数键名', required: true, max: 100},
    {key: 'configValue', label: '参数键值', required: true, max: 500},
    {key: 'configType', label: '系统内置', dict: 'sys_yes_no', initial: yesNo.no},
    remark
  ],
  notice: [
    {key: 'noticeTitle', label: '公告标题', required: true, max: 50},
    {key: 'noticeType', label: '公告类型', required: true, dict: 'sys_notice_type'},
    {...status, dict: 'sys_notice_status'},
    {key: 'noticeContent', label: '内容'}
  ]
}

const visibleFields: ComputedRef<FormField[]> = computed<FormField[]>((): FormField[] => fields[type.value].filter(({key}: FormField): boolean => {
  if (key === 'password') return !id.value
  if (type.value !== 'menu') return true
  const kind: string | undefined = form.value.menuType
  if (key === 'perms') return kind !== menuType.directory
  if (['component', 'query', 'isCache', 'routeName'].includes(key)) return kind === menuType.page
  if (['path', 'isFrame', 'visible', 'icon'].includes(key)) return kind !== menuType.button
  return true
}))

function hasParent(option: Choice): boolean {
  return !!option.branch?.lines.length
}

function flattenTree(nodes: TreeOption[]): MenuNode[] {
  return treeRows<TreeOption>(nodes, (node: TreeOption): string => node.id,
      (node: TreeOption): TreeOption[] | undefined => node.children)
      .map(({node, parents, lines, open}: TreeRow<TreeOption>): MenuNode => ({
        value: node.id, text: node.label, disabled: !!node.disabled, parentIds: parents, branch: {lines, open}
      }))
}

const visibleMenus: ComputedRef<MenuNode[]> = computed<MenuNode[]>((): MenuNode[] => {
  const query: string = menuSearch.value.trim().toLowerCase()
  if (!query) return menuNodes.value
  // 命中父级时展开完整子树。其余祖先只标明路径，禁止由它勾选未展示的分支。
  function matches(nodes: TreeOption[]): TreeOption[] {
    return nodes.flatMap((node: TreeOption): TreeOption[] => {
      if (node.label.toLowerCase().includes(query)) return [node]
      const children: TreeOption[] = node.children ? matches(node.children) : []
      return children.length ? [{...node, children, disabled: true}] : []
    })
  }
  return flattenTree(matches(menuTree.value))
})

function withTone(choice: Choice): Choice & {tagClass: string} {
  return {...choice, tagClass: statusTone(choice.text)}
}

async function loadOptions(data?: UserDetail): Promise<void> {
  const choices: Record<string, Choice[]> = {}
  const dictFields: (FormField & { dict: string })[] = fields[type.value].filter((item: FormField): item is FormField & {dict: string} => !!item.dict)
  const dictionaries: Record<string, DictOption[]> = await useDict(...dictFields.map((item: FormField & { dict: string }): string => item.dict))
  for (const item of dictFields) choices[item.key] = dictionaries[item.dict].map(withTone)

  if (data) {
    const {data: departments}: R<TreeOption[]> = await getDeptTree()
    choices.deptId = flattenTree(departments)
    choices.postIds = data.posts.map((post: { postId: string; postName: string; status: string }): { value: string; text: string; disabled: boolean } => ({
      value: post.postId, text: post.postName, disabled: post.status !== normalStatus
    }))
    choices.roleIds = data.roles.map((role: { roleId: string; roleName: string; status: string }): { value: string; text: string; disabled: boolean } => ({
      value: role.roleId, text: role.roleName, disabled: role.status !== normalStatus
    }))
  }
  if (type.value === 'dept') {
    const {data: departments}: R<Department[]> = id.value ? await getDeptParents(id.value) : await workApi.dept.list()
    choices.parentId = listedTreeRows<'deptId', Department>(departments, 'deptId').map(({node, lines, open}: TreeRow<Department>): Choice => ({
      value: node.deptId, text: node.deptName, disabled: node.status !== normalStatus, branch: {lines, open}
    }))
    if (form.value.parentId === rootId) choices.parentId.unshift({text: '主类目', value: rootId})
  }
  if (type.value === 'role') {
    const {data: tree}: R<TreeOption[]> | R<{ menus: TreeOption[]; checkedKeys: string[] }> = id.value ? await getRoleMenuTree(id.value) : await getMenuTree()
    menuTree.value = Array.isArray(tree) ? tree : tree.menus
    const selected: Set<string> = new Set<string>(Array.isArray(tree) ? [] : tree.checkedKeys)
    if (form.value.menuCheckStrictly) {
      for (const node of menuNodes.value) {
        if (selected.has(node.value)) node.parentIds.forEach((parent: string): Set<string> => selected.add(parent))
      }
    }
    selectedMenus.value = selected
  }
  if (type.value === 'menu') {
    const {data: menus}: R<Menu[]> = await workApi.menu.list()
    const byId: Map<string, Menu> = new Map<string, Menu>(menus.map((menu: Menu): [string, Menu] => [menu.menuId, menu]))
    const candidates: Menu[] = []
    for (const menu of menus) {
      if (menu.menuType === menuType.button) continue
      const path: Set<string> = new Set<string>()
      let parent: Menu | undefined = menu
      while (parent && !path.has(parent.menuId)) {
        path.add(parent.menuId)
        parent = byId.get(parent.parentId)
      }
      if (!path.has(id.value)) {
        candidates.push(menu)
      }
    }
    choices.parentId = [{text: '主类目', value: rootId}, ...listedTreeRows<'menuId', Menu>(candidates, 'menuId')
        .map(({node, lines, open}: TreeRow<Menu>): Choice => ({value: node.menuId, text: node.menuName, menuType: node.menuType, branch: {lines, open}}))]
    const children: Menu[] = id.value ? menus.filter((menu: Menu): boolean => menu.parentId === id.value) : []
    choices.menuType = [
      {text: '目录', value: menuType.directory},
      {text: '菜单', value: menuType.page, disabled: children.some((child: Menu): boolean => child.menuType !== menuType.button)},
      {text: '按钮', value: menuType.button, disabled: children.length > 0}
    ]
    choices.isFrame = choices.isCache = [
      {text: '是', value: menuSwitch.yes}, {text: '否', value: menuSwitch.no}
    ].map(withTone)
  }
  if (type.value === 'data') {
    choices.listClass = [
      {text: '默认', value: 'default'}, {text: '主要', value: 'primary'},
      {text: '成功', value: 'success'}, {text: '信息', value: 'info'},
      {text: '警告', value: 'warning'}, {text: '危险', value: 'danger'}
    ]
  }
  loadedOptions.value = choices
}

const selectionButtons: readonly (typeof buttonActions.all & {key: Selection})[] = [
  {key: 'all', ...buttonActions.all},
  {key: 'invert', ...buttonActions.invert},
  {key: 'clear', ...buttonActions.deselect}
] as const

function assigned(key: string): string[] {
  const selected: string | number | boolean | string[] | undefined = form.value[key]
  return Array.isArray(selected) ? selected : []
}

function selectOptions(key: string, action: Selection): void {
  const enabled: string[] = options.value[key].filter((choice: Choice): boolean => !choice.disabled).map((choice: Choice): string => choice.value)
  form.value[key] = pageSelection(assigned(key), enabled, action)
}

function selectMenus(action: Selection): void {
  if (menuSearch.value.trim()) return
  const nodes: MenuNode[] = menuNodes.value.filter((node: MenuNode): boolean => !node.disabled)
  const keys: string[] = nodes.map((node: MenuNode): string => node.value)
  const selected: Set<string> = new Set<string>(pageSelection([...selectedMenus.value], keys, action))
  if (form.value.menuCheckStrictly) {
    const enabled: Set<string> = new Set<string>(keys)
    for (const node of menuNodes.value) {
      if (selected.has(node.value)) node.parentIds.forEach((id: string): void => { if (enabled.has(id)) selected.add(id) })
    }
  }
  selectedMenus.value = selected
}

function setAssignment(key: string, id: string, flag: string): void {
  const selected: Set<string> = new Set<string>(assigned(key))
  if (flag === yesNo.yes) selected.add(id)
  else selected.delete(id)
  form.value[key] = [...selected]
}

function toggleMenu(node: MenuNode): void {
  if (node.disabled) return
  const selected: Set<string> = selectedMenus.value
  const checked: boolean = !selected.has(node.value)
  if (checked) selected.add(node.value)
  else selected.delete(node.value)
  if (!form.value.menuCheckStrictly) return
  for (const child of menuNodes.value) {
    if (child.disabled || !child.parentIds.includes(node.value)) continue
    if (checked) selected.add(child.value)
    else selected.delete(child.value)
  }
  for (const parent of [...node.parentIds].reverse()) {
    if (menuNodes.value.find((item: MenuNode): boolean => item.value === parent)?.disabled) continue
    if (checked || menuNodes.value.some((item: MenuNode): boolean => item.parentIds.includes(parent) && selected.has(item.value))) {
      selected.add(parent)
    } else {
      selected.delete(parent)
    }
  }
}

async function loadForm(): Promise<void> {
  loading.value = true
  failed.value = false
  try {
    const key: EditablePage = type.value
    let data: UserDetail | undefined
    let record: WorkRow = {}
    if (key === 'user') {
      data = (await workApi.user.get(id.value)).data
      record = data.user ?? {}
    } else if (id.value) {
      record = (await workApi[key].get(id.value)).data
    }
    if (id.value && (!record || record.admin || record[page.value.id] !== id.value)) {
      authorized.value = false
      return
    }
    const values: WorkForm = {}
    for (const field of fields[key]) {
      if (field.multiple || (field.key === 'password' && id.value)) continue
      const value: unknown = record[field.key]
      values[field.key] = typeof value === 'string' || typeof value === 'number' ? value : field.initial ?? ''
    }
    if (id.value) {
      if (typeof record.version !== 'number') throw new Error('记录缺少版本号')
      values[page.value.id] = id.value
      values.version = record.version
    }
    if (data) {
      values.roleIds = data.roleIds ?? []
      values.postIds = data.postIds ?? []
    }
    if (type.value === 'data') values.dictType = record.dictType || dictType.value
    if (type.value === 'role') {
      values.menuCheckStrictly = record.menuCheckStrictly !== false
      values.deptCheckStrictly = record.deptCheckStrictly !== false
    }
    if (key === 'menu' && id.value) originalMenu = {...values}
    form.value = values
    await loadOptions(data)
    // #ifdef H5
    if (type.value === 'notice') {
      loading.value = false
      await nextTick()
      const root: HTMLElement | null = document.getElementById('noticeEditor')
      if (!root) return
      editor = new Quill(root, {
        modules: {toolbar: false, uploader: {mimetypes: imageMimeTypes, handler: insertImages}}
      })
      const content: ReturnType<typeof editor.clipboard.convert> = editor.clipboard.convert({html: values.noticeContent})
      editor.setContents(content, 'silent')
      editor.on('text-change', (): void => {
        form.value.noticeContent = editor.root.innerHTML
      })
    }
    // #endif
    editorGuard.begin()
  } catch (error: unknown) {
    failed.value = loadFailure(error)
  } finally {
    loading.value = false
  }
}

// #ifdef H5
let editor: Quill

function chooseImage(): void {
  if (!editor || uploading.value) return
  const range: Range = editor.getSelection() || {index: editor.getLength() - 1, length: 0}
  uni.chooseImage({
    count: 1,
    success: (result: UniApp.ChooseImageSuccessCallbackResult): Promise<void> => insertImages(range, result.tempFiles as File[])
  })
}

// 选择、粘贴和拖放图片都复用直传，避免把图片二进制写入公告正文。
async function insertImages(range: {index: number}, files: File[]): Promise<void> {
  if (saving.value || uploading.value) return
  uploading.value = true
  let index: number = range.index
  try {
    for (const file of files) {
      if (!imageMimeTypes.includes(file.type)) {
        modal.msgError('图片格式错误!')
        return
      }
      const filePath: string = URL.createObjectURL(file)
      try {
        const {url}: { key: string; url: string } = await uploadFile(filePath, file.name, false)
        editor.insertEmbed(index, 'image', url, 'user')
        index++
      } finally {
        URL.revokeObjectURL(filePath)
      }
    }
    editor.setSelection(index, 0)
  } catch (error: unknown) {
    if (!(error as {notified?: boolean})?.notified) modal.msgError('上传图片失败')
  } finally {
    uploading.value = false
  }
}

// 图文混合粘贴不会经过 Quill 的文件上传回调，保存前处理内嵌图片。
async function uploadInlineImages(): Promise<boolean> {
  const images: NodeListOf<HTMLImageElement> = editor.root.querySelectorAll('img')
  for (const image of images) {
    const src: string = image.getAttribute('src') || ''
    if (/^https?:\/\//i.test(src)) continue
    const mime: string | undefined = /^data:(image\/[a-z]+);base64,/i.exec(src)?.[1]?.toLowerCase()
    if (!mime || !imageMimeTypes.includes(mime)) {
      modal.msgError('图片格式错误!')
      return false
    }
    try {
      const {url}: { key: string; url: string } = await uploadFile(src, 'notice.' + mime.split('/')[1], false)
      image.src = url
      form.value.noticeContent = editor.root.innerHTML
    } catch (error: unknown) {
      if (!(error as {notified?: boolean})?.notified) modal.msgError('上传图片失败')
      return false
    }
  }
  return true
}

// #endif

// #ifndef H5
function initEditor(): void {
  if (!form.value.noticeContent) return
  uni.createSelectorQuery().select('#noticeEditor').context((node: UniApp.NodeInfo | UniApp.NodeInfo[]): void => {
    if (!Array.isArray(node) && node.context && 'setContents' in node.context) {
      node.context.setContents({html: form.value.noticeContent})
    }
  }).exec()
}

// #endif

function finishInput(key: string, value: string): void {
  if (String(form.value[key] ?? '') !== value) form.value[key] = value
  touched.value.add(key)
  if (focusKey.value === key) focusKey.value = ''
}

// 失焦后只提示已编辑项。尝试提交后，所有当前可见字段随输入同步修正。
const fieldErrors: ComputedRef<Record<string, string>> = computed<Record<string, string>>((): Record<string, string> => {
  const errors: Record<string, string> = {}
  for (const item of visibleFields.value) {
    const key: string = item.key
    if (!submitted.value && !touched.value.has(key)) continue
    const value: string = String(form.value[key] ?? '')
    if (item.required && !value.trim()) errors[key] = item.label + '不能为空'
    else if (item.input === 'number' && (!/^\d+$/.test(value) || Number(value) > maxSortOrder)) {
      errors[key] = item.label + '必须为 0 到 ' + maxSortOrder + ' 的整数'
    } else if (key === 'query' && !isMenuQuery(value)) {
      errors[key] = '请输入 JSON 对象，例如 {"tab":1}'
    } else if (key === 'password' && (value.length < passwordLength.min || value.length > passwordLength.max)) {
      errors[key] = '长度在 ' + passwordLength.min + ' 到 ' + passwordLength.max + ' 个字符'
    } else if (value && key === 'phonenumber' && !mobilePattern.test(value)) {
      errors[key] = '请输入正确的手机号码'
    } else if (value && key === 'email' && !emailPattern.test(value)) {
      errors[key] = '请输入正确的邮箱地址'
    }
  }
  return errors
})

async function submit(): Promise<void> {
  if (saving.value || uploading.value) return
  submitted.value = true
  const [invalid]: string[] = Object.keys(fieldErrors.value)
  if (invalid) {
    activeTab.value = 0
    await locateField(invalid)
    focusKey.value = invalid
    return
  }
  saving.value = true
  const api: typeof workApi[EditablePage] = workApi[type.value]
  const data: WorkForm = type.value === 'menu' ? menuPayload(form.value, originalMenu) : {...form.value}
  for (const item of visibleFields.value) {
    if (item.input === 'number') data[item.key] = Number(data[item.key])
  }
  if (type.value === 'role') data.menuIds = [...selectedMenus.value]
  try {
    // #ifdef H5
    if (type.value === 'notice') {
      if (!await uploadInlineImages()) return
      data.noticeContent = form.value.noticeContent
    }
    // #endif
    if (id.value) {
      if (data.version === undefined) throw new Error('记录缺少版本号')
      await api.update({...data, version: data.version})
    } else {
      await api.add(data)
    }
    if (type.value === 'dict' || type.value === 'data') useDictStore().cleanDict()
    editorGuard.finish()
    back()
    modal.msgSuccess(id.value ? '修改成功' : '新增成功')
  } catch {
    activeTab.value = 0
  } finally {
    saving.value = false
  }
}

async function cancel(): Promise<void> {
  if (await editorGuard.leave()) back()
}

function back(): Promise<unknown> {
  return tab.navigateBack('/pages/work/index')
}

interface EditParams {
  type?: EditablePage
  id?: string
  dictType?: string
}

onLoad((params: EditParams = {}): void => {
  const key: EditablePage | undefined = params.type
  if (!key || !Object.prototype.hasOwnProperty.call(fields, key)) return
  if (params.id && !/^[1-9]\d*$/.test(params.id)) return
  if (key === 'data' && !params.dictType) return
  const permission: string = workPages[key].permission
  if (!auth.hasPermi(permission + ':list')) return
  if (params.id && !auth.hasPermiAnd([permission + ':edit', permission + ':query'])) return
  if (!params.id && !auth.hasPermi(permission + ':add')) return
  if (key === 'user' && !auth.hasPermi(permission + ':query')) return
  authorized.value = true
  type.value = key
  id.value = params.id || ''
  dictType.value = params.dictType || ''
  navigationTitle.value = (id.value ? '修改' : '新增') + page.value.name.replace('管理', '')
  uni.setNavigationBarTitle({title: navigationTitle.value})
  loadForm()
})

const {visible: showTop, scroll}: ReturnType<typeof pageTop> = pageTop()
onPageScroll(scroll)
</script>

<style scoped>
.edit-page {
  max-width: 700px;
  margin: 14px auto;
  padding: 16px clamp(16px, 4vw, 26px);
  border-radius: 16px;
  color: var(--admin-fg);
  font-size: 15px;
}

.edit-page :deep(.uni-easyinput__content), .edit-page :deep(.uni-select) {
  min-height: 44px;
}

.edit-page :deep(.uni-forms-item) {
  margin-bottom: 16px;
}

.edit-page :deep(.checklist-box) {
  min-height: 44px;
}

.edit-page :deep(.segmented-control) {
  margin-bottom: 14px;
}

.assignment {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
}

.image-button {
  margin: 0 0 8px;
  font-size: 14px;
}

.image-button::after, .actions button::after {
  border: 0;
}

.notice-editor {
  display: block;
  box-sizing: border-box;
  overflow-wrap: anywhere;
  overflow-y: auto;
  width: 100%;
  min-height: 28vh;
  max-height: 50vh;
  border: 1px solid transparent;
  border-radius: 10px;
  padding: 10px;
}

/* #ifdef H5 */
.notice-editor :deep(img) {
  max-width: 100%;
  height: auto;
}

/* #endif */
.notice-editor :deep(.ql-editor) {
  min-height: 28vh;
  font-size: 15px;
  line-height: 1.6;
}

.permission-search {
  display: block;
  margin-bottom: 8px;
}

.permission {
  --tree-step: 22px;
  --tree-start: 11px;
  --tree-tip: 14px;
  --tree-icon-gap: 13px;
  --tree-bottom: -1px;
  position: relative;
  padding-left: calc(var(--tree-depth) * var(--tree-step));
  display: flex;
  gap: 8px;
  align-items: center;
  min-height: 44px;
  border-bottom: 1px solid var(--admin-border);
  overflow-wrap: anywhere;
}

.permission.is-disabled { color: var(--admin-muted); }

.actions {
  display: flex;
  gap: 14px;
  position: sticky;
  bottom: 0;
  z-index: 2;
  padding: 10px 10px calc(10px + env(safe-area-inset-bottom));
  margin: 0 -10px;
  border: 1px solid var(--glass-edge);
  border-radius: 16px;
  background: var(--glass-dense);
  box-shadow: var(--glass-shadow);
}

.actions button {
  flex: 1;
  margin: 0;
  min-height: 44px;
  border-radius: 12px;
  font-size: 15px;
  color: var(--btn-gray);
  background: var(--btn-gray-bg);
  box-shadow: var(--control-shadow);
}

.actions button.primary {
  color: var(--btn-primary);
  background: var(--primary-face);
}

.selection-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 8px;
}
.selection-actions button {
  min-height: 44px;
  gap: 4px;
  font-size: 14px;
  padding: 0 8px;
}
</style>
