<template>
  <!-- #ifdef MP-WEIXIN -->
  <page-meta :page-style="$appearance.pageStyle" :background-color="$appearance.navigationColor">
    <navigation-bar :background-color="$appearance.navigationColor" :front-color="$appearance.dark ? '#ffffff' : '#000000'"/>
  </page-meta>
  <!-- #endif -->
  <mobile-navigation title="修改密码" back :before-back="guard.leave" :modified="guard.dirty.value">
    <view class="mobile-panel" :inert="submitting || undefined">
      <uni-forms ref="form" :model="user" label-position="top">
        <uni-forms-item id="field-oldPassword" required name="oldPassword" label="旧密码">
          <template #label><field-label label="旧密码" required form/></template>
          <uni-easyinput :disabled="submitting" type="password" v-model="user.oldPassword" @blur="user.oldPassword = $event.detail.value"
                         placeholder="请输入旧密码"/>
        </uni-forms-item>
        <uni-forms-item id="field-newPassword" required name="newPassword" label="新密码">
          <template #label><field-label label="新密码" required form/></template>
          <uni-easyinput :disabled="submitting" type="password" v-model="user.newPassword" @blur="user.newPassword = $event.detail.value"
                         placeholder="请输入新密码"/>
        </uni-forms-item>
        <uni-forms-item id="field-confirmPassword" required name="confirmPassword" label="确认密码">
          <template #label><field-label label="确认密码" required form/></template>
          <uni-easyinput :disabled="submitting" type="password" v-model="user.confirmPassword" @blur="user.confirmPassword = $event.detail.value"
                         placeholder="请确认新密码"/>
        </uni-forms-item>
        <button class="primary" :loading="submitting" :disabled="submitting" @click="submit">提交</button>
      </uni-forms>
    </view>
    <page-feedback/>
  </mobile-navigation>
</template>

<script setup lang="ts">
import FieldLabel from '@/components/FieldLabel.vue'
import MobileNavigation from '@/components/MobileNavigation.vue'
import {protectEditor, locateField} from '@/utils/common'
import PageFeedback from '@/components/PageFeedback.vue'
import {updateUserPwd} from "@/api/system/user"
import {nextTick, reactive, ref, type Ref} from "vue"
import {onReady} from "@dcloudio/uni-app"
import {passwordLength} from '@/utils/constant'

import tab from '@/plugins/tab'
import modal from '@/plugins/modal'
const form: Ref<{validate(): Promise<unknown>; setRules(rules: object): void} | undefined> = ref<{validate(): Promise<unknown>; setRules(rules: object): void}>()
const submitting: Ref<boolean> = ref<boolean>(false)
const user: { oldPassword: string; newPassword: string; confirmPassword: string } = reactive<{ oldPassword: string; newPassword: string; confirmPassword: string }>({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})
const guard: ReturnType<typeof protectEditor> = protectEditor((): string => JSON.stringify([
  user.oldPassword || '', user.newPassword || '', user.confirmPassword || ''
]), (): boolean => submitting.value)
guard.begin()
interface PasswordRule {
  required?: boolean
  minLength?: number
  maxLength?: number
  validateFunction?: (rule: unknown, value: string) => boolean
  errorMessage: string
}
const rules: Ref<Record<keyof typeof user, {rules: PasswordRule[]}>> = ref<Record<keyof typeof user, {rules: PasswordRule[]}>>({
  oldPassword: {
    rules: [{
      required: true,
      errorMessage: '旧密码不能为空'
    }]
  },
  newPassword: {
    rules: [{
      required: true,
      errorMessage: '新密码不能为空',
    }, {
      minLength: passwordLength.min,
      maxLength: passwordLength.max,
      errorMessage: '长度在 6 到 20 个字符'
    }]
  },
  confirmPassword: {
    rules: [{
      required: true,
      errorMessage: '确认密码不能为空'
    }, {
      validateFunction: (_rule: unknown, value: string): boolean => user.newPassword === value,
      errorMessage: '两次输入的密码不一致'
    }]
  }
})

onReady((): void => {
  form.value!.setRules(rules.value)
})

async function submit(): Promise<void> {
  if (submitting.value) return
  submitting.value = true
  try {
    await nextTick()
    await form.value!.validate()
    await updateUserPwd(user.oldPassword, user.newPassword)
    guard.finish()
    modal.msgSuccess('修改成功')
    tab.navigateBack('/pages/mine/index')
  } catch (error: unknown) {
    if (Array.isArray(error)) await locateField(error[0]?.key)
    else if (!(error as {notified?: boolean})?.notified) modal.msgError(error instanceof Error ? error.message : '修改失败')
  } finally {
    submitting.value = false
  }
}
</script>
