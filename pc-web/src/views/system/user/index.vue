<template>
  <div class="app-container tree-sidebar-manage-wrap">
    <tree-panel title="组织机构" :tree-data="deptOptions" search-placeholder="请输入部门名称"
                storage-key="dept-sidebar-width" :defaultExpandAll="true" @node-click="handleNodeClick"
                @refresh="getDeptTree" ref="deptTreeRef"/>
    <div class="tree-sidebar-content">
      <div class="content-inner">
        <table-filters :loading="loading" ref="queryRef" v-show="showSearch" resource="user" :model="queryParams" :dicts="{sys_normal_disable, sys_user_sex}"
                       @search="handleQuery" @reset="resetQuery"/>

        <el-row :gutter="10" class="mb8">
          <el-col :span="1.5">
            <async-button type="primary" plain icon="Plus" :action="handleAdd" v-hasPermi="['system:user:add']">新增
            </async-button>
          </el-col>
          <el-col :span="1.5">
            <async-button type="success" plain icon="Edit" :disabled="single" :action="handleUpdate"
                       v-hasPermi="['system:user:edit']">修改
            </async-button>
          </el-col>
          <el-col :span="1.5">
            <async-button type="danger" plain icon="Delete" :disabled="multiple" :action="handleDelete"
                       v-hasPermi="['system:user:remove']">删除
            </async-button>
          </el-col>
          <el-col :span="1.5">
            <el-button type="info" plain icon="Upload" @click="handleImport" v-hasPermi="['system:user:import']">导入
            </el-button>
          </el-col>
          <el-col :span="1.5">
            <async-button type="warning" plain icon="Download" :action="handleExport" v-hasPermi="['system:user:export']">
              导出
            </async-button>
          </el-col>
          <el-col :span="1.5">
            <el-button type="primary" plain icon="Clock" v-hasPermi="['system:user:query']"
                       @click="router.push('/system/user-changes/index')">变更日志</el-button>
          </el-col>
          <right-toolbar :columns="grid?.columnMenu" v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
        </el-row>

        <virtual-table :failure="failure" :keywords="keywords" @retry="getList"
                   table-id="system-user" ref="grid" external-tools v-loading="loading" :data="userList" row-key="userId" :columns="tableColumns"
                       @update:selection="handleSelectionChange">
          <template #userName="{ row }">
            <el-button link type="primary" @click="handleViewData(row)"><match-text :text="row.userName" :keyword="keywords.userName"/></el-button>
          </template>
          <template #deptName="{ row }">
            <span>{{ row.dept?.deptName }}</span>
          </template>
          <template #status="{ row }">
            <el-radio-group
                v-model="row.status"
                :aria-label="row.userName"
                class="table-status"
                @change="handleStatusChange(row)"
            >
              <el-radio v-for="dict in sys_normal_disable" :key="dict.value" :value="dict.value">{{
                  dict.label
                }}
              </el-radio>
            </el-radio-group>
          </template>
          <template #createTime="{ row }">
            <span>{{ parseTime(row.createTime) }}</span>
          </template>
          <template #actions="{ row }">
            <el-tooltip content="修改" placement="top" v-if="row.userId !== adminUserId">
              <async-button aria-label="修改" link type="primary" icon="Edit" :action="() => handleUpdate(row)"
                         v-hasPermi="['system:user:edit']"></async-button>
            </el-tooltip>
            <el-tooltip content="删除" placement="top" v-if="row.userId !== adminUserId">
              <async-button aria-label="删除" link type="danger" icon="Delete" :action="() => handleDelete(row)"
                         v-hasPermi="['system:user:remove']"></async-button>
            </el-tooltip>
            <el-tooltip content="重置密码" placement="top" v-if="row.userId !== adminUserId">
              <async-button aria-label="重置密码" link type="warning" icon="Key" :action="() => handleResetPwd(row)"
                         v-hasPermi="['system:user:resetPwd']"></async-button>
            </el-tooltip>
            <el-tooltip content="分配角色" placement="top" v-if="row.userId !== adminUserId">
              <el-button aria-label="分配角色" link type="info" icon="CircleCheck"
                         @click="handleAuthRole(row)" v-hasPermi="['system:user:edit']"></el-button>
            </el-tooltip>
            <el-tooltip content="变更历史" placement="top">
              <el-button aria-label="变更历史" link type="primary" icon="Clock" v-hasPermi="['system:user:query']"
                         @click="router.push('/system/user-changes/index/' + row.userId)"/>
            </el-tooltip>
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
          <el-col :xs="24" :sm="12">
            <el-form-item v-if="form.userId == undefined" label="用户名称" prop="userName">
              <el-input v-model="form.userName" placeholder="请输入用户名称" maxlength="30"/>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="用户昵称" prop="nickName">
              <el-input v-model="form.nickName" placeholder="请输入用户昵称" maxlength="30"/>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :xs="24" :sm="12">
            <el-form-item label="归属部门" prop="deptId">
              <el-tree-select v-model="form.deptId" :data="enabledDeptOptions"
                              :props="{ value: 'id', label: 'label', children: 'children' }" value-key="id"
                              placeholder="请选择归属部门" clearable check-strictly/>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="手机号码" prop="phonenumber">
              <el-input v-model="form.phonenumber" placeholder="请输入手机号码" maxlength="11"/>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :xs="24" :sm="12">
            <el-form-item label="状态">
              <el-radio-group v-model="form.status">
                <el-radio v-for="dict in sys_normal_disable" :key="dict.value" :value="dict.value">{{
                    dict.label
                  }}
                </el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="邮箱" prop="email">
              <el-input v-model="form.email" placeholder="请输入邮箱" maxlength="50"/>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :xs="24" :sm="12">
            <el-form-item v-if="form.userId == undefined" label="用户密码" prop="password" :rules="pwdValidator">
              <el-input v-model="form.password" placeholder="请输入用户密码" type="password" :maxlength="passwordLength.max"
                        show-password/>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="用户性别">
              <el-select v-model="form.sex" placeholder="请选择">
                <el-option v-for="dict in sys_user_sex" :key="dict.value" :label="dict.label"
                           :value="dict.value"></el-option>
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :xs="24" :sm="12">
            <el-form-item label="岗位">
              <option-select v-model="form.postIds" multiple placeholder="请选择"
                             :options="postChoices"/>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="角色">
              <option-select v-model="form.roleIds" multiple placeholder="请选择"
                             :options="roleChoices"/>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item label="备注">
              <el-input v-model="form.remark" type="textarea" placeholder="请输入内容"></el-input>
            </el-form-item>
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
import {adminUserId} from '@shared/ui-fields.js'
import {accountLength, mobilePattern, emailPattern, passwordLength} from '@shared/ui-fields.js'
import {validForm} from '@/plugins/modal'
import {useTableQuery} from '@/utils/ruoyi'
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
import type {AjaxResult, TreeSelect} from '@/types/api/common'

