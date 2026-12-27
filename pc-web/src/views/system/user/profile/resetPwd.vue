<template>
  <el-form ref="pwdRef" :model="user" :rules="rules" label-width="80px" :inert="saving || undefined" @keydown.enter="enter" @submit.prevent>
    <field-item label="旧密码" prop="oldPassword">
      <el-input v-model="user.oldPassword" placeholder="请输入旧密码" type="password" prefix-icon="Lock" show-password/>
    </field-item>
    <field-item label="新密码" prop="newPassword" :rules="infoPwdValidator">
      <el-input v-model="user.newPassword" placeholder="请输入新密码" type="password" prefix-icon="Lock" show-password/>
    </field-item>
    <field-item label="确认密码" prop="confirmPassword">
      <el-input v-model="user.confirmPassword" placeholder="请确认新密码" type="password" prefix-icon="Lock" show-password/>
    </field-item>
    <el-form-item>
      <async-button kind="close" @click="close" :disabled="saving">关闭</async-button>
      <async-button kind="save" ref="confirm" v-model:busy="saving" :action="submit">保存</async-button>
    </el-form-item>
  </el-form>
</template>

<script setup lang="ts">
import type {FormRules, FormInstance} from 'element-plus'
import type {Ref, TemplateRef} from 'vue'
import tab from '@/plugins/tab'
import modal, {submitOnEnter, validForm} from '@/plugins/modal'

import {usePasswordRule} from "@/utils/passwordRule"
import {updateUserPwd} from "@/api/system/user"

const emit: (evt: 'saved') => void = defineEmits<{saved: []}>()
const confirm: Ref<{run: () => Promise<void>} | undefined> = ref<{run: () => Promise<void>}>()
const saving: Ref<boolean> = ref<boolean>(false)
function enter(event: KeyboardEvent): void {
  if (submitOnEnter(event)) confirm.value?.run()
}

const pwdRef: TemplateRef<FormInstance> = useTemplateRef<FormInstance>('pwdRef')
const {infoPwdValidator}: ReturnType<typeof usePasswordRule> = usePasswordRule()

interface UserProfilePwd {
  // 旧密码
  oldPassword?: string
  // 新密码
  newPassword?: string
  // 确认密码
  confirmPassword?: string
}

const user: UserProfilePwd = reactive<UserProfilePwd>({
  oldPassword: undefined,
  newPassword: undefined,
  confirmPassword: undefined
})

const equalToPassword: (rule: unknown, value: string, callback: (error?: Error) => void) => void = (_rule: unknown, value: string, callback: (error?: Error) => void): void => {
  if (user.newPassword !== value) {
    callback(new Error("两次输入的密码不一致"))
  } else {
    callback()
  }
}

const rules: FormRules = {
  oldPassword: [{required: true, message: "旧密码不能为空", trigger: 'blur'}],
  confirmPassword: [{required: true, message: "确认密码不能为空", trigger: 'blur'}, {
    required: true,
    validator: equalToPassword,
    trigger: 'blur'
  }]
}

function changed(): boolean {
  return !!(user.oldPassword || user.newPassword || user.confirmPassword)
}
function reset(): void {
  pwdRef.value?.resetFields()
}
async function submit(): Promise<void> {
  if (!await validForm(pwdRef.value)) return
  await updateUserPwd(user.oldPassword!, user.newPassword!)
  reset()
  emit('saved')
  modal.msgSuccess("修改成功")
}
defineExpose({saving, changed, reset})

/** 关闭按钮 */
function close(): void {
  tab.closePage()
}
</script>
