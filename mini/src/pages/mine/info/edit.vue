<template>
  <!-- #ifdef MP-WEIXIN -->
  <page-meta :page-style="$appearance.pageStyle" :background-color="$appearance.navigationColor">
    <navigation-bar :background-color="$appearance.navigationColor" :front-color="$appearance.dark ? '#ffffff' : '#000000'"/>
  </page-meta>
  <!-- #endif -->
  <mobile-navigation title="编辑资料" back :before-back="guard.leave" :modified="guard.dirty.value">
    <view class="container">
      <view v-if="failed === 'forbidden'" class="page-state">{{ forbiddenMessage }}</view>
      <button v-else-if="failed" class="page-retry mobile-action" :class="buttonActions.refresh.tone" @click="getUser">
        <uni-icons :type="buttonActions.refresh.mobileIcon" size="18" color="var(--action-tone)"/>重新加载
      </button>
      <view v-else-if="loading" class="page-state">加载中</view>
      <view v-else class="mobile-panel" :inert="submitting || undefined">
        <uni-forms ref="form" :model="user" :rules="rules" label-position="top">
          <uni-forms-item id="field-nickName" label="用户昵称" name="nickName" required>
            <template #label><field-label label="用户昵称" required form/></template>
            <uni-easyinput :disabled="submitting" v-model="user.nickName" @blur="user.nickName = $event.detail.value" placeholder="请输入昵称"/>
          </uni-forms-item>
          <uni-forms-item id="field-phonenumber" label="手机号码" name="phonenumber" required>
            <template #label><field-label label="手机号码" required form/></template>
            <uni-easyinput :disabled="submitting" v-model="user.phonenumber" @blur="user.phonenumber = $event.detail.value" placeholder="请输入手机号码"/>
          </uni-forms-item>
          <uni-forms-item id="field-email" label="邮箱" name="email" required>
            <template #label><field-label label="邮箱" required form/></template>
            <uni-easyinput :disabled="submitting" v-model="user.email" @blur="user.email = $event.detail.value" placeholder="请输入邮箱"/>
          </uni-forms-item>
          <uni-forms-item id="field-sex" label="性别" name="sex">
            <template #label><field-label label="性别" form/></template>
            <uni-data-checkbox :disabled="submitting" class="mac-options" mode="tag" v-model="user.sex" :localdata="sexs"/>
          </uni-forms-item>
        </uni-forms>
        <button class="primary" :loading="submitting" :disabled="submitting || loading" @click="submit">提交</button>
      </view>
    </view>
    <page-feedback/>
  </mobile-navigation>
</template>

<script setup lang="ts">
import type {R} from '@/utils/request'
import FieldLabel from '@/components/FieldLabel.vue'
import MobileNavigation from '@/components/MobileNavigation.vue'
import {buttonActions} from '@shared/button-actions'
import {protectEditor, locateField, loadFailure} from '@/utils/common'
import {forbiddenMessage, isVersionConflict, isNotified, missingVersionError} from '@shared/error-code'
import PageFeedback from '@/components/PageFeedback.vue'
import {profileRules} from '@shared/utils/form'
import {uniRules, type UniFormRule} from '@/utils/validate'
import type {ProfileUser} from '@shared/types/system/user'
import {getUserProfile, updateUserProfile, type UserProfile} from "@/api/system/user"
import type {DictOption} from '@/store/modules/dict'
import {useDict} from '@/utils/dict'
import {nextTick, ref, type Ref} from "vue"

import tab from '@/plugins/tab'
import modal, {ask} from '@/plugins/modal'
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
let version: number | undefined
/** 个人资料可编辑字段，性别允许暂时留空。 */
type ProfileForm = Pick<ProfileUser, 'nickName' | 'phonenumber' | 'email'> & {
  /**
   * 选中的性别代码，空字符串表示未选择。
   *
   * @see [用户性别代码](../../../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/UserSex.java)
   */
  sex: ProfileUser['sex'] | ''
}
const user: Ref<ProfileForm> = ref<ProfileForm>({
  nickName: "",
  phonenumber: "",
  email: "",
  sex: ""
})
const sexs: Ref<DictOption[]> = ref<DictOption[]>([])
const submitting: Ref<boolean> = ref<boolean>(false)
const loading: Ref<boolean> = ref<boolean>(false)
const failed: Ref<false | ReturnType<typeof loadFailure>> = ref<false | ReturnType<typeof loadFailure>>(false)
const guard: ReturnType<typeof protectEditor> = protectEditor((): string => JSON.stringify(user.value), (): boolean => submitting.value)
/** 个人资料在两个客户端使用相同的必填项与联系方式格式。 */
const rules: Record<keyof typeof profileRules, {rules: UniFormRule[]}> = {
  nickName: {rules: uniRules(profileRules.nickName)},
  phonenumber: {rules: uniRules(profileRules.phonenumber)},
  email: {rules: uniRules(profileRules.email)}
}

/**
 * 并行读取个人资料和性别字典，保留编辑所需版本。
 *
 * @returns 个人资料及选项回显任务
 */
async function getUser(): Promise<void> {
  if (loading.value) return
  loading.value = true
  failed.value = false
  try {
    const [profile, dict]: [R<UserProfile>, Record<string, DictOption[]>] = await Promise.all([getUserProfile(), useDict('sys_user_sex')])
    const {nickName, phonenumber, email, sex, version: currentVersion}: typeof profile.data.user = profile.data.user
    if (!Number.isInteger(currentVersion)) throw new Error(missingVersionError)
    version = currentVersion
    user.value = {nickName, phonenumber, email, sex}
    sexs.value = dict.sys_user_sex
    guard.begin()
  } catch (error: unknown) {
    // 冲突后重新加载也可能失败，此时保留尚未保存的草稿。
    const reason: 'forbidden' | 'failed' = loadFailure(error)
    if (version === undefined || reason === 'forbidden') failed.value = reason
  } finally {
    loading.value = false
  }
}

/**
 * 校验个人资料并携带读取版本保存更新。
 *
 * @returns 资料提交及用户信息刷新任务
 */
async function submit(): Promise<void> {
  if (loading.value || submitting.value || version === undefined) return
  submitting.value = true
  try {
    await nextTick()
    await form.value!.validate()
    const {nickName, phonenumber, email, sex}: ProfileForm = user.value
    await updateUserProfile({nickName, phonenumber, email, sex, version})
    guard.finish()
    modal.msgSuccess('修改成功')
    tab.navigateBack('/pages/mine/index')
  } catch (error: unknown) {
    if (Array.isArray(error)) await locateField(error[0]?.key)
    else if (isVersionConflict(error)) {
      if (await ask('重新加载会放弃修改并显示最新资料。', '个人资料已更新', true, '重新加载', '继续编辑')) {
        await getUser()
      }
    } else if (!isNotified(error)) modal.msgError(error instanceof Error ? error.message : '修改失败')
  } finally {
    submitting.value = false
  }
}

getUser()
</script>