const grid = ref<{columnMenu: TableColumnMenu}>()
const router = useRouter()
const {proxy} = getCurrentInstance()
const {pwdValidator, pwdPromptValidator} = usePasswordRule()
const {sys_normal_disable, sys_user_sex} = useDict("sys_normal_disable", "sys_user_sex")

const userList = ref<SysUser[]>([])
const open = ref<boolean>(false)
const {loading, failure, keywords, loadTable} = useTableQuery()
const showSearch = ref<boolean>(true)
const ids = ref<string[]>([])
const single = ref<boolean>(true)
const multiple = ref<boolean>(true)
const total = ref<number>(0)
const title = ref<string>("")
const deptOptions = ref<TreeSelect[] | undefined>(undefined)
const enabledDeptOptions = ref<TreeSelect[] | undefined>(undefined)
const initPassword = ref<string | undefined>(undefined)
const postOptions = ref<SysPost[]>([])
const postChoices = computed(() => postOptions.value.map((item: SysPost) => ({
  value: item.postId!, label: item.postName!, disabled: item.status === '1'
})))
const roleOptions = ref<SysRole[]>([])
const roleChoices = computed(() => roleOptions.value.map((item: SysRole) => ({
  value: item.roleId!, label: item.roleName!, disabled: item.status === '1'
})))

const tableColumns = [
  {key: 'selection', weight: 0.46},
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
    userName: [{required: true, message: "用户名称不能为空", trigger: "blur"}, {
      ...accountLength,
      message: "用户名称长度必须介于 2 和 20 之间",
      trigger: "blur"
    }],
    nickName: [{required: true, message: "用户昵称不能为空", trigger: "blur"}],
    email: [{pattern: emailPattern, message: "请输入正确的邮箱地址", trigger: ["blur", "change"]}],
    phonenumber: [{pattern: mobilePattern, message: "请输入正确的手机号码", trigger: "blur"}]
  }
})

const {queryParams, form, rules} = toRefs(data)

/** 查询用户列表 */
function getList() {
  return loadTable(queryParams.value, () => listUser(queryParams.value), res => {
    userList.value = res.rows
    total.value = res.total
  }, () => {
    userList.value = []
    total.value = 0
  })
}

