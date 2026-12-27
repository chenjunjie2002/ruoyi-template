<template>
  <div class="app-container tree-sidebar-manage-wrap">
    <tree-panel :title="deptFailure ? deptError : '组织机构'" v-loading="deptLoading" :tree-data="deptOptions" search-placeholder="请输入部门名称"
                storage-key="dept-sidebar-width" :defaultExpandAll="true" @node-click="handleNodeClick"
                @refresh="getDeptTree" ref="deptTreeRef"/>
    <div class="tree-sidebar-content">
      <div class="content-inner">
        <table-filters :loading="loading" ref="queryRef" v-show="showSearch" resource="user" :model="queryParams" :dicts="{sys_normal_disable, sys_user_sex}"
                       @search="handleQuery" @reset="resetQuery"/>

        <el-row :gutter="10" class="mb8">
          <el-col :span="1.5" v-if="canQuery" v-hasPermi="['system:user:add']">
            <async-button kind="add" :action="handleAdd"/>
          </el-col>
          <el-col :span="1.5" v-hasPermi="['system:user:import']">
            <async-button kind="import" @click="handleImport"/>
          </el-col>
          <el-col :span="1.5" v-hasPermi="['system:user:export']">
            <async-button kind="export" :action="handleExport"/>
          </el-col>
          <el-col :span="1.5" v-hasPermi="['system:user:query']">
            <async-button kind="changes" @click="router.push('/system/user-changes/index')"/>
          </el-col>
          <el-col :span="1.5" v-hasPermi="['system:user:remove']">
            <async-button kind="batchRemove" :disabled="multiple" :action="() => handleDelete([...ids])"/>
          </el-col>
          <right-toolbar :columns="grid?.columnMenu" v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
        </el-row>

        <virtual-table :reset-filters="queryRef?.resetApplied" :row-actions="rowActions" :failure="failure" :keywords="keywords" @retry="getList"
                   table-id="system-user" ref="grid" external-tools v-loading="loading" :data="userList" row-key="userId" :columns="tableColumns"
                       :selectable="canDelete" @update:selection="handleSelectionChange">
          <template #userName="{ row }">
            <el-button v-if="canQuery" link type="primary" @click="handleViewData(row)"><match-text :text="row.userName" :keyword="keywords.userName"/></el-button>
            <match-text v-else :text="row.userName" :keyword="keywords.userName"/>
          </template>
          <template #deptName="{ row }">
            <span>{{ row.dept?.deptName }}</span>
          </template>
          <template #status="{ row }">
            <el-radio-group
                v-model="row.status"
                :aria-label="row.userName"
                class="table-status"
                :disabled="row.userId === adminUserId || !checkPermi(['system:user:edit'])"
                @change="handleStatusChange(row)"
            >
              <el-radio v-for="dict in sys_normal_disable" :class="statusTone(dict.label)" :key="dict.value" :value="dict.value!">{{
                  dict.label
                }}
              </el-radio>
            </el-radio-group>
          </template>
          <template #createTime="{ row }">
            <span>{{ parseTime(row.createTime) }}</span>
          </template>
        </virtual-table>
        <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum"
                    v-model:limit="queryParams.pageSize" @pagination="getList"/>
      </div>
    </div>
    <!-- 添加或修改用户配置对话框 -->
    <edit-dialog :title="title" v-model="open" :record="form" :submit="submitForm" @cancel="cancel">
      <el-form :model="form" :rules="rules" ref="userRef" label-width="80px">
        <el-row :gutter="12">
          <el-col v-if="form.userId == undefined" :xs="24" :sm="12">
            <field-item label="用户名称" prop="userName">
              <el-input v-model="form.userName" placeholder="请输入用户名称" maxlength="30"/>
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <field-item label="用户昵称" prop="nickName">
              <el-input v-model="form.nickName" placeholder="请输入用户昵称" maxlength="30"/>
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <field-item label="归属部门" prop="deptId">
              <template v-if="deptFailure">
                <span role="status">{{ deptError }}</span>
                <async-button v-if="deptFailure === 'failed'" kind="retry" :action="getDeptTree"/>
              </template>
              <el-tree-select v-else v-model="form.deptId" :data="deptOptions" :loading="deptLoading"
                              :props="{ label: 'label', children: 'children' }" value-key="id"
                              placeholder="请选择归属部门" clearable check-strictly/>
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <field-item label="手机号码" prop="phonenumber">
              <el-input v-model="form.phonenumber" placeholder="请输入手机号码" maxlength="11"/>
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <field-item label="状态">
              <el-radio-group v-model="form.status">
                <el-radio v-for="dict in sys_normal_disable" :class="statusTone(dict.label)" :key="dict.value" :value="dict.value!">{{
                    dict.label
                  }}
                </el-radio>
              </el-radio-group>
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <field-item label="邮箱" prop="email">
              <el-input v-model="form.email" placeholder="请输入邮箱" maxlength="50"/>
            </field-item>
          </el-col>
          <el-col v-if="form.userId == undefined" :xs="24" :sm="12">
            <field-item label="用户密码" prop="password" :rules="pwdValidator">
              <el-input v-model="form.password" placeholder="请输入用户密码" type="password" :maxlength="passwordLength.max"
                        show-password/>
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <field-item label="用户性别">
              <el-select v-model="form.sex" placeholder="请选择">
                <el-option v-for="dict in sys_user_sex" :key="dict.value" :label="dict.label"
                           :value="dict.value!"></el-option>
              </el-select>
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <field-item label="岗位">
              <option-select v-model="form.postIds" multiple placeholder="请选择"
                             :options="postChoices"/>
            </field-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <field-item label="角色">
              <option-select v-model="form.roleIds" multiple placeholder="请选择"
                             :options="roleChoices"/>
            </field-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <field-item label="备注">
              <el-input v-model="form.remark" type="textarea" placeholder="请输入内容"></el-input>
            </field-item>
          </el-col>
        </el-row>
      </el-form>
    </edit-dialog>

    <!-- 用户详情抽屉 -->
    <user-view-drawer ref="userViewRef"/>
    <!-- 用户导入对话框 -->
    <excel-import-dialog ref="importUserRef" title="用户导入" action="/system/user/importData"
                         template-action="/system/user/importTemplate" template-file-name="user_template"
                         update-support-label="是否更新已经存在的用户数据" @complete="getList"/>
  </div>
