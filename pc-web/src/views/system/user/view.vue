<template>
  <el-dialog title="用户信息详情" v-model="visible" append-to-body @closed="handleClose" class="user-detail-dialog">
    <div v-loading="loading" class="user-detail-content">
      <!-- 基本信息 -->
      <el-tabs>
        <el-tab-pane label="基本信息">
          <el-row :gutter="20" class="mb8">
            <el-col :xs="24" :sm="12">
              <div class="info-item">
                <label class="info-label">用户名称：</label>
                <span class="info-value plaintext">{{ info.nickName }}</span>
              </div>
            </el-col>
            <el-col :xs="24" :sm="12">
              <div class="info-item">
                <label class="info-label">归属部门：</label>
                <span class="info-value plaintext">{{ (info.dept && info.dept.deptName) }}</span>
              </div>
            </el-col>
          </el-row>
          <el-row :gutter="20" class="mb8">
            <el-col :xs="24" :sm="12">
              <div class="info-item">
                <label class="info-label">手机号码：</label>
                <span class="info-value plaintext">{{ info.phonenumber }}</span>
              </div>
            </el-col>
            <el-col :xs="24" :sm="12">
              <div class="info-item">
                <label class="info-label">邮箱：</label>
                <span class="info-value plaintext">{{ info.email }}</span>
              </div>
            </el-col>
          </el-row>
          <el-row :gutter="20" class="mb8">
            <el-col :xs="24" :sm="12">
              <div class="info-item">
                <label class="info-label">登录账号：</label>
                <span class="info-value plaintext">{{ info.userName }}</span>
              </div>
            </el-col>
            <el-col :xs="24" :sm="12">
              <div class="info-item">
                <label class="info-label">用户状态：</label>
                <span class="info-value plaintext">
              <el-tag size="small" :type="info.status === '0' ? 'success' : 'danger'">{{
                  info.status === '0' ? '正常' : '停用'
                }}</el-tag>
            </span>
              </div>
            </el-col>
          </el-row>
          <el-row :gutter="20" class="mb8">
            <el-col :xs="24" :sm="12">
              <div class="info-item">
                <label class="info-label">岗位：</label>
                <span class="info-value plaintext">{{ postNames || '无岗位' }}</span>
              </div>
            </el-col>
            <el-col :xs="24" :sm="12">
              <div class="info-item">
                <label class="info-label">用户性别：</label>
                <span class="info-value plaintext">{{ sexLabel }}</span>
              </div>
            </el-col>
          </el-row>
          <el-row :gutter="20" class="mb8">
            <el-col :span="24">
              <div class="info-item full-width">
                <label class="info-label">角色：</label>
                <span class="info-value plaintext">{{ roleNames || '无角色' }}</span>
              </div>
            </el-col>
          </el-row>
          <!-- 其他信息 -->
        </el-tab-pane>
        <el-tab-pane label="其他信息">
          <el-row :gutter="20" class="mb8">
            <el-col :xs="24" :sm="12">
              <div class="info-item">
                <label class="info-label">创建者：</label>
                <span class="info-value plaintext">{{ info.createBy }}</span>
              </div>
            </el-col>
            <el-col :xs="24" :sm="12">
              <div class="info-item">
                <label class="info-label">创建时间：</label>
                <span class="info-value plaintext">{{ info.createTime }}</span>
              </div>
            </el-col>
          </el-row>
          <el-row :gutter="20" class="mb8">
            <el-col :xs="24" :sm="12">
              <div class="info-item">
                <label class="info-label">更新者：</label>
                <span class="info-value plaintext">{{ info.updateBy }}</span>
              </div>
            </el-col>
            <el-col :xs="24" :sm="12">
              <div class="info-item">
                <label class="info-label">更新时间：</label>
                <span class="info-value plaintext">{{ info.updateTime }}</span>
              </div>
            </el-col>
          </el-row>
          <el-row :gutter="20" class="mb8">
            <el-col :xs="24" :sm="12">
              <div class="info-item">
                <label class="info-label">最后登录IP：</label>
                <span class="info-value plaintext">{{ info.loginIp }}</span>
              </div>
            </el-col>
            <el-col :xs="24" :sm="12">
              <div class="info-item">
                <label class="info-label">最后登录时间：</label>
                <span class="info-value plaintext">{{ info.loginDate }}</span>
              </div>
            </el-col>
          </el-row>
          <el-row :gutter="20" class="mb8">
            <el-col :span="24">
              <div class="info-item full-width">
                <label class="info-label">备注：</label>
                <span class="info-value plaintext">{{ info.remark }}</span>
              </div>
            </el-col>
          </el-row>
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
