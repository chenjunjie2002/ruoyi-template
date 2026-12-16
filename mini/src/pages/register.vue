<template>
  <view class="normal-login-container">
    <view class="logo-content align-center justify-center flex">
      <image style="width: 100rpx;height: 100rpx;" :src="globalConfig.appInfo.logo" mode="widthFix">
      </image>
      <text class="title">若依移动端注册</text>
    </view>
    <view class="login-form-content">
      <view class="input-item flex align-center">
        <text class="required">*</text>
        <view class="iconfont icon-user icon"></view>
        <input v-model="registerForm.username" class="input" type="text" placeholder="请输入账号" maxlength="30" />
      </view>
      <view class="input-item flex align-center">
        <text class="required">*</text>
        <view class="iconfont icon-password icon"></view>
        <input v-model="registerForm.password" :password="true" class="input" placeholder="请输入密码" maxlength="20" />
      </view>
      <view class="input-item flex align-center">
        <text class="required">*</text>
        <view class="iconfont icon-password icon"></view>
        <input v-model="registerForm.confirmPassword" :password="true" class="input" placeholder="请输入重复密码" maxlength="20" />
      </view>
      <view class="input-item flex align-center" v-if="captchaEnabled">
        <text class="required">*</text>
        <view class="iconfont icon-code icon"></view>
        <input v-model="registerForm.code" type="text" class="input" placeholder="请输入验证码" maxlength="4" />
        <view class="login-code"> 
          <image :src="codeUrl" @click="getCode" class="login-code-img"></image>
        </view>
      </view>
      <view class="action-btn">
        <button @click="handleRegister" :loading="submitting" :disabled="submitting" class="register-btn cu-btn block bg-blue lg round">注册</button>
      </view>
    </view>
    <view class="xieyi text-center">
      <text @click="handleUserLogin" class="text-blue">使用已有账号登录</text>
    </view>
  </view>
</template>

<script setup>
  import { getCodeImg, register } from '@/api/login'
  import { ref, getCurrentInstance } from "vue"
  import { useConfigStore } from '@/store'

  const { proxy } = getCurrentInstance()
  const globalConfig = useConfigStore().config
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
    const { username, password, confirmPassword, code, uuid } = registerForm.value
    if (!username.trim()) return proxy.$modal.msgError('请输入您的账号')
    if (!password) return proxy.$modal.msgError('请输入您的密码')
    if (!confirmPassword) return proxy.$modal.msgError('请再次输入您的密码')
    if (password !== confirmPassword) return proxy.$modal.msgError('两次输入的密码不一致')
    if (captchaEnabled.value && !uuid) return getCode()
    if (captchaEnabled.value && !code) return proxy.$modal.msgError('请输入验证码')
    submitting.value = true
    try {
      await register({ username: username.trim(), password, code, uuid })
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

      .register-btn {
        margin-top: 40px;
        height: 45px;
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