</template>

<script setup lang="ts" name="User">
import {statusTone} from '@shared/button-actions'
import {ElMessageBox} from 'element-plus'
import {download} from '@/utils/request'
import {getConfigKey} from '@/api/system/config'
import type {FormInstance} from 'element-plus'
import {parseTime, useTableQuery} from '@/utils/ruoyi'
import {checkPermi} from '@/utils/permission'
import useUserStore from '@/store/modules/user'
import {adminUserId} from '@shared/ui-fields'
import {isVersionConflict} from '@shared/error-code'
import {useEventBus} from '@vueuse/core'
import {accountLength, mobilePattern, emailPattern, passwordLength} from '@shared/ui-fields'
import modal, {validForm} from '@/plugins/modal'
import type {TableColumnMenu} from '@/types/api/common'
import TreePanel from "@/components/TreePanel/index.vue"
import ExcelImportDialog from "@/components/ExcelImportDialog/index.vue"
import UserViewDrawer from "./view.vue"
import {usePasswordRule} from "@/utils/passwordRule"
import {
  addUser,
  changeUserStatus,
  delUser,
  deptTreeSelect,
  getUser,
  listUser,
  resetUserPwd,
  updateUser
} from "@/api/system/user"
import type {SysUser, UserQueryParams} from '@/types/api/system/user'
import type {SysRole} from '@/types/api/system/role'
import type {SysPost} from '@/types/api/system/post'
import type {TreeSelect} from '@/types/api/common'

const userStore = useUserStore()
const canDelete = (row: SysUser) => row.userId !== adminUserId && row.userId !== userStore.id
const canQuery = computed(() => checkPermi(['system:user:query']))
function rowActions(row: SysUser) {
  return {
    detail: canQuery.value && (() => handleViewData(row)),
    edit: row.userId !== adminUserId && canQuery.value && checkPermi(['system:user:edit']) && (() => handleUpdate(row)),
    assignRole: row.userId !== adminUserId && canQuery.value && checkPermi(['system:user:edit']) && (() => handleAuthRole(row)),
    password: row.userId !== adminUserId && checkPermi(['system:user:resetPwd']) && (() => handleResetPwd(row)),
    history: canQuery.value && (() => router.push('/system/user-changes/index/' + row.userId)),
    remove: canDelete(row) && checkPermi(['system:user:remove']) && (() => handleDelete([row.userId!]))
  }
}

