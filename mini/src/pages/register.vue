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
        <text class="title">若依移动端注册</text>
        <button class="appearance-button" aria-label="主题模式" @click="$appearance.toggleTheme()">
          <uni-icons type="color" size="22" color="var(--mac-violet)"/>
        </button>
      </view>
      <view class="login-form-content">
        <view class="input-item flex align-center" :class="{'is-focused': focusedField === 'username'}">
          <text class="required">*</text>
          <view class="iconfont icon-user icon"></view>
          <input v-model="registerForm.username" @focus="focusedField = 'username'" @blur="focusedField = ''"
                 class="input" type="text" placeholder="请输入账号" maxlength="30"/>
        </view>
        <view class="input-item flex align-center" :class="{'is-focused': focusedField === 'password'}">
          <text class="required">*</text>
          <view class="iconfont icon-password icon"></view>
          <input v-model="registerForm.password" @focus="focusedField = 'password'" @blur="focusedField = ''"
                 :password="true" class="input" placeholder="请输入密码" maxlength="20"/>
        </view>
        <view class="input-item flex align-center" :class="{'is-focused': focusedField === 'confirmPassword'}">
          <text class="required">*</text>
          <view class="iconfont icon-password icon"></view>
          <input v-model="registerForm.confirmPassword" @focus="focusedField = 'confirmPassword'" @blur="focusedField = ''"
                 :password="true" class="input" placeholder="请输入重复密码"
                 maxlength="20"/>
        </view>
        <view class="input-item flex align-center" :class="{'is-focused': focusedField === 'code'}" v-if="captchaEnabled">
          <text class="required">*</text>
          <view class="iconfont icon-code icon"></view>
          <input v-model="registerForm.code" @focus="focusedField = 'code'" @blur="focusedField = ''"
                 type="text" class="input" placeholder="请输入验证码" maxlength="4"/>
          <view class="login-code">
            <image :src="codeUrl" @click="getCode" class="login-code-img"></image>
          </view>
        </view>
        <view class="action-btn">
          <button @click="handleRegister" :loading="submitting" :disabled="submitting"
                  class="register-btn cu-btn block bg-blue lg round">注册
          </button>
        </view>
      </view>
      <view class="xieyi text-center">
        <text @click="handleUserLogin" class="text-blue">使用已有账号登录</text>
      </view>
    </view>
  </view>
</template>

<script setup>
import {getCodeImg, register} from '@/api/login'
import {getCurrentInstance, ref} from "vue"
import {useConfigStore} from '@/store'

const {proxy} = getCurrentInstance()
const globalConfig = useConfigStore().config
const focusedField = ref("")
const codeUrl = ref("")
// 验证码开关
const captchaEnabled = ref(true)
const registerForm = ref({
  username: "",
  password: "",
  confirmPassword: "",
  code: "",
  uuid: ""
})

// 用户登录
function handleUserLogin() {
  proxy.$tab.redirectTo('/pages/login')
}

const submitting = ref(false)

async function getCode() {
  try {
    const result = await getCodeImg()
    captchaEnabled.value = result.captchaEnabled !== false
    if (!captchaEnabled.value) return
    codeUrl.value = 'data:image/gif;base64,' + result.img
    registerForm.value.code = ''
    registerForm.value.uuid = result.uuid
  } catch {
    codeUrl.value = ''
  }
}

async function handleRegister() {
  if (submitting.value) return
  const {username, password, confirmPassword, code, uuid} = registerForm.value
  if (!username.trim()) return proxy.$modal.msgError('请输入您的账号')
  if (!password) return proxy.$modal.msgError('请输入您的密码')
  if (!confirmPassword) return proxy.$modal.msgError('请再次输入您的密码')
  if (password !== confirmPassword) return proxy.$modal.msgError('两次输入的密码不一致')
  if (captchaEnabled.value && !uuid) return getCode()
  if (captchaEnabled.value && !code) return proxy.$modal.msgError('请输入验证码')
  submitting.value = true
  try {
    await register({username: username.trim(), password, code, uuid})
    uni.showModal({
      title: '系统提示',
      content: '恭喜你，您的账号 ' + username.trim() + ' 注册成功！',
      success: res => {
        if (res.confirm) handleUserLogin()
      }
    })
  } catch {
    if (captchaEnabled.value) await getCode()
  } finally {
    submitting.value = false
  }
}

getCode()
</script>
