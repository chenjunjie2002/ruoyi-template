<template>
  <el-dialog title="用户信息详情" v-model="visible" append-to-body destroy-on-close @close="handleClose" class="user-detail-dialog">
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
import {normalStatus} from '@shared/ui-fields'
import type {UserFormDataResult, R} from '@/types'
import type {Ref, ComputedRef} from 'vue'
import type {DictOption} from '@/store/modules/dict'
import {getUser} from '@/api/system/user'
import type {SysUser} from '@/types/api/system/user'
import type {SysRole} from '@/types/api/system/role'
import type {SysPost} from '@/types/api/system/post'

const visible: Ref<boolean> = ref<boolean>(false)
const loading: Ref<boolean> = ref<boolean>(false)
const info: Ref<SysUser> = ref<SysUser>({})
const postOptions: Ref<SysPost[]> = ref<SysPost[]>([])
const roleOptions: Ref<SysRole[]> = ref<SysRole[]>([])

const {sys_user_sex}: Record<"sys_user_sex", ComputedRef<DictOption[]>> = useDict("sys_user_sex")

const sexLabel: ComputedRef<string> = computed<string>((): string => selectDictLabel(sys_user_sex.value, info.value.sex) || '-')

const postNames: ComputedRef<string> = computed<string>((): string => {
  if (!postOptions.value.length || !info.value.postIds) return ''
  return postOptions.value.filter((p: SysPost): boolean | undefined => info.value.postIds?.includes(p.postId!)).map((p: SysPost): string | undefined => p.postName).join('、') || ''
})

const roleNames: ComputedRef<string> = computed<string>((): string => {
  if (!roleOptions.value.length || !info.value.roleIds) return ''
  return roleOptions.value.filter((r: SysRole): boolean | undefined => info.value.roleIds?.includes(r.roleId!)).map((r: SysRole): string | undefined => r.roleName).join('、') || ''
})

/** 用户只读详情中的资料分组。 */
type UserSection = {
  /** 分组标题 */
  title: string,
  /** 当前分组的展示字段 */
  fields: {
    /** 字段名称 */
    label: string,
    /** 字段文本 */
    value?: string,
    /** 是否使用状态标签展示 */
    status?: boolean
  }[]
}
const sections: ComputedRef<UserSection[]> = computed<UserSection[]>((): UserSection[] => [
  {
    title: '基本信息',
    fields: [
      {label: '用户昵称', value: info.value.nickName},
      {label: '归属部门', value: info.value.dept?.deptName},
      {label: '手机号码', value: info.value.phonenumber},
      {label: '邮箱', value: info.value.email},
      {label: '登录账号', value: info.value.userName},
      {label: '用户状态', value: info.value.status, status: true},
      {label: '岗位', value: postNames.value || '无岗位'},
      {label: '用户性别', value: sexLabel.value},
      {label: '角色', value: roleNames.value || '无角色'}
    ]
  },
  {
    title: '其他信息',
    fields: [
      {label: '创建者', value: info.value.createBy},
      {label: '创建时间', value: info.value.createTime},
      {label: '更新者', value: info.value.updateBy},
      {label: '更新时间', value: info.value.updateTime},
      {label: '最后登录IP', value: info.value.loginIp},
      {label: '最后登录时间', value: info.value.loginDate},
      {label: '备注', value: info.value.remark}
    ]
  }
])

let requestId: number = 0
/**
 * 按用户编号打开详情并加载角色和岗位选项，忽略过期响应。
 *
 * @param userId - 待查看的用户编号
 * @returns 用户详情加载任务
 */
const open: (userId: string) => Promise<void> = async (userId: string): Promise<void> => {
  const current: number = ++requestId
  info.value = {}
  visible.value = true
  loading.value = true
  try {
    const {data}: R<UserFormDataResult> = await getUser(userId)
    if (current !== requestId) return
    info.value = {...data.user, postIds: data.postIds, roleIds: data.roleIds}
    postOptions.value = data.posts
    roleOptions.value = data.roles
  } catch {
    if (current === requestId) handleClose()
  } finally {
    if (current === requestId) loading.value = false
  }
}

/** 关闭用户详情，使尚未返回的请求失效并结束加载状态。 */
const handleClose: () => void = (): void => {
  ++requestId
  visible.value = false
  loading.value = false
}

defineExpose({
  open
})
</script>
