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
                               :values="scopeMode ? ['数据范围', '部门权限'] : ['基本信息', '菜单权限']" @clickItem="activeTab = $event.currentIndex"/>
        <view v-if="scopeMode && !activeTab">
          <field-label label="数据范围" required form/>
          <uni-data-select v-model="scope" :localdata="scopes" :clear="false" :disabled="saving"/>
        </view>
        <uni-forms v-show="!scopeMode && !activeTab" :model="form" label-position="top">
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
              <button class="image-button mobile-action" :class="buttonActions.upload.tone" :loading="uploading"
                      :disabled="saving || uploading" @click="chooseNoticeImage">
                <uni-icons :type="buttonActions.upload.mobileIcon" color="var(--action-tone)" size="18"/>上传图片
              </button>
              <scroll-view class="format-bar" scroll-x :show-scrollbar="false">
                <button v-for="item in formats" :key="item[1]" :disabled="saving || uploading"
                        class="mobile-action" @tap="formatNotice(item[0], item[2])">{{ item[1] }}</button>
              </scroll-view>
              <editor :read-only="saving || uploading" id="noticeEditor" class="notice-editor" :class="{'is-focused': editorFocused}"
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
        <view v-if="activeTab && scopeMode && scope !== customScope" class="page-state">自定数据权限时可选择部门</view>
        <view v-else-if="activeTab" class="permissions">
          <label class="work-tools-row linkage">
            <switch :checked="linked()" :disabled="saving" @change="setLinked(!linked())"/>
            父子联动
          </label>
          <uni-easyinput v-if="menuNodes.length" v-model="menuSearch" name="permissionSearch" class="permission-search" prefix-icon="search"
                         confirm-type="search" :placeholder="scopeMode ? '查找部门权限' : '查找菜单权限'" aria-label="查找权限"/>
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
import {filterFields, type FilterField, defaultListClass, listClassOptions} from '@shared/table-filters'
import {asTextOption} from '@shared/stores/dict'
import type {R} from '@/utils/request'
import type {DictOption} from '@/store/modules/dict'
import TreeGuides from '@/components/TreeGuides.vue'
import {listedTreeRows, treeRows, type TreeRow} from '@shared/tree-branches'
import FieldLabel from '@/components/FieldLabel.vue'
import MobileNavigation from '@/components/MobileNavigation.vue'
import PageFeedback from '@/components/PageFeedback.vue'
import {onPageScroll} from '@dcloudio/uni-app'
import {pageTop, loadFailure, locateField, protectEditor} from '@/utils/common'
import {isMenuQuery, menuPayload, menuQueryMessage, pageSelection, sortOrderConstraint, validSortOrder} from '@shared/ui-fields'
import {getInfo} from '@/api/login'
import type {SysRole, RoleDeptTreeResult} from '@shared/types'
import {adminRoleId, adminUserId} from '@shared/ui-fields'
import {buttonActions, statusTone} from '@shared/button-actions'
import {
  accountLength, emailRule, fieldError, passwordPolicy, lengthRule, mobileRule, passwordLength, requiredText, type FormRule
} from '@shared/utils/form'
import {computed, nextTick, ref, shallowRef, type Ref, type ComputedRef, type ShallowRef} from 'vue'
import {onLoad} from '@dcloudio/uni-app'
// #ifdef H5
import Quill, {type Range} from 'quill'
import 'quill/dist/quill.snow.css'
// #endif
import {uploadFile} from '@/api/common'
import {
  imageMimeTypes,
  menuSwitch,
  menuType,
  normalStatus,
  rootId,
  workPages,
  yesNo
} from '@/utils/constant'
import type {Menu, TreeOption, UserDetail, WorkForm, WorkRow, Department} from '@/api/system/work'
import type {EditablePage, WorkPageConfig} from '@/utils/constant'
import {getConfigKey, role, getDeptParents, getDeptTree, getMenuTree, getRoleMenuTree, workApi} from '@/api/system/work'
import {useDict} from '@/utils/dict'
import useDictStore from '@/store/modules/dict'
import auth from '@/plugins/auth'
import modal from '@/plugins/modal'
import tab from '@/plugins/tab'
import {forbiddenMessage, imageUploadError, isNotified, missingVersionError} from '@shared/error-code'

