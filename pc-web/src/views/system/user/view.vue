<template>
  <el-dialog title="用户信息详情" v-model="visible" append-to-body @closed="handleClose" class="user-detail-dialog">
    <div v-loading="loading" class="user-detail-content">
      <el-tabs>
        <el-tab-pane v-for="section in sections" :key="section.title" :label="section.title">
          <dl class="readonly-fields">
            <div v-for="field in section.fields" :key="field.label">
              <dt><field-label :label="field.label"/></dt>
              <dd v-if="field.status">
                <el-tag class="status-tag" size="small" :type="field.value === normalStatus ? 'success' : 'danger'">
                  {{ field.value === normalStatus ? '正常' : '停用' }}
                </el-tag>
              </dd>
              <dd v-else>{{ field.value || '—' }}</dd>
            </div>
          </dl>
        </el-tab-pane>
      </el-tabs>
    </div>
    <template #footer><async-button kind="close" @click="handleClose"/></template>
  </el-dialog>
</template>

<script setup lang="ts">
import {getUser} from '@/api/system/user'
import type {SysUser} from '@/types/api/system/user'
import type {SysRole} from '@/types/api/system/role'
import type {SysPost} from '@/types/api/system/post'

const visible = ref<boolean>(false)
const loading = ref<boolean>(false)
const info = reactive<SysUser>({})
const postOptions = ref<SysPost[]>([])
const roleOptions = ref<SysRole[]>([])

const {sys_user_sex} = useDict("sys_user_sex")

const sexLabel = computed(() => selectDictLabel(sys_user_sex.value, info.sex) || '-')

const postNames = computed<string>(() => {
  if (!postOptions.value.length || !info.postIds) return ''
  return postOptions.value.filter((p: SysPost) => info.postIds?.includes(p.postId)).map((p: SysPost) => p.postName).join('、') || ''
})

const roleNames = computed<string>(() => {
  if (!roleOptions.value.length || !info.roleIds) return ''
  return roleOptions.value.filter((r: SysRole) => info.roleIds?.includes(r.roleId)).map((r: SysRole) => r.roleName).join('、') || ''
})

const normalStatus = '0'
const sections = computed(() => [
  {
    title: '基本信息',
    fields: [
      {label: '用户昵称', value: info.nickName},
      {label: '归属部门', value: info.dept?.deptName},
      {label: '手机号码', value: info.phonenumber},
      {label: '邮箱', value: info.email},
      {label: '登录账号', value: info.userName},
      {label: '用户状态', value: info.status, status: true},
      {label: '岗位', value: postNames.value || '无岗位'},
      {label: '用户性别', value: sexLabel.value},
      {label: '角色', value: roleNames.value || '无角色'}
    ]
  },
  {
    title: '其他信息',
    fields: [
      {label: '创建者', value: info.createBy},
      {label: '创建时间', value: info.createTime},
      {label: '更新者', value: info.updateBy},
      {label: '更新时间', value: info.updateTime},
      {label: '最后登录IP', value: info.loginIp},
      {label: '最后登录时间', value: info.loginDate},
      {label: '备注', value: info.remark}
    ]
  }
])

const open = async (userId: string): Promise<void> => {
  visible.value = true
  loading.value = true
  try {
    const {data} = await getUser(userId)
    Object.assign(info, data.user)
    postOptions.value = data.posts
    roleOptions.value = data.roles
    info.postIds = data.postIds || []
    info.roleIds = data.roleIds || []
  } catch (error) {
    console.error('获取用户信息失败:', error)
  } finally {
    loading.value = false
  }
}

const handleClose = (): void => {
  visible.value = false
}

defineExpose({
  open
})
</script>
