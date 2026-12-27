<template>
  <!-- #ifdef MP-WEIXIN -->
  <page-meta :page-style="$appearance.pageStyle" :background-color="$appearance.navigationColor">
    <navigation-bar :background-color="$appearance.navigationColor" :front-color="$appearance.dark ? '#ffffff' : '#000000'"/>
  </page-meta>
  <!-- #endif -->
  <mobile-navigation title="若依移动端登录" auth :logo="globalConfig.appInfo.logo">
    <view class="auth-page">
      <liquid-metal/>
      <view class="normal-login-container">
        <text v-if="environment" class="environment-label">{{ environment }}</text>
        <view class="login-form-content" :inert="submitting || undefined">
          <view id="field-username" class="input-item" :class="{'is-focused': focusedField === 'username'}">
            <text class="required">*</text>
            <image class="icon" :src="colorIcon('user')" mode="aspectFit" aria-hidden="true"/>
            <input v-model="loginForm.username" :disabled="submitting" @focus="focusedField = 'username'" @blur="finishInput('username', $event)"
                   class="input" type="text" placeholder="请输入账号" maxlength="30"/>
          </view>
          <view id="field-password" class="input-item" :class="{'is-focused': focusedField === 'password'}">
            <text class="required">*</text>
            <image class="icon" :src="colorIcon('password')" mode="aspectFit" aria-hidden="true"/>
            <input v-model="loginForm.password" :disabled="submitting" @focus="focusedField = 'password'" @blur="finishInput('password', $event)"
                   :password="true" @confirm="confirmLogin($event)" class="input"
                   placeholder="请输入密码" maxlength="20"/>
          </view>
          <view id="field-code" class="input-item" :class="{'is-focused': focusedField === 'code'}" v-if="captchaEnabled">
            <text class="required">*</text>
            <image class="icon" :src="colorIcon('validCode')" mode="aspectFit" aria-hidden="true"/>
            <input v-model="loginForm.code" @focus="focusedField = 'code'" @blur="focusedField = ''"
                   type="text" class="input" placeholder="请输入验证码" maxlength="4"/>
            <view class="login-code">
              <image :src="codeUrl" @click="getCode" class="login-code-img"></image>
            </view>
          </view>
          <view class="action-btn">
            <button @click="handleLogin" :loading="submitting" :disabled="submitting"
                    class="login-btn">登录
            </button>
          </view>
          <view class="reg text-center" v-if="register">
            <text class="text-grey1">没有账号？</text>
            <text @click="handleUserRegister" class="auth-link">立即注册</text>
          </view>
          <view class="xieyi text-center">
            <text class="text-grey1">登录即代表同意</text>
            <text @click="handleUserAgrement" class="auth-link">《用户协议》</text>
            <text @click="handlePrivacy" class="auth-link">《隐私协议》</text>
          </view>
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
import PageFeedback from '@/components/PageFeedback.vue'
import {environment, locateField} from '@/utils/common'
import {ref, type Ref} from "vue"
import {onLoad} from "@dcloudio/uni-app"
import {getToken} from '@/utils/auth'
import type {AppConfig} from '@/config'
import {type Credentials, type Captcha, getCodeImg} from '@/api/login'
import {useConfigStore, useUserStore} from '@/store'

import tab from '@/plugins/tab'
import modal from '@/plugins/modal'
const globalConfig: AppConfig = useConfigStore().config
const focusedField: Ref<string> = ref<string>("")
const codeUrl: Ref<string> = ref<string>("")
// 验证码开关
const captchaEnabled: Ref<boolean> = ref<boolean>(true)
// 用户注册开关
const register: Ref<boolean> = ref<boolean>(false)
const loginForm: Ref<Credentials> = ref<Credentials>({
  username: "",
  password: "",
  code: "",
  uuid: ""
})

// 用户注册
function handleUserRegister(): void {
  tab.redirectTo('/pages/register')
}

// 隐私协议
function handlePrivacy(): void {
  const site: { title: string; url: string } = globalConfig.appInfo.agreements[0]
  tab.navigateTo(`/pages/common/webview/index?title=${site.title}&url=${site.url}`)
}

// 用户协议
function handleUserAgrement(): void {
  const site: { title: string; url: string } = globalConfig.appInfo.agreements[1]
  tab.navigateTo(`/pages/common/webview/index?title=${site.title}&url=${site.url}`)
}

const submitting: Ref<boolean> = ref<boolean>(false)

// H5 的输入事件会节流。失焦和回车携带的是输入框内最新的值。
function finishInput(key: 'username' | 'password', event: {detail: unknown}): void {
  focusedField.value = ''
  const detail: {value: string} = event.detail as {value: string}
  loginForm.value[key] = detail.value
}

function confirmLogin(event: {detail: {value: string}}): Promise<void> {
  finishInput('password', event)
  return handleLogin()
}

let pendingCode: Promise<void> | undefined

function getCode(): Promise<void> {
  return pendingCode ??= loadCode().finally((): void => { pendingCode = undefined })
}

async function loadCode(): Promise<void> {
  try {
    const {data}: R<Captcha> = await getCodeImg()
    captchaEnabled.value = data.captchaEnabled
    if (!captchaEnabled.value) return
    codeUrl.value = 'data:image/gif;base64,' + data.img
    loginForm.value.code = ''
    loginForm.value.uuid = data.uuid
  } catch {
    codeUrl.value = ''
  }
}

function invalid(key: string, message: string): void {
  locateField(key)
  modal.msgWarning(message)
}

async function handleLogin(): Promise<void> {
  if (submitting.value) return
  if (!loginForm.value.username.trim()) return invalid('username', '请输入账号')
  if (!loginForm.value.password) return invalid('password', '请输入密码')
  submitting.value = true
  try {
    if (captchaEnabled.value && !loginForm.value.uuid) await getCode()
    if (captchaEnabled.value && !loginForm.value.uuid) return
    if (captchaEnabled.value && !loginForm.value.code) return invalid('code', '请输入验证码')
    await useUserStore().login(loginForm.value)
    tab.reLaunch('/pages/index')
  } catch {
    if (captchaEnabled.value) await getCode()
  } finally {
    submitting.value = false
  }
}

onLoad((): Promise<unknown> | undefined => {
  if (getToken()) return tab.reLaunch('/pages/index')
  getCode()
})
</script>