/** 工作台表单单个字段的编辑配置。 */
interface FormField {
  /** 表单数据字段名。 */
  key: string
  /** 表单显示名称。 */
  label: string
  /** 用于加载候选项的字典标识。 */
  dict?: string
  /** 新建时的默认值。 */
  initial?: string | number
  /** 输入控件类型。 */
  input?: string
  /** 允许的最大输入长度。 */
  max?: number
  /** 是否必填。 */
  required?: boolean
  /** 是否允许多选。 */
  multiple?: boolean
  /** 是否使用选择控件。 */
  select?: boolean
  /** 是否平铺为单选项。 */
  radio?: boolean
  /** 是否仅允许查看。 */
  readonly?: boolean
}
/** 工作台下拉、单选或权限树中的候选项。 */
interface Choice {
  /** 提交的选项值。 */
  value: string
  /** 候选项的显示名称。 */
  text: string
  /** 是否禁用此项。 */
  disabled?: boolean
  /**
   * 菜单节点类别。
   *
   * @see [menuType](../../../../shared/ui-fields.ts)
   */
  menuType?: string
  /** 树形展示所需的分支信息。 */
  branch?: WorkRow['branch']
}
/** 携带父节点路径的菜单授权项。 */
interface MenuNode extends Choice {
  /** 是否禁止勾选。 */
  disabled: boolean
  /** 勾选联动时使用的祖先节点编号。 */
  parentIds: string[]
  /** 菜单层级与连接线信息。 */
  branch: NonNullable<Choice['branch']>
}
/** 权限列表批量选择动作。 */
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
const scopeMode: Ref<boolean> = ref<boolean>(false)
const scope: Ref<SysRole['dataScope']> = ref<SysRole['dataScope']>()
/** 自定义部门范围。 @see [数据范围选项](../../../../shared/table-filters.ts) */
const customScope: SysRole['dataScope'] = '2'
const scopes: FilterField['options'] = filterFields('role').find((field: FilterField): boolean => field.kind === 'dataScope')?.options ?? []
const initialParent: Ref<string> = ref<string>('')
const passwordRule: Ref<string> = ref<string>('')
const editorGuard: ReturnType<typeof protectEditor> = protectEditor((): string => JSON.stringify([
  {...form.value, postIds: form.value.postIds?.slice().sort(), roleIds: form.value.roleIds?.slice().sort()},
  [...selectedMenus.value].sort(), scope.value
]), (): boolean => saving.value || uploading.value)
const page: ComputedRef<WorkPageConfig> = computed<WorkPageConfig>((): WorkPageConfig => workPages[type.value])

/** 按是否选项生成的状态标签和提交值。 */
const assignmentChoices: (Choice & {tagClass: string})[] = [{text: '是', value: yesNo.yes}, {text: '否', value: yesNo.no}].map(withTone)
/**
 * 使用启停字典的通用状态字段。
 *
 * @see [normalStatus](../../../../shared/ui-fields.ts)
 */
const status: FormField = {key: 'status', label: '状态', dict: 'sys_normal_disable', initial: normalStatus}
/** 限制在五百个字符内的备注输入项。 */
const remark: FormField = {key: 'remark', label: '备注', input: 'textarea', max: 500}
/** 以零为默认值的必填排序字段。 */
const order: FormField = {key: 'orderNum', label: '显示排序', input: 'number', initial: 0, required: true}
/** 电子邮箱输入字段和最大长度。 */
const email: FormField = {key: 'email', label: '邮箱', max: 50}
/** 各类工作台编辑页面的字段顺序和输入限制。 */
const fields: Record<EditablePage, FormField[]> = {
  user: [
    {key: 'userName', label: '用户名称', required: true, max: accountLength.max},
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
    {key: 'listClass', label: '回显样式', select: true, initial: defaultListClass},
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
  if (scopeMode.value) return false
  if (key === 'password') return !id.value
  if (type.value !== 'menu') return true
  const kind: string | undefined = form.value.menuType
  if (key === 'perms') return kind !== menuType.directory
  if (['component', 'query', 'isCache', 'routeName'].includes(key)) return kind === menuType.page
  if (['path', 'isFrame', 'visible', 'icon'].includes(key)) return kind !== menuType.button
  return true
}))

