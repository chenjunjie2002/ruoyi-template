<template>
  <view class="normal-login-container">
    <view class="logo-content align-center justify-center flex">
      <image style="width: 100rpx;height: 100rpx;" :src="globalConfig.appInfo.logo" mode="widthFix">
      </image>
      <text class="title">若依移动端登录</text>
    </view>
    <view class="login-form-content">
      <view class="input-item flex align-center">
        <text class="required">*</text>
        <view class="iconfont icon-user icon"></view>
        <input v-model="loginForm.username" class="input" type="text" placeholder="请输入账号" maxlength="30" />
      </view>
      <view class="input-item flex align-center">
        <text class="required">*</text>
        <view class="iconfont icon-password icon"></view>
        <input v-model="loginForm.password" :password="true" @confirm="handleLogin" class="input" placeholder="请输入密码" maxlength="20" />
      </view>
      <view class="input-item flex align-center" v-if="captchaEnabled">
        <text class="required">*</text>
        <view class="iconfont icon-code icon"></view>
        <input v-model="loginForm.code" type="text" class="input" placeholder="请输入验证码" maxlength="4" />
        <view class="login-code"> 
          <image :src="codeUrl" @click="getCode" class="login-code-img"></image>
        </view>
      </view>
      <view class="action-btn">
        <button @click="handleLogin" :loading="submitting" :disabled="submitting" class="login-btn cu-btn block bg-blue lg round">登录</button>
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
</template>

<script setup>
  import { ref, getCurrentInstance } from "vue"
  import { onLoad } from  "@dcloudio/uni-app"
  import { getToken } from '@/utils/auth'
  import { getCodeImg } from '@/api/login'
  import { useConfigStore, useUserStore } from '@/store'

  const { proxy } = getCurrentInstance()
  const globalConfig = useConfigStore().config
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

  async function handleLogin() {
    if (submitting.value) return
    if (!loginForm.value.username.trim()) return proxy.$modal.msgError('请输入账号')
    if (!loginForm.value.password) return proxy.$modal.msgError('请输入密码')
    if (captchaEnabled.value && !loginForm.value.uuid) return getCode()
    if (captchaEnabled.value && !loginForm.value.code) return proxy.$modal.msgError('请输入验证码')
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

<style lang="scss" scoped>
  page {
    background-color: #ffffff;
  }

  .normal-login-container {
    width: 100%;

    .logo-content {
      width: 100%;
      font-size: 21px;
      text-align: center;
      padding-top: min(12vh, 110px);

      image {
        border-radius: 4px;
      }

      .title {
        margin-left: 10px;
      }
    }

    .login-form-content {
      text-align: center;
      margin: 20px auto;
      margin-top: min(7vh, 68px);
      width: min(90%, 420px);

      .required {
        color: #ce2542;
        margin-left: 12px;
        font-weight: 700;
      }

      .input-item {
        margin: 20px auto;
        background-color: #f5f6f7;
        height: 45px;
        border-radius: 20px;

        .icon {
          font-size: 38rpx;
          margin-left: 10px;
          color: #999;
        }

        .input {
          flex: 1;
          min-width: 0;
          font-size: 14px;
          line-height: 20px;
          text-align: left;
          padding-left: 15px;
        }

      }

      .login-btn {
        margin-top: 40px;
        height: 45px;
      }
      
      .reg {
        margin-top: 15px;
      }
      
      .xieyi {
        color: #333;
        margin-top: 20px;
      }
      
      .login-code {
        height: 38px;
        display: flex;
      
        .login-code-img {
          height: 38px;
          margin-left: 10px;
          width: min(27vw, 105px);
        }
      }
    }
  }
</style>