/** 查询部门下拉树结构 */
function getDeptTree() {
  deptTreeSelect().then(response => {
    deptOptions.value = response.data
    enabledDeptOptions.value = filterDisabledDept(JSON.parse(JSON.stringify(response.data)))
  })
}

/** 过滤禁用的部门 */
function filterDisabledDept(deptList: TreeSelect[]) {
  return deptList.filter(dept => {
    if (dept.disabled) {
      return false
    }
    if (dept.children && dept.children.length) {
      dept.children = filterDisabledDept(dept.children)
    }
    return true
  })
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
  proxy.resetForm("queryRef")
  queryParams.value.deptId = undefined
  proxy.$refs.deptTreeRef.setCurrentKey(null)
  handleQuery()
}

/** 删除按钮操作 */
function handleDelete(row?: SysUser) {
  const userIds = row?.userId || ids.value
  return proxy.$modal.confirm('是否确认删除用户编号为"' + userIds + '"的数据项？').then(function () {
    return delUser(userIds)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("删除成功")
  }).catch(() => {
  })
}

/** 导出按钮操作 */
function handleExport() {
  return proxy.download("system/user/export", {
    ...queryParams.value,
  }, `user_${new Date().getTime()}.xlsx`)
}

/** 用户状态修改  */
function handleStatusChange(row: SysUser) {
  const text = row.status === "0" ? "启用" : "停用"
  proxy.$modal.confirm('确认要"' + text + '""' + row.userName + '"用户吗?').then(function () {
    return changeUserStatus(row.userId!, row.status!)
  }).then(() => {
    proxy.$modal.msgSuccess(text + "成功")
  }).catch(function () {
    row.status = row.status === "0" ? "1" : "0"
  })
}

/** 更多操作 */
function handleCommand(command: string, row: SysUser) {
  switch (command) {
    case "handleResetPwd":
      handleResetPwd(row)
      break
    case "handleAuthRole":
      handleAuthRole(row)
      break
    default:
      break
  }
}

/** 跳转角色分配 */
function handleAuthRole(row: SysUser) {
  const userId = row.userId
  router.push("/system/user-auth/role/" + userId)
}

/** 重置密码按钮操作 */
function handleResetPwd(row: SysUser) {
  return proxy.$prompt(`请输入「${row.userName}」的新密码`, "重置密码", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    closeOnClickModal: false,
    inputValidator: pwdPromptValidator
  }).then(({value}: { value: string }) => {
    return resetUserPwd(row.userId!, value).then(() => {
      proxy.$modal.msgSuccess("修改成功")
    })
  }).catch(() => {
  })
}

/** 选择条数  */
function handleSelectionChange(selection: SysUser[]) {
  ids.value = selection.map(item => item.userId!)
  single.value = selection.length != 1
  multiple.value = !selection.length
}

/** 详情按钮操作 */
function handleViewData(row: SysUser) {
  proxy.$refs["userViewRef"].open(row.userId)
}

/** 导入按钮操作 */
function handleImport() {
  proxy.$refs["importUserRef"].open()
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
  proxy.resetForm("userRef")
}

/** 取消按钮 */
function cancel() {
  open.value = false
  reset()
}

/** 新增按钮操作 */
function handleAdd() {
  reset()
  return getUser().then(response => {
    postOptions.value = response.posts ?? []
    roleOptions.value = response.roles ?? []
    open.value = true
    title.value = "添加用户"
    form.value.password = initPassword.value
  })
}

/** 修改按钮操作 */
function handleUpdate(row?: SysUser) {
  reset()
  const userId = row?.userId || ids.value[0]
  return getUser(userId).then(response => {
    form.value = response.data!
    postOptions.value = response.posts ?? []
    roleOptions.value = response.roles ?? []
    form.value.postIds = response.postIds
    form.value.roleIds = response.roleIds
    open.value = true
    title.value = "修改用户"
    form.value.password = ""
  })
}

/** 提交按钮 */
async function submitForm() {
  if (!await validForm(proxy.$refs.userRef)) return
  const editing = form.value.userId != null
  await (editing ? updateUser : addUser)(form.value)
  proxy.$modal.msgSuccess(editing ? "修改成功" : "新增成功")
  open.value = false
  getList()
}

onMounted(() => {
  getDeptTree()
  getList()
  proxy.getConfigKey("sys.user.initPassword").then((response: AjaxResult) => {
    initPassword.value = response.msg
  })
})
</script>
