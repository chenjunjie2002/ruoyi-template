<template>
  <el-form ref="userRef" :model="form" :rules="rules" label-width="80px" :inert="saving || undefined" @keydown.enter="enter" @submit.prevent>
    <field-item label="用户昵称" prop="nickName">
      <el-input v-model="form.nickName" prefix-icon="User" maxlength="30"/>
    </field-item>
    <field-item label="手机号码" prop="phonenumber">
      <el-input v-model="form.phonenumber" prefix-icon="Iphone" maxlength="11"/>
    </field-item>
    <field-item label="邮箱" prop="email">
      <el-input v-model="form.email" prefix-icon="Message" maxlength="50"/>
    </field-item>
    <field-item label="性别">
      <el-radio-group v-model="form.sex">
        <el-radio value="0">男</el-radio>
        <el-radio value="1">女</el-radio>
      </el-radio-group>
    </field-item>
    <el-form-item>
      <async-button kind="close" @click="close" :disabled="saving">关闭</async-button>
      <async-button v-if="conflict" kind="refresh" :action="reload" :disabled="saving">重新加载</async-button>
      <async-button v-show="!conflict" kind="save" ref="confirm" v-model:busy="saving" :action="submit">保存</async-button>
    </el-form-item>
  </el-form>
</template>

<script setup lang="ts">
import type {FormRules, FormInstance} from 'element-plus'
import type {Ref, TemplateRef} from 'vue'
import tab from '@/plugins/tab'
import modal, {allowDiscard, submitOnEnter, validForm} from '@/plugins/modal'

import {isVersionConflict} from '@shared/error-code'
import {mobilePattern, emailPattern} from '@shared/ui-fields'
import {updateUserProfile} from "@/api/system/user"
import useUserStore from '@/store/modules/user'
import type {SysUser} from '@/types/api/system/user'

const confirm: Ref<{run: () => Promise<void>} | undefined> = ref<{run: () => Promise<void>}>()
const saving: Ref<boolean> = ref<boolean>(false)
function enter(event: KeyboardEvent): void {
  if (submitOnEnter(event)) confirm.value?.run()
}

interface Props {
  user?: SysUser
}

const props: Readonly<Props> = defineProps<Props>()
const emit: (evt: 'reload') => void = defineEmits<{reload: []}>()
const conflict: Ref<boolean> = ref<boolean>(false)
const user: ReturnType<typeof useUserStore> = useUserStore()

const userRef: TemplateRef<FormInstance> = useTemplateRef<FormInstance>('userRef')

const form: Ref<SysUser> = ref<SysUser>({})
const rules: FormRules = {
  nickName: [{required: true, whitespace: true, message: "用户昵称不能为空", trigger: 'blur'}],
  email: [{required: true, message: "邮箱地址不能为空", trigger: 'blur'}, {
    pattern: emailPattern,
    message: "请输入正确的邮箱地址",
    trigger: ["blur", "change"]
  }],
  phonenumber: [{required: true, message: "手机号码不能为空", trigger: 'blur'}, {
    pattern: mobilePattern,
    message: "请输入正确的手机号码",
    trigger: 'blur'
  }],
}

let original: string = ''
function changed(): boolean {
  return JSON.stringify(form.value) !== original
}
function reset(): void {
  const user: SysUser | undefined = props.user
  if (!user) return
  conflict.value = false
  form.value = {nickName: user.nickName, phonenumber: user.phonenumber, email: user.email, sex: user.sex}
  original = JSON.stringify(form.value)
  userRef.value?.clearValidate()
}
async function reload(): Promise<void> {
  if (!changed() || await allowDiscard()) emit('reload')
}
async function submit(): Promise<void> {
  if (conflict.value || !await validForm(userRef.value)) return
  const version: number | undefined = props.user?.version
  if (version == null) {
    conflict.value = true
    modal.msgError('请重新加载个人资料')
    return
  }
  try {
    await updateUserProfile({...form.value, version})
  } catch (error: unknown) {
    if (!isVersionConflict(error)) throw error
    conflict.value = true
    return
  }
  if (props.user) Object.assign(props.user, form.value, {version: version + 1})
  user.nickName = form.value.nickName ?? ''
  original = JSON.stringify(form.value)
  modal.msgSuccess("修改成功")
}
function close(): void {
  tab.closePage()
}
watch((): SysUser | undefined => props.user, reset, {immediate: true})
defineExpose({saving, changed, reset})
</script>
