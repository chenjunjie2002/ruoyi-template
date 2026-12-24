<template>
  <el-form ref="userRef" :model="form" :rules="rules" label-width="80px" :inert="saving || undefined" @keydown.enter="enter" @submit.prevent>
    <el-form-item label="用户昵称" prop="nickName">
      <el-input v-model="form.nickName" prefix-icon="User" maxlength="30"/>
    </el-form-item>
    <el-form-item label="手机号码" prop="phonenumber">
      <el-input v-model="form.phonenumber" prefix-icon="Iphone" maxlength="11"/>
    </el-form-item>
    <el-form-item label="邮箱" prop="email">
      <el-input v-model="form.email" prefix-icon="Message" maxlength="50"/>
    </el-form-item>
    <el-form-item label="性别">
      <el-radio-group v-model="form.sex">
        <el-radio value="0">男</el-radio>
        <el-radio value="1">女</el-radio>
      </el-radio-group>
    </el-form-item>
    <el-form-item>
      <async-button kind="close" @click="close" :disabled="saving">关闭</async-button>
      <async-button kind="save" ref="confirm" v-model:busy="saving" :action="submit">保存</async-button>
    </el-form-item>
  </el-form>
</template>

<script setup lang="ts">
import {submitOnEnter, validForm} from '@/plugins/modal'

import {mobilePattern, emailPattern} from '@shared/ui-fields.js'
import {updateUserProfile} from "@/api/system/user"
import type {SysUser} from '@/types/api/system/user'

const confirm = ref<{run: () => Promise<void>}>()
const saving = ref(false)
function enter(event: KeyboardEvent) {
  if (submitOnEnter(event)) confirm.value?.run()
}

interface Props {
  user?: SysUser
}

const props = defineProps<Props>()

const {proxy} = getCurrentInstance()

const form = ref<SysUser>({})
const rules = {
  nickName: [{required: true, message: "用户昵称不能为空", trigger: "blur"}],
  email: [{required: true, message: "邮箱地址不能为空", trigger: "blur"}, {
    pattern: emailPattern,
    message: "请输入正确的邮箱地址",
    trigger: ["blur", "change"]
  }],
  phonenumber: [{required: true, message: "手机号码不能为空", trigger: "blur"}, {
    pattern: mobilePattern,
    message: "请输入正确的手机号码",
    trigger: "blur"
  }],
}

let original = ''
function changed() {
  return JSON.stringify(form.value) !== original
}
function reset() {
  const user = props.user
  if (!user) return
  form.value = {nickName: user.nickName, phonenumber: user.phonenumber, email: user.email, sex: user.sex}
  original = JSON.stringify(form.value)
  proxy.$refs.userRef?.clearValidate()
}
async function submit() {
  if (!await validForm(proxy.$refs.userRef)) return
  await updateUserProfile(form.value)
  if (props.user) Object.assign(props.user, form.value)
  original = JSON.stringify(form.value)
  proxy.$modal.msgSuccess("修改成功")
}
function close() {
  proxy.$tab.closePage()
}
watch(() => props.user, reset, {immediate: true})
defineExpose({saving, changed, reset})
</script>
