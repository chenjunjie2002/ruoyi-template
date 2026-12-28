<template>
  <!-- #ifdef MP-WEIXIN -->
  <page-meta :page-style="$appearance.pageStyle" :background-color="$appearance.navigationColor">
    <navigation-bar :background-color="$appearance.navigationColor" :front-color="$appearance.dark ? '#ffffff' : '#000000'"/>
  </page-meta>
  <!-- #endif -->
  <mobile-navigation title="修改密码" back :before-back="guard.leave" :modified="guard.dirty.value">
    <view v-if="loading" class="page-state">加载中</view>
    <button v-else-if="failed" class="page-retry mobile-action" :class="buttonActions.refresh.tone" @click="loadPolicy">
      <uni-icons :type="buttonActions.refresh.mobileIcon" size="18" color="var(--action-tone)"/>重新加载
    </button>
    <view v-show="!loading && !failed" class="mobile-panel" :inert="submitting || undefined">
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
        <button class="primary" :loading="submitting" :disabled="loading || failed || submitting" @click="submit">提交</button>
      </uni-forms>
    </view>
    <page-feedback/>
  </mobile-navigation>
</template>

<script setup lang="ts">
import {isNotified} from '@shared/error-code'
import FieldLabel from '@/components/FieldLabel.vue'
import MobileNavigation from '@/components/MobileNavigation.vue'
import {protectEditor, locateField} from '@/utils/common'
import PageFeedback from '@/components/PageFeedback.vue'
import {updateUserPwd} from "@/api/system/user"
import {getInfo, type LoginInfo} from '@/api/login'
import type {R} from '@/utils/request'
import {buttonActions} from '@shared/button-actions'
import {nextTick, reactive, ref, type Ref} from "vue"
import {onReady} from "@dcloudio/uni-app"
import {newPasswordLength, passwordMismatch, passwordPolicy, requiredRule, samePassword} from '@shared/utils/form'
import {uniRules, type UniFormRule} from '@/utils/validate'

import tab from '@/plugins/tab'
import modal from '@/plugins/modal'
const form: Ref<{
  /**
   * 执行已注册的表单校验规则。
   *
   * @returns 校验通过后的表单结果
   */
  validate(): Promise<unknown>;
  /**
   * 为当前表单配置字段校验规则。
   *
   * @param rules - 按字段组织的校验规则
   */
  setRules(rules: object): void
} | undefined> = ref<{
  /**
   * 执行已注册的表单校验规则。
   *
   * @returns 校验通过后的表单结果
   */
  validate(): Promise<unknown>;
  /**
   * 为当前表单配置字段校验规则。
   *
   * @param rules - 按字段组织的校验规则
   */
  setRules(rules: object): void
}>()
const submitting: Ref<boolean> = ref<boolean>(false)
const loading: Ref<boolean> = ref<boolean>(true)
const failed: Ref<boolean> = ref<boolean>(false)
const user: { oldPassword: string; newPassword: string; confirmPassword: string } = reactive<{ oldPassword: string; newPassword: string; confirmPassword: string }>({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})
const guard: ReturnType<typeof protectEditor> = protectEditor((): string => JSON.stringify([
  user.oldPassword || '', user.newPassword || '', user.confirmPassword || ''
]), (): boolean => submitting.value)
guard.begin()
/** 新密码在页面就绪后追加当前用户适用的字符策略。 */
const rules: Record<keyof typeof user, {rules: UniFormRule[]}> = {
  oldPassword: {rules: uniRules([requiredRule('旧密码')])},
  newPassword: {rules: uniRules([requiredRule('新密码'), newPasswordLength])},
  confirmPassword: {
    rules: [...uniRules([requiredRule('确认密码')]), {
      validateFunction: (_rule: unknown, value: string): boolean => samePassword(user.newPassword, value),
      errorMessage: passwordMismatch
    }]
  }
}

/**
 * 读取当前会话适用的密码策略，加载失败保留重试入口。
 *
 * @returns 当前策略和表单校验规则加载完成
 */
async function loadPolicy(): Promise<void> {
  loading.value = true
  failed.value = false
  try {
    const {data}: R<LoginInfo> = await getInfo()
    rules.newPassword.rules = uniRules([requiredRule('新密码'), newPasswordLength, passwordPolicy(data.pwdChrtype)])
    form.value?.setRules(rules)
  } catch {
    failed.value = true
  } finally {
    loading.value = false
  }
}

onReady(loadPolicy)

/**
 * 校验旧密码、新密码和确认项后提交密码变更。
 *
 * @returns 密码修改任务
 */
async function submit(): Promise<void> {
  if (loading.value || failed.value || submitting.value) return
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
    else if (!isNotified(error)) modal.msgError(error instanceof Error ? error.message : '修改失败')
  } finally {
    submitting.value = false
  }
}
</script>