const grid = ref<{columnMenu: TableColumnMenu}>()
const router = useRouter()
const queryRef = useTemplateRef('queryRef')
const userRef = useTemplateRef<FormInstance>('userRef')
const userViewRef = useTemplateRef('userViewRef')
const importUserRef = useTemplateRef('importUserRef')
const deptTreeRef = useTemplateRef('deptTreeRef')
const {pwdValidator, pwdPromptValidator} = usePasswordRule()
const {sys_normal_disable, sys_user_sex} = useDict("sys_normal_disable", "sys_user_sex")

const userList = ref<SysUser[]>([])
const open = ref<boolean>(false)
const {loading, failure, keywords, loadTable} = useTableQuery()
const showSearch = ref<boolean>(true)
const ids = ref<string[]>([])
const multiple = ref<boolean>(true)
const total = ref<number>(0)
const title = ref<string>("")
const deptOptions = ref<TreeSelect[]>([])
const {loading: deptLoading, failure: deptFailure, loadTable: loadDeptTree} = useTableQuery()
const deptError = computed(() => deptFailure.value === 'forbidden' ? '无权限访问' : '部门加载失败')
const postOptions = ref<SysPost[]>([])
const postChoices = computed(() => postOptions.value.map((item: SysPost) => ({
  value: item.postId!, label: item.postName!, disabled: item.status === '1'
})))
const roleOptions = ref<SysRole[]>([])
const roleChoices = computed(() => roleOptions.value.map((item: SysRole) => ({
  value: item.roleId!, label: item.roleName!, disabled: item.status === '1'
})))

const tableColumns = [
  ...(checkPermi(['system:user:remove']) ? [{key: 'selection', weight: 0.46}] : []),
  {key: 'userId', title: '用户编号'},
  {key: 'userName', icon: 'user', title: '用户名称'},
  {key: 'nickName', title: '用户昵称'},
  {key: 'deptName', title: '部门', weight: 1.12},
  {key: 'phonenumber', title: '手机号码', weight: 1.6},
  {key: 'status', title: '状态', weight: 1.43},
  {key: 'createTime', title: '创建时间', weight: 1.49},
  {key: 'actions', title: '操作', weight: 2.05}
]

const data = reactive({
  form: {} as SysUser,
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    userName: undefined,
    phonenumber: undefined,
    status: undefined,
    deptId: undefined
  } as UserQueryParams,
  rules: {
    userName: [{required: true, whitespace: true, message: "用户名称不能为空", trigger: "blur"}, {
      ...accountLength,
      message: "用户名称长度必须介于 2 和 20 之间",
      trigger: "blur"
    }],
    nickName: [{required: true, whitespace: true, message: "用户昵称不能为空", trigger: "blur"}],
    email: [{pattern: emailPattern, message: "请输入正确的邮箱地址", trigger: ["blur", "change"]}],
    phonenumber: [{pattern: mobilePattern, message: "请输入正确的手机号码", trigger: "blur"}]
  }
})

const {queryParams, form, rules} = toRefs(data)

useEventBus('user-roles-changed').on(getList)

/** 查询用户列表 */
function getList() {
  return loadTable(queryParams.value, () => listUser(queryParams.value), res => {
    userList.value = res.data
    total.value = res.total
  }, () => {
    userList.value = []
    total.value = 0
  })
}

/** 查询部门下拉树结构 */
function getDeptTree() {
  // 树选择器按 disabled 禁选，保留原部门名称供历史用户回显。
  return loadDeptTree({}, deptTreeSelect, ({data}) => { deptOptions.value = data }, () => { deptOptions.value = [] })
}

