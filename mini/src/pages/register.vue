<template>
  <!-- #ifdef MP-WEIXIN -->
  <page-meta :page-style="$appearance.pageStyle" :background-color="$appearance.navigationColor">
    <navigation-bar :background-color="$appearance.navigationColor" :front-color="$appearance.dark ? '#ffffff' : '#000000'"/>
  </page-meta>
  <!-- #endif -->
  <mobile-navigation :title="globalConfig.appInfo.name + '注册'" back auth :logo="globalConfig.appInfo.logo">
    <view class="auth-page">
      <liquid-metal/>
      <view class="normal-login-container">
        <text v-if="environment" class="environment-label">{{ environment }}</text>
        <view class="login-form-content" :inert="submitting || undefined">
          <view id="field-username" class="input-item" :class="{'is-focused': focusedField === 'username'}">
            <text class="required">*</text>
            <image class="icon" :src="colorIcon('user')" mode="aspectFit" aria-hidden="true"/>
            <input v-model="registerForm.username" :disabled="submitting" @focus="focusedField = 'username'" @blur="finishInput('username', $event)"
                   class="input" type="text" placeholder="请输入账号" maxlength="30"/>
          </view>
          <view id="field-password" class="input-item" :class="{'is-focused': focusedField === 'password'}">
            <text class="required">*</text>
            <image class="icon" :src="colorIcon('password')" mode="aspectFit" aria-hidden="true"/>
            <input v-model="registerForm.password" :disabled="submitting" @focus="focusedField = 'password'" @blur="finishInput('password', $event)"
                   :password="true" class="input" placeholder="请输入密码" maxlength="20"/>
          </view>
          <view id="field-confirmPassword" class="input-item" :class="{'is-focused': focusedField === 'confirmPassword'}">
            <text class="required">*</text>
            <image class="icon" :src="colorIcon('password')" mode="aspectFit" aria-hidden="true"/>
            <input v-model="registerForm.confirmPassword" :disabled="submitting" @focus="focusedField = 'confirmPassword'" @blur="finishInput('confirmPassword', $event)"
                   :password="true" class="input" placeholder="请输入重复密码"
                   maxlength="20"/>
          </view>
          <view id="field-code" class="input-item" :class="{'is-focused': focusedField === 'code'}" v-if="captchaEnabled">
            <text class="required">*</text>
            <image class="icon" :src="colorIcon('validCode')" mode="aspectFit" aria-hidden="true"/>
            <input v-model="registerForm.code" :disabled="submitting || codeLoading" @focus="focusedField = 'code'" @blur="finishInput('code', $event)"
                   type="text" class="input" placeholder="请输入验证码" maxlength="4"/>
            <button class="login-code" :disabled="submitting || codeLoading" aria-label="刷新验证码" @click="getCode">
              <image :src="codeUrl" class="login-code-img" aria-hidden="true"/>
            </button>
          </view>
          <view class="action-btn">
            <button v-if="codeFailed" @click="getCode">重新加载验证码配置</button>
            <button v-else @click="handleRegister" :loading="submitting || codeLoading" :disabled="submitting || codeLoading"
                    class="register-btn">注册
            </button>
          </view>
        </view>
        <view class="xieyi text-center">
          <text @click="handleUserLogin" class="auth-link">使用已有账号登录</text>
        </view>
      </view>
    </view>
    <page-feedback/>
  </mobile-navigation>
</template>

<script setup lang="ts">
import {useCaptcha} from '@/utils/captcha'
import {colorIcon} from '@shared/color-icons'
import LiquidMetal from '@/components/LiquidMetal.vue'
import MobileNavigation from '@/components/MobileNavigation.vue'
import {
  captchaRequired, confirmationRequired, fieldError, passwordMismatch, registerAccountRules,
  registerPasswordRules, samePassword
} from '@shared/utils/form'
import PageFeedback from '@/components/PageFeedback.vue'
import {environment, locateField} from '@/utils/common'
import type {AppConfig} from '@/config'
import {type Credentials, register} from '@/api/login'
import {ref, type Ref} from "vue"
import {useConfigStore} from '@/store'

import tab from '@/plugins/tab'
import modal from '@/plugins/modal'
const globalConfig: AppConfig = useConfigStore().config
const focusedField: Ref<string> = ref<string>("")
const registerForm: Ref<Credentials & {confirmPassword: string}> = ref<Credentials & {confirmPassword: string}>({
  username: "",
  password: "",
  confirmPassword: "",
  code: "",
  uuid: ""
})

// 用户登录
/** 从注册页回到登录页。 */
function handleUserLogin(): void {
  tab.redirectTo('/pages/login')
}

const submitting: Ref<boolean> = ref<boolean>(false)

const {captchaEnabled, codeUrl, codeLoading, codeFailed, getCode}: ReturnType<typeof useCaptcha> = useCaptcha(registerForm)

/**
 * 失焦时使用原生最终输入值，避免提交节流前的旧文本。
 *
 * @param key - 账号、密码、确认密码或验证码字段
 * @param event - 原生失焦事件
 */
function finishInput(key: keyof typeof registerForm.value, event: {detail: unknown}): void {
  focusedField.value = ''
  const detail: unknown = event.detail
  if (detail && typeof detail === 'object' && 'value' in detail && typeof detail.value === 'string') registerForm.value[key] = detail.value
}

/**
 * 定位校验失败的输入框并提示原因。
 *
 * @param key - 需要定位的字段
 * @param message - 校验提示
 */
function invalid(key: string, message: string): void {
  locateField(key)
  modal.msgWarning(message)
}

/**
 * 检查账号、确认密码和验证码后发起注册。
 *
 * @returns 账号注册及成功后导航任务
 */
async function handleRegister(): Promise<void> {
  if (submitting.value || codeLoading.value || codeFailed.value) return
  const {username, password, confirmPassword, code, uuid}: typeof registerForm.value = registerForm.value
  const accountError: string = fieldError(username.trim(), registerAccountRules)
  if (accountError) return invalid('username', accountError)
  const passwordError: string = fieldError(password, registerPasswordRules)
  if (passwordError) return invalid('password', passwordError)
  if (!confirmPassword) return invalid('confirmPassword', confirmationRequired.message)
  if (!samePassword(password, confirmPassword)) return invalid('confirmPassword', passwordMismatch)
  if (captchaEnabled.value && !uuid) return getCode()
  if (captchaEnabled.value && !code.trim()) return invalid('code', captchaRequired.message)
  submitting.value = true
  try {
    await register({username: username.trim(), password, code, uuid})
    if (await modal.confirm('恭喜你，您的账号 ' + username.trim() + ' 注册成功！')) handleUserLogin()
  } catch {
    if (captchaEnabled.value) await getCode()
  } finally {
    submitting.value = false
  }
}

getCode()
</script>
