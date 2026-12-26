<template>
  <!-- #ifdef MP-WEIXIN -->
  <page-meta :page-style="$appearance.pageStyle" :background-color="$appearance.navigationColor">
    <navigation-bar :background-color="$appearance.navigationColor"
                    :front-color="$appearance.dark ? '#ffffff' : '#000000'"/>
  </page-meta>
  <!-- #endif -->
  <mobile-navigation title="修改密码" back :before-back="guard.leave" :modified="guard.dirty.value">
    <view class="mobile-panel">
      <uni-forms ref="form" :model="user" label-position="top">
        <uni-forms-item id="field-oldPassword" required name="oldPassword" label="旧密码">
          <template #label>
            <field-label label="旧密码" required form/>
          </template>
          <uni-easyinput type="password" v-model="user.oldPassword" @blur="user.oldPassword = $event.detail.value"
                         placeholder="请输入旧密码"/>
        </uni-forms-item>
        <uni-forms-item id="field-newPassword" required name="newPassword" label="新密码">
          <template #label>
            <field-label label="新密码" required form/>
          </template>
          <uni-easyinput type="password" v-model="user.newPassword" @blur="user.newPassword = $event.detail.value"
                         placeholder="请输入新密码"/>
        </uni-forms-item>
        <uni-forms-item id="field-confirmPassword" required name="confirmPassword" label="确认密码">
          <template #label>
            <field-label label="确认密码" required form/>
          </template>
          <uni-easyinput type="password" v-model="user.confirmPassword"
                         @blur="user.confirmPassword = $event.detail.value"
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
import {locateField, protectEditor} from '@/utils/common'
import PageFeedback from '@/components/PageFeedback.vue'
import {updateUserPwd} from "@/api/system/user"
import {nextTick, reactive, ref} from "vue"
import {onReady} from "@dcloudio/uni-app"
import {passwordLength} from '@/utils/constant'

import tab from '@/plugins/tab'
import modal from '@/plugins/modal'

const form = ref<{ validate(): Promise<unknown>; setRules(rules: object): void }>()
const submitting = ref(false)
const user = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})
const guard = protectEditor(() => JSON.stringify([user.oldPassword || '', user.newPassword || '', user.confirmPassword || '']), () => submitting.value)
guard.begin()
const rules = ref({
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
      validateFunction: (_rule: unknown, value: string) => user.newPassword === value,
      errorMessage: '两次输入的密码不一致'
    }]
  }
})

onReady(() => {
  form.value!.setRules(rules.value)
})

async function submit() {
  if (submitting.value) return
  submitting.value = true
  try {
    await nextTick()
    await form.value!.validate()
    await updateUserPwd(user.oldPassword, user.newPassword)
    guard.finish()
    modal.msgSuccess('修改成功')
    tab.navigateBack()
  } catch (error) {
    if (Array.isArray(error)) await locateField(error[0]?.key)
    else if (!(error as {
      notified?: boolean
    })?.notified) modal.msgError(error instanceof Error ? error.message : '修改失败')
  } finally {
    submitting.value = false
  }
}
</script>