/**
 * 根据树形分支连线判断选项是否位于根节点以下。
 *
 * @param option - 待检查的选项
 * @returns 存在上级节点时为 true
 */
function hasParent(option: Choice): boolean {
  return !!option.branch?.lines.length
}

/**
 * 按树的显示顺序展开菜单，附加祖先标识和分支连线。
 *
 * @param nodes - 原始菜单树
 * @returns 供权限勾选使用的菜单节点列表
 */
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
  // 递归筛选匹配搜索词的菜单，并保留通往命中项的祖先路径。
  function matches(nodes: TreeOption[]): TreeOption[] {
    return nodes.flatMap((node: TreeOption): TreeOption[] => {
      if (node.label.toLowerCase().includes(query)) return [node]
      const children: TreeOption[] = node.children ? matches(node.children) : []
      return children.length ? [{...node, children, disabled: true}] : []
    })
  }
  return flattenTree(matches(menuTree.value))
})

/**
 * 按选项文案补充对应的状态色。
 *
 * @param choice - 原始选择项
 * @returns 带有状态色类名的选项
 */
function withTone(choice: Choice): Choice & {tagClass: string} {
  return {...choice, tagClass: statusTone(choice.text)}
}

/**
 * 按编辑页面准备字典、部门、岗位、角色及授权选项。
 *
 * @param data - 编辑用户时返回的详情和候选数据
 * @returns 表单选项加载任务
 */
