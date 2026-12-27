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
import {captchaRequired, passwordPrompt} from '@shared/utils/form'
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
/** 从登录页跳转到注册页。 */
function handleUserRegister(): void {
  tab.redirectTo('/pages/register')
}

// 隐私协议
/** 在应用内网页中打开隐私政策。 */
function handlePrivacy(): void {
  const site: { title: string; url: string } = globalConfig.appInfo.agreements[0]
  tab.navigateTo(`/pages/common/webview/index?title=${site.title}&url=${site.url}`)
}

// 用户协议
/** 在应用内网页中打开用户协议。 */
function handleUserAgrement(): void {
  const site: { title: string; url: string } = globalConfig.appInfo.agreements[1]
  tab.navigateTo(`/pages/common/webview/index?title=${site.title}&url=${site.url}`)
}

const submitting: Ref<boolean> = ref<boolean>(false)

// H5 的输入事件会节流。失焦和回车携带的是输入框内最新的值。
/**
 * 从原生事件取回最终文本，避免提交时读取旧的登录字段。
 *
 * @param key - 登录字段名
 * @param event - 包含输入框最终值的事件
 */
function finishInput(key: 'username' | 'password', event: {detail: unknown}): void {
  focusedField.value = ''
  const detail: {value: string} = event.detail as {value: string}
  loginForm.value[key] = detail.value
}

/**
 * 同步密码框最终输入后提交登录。
 *
 * @param event - 密码框的键盘确认事件
 * @returns 本次登录任务
 */
function confirmLogin(event: {detail: {value: string}}): Promise<void> {
  finishInput('password', event)
  return handleLogin()
}

let pendingCode: Promise<void> | undefined

/**
 * 复用尚未完成的验证码请求，结束后释放引用。
 *
 * @returns 正在执行或刚启动的验证码请求
 */
function getCode(): Promise<void> {
  return pendingCode ??= loadCode().finally((): void => { pendingCode = undefined })
}

/**
 * 获取验证码开关并在启用时更新图片和校验标识。
 *
 * @returns 登录验证码刷新任务
 */
async function loadCode(): Promise<void> {
  try {
    const {data}: R<Captcha> = await getCodeImg()
    captchaEnabled.value = data.captchaEnabled
    if (!data.captchaEnabled) return
    codeUrl.value = 'data:image/gif;base64,' + data.img
    loginForm.value.code = ''
    loginForm.value.uuid = data.uuid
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
 * 校验账号、密码和验证码，登录后加载当前用户信息并跳转。
 *
 * @returns 登录认证和页面跳转任务
 */
async function handleLogin(): Promise<void> {
  if (submitting.value) return
  if (!loginForm.value.username.trim()) return invalid('username', '请输入账号')
  if (!loginForm.value.password) return invalid('password', passwordPrompt)
  submitting.value = true
  try {
    if (captchaEnabled.value && !loginForm.value.uuid) await getCode()
    if (captchaEnabled.value && !loginForm.value.uuid) return
    if (captchaEnabled.value && !loginForm.value.code) return invalid('code', captchaRequired.message)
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
