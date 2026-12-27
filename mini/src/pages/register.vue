<template>
  <!-- #ifdef MP-WEIXIN -->
  <page-meta :page-style="$appearance.pageStyle" :background-color="$appearance.navigationColor">
    <navigation-bar :background-color="$appearance.navigationColor" :front-color="$appearance.dark ? '#ffffff' : '#000000'"/>
  </page-meta>
  <!-- #endif -->
  <mobile-navigation title="若依移动端注册" back auth :logo="globalConfig.appInfo.logo">
    <view class="auth-page">
      <liquid-metal/>
      <view class="normal-login-container">
        <text v-if="environment" class="environment-label">{{ environment }}</text>
        <view class="login-form-content">
          <view id="field-username" class="input-item" :class="{'is-focused': focusedField === 'username'}">
            <text class="required">*</text>
            <image class="icon" :src="colorIcon('user')" mode="aspectFit" aria-hidden="true"/>
            <input v-model="registerForm.username" @focus="focusedField = 'username'" @blur="focusedField = ''"
                   class="input" type="text" placeholder="请输入账号" maxlength="30"/>
          </view>
          <view id="field-password" class="input-item" :class="{'is-focused': focusedField === 'password'}">
            <text class="required">*</text>
            <image class="icon" :src="colorIcon('password')" mode="aspectFit" aria-hidden="true"/>
            <input v-model="registerForm.password" @focus="focusedField = 'password'" @blur="focusedField = ''"
                   :password="true" class="input" placeholder="请输入密码" maxlength="20"/>
          </view>
          <view id="field-confirmPassword" class="input-item" :class="{'is-focused': focusedField === 'confirmPassword'}">
            <text class="required">*</text>
            <image class="icon" :src="colorIcon('password')" mode="aspectFit" aria-hidden="true"/>
            <input v-model="registerForm.confirmPassword" @focus="focusedField = 'confirmPassword'" @blur="focusedField = ''"
                   :password="true" class="input" placeholder="请输入重复密码"
                   maxlength="20"/>
          </view>
          <view id="field-code" class="input-item" :class="{'is-focused': focusedField === 'code'}" v-if="captchaEnabled">
            <text class="required">*</text>
            <image class="icon" :src="colorIcon('validCode')" mode="aspectFit" aria-hidden="true"/>
            <input v-model="registerForm.code" @focus="focusedField = 'code'" @blur="focusedField = ''"
                   type="text" class="input" placeholder="请输入验证码" maxlength="4"/>
            <view class="login-code">
              <image :src="codeUrl" @click="getCode" class="login-code-img"></image>
            </view>
          </view>
          <view class="action-btn">
            <button @click="handleRegister" :loading="submitting" :disabled="submitting"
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
import type {R} from '@/utils/request'
import {colorIcon} from '@shared/color-icons'
import LiquidMetal from '@/components/LiquidMetal.vue'
import MobileNavigation from '@/components/MobileNavigation.vue'
import {accountLength, passwordLength, passwordPattern} from '@shared/ui-fields'
import PageFeedback from '@/components/PageFeedback.vue'
import {environment, locateField} from '@/utils/common'
import type {AppConfig} from '@/config'
import {type Credentials, type Captcha, getCodeImg, register} from '@/api/login'
import {ref, type Ref} from "vue"
import {useConfigStore} from '@/store'

import tab from '@/plugins/tab'
import modal from '@/plugins/modal'
const globalConfig: AppConfig = useConfigStore().config
const focusedField: Ref<string> = ref<string>("")
const codeUrl: Ref<string> = ref<string>("")
// 验证码开关
const captchaEnabled: Ref<boolean> = ref<boolean>(true)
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

/**
 * 读取注册验证码开关并在启用时刷新图片和校验标识。
 *
 * @returns 注册验证码刷新任务
 */
async function getCode(): Promise<void> {
  try {
    const {data}: R<Captcha> = await getCodeImg()
    captchaEnabled.value = data.captchaEnabled
    if (!data.captchaEnabled) return
    codeUrl.value = 'data:image/gif;base64,' + data.img
    registerForm.value.code = ''
    registerForm.value.uuid = data.uuid
  } catch {
    codeUrl.value = ''
  }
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
  if (submitting.value) return
  const {username, password, confirmPassword, code, uuid}: typeof registerForm.value = registerForm.value
  if (!username.trim()) return invalid('username', '请输入您的账号')
  if (username.trim().length < accountLength.min || username.trim().length > accountLength.max) {
    return invalid('username', '用户账号长度必须介于 2 和 20 之间')
  }
  if (!password) return invalid('password', '请输入您的密码')
  if (password.length < passwordLength.min || password.length > passwordLength.max) {
    return invalid('password', '用户密码长度必须介于 6 和 20 之间')
  }
  if (!passwordPattern.test(password)) return invalid('password', '密码不能包含非法字符')
  if (!confirmPassword) return invalid('confirmPassword', '请再次输入您的密码')
  if (password !== confirmPassword) return invalid('confirmPassword', '两次输入的密码不一致')
  if (captchaEnabled.value && !uuid) return getCode()
  if (captchaEnabled.value && !code) return invalid('code', '请输入验证码')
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