async function loadOptions(data?: UserDetail): Promise<void> {
  const choices: Record<string, Choice[]> = {}
  const dictFields: (FormField & { dict: string })[] = fields[type.value].filter((item: FormField): item is FormField & {dict: string} => !!item.dict)
  const dictionaries: Record<string, DictOption[]> = await useDict(...dictFields.map((item: FormField & { dict: string }): string => item.dict))
  for (const item of dictFields) choices[item.key] = dictionaries[item.dict].map(withTone)

  if (data) {
    const {data: departments}: R<TreeOption[]> = await getDeptTree()
    choices.deptId = flattenTree(departments)
    choices.postIds = data.posts.map((post: UserDetail['posts'][number]): { value: string; text: string; disabled: boolean } => ({
      value: post.postId, text: post.postName, disabled: post.status !== normalStatus
    }))
    choices.roleIds = data.roles.map((role: UserDetail['roles'][number]): { value: string; text: string; disabled: boolean } => ({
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
  if (scopeMode.value) {
    const {data: tree}: R<RoleDeptTreeResult> = await role.deptTreeSelect(id.value)
    menuTree.value = tree.depts
    selectedMenus.value = new Set<string>(tree.checkedKeys)
    setLinked(linked())
  } else if (type.value === 'role') {
    const {data: tree}: R<TreeOption[]> | R<{ menus: TreeOption[]; checkedKeys: string[] }> = id.value ? await getRoleMenuTree(id.value) : await getMenuTree()
    menuTree.value = Array.isArray(tree) ? tree : tree.menus
    const selected: Set<string> = new Set<string>(Array.isArray(tree) ? [] : tree.checkedKeys)
    if (linked()) {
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
  if (type.value === 'data') choices.listClass = listClassOptions.map(asTextOption)
  loadedOptions.value = choices
}

/** 权限选择的全选、反选和清空操作。 */
const selectionButtons: readonly (typeof buttonActions.all & {key: Selection})[] = [
  {key: 'all', ...buttonActions.all},
  {key: 'invert', ...buttonActions.invert},
  {key: 'clear', ...buttonActions.deselect}
] as const

/**
 * 读取表单中的多选标识数组。
 *
 * @param key - 多选字段名
 * @returns 已选择的标识，值不是数组时返回空数组
 */
function assigned(key: string): string[] {
  const selected: string | number | boolean | string[] | undefined = form.value[key]
  return Array.isArray(selected) ? selected : []
}

/**
 * 只对当前字段允许操作的候选项执行批量选择。
 *
 * @param key - 目标多选字段
 * @param action - 全选、反选或清空操作
 */
function selectOptions(key: string, action: Selection): void {
  const enabled: string[] = options.value[key].filter((choice: Choice): boolean => !choice.disabled).map((choice: Choice): string => choice.value)
  form.value[key] = pageSelection(assigned(key), enabled, action)
}

/**
 * 读取当前授权树的联动开关。
 *
 * @returns 勾选节点时是否同步父子节点
 */
function linked(): boolean {
  return (scopeMode.value ? form.value.deptCheckStrictly : form.value.menuCheckStrictly) === true
}

/**
 * 开启联动时只补齐已选节点的祖先，保留单独选择的父项。
 *
 * @param value - 是否启用父子联动
 */
function setLinked(value: boolean): void {
  form.value[scopeMode.value ? 'deptCheckStrictly' : 'menuCheckStrictly'] = value
  if (!value) return
  const enabled: Set<string> = new Set<string>(menuNodes.value.filter((item: MenuNode): boolean => !item.disabled)
      .map((item: MenuNode): string => item.value))
  for (const item of menuNodes.value) {
    if (selectedMenus.value.has(item.value)) {
      for (const parent of item.parentIds) if (enabled.has(parent)) selectedMenus.value.add(parent)
    }
  }
}

/**
 * 在未搜索时批量选择可用菜单，并按联动规则补齐父级。
 *
 * @param action - 批量选择操作
 */
function selectMenus(action: Selection): void {
  if (menuSearch.value.trim()) return
  const nodes: MenuNode[] = menuNodes.value.filter((node: MenuNode): boolean => !node.disabled)
  const keys: string[] = nodes.map((node: MenuNode): string => node.value)
  const selected: Set<string> = new Set<string>(pageSelection([...selectedMenus.value], keys, action))
  if (linked()) {
    const enabled: Set<string> = new Set<string>(keys)
    for (const node of menuNodes.value) {
      if (selected.has(node.value)) node.parentIds.forEach((id: string): void => { if (enabled.has(id)) selected.add(id) })
    }
  }
  selectedMenus.value = selected
}

/**
 * 根据是或否更新指定关联标识的选中状态。
 *
 * @param key - 关联字段名
 * @param id - 待分配的标识
 * @param flag - 是否分配的选项值
 */
function setAssignment(key: string, id: string, flag: string): void {
  const selected: Set<string> = new Set<string>(assigned(key))
  if (flag === yesNo.yes) selected.add(id)
  else selected.delete(id)
  form.value[key] = [...selected]
}

/**
 * 切换单个菜单的勾选状态并按设置处理父子联动。
 *
 * @param node - 待切换的菜单节点
 */
function toggleMenu(node: MenuNode): void {
  if (node.disabled || saving.value) return
  const selected: Set<string> = selectedMenus.value
  const checked: boolean = !selected.has(node.value)
  if (checked) selected.add(node.value)
  else selected.delete(node.value)
  if (!linked()) return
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

/**
 * 按新增或编辑模式准备初值、详情和选择项，并建立离开检查基线。
 *
 * @returns 表单初始化任务
 */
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
      if (typeof record.version !== 'number') throw new Error(missingVersionError)
      values[page.value.id] = id.value
      values.version = record.version
    }
    if (data) {
      values.roleIds = data.roleIds ?? []
      values.postIds = data.postIds ?? []
    }
    if (key === 'user' && !id.value) {
      passwordRule.value = (await getInfo()).data.pwdChrtype
      values.password = await getConfigKey('sys.user.initPassword').then((result: R<string>): string => result.data).catch((): string => '')
    }
    if (initialParent.value) values.parentId = initialParent.value
    if (type.value === 'data') values.dictType = record.dictType || dictType.value
    if (type.value === 'role') {
      if (scopeMode.value) {
        const current: unknown = record.dataScope
        if (!validScope(current)) throw new Error('数据范围无效')
        scope.value = current
      }
      values.menuCheckStrictly = record.menuCheckStrictly !== false
      values.deptCheckStrictly = record.deptCheckStrictly !== false
    }
    if (key === 'menu' && id.value) originalMenu = {...values}
    form.value = values
    await loadOptions(data)
    if (initialParent.value && key === 'menu') {
      const parent: Choice | undefined = loadedOptions.value.parentId.find((choice: Choice): boolean => choice.value === initialParent.value)
      if (parent?.menuType === menuType.page) values.menuType = menuType.button
    }
    // #ifdef H5
    if (type.value === 'notice') {
      loading.value = false
      await nextTick()
      const root: HTMLElement | null = document.getElementById('noticeEditor')
      if (!root) return
      editor = new Quill(root, {
        theme: 'snow',
        modules: {
          toolbar: [
            ['bold', 'italic', 'underline', 'strike', 'clean'],
            [{header: [1, 2, 3, 4, 5, 6, false]}, {size: ['small', false, 'large', 'huge']}],
            [{list: 'ordered'}, {list: 'bullet'}, {indent: '-1'}, {indent: '+1'}, {align: []}],
            ['blockquote', 'code-block', {color: []}, {background: []}, 'link', 'video']
          ],
          uploader: {mimetypes: imageMimeTypes, handler: insertImages}
        }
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

/** 记录富文本选区后打开系统图片选择器。 */
function chooseImage(): void {
  if (!editor || uploading.value) return
  const range: Range = editor.getSelection() || {index: editor.getLength() - 1, length: 0}
  uni.chooseImage({
    count: 1,
    // 将所选图片提交到先前记录的富文本选区。
    success: (result: UniApp.ChooseImageSuccessCallbackResult): Promise<void> => insertImages(range, result.tempFiles as File[])
  })
}

// 选择、粘贴和拖放图片都复用直传，避免把图片二进制写入公告正文。
/**
 * 按选择顺序上传图片并插入富文本编辑器。
 *
 * @param range - 选择图片前的编辑器选区
 * @param files - 待上传的本地图片
 * @returns 所有图片处理完毕的任务
 */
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
    if (!isNotified(error)) modal.msgError(imageUploadError)
  } finally {
    uploading.value = false
  }
}

// 图文混合粘贴不会经过 Quill 的文件上传回调，保存前处理内嵌图片。
/**
 * 检查公告中的内嵌图片并将有效数据替换为上传后的地址。
 *
 * @returns 所有图片均可用或上传成功时为 true
 */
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
      if (!isNotified(error)) modal.msgError(imageUploadError)
      return false
    }
  }
  return true
}

// #endif

// #ifndef H5
/** 微信原生编辑器支持的常用排版操作。 */
const formats: [string, string, string?][] = [
  ['bold', '粗体'], ['italic', '斜体'], ['underline', '下划线'], ['strike', '删除线'], ['header', '标题', '2'],
  ['list', '编号', 'ordered'], ['list', '项目符号', 'bullet'], ['align', '居中', 'center'],
  ['indent', '缩进', '+1'], ['indent', '减少缩进', '-1'], ['clear', '清除格式']
]

/**
 * 应用格式到编辑器选区。
 *
 * @param name - 微信编辑器的格式名称
 * @param value - 样式枚举，开关型格式由编辑器自行切换
 */
function formatNotice(name: string, value: string = ''): void {
  if (saving.value || uploading.value) return
  uni.createSelectorQuery().select('#noticeEditor').context((node: UniApp.NodeInfo | UniApp.NodeInfo[]): void => {
    if (Array.isArray(node) || !node.context || !('format' in node.context)) return
    if (name === 'clear') node.context.removeFormat({})
    else node.context.format(name, value)
  }).exec()
}

/**
 * 微信编辑器按签名上传图片，插入公开地址，取消选图时保留原稿。
 *
 * @returns 选择、上传和插入图片的任务
 */
async function chooseNoticeImage(): Promise<void> {
  if (saving.value || uploading.value) return
  uploading.value = true
  try {
    const image: UniApp.ChooseImageSuccessCallbackResult = await uni.chooseImage({count: 1})
    const path: string = typeof image.tempFilePaths === 'string' ? image.tempFilePaths : image.tempFilePaths[0]
    const extension: string | undefined = path.match(/\.(png|jpe?g|gif|bmp)$/i)?.[1]
    if (!extension) throw new Error(imageUploadError)
    const {url}: Awaited<ReturnType<typeof uploadFile>> = await uploadFile(path, 'notice.' + extension, false)
    await new Promise<void>((resolve: () => void, reject: (reason: unknown) => void): void => {
      uni.createSelectorQuery().select('#noticeEditor').context((node: UniApp.NodeInfo | UniApp.NodeInfo[]): void => {
        if (Array.isArray(node) || !node.context || !('insertImage' in node.context)) return reject(new Error(imageUploadError))
        node.context.insertImage({src: url, success: resolve, fail: reject})
      }).exec()
    })
  } catch (error: unknown) {
    if (typeof error === 'object' && error && 'errMsg' in error && String(error.errMsg).includes('cancel')) return
    if (!isNotified(error)) modal.msgError(imageUploadError)
  } finally {
    uploading.value = false
  }
}

/** 将已有的公告内容回填到移动端富文本编辑器。 */
function initEditor(): void {
  if (!form.value.noticeContent) return
  uni.createSelectorQuery().select('#noticeEditor').context((node: UniApp.NodeInfo | UniApp.NodeInfo[]): void => {
    if (!Array.isArray(node) && node.context && 'setContents' in node.context) {
      node.context.setContents({html: form.value.noticeContent})
    }
  }).exec()
}

// #endif

/**
 * 回写输入框最终值，标记字段已编辑并清除焦点。
 *
 * @param key - 表单字段名
 * @param value - 输入结束时的文本
 */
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
    const rules: FormRule[] = item.required ? [requiredText(item.label)] : []
    if (key === 'password') rules.push(lengthRule(item.label, passwordLength), passwordPolicy(passwordRule.value))
    if (key === 'phonenumber') rules.push(mobileRule)
    if (key === 'email') rules.push(emailRule)
    const message: string = fieldError(value, rules)
    if (message) errors[key] = message
    else if (item.input === 'number' && !validSortOrder(value)) errors[key] = sortOrderConstraint(item.label).message
    else if (key === 'query' && !isMenuQuery(value)) errors[key] = menuQueryMessage
  }
  return errors
})

/**
 * 校验字段并处理内嵌图片，按业务类型新增或更新记录。
 *
 * @returns 表单保存及返回任务
 */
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
    if (scopeMode.value) {
      if (!validScope(scope.value) || typeof data.version !== 'number') throw new Error(missingVersionError)
      await role.dataScope({roleId: id.value, version: data.version, dataScope: scope.value,
        deptCheckStrictly: linked(), deptIds: scope.value === customScope ? [...selectedMenus.value] : []})
    } else if (id.value) {
      if (data.version === undefined) throw new Error(missingVersionError)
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

/**
 * 检查是否可以放弃未保存的变更，通过后返回。
 *
 * @returns 放弃修改确认及返回任务
 */
async function cancel(): Promise<void> {
  if (await editorGuard.leave()) back()
}

/**
 * 返回上一页，无可用历史时回到工作台。
 *
 * @returns 平台导航结果
 */
function back(): Promise<unknown> {
  return tab.navigateBack('/pages/work/index')
}

/**
 * 校验角色详情中的数据范围。
 *
 * @param value - 接口返回的权限编码
 * @returns 是否为共享数据范围选项
 */
function validScope(value: unknown): value is NonNullable<SysRole['dataScope']> {
  return scopes.some((item: FilterField['options'][number]): boolean => item.value === value)
}

/** 工作台编辑页面的路由参数。 */
interface EditParams {
  /** 待编辑的业务类型。 */
  type?: EditablePage
  /** 新建下级节点时的上级编号。 */
  parentId?: string
  /** 是否打开角色数据权限页。 */
  scope?: string
  /** 记录编号，新建时可省略。 */
  id?: string
  /** 字典数据编辑所属的字典标识。 */
  dictType?: string
}

onLoad((params: EditParams = {}): void => {
  const key: EditablePage | undefined = params.type
  if (!key || !Object.prototype.hasOwnProperty.call(fields, key)) return
  if (params.id && !/^[1-9]\d*$/.test(params.id)) return
  if (key === 'role' && params.id === adminRoleId || key === 'user' && params.id === adminUserId) return
  if (params.scope && (params.scope !== '1' || key !== 'role' || !params.id)) return
  scopeMode.value = params.scope === '1'
  if (!params.id && (key === 'menu' || key === 'dept') && params.parentId && /^[1-9]\d*$/.test(params.parentId)) {
    initialParent.value = params.parentId
  }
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
  navigationTitle.value = scopeMode.value ? '数据权限' : (id.value ? '修改' : '新增') + page.value.name.replace('管理', '')
  uni.setNavigationBarTitle({title: navigationTitle.value})
  loadForm()
})

const {visible: showTop, scroll}: ReturnType<typeof pageTop> = pageTop()
onPageScroll(scroll)
</script>

<style scoped>
.linkage { min-height: 44px; margin-bottom: 10px; }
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
/* Quill 动态插入原生按钮。使用属性选择器避免 uni-app 把 button 编译成 uni-button。 */
#field-noticeContent :deep(.ql-toolbar) {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  padding: 4px;
  border: 1px solid var(--glass-line);
  border-radius: 12px;
  margin: 4px 0;
  background: var(--glass-inset);
}

#field-noticeContent :deep(.ql-toolbar .ql-formats) { display: contents; }

#field-noticeContent :deep(.ql-toolbar [type="button"]) {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex: 0 0 44px;
  box-sizing: border-box;
  height: 44px;
  padding: 0;
  border: none;
  border-radius: 10px;
  background: transparent;
  cursor: pointer;
}

