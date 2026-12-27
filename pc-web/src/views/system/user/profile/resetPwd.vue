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

const emit: (evt: 'saved') => void = defineEmits<{
  /** 密码修改成功后通知个人中心刷新版本号 */
  saved: []
}>()
const confirm: Ref<{run: () => Promise<void>} | undefined> = ref<{run: () => Promise<void>}>()
const saving: Ref<boolean> = ref<boolean>(false)
/**
 * 在回车可提交表单时触发确认操作。
 *
 * @param event - 密码表单键盘事件
 */
function enter(event: KeyboardEvent): void {
  if (submitOnEnter(event)) confirm.value?.run()
}

const pwdRef: TemplateRef<FormInstance> = useTemplateRef<FormInstance>('pwdRef')
const {infoPwdValidator}: ReturnType<typeof usePasswordRule> = usePasswordRule()

/** 个人中心的密码修改表单。 */
interface UserProfilePwd {
  /** 当前账号密码 */
  oldPassword?: string
  /** 拟设置的新密码 */
  newPassword?: string
  /** 再次输入的新密码，仅用于一致性校验 */
  confirmPassword?: string
}

const user: UserProfilePwd = reactive<UserProfilePwd>({
  oldPassword: undefined,
  newPassword: undefined,
  confirmPassword: undefined
})

/**
 * 核对确认密码与新密码是否一致。
 *
 * @param _rule - 表单校验器传入的规则
 * @param value - 确认密码输入值
 * @param callback - 校验完成回调，不一致时传入错误
 */
const equalToPassword: (rule: unknown, value: string, callback: (error?: Error) => void) => void = (_rule: unknown, value: string, callback: (error?: Error) => void): void => {
  if (user.newPassword !== value) {
    callback(new Error("两次输入的密码不一致"))
  } else {
    callback()
  }
}

/** 当前密码必填、新密码格式和两次输入一致性的校验规则。 */
const rules: FormRules = {
  oldPassword: [{required: true, message: "旧密码不能为空", trigger: 'blur'}],
  confirmPassword: [{required: true, message: "确认密码不能为空", trigger: 'blur'}, {
    required: true,
    validator: equalToPassword,
    trigger: 'blur'
  }]
}

/**
 * 判断任意密码框是否已输入内容。
 *
 * @returns 至少一个密码框非空时为 true
 */
function changed(): boolean {
  return !!(user.oldPassword || user.newPassword || user.confirmPassword)
}
/** 还原密码输入并清除校验提示。 */
function reset(): void {
  pwdRef.value?.resetFields()
}
/**
 * 校验并提交密码变更，成功后清空输入并通知个人中心。
 *
 * @returns 校验与密码修改任务
 */
async function submit(): Promise<void> {
  if (!await validForm(pwdRef.value)) return
  await updateUserPwd(user.oldPassword!, user.newPassword!)
  reset()
  emit('saved')
  modal.msgSuccess("修改成功")
}
defineExpose({saving, changed, reset})

/** 关闭个人中心页签。 */
function close(): void {
  tab.closePage()
}
</script>
