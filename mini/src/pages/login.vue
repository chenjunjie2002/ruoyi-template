<template>
  <!-- #ifdef MP-WEIXIN -->
  <page-meta :page-style="$appearance.pageStyle" :background-color="$appearance.navigationColor">
    <navigation-bar :background-color="$appearance.navigationColor" :front-color="$appearance.dark ? '#ffffff' : '#000000'"/>
  </page-meta>
  <!-- #endif -->
  <view class="auth-page">
    <view class="normal-login-container">
      <view class="logo-content align-center justify-center flex">
        <image class="auth-logo" :src="globalConfig.appInfo.logo" mode="widthFix">
        </image>
        <text class="title">若依移动端登录</text>
        <button class="appearance-button" aria-label="主题模式" @click="$appearance.toggleTheme()">
          <uni-icons type="color" size="22" color="var(--mac-violet)"/>
        </button>
      </view>
      <text v-if="environment" class="environment-label">{{ environment }}</text>
      <view class="login-form-content">
        <view id="field-username" class="input-item flex align-center" :class="{'is-focused': focusedField === 'username'}">
          <text class="required">*</text>
          <view class="iconfont icon-user icon"></view>
          <input v-model="loginForm.username" @focus="focusedField = 'username'" @blur="focusedField = ''"
                 class="input" type="text" placeholder="请输入账号" maxlength="30"/>
        </view>
        <view id="field-password" class="input-item flex align-center" :class="{'is-focused': focusedField === 'password'}">
          <text class="required">*</text>
          <view class="iconfont icon-password icon"></view>
          <input v-model="loginForm.password" @focus="focusedField = 'password'" @blur="focusedField = ''"
                 :password="true" @confirm="handleLogin" class="input"
                 placeholder="请输入密码" maxlength="20"/>
        </view>
        <view id="field-code" class="input-item flex align-center" :class="{'is-focused': focusedField === 'code'}" v-if="captchaEnabled">
          <text class="required">*</text>
          <view class="iconfont icon-code icon"></view>
          <input v-model="loginForm.code" @focus="focusedField = 'code'" @blur="focusedField = ''"
                 type="text" class="input" placeholder="请输入验证码" maxlength="4"/>
          <view class="login-code">
            <image :src="codeUrl" @click="getCode" class="login-code-img"></image>
          </view>
        </view>
        <view class="action-btn">
          <button @click="handleLogin" :loading="submitting" :disabled="submitting"
                  class="login-btn cu-btn block bg-blue lg round">登录
          </button>
        </view>
        <view class="reg text-center" v-if="register">
          <text class="text-grey1">没有账号？</text>
          <text @click="handleUserRegister" class="text-blue">立即注册</text>
        </view>
        <view class="xieyi text-center">
          <text class="text-grey1">登录即代表同意</text>
          <text @click="handleUserAgrement" class="text-blue">《用户协议》</text>
          <text @click="handlePrivacy" class="text-blue">《隐私协议》</text>
        </view>
      </view>

    </view>
  </view>
  <page-feedback/>
</template>

<script setup>
import PageFeedback from '@/components/PageFeedback.vue'
import {environment, locateField} from '@/utils/common'
import {getCurrentInstance, ref} from "vue"
import {onLoad} from "@dcloudio/uni-app"
import {getToken} from '@/utils/auth'
import {getCodeImg} from '@/api/login'
import {useConfigStore, useUserStore} from '@/store'

const {proxy} = getCurrentInstance()
const globalConfig = useConfigStore().config
const focusedField = ref("")
const codeUrl = ref("")
// 验证码开关
const captchaEnabled = ref(true)
// 用户注册开关
const register = ref(false)
const loginForm = ref({
  username: "",
  password: "",
  code: "",
  uuid: ""
})

// 用户注册
function handleUserRegister() {
  proxy.$tab.redirectTo('/pages/register')
}

// 隐私协议
function handlePrivacy() {
  const site = globalConfig.appInfo.agreements[0]
  proxy.$tab.navigateTo(`/pages/common/webview/index?title=${site.title}&url=${site.url}`)
}

// 用户协议
function handleUserAgrement() {
  const site = globalConfig.appInfo.agreements[1]
  proxy.$tab.navigateTo(`/pages/common/webview/index?title=${site.title}&url=${site.url}`)
}

const submitting = ref(false)

async function getCode() {
  try {
    const result = await getCodeImg()
    captchaEnabled.value = result.captchaEnabled !== false
    if (!captchaEnabled.value) return
    codeUrl.value = 'data:image/gif;base64,' + result.img
    loginForm.value.code = ''
    loginForm.value.uuid = result.uuid
  } catch {
    codeUrl.value = ''
  }
}

function invalid(key, message) {
  locateField(key)
  proxy.$modal.msgWarning(message)
}

async function handleLogin() {
  if (submitting.value) return
  if (!loginForm.value.username.trim()) return invalid('username', '请输入账号')
  if (!loginForm.value.password) return invalid('password', '请输入密码')
  if (captchaEnabled.value && !loginForm.value.uuid) return getCode()
  if (captchaEnabled.value && !loginForm.value.code) return invalid('code', '请输入验证码')
  submitting.value = true
  try {
    await useUserStore().login(loginForm.value)
    proxy.$tab.reLaunch('/pages/index')
  } catch {
    if (captchaEnabled.value) await getCode()
  } finally {
    submitting.value = false
  }
}

onLoad(() => {
  if (getToken()) return proxy.$tab.reLaunch('/pages/index')
  getCode()
})
</script>