#field-noticeContent :deep(.ql-toolbar [type="button"] svg) { width: 20px; height: 20px; }
#field-noticeContent :deep(.ql-picker) { height: 44px; color: var(--admin-fg); }
#field-noticeContent :deep(.ql-picker-label) { display: flex; align-items: center; justify-content: center; }
#field-noticeContent :deep(.ql-picker-label svg) { width: 20px; height: 20px; }
#field-noticeContent :deep(.ql-icon-picker), #field-noticeContent :deep(.ql-color-picker) { width: 44px; }
#field-noticeContent :deep(.ql-color-picker .ql-picker-options) { left: 50%; transform: translateX(-50%); }
#field-noticeContent :deep(.ql-picker-options), #field-noticeContent :deep(.ql-tooltip) {
  background: var(--admin-surface);
  color: var(--admin-fg);
  border-radius: 10px;
  border-color: var(--glass-line);
}

#field-noticeContent :deep(.ql-stroke:not(.ql-color-label)) { stroke: var(--admin-fg); }
#field-noticeContent :deep(.ql-fill:not(.ql-color-label)) { fill: var(--admin-fg); }
#field-noticeContent :deep(.ql-active .ql-stroke) { stroke: var(--mac-blue); }
#field-noticeContent :deep(.ql-active .ql-fill) { fill: var(--mac-blue); }
#field-noticeContent :deep(.ql-toolbar [type="button"].ql-active) { background: var(--control-pressed); }