/** 节点单击事件 */
function handleNodeClick(data: any) {
  queryParams.value.deptId = data.id
  handleQuery()
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  queryRef.value?.resetFields()
  queryParams.value.deptId = undefined
  deptTreeRef.value?.setCurrentKey(null)
  handleQuery()
}

/** 删除按钮操作 */
function handleDelete(userIds: string[]) {
  reset()
  return modal.confirm('是否确认删除用户编号为"' + userIds + '"的数据项？', '删除').then(function () {
    return delUser(userIds)
  }).then(() => {
    getList()
    modal.msgSuccess("删除成功")
  }).catch(() => {
  })
}

/** 导出按钮操作 */
function handleExport() {
  return download("system/user/export", {
    ...queryParams.value,
  }, `user_${new Date().getTime()}.xlsx`)
}

/** 用户状态修改  */
function handleStatusChange(row: SysUser) {
  reset()
  const text = row.status === "0" ? "启用" : "停用"
  modal.confirm('确认要"' + text + '""' + row.userName + '"用户吗?').then(function () {
    return changeUserStatus(row.userId!, row.status!, row.version!)
  }).then(() => {
    getList()
    modal.msgSuccess(text + "成功")
  }).catch(error => {
    row.status = row.status === "0" ? "1" : "0"
    if (isVersionConflict(error)) return getList()
  })
}

/** 跳转角色分配 */
function handleAuthRole(row: SysUser) {
  const userId = row.userId
  router.push("/system/user-auth/role/" + userId)
}

/** 重置密码按钮操作 */
function handleResetPwd(row: SysUser) {
  reset()
  return ElMessageBox.prompt(`请输入「${row.userName}」的新密码`, "重置密码", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    closeOnClickModal: false,
    inputValidator: pwdPromptValidator
  }).then(({value}: { value: string }) => {
    return resetUserPwd(row.userId!, value).then(async () => {
      await getList()
      modal.msgSuccess("修改成功")
    })
  }).catch(() => {
  })
}

/** 选择条数  */
function handleSelectionChange(selection: SysUser[]) {
  ids.value = selection.map(item => item.userId!)
  multiple.value = !selection.length
}

/** 详情按钮操作 */
function handleViewData(row: SysUser) {
  reset()
  userViewRef.value?.open(row.userId!)
}

/** 导入按钮操作 */
function handleImport() {
  reset()
  importUserRef.value?.open()
}

/** 重置操作表单 */
function reset() {
  form.value = {
    userId: undefined,
    deptId: undefined,
    userName: undefined,
    nickName: undefined,
    password: undefined,
    phonenumber: undefined,
    email: undefined,
    sex: undefined,
    status: "0",
    remark: undefined,
    postIds: [],
    roleIds: []
  }
  userRef.value?.resetFields()
}

/** 取消按钮 */
function cancel() {
  open.value = false
  reset()
}

// 离开缓存页时更换表单对象，废弃尚未返回的编辑请求。
onDeactivated(cancel)

/** 新增按钮操作 */
async function handleAdd() {
  reset()
  const draft = form.value
  // 初始密码只在新增时读取，请求失败仍可手动填写。
  const [{data}, password] = await Promise.all([
    getUser(), getConfigKey("sys.user.initPassword").then(result => result.data).catch(() => undefined)
  ])
  if (draft !== form.value) return
  postOptions.value = data.posts
  roleOptions.value = data.roles
  form.value.password = password
  title.value = "添加用户"
  open.value = true
}

/** 修改按钮操作 */
function handleUpdate(row: SysUser) {
  reset()
  const draft = form.value
  const userId = row.userId!
  return getUser(userId).then(({data}) => {
    if (draft !== form.value) return
    form.value = data.user!
    postOptions.value = data.posts
    roleOptions.value = data.roles
    form.value.postIds = data.postIds
    form.value.roleIds = data.roleIds
    open.value = true
    title.value = "修改用户"
    form.value.password = ""
  })
}

/** 提交按钮 */
async function submitForm() {
  if (!await validForm(userRef.value)) return
  const editing = form.value.userId != null
  await (editing ? updateUser : addUser)(form.value)
  modal.msgSuccess(editing ? "修改成功" : "新增成功")
  open.value = false
  getList()
}

onMounted(() => {
  getDeptTree()
  getList()
})
</script>