#field-noticeContent :deep(.ql-tooltip) { max-width: 100%; white-space: normal; }
#field-noticeContent :deep(.ql-header [data-value])::before { content: '标题 ' attr(data-value); }
#field-noticeContent :deep(.ql-header .ql-picker-label:not([data-value]))::before,
#field-noticeContent :deep(.ql-header .ql-picker-item:not([data-value]))::before { content: '正文'; }
#field-noticeContent :deep(.ql-size .ql-picker-label:not([data-value]))::before,
#field-noticeContent :deep(.ql-size .ql-picker-item:not([data-value]))::before { content: '标准'; }
#field-noticeContent :deep(.ql-size [data-value="small"])::before { content: '小号'; }
#field-noticeContent :deep(.ql-size [data-value="large"])::before { content: '大号'; }
#field-noticeContent :deep(.ql-size [data-value="huge"])::before { content: '特大'; }
#field-noticeContent :deep(.ql-tooltip[data-mode="link"])::before { content: '链接地址'; }
#field-noticeContent :deep(.ql-tooltip[data-mode="video"])::before { content: '视频地址'; }
#field-noticeContent :deep(.ql-tooltip .ql-action)::after { content: '编辑'; }
#field-noticeContent :deep(.ql-tooltip.ql-editing .ql-action)::after { content: '保存'; }
#field-noticeContent :deep(.ql-tooltip .ql-remove)::before { content: '移除'; }
#field-noticeContent :deep(.ql-tooltip input) { color: var(--admin-fg); background: var(--glass-inset); }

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

.format-bar {
  width: 100%;
  white-space: nowrap;
  margin: 6px 0;

}
.format-bar .mobile-action { display: inline-flex; margin: 0 6px 0 0; }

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
