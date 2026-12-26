<template>
  <div class="auth-page">
    <liquid-metal/>
    <div class="auth-content">
      <el-form ref="registerRef" :model="registerForm" :rules="registerRules" label-position="top" class="auth-form"
               @keydown.enter="onEnter" @submit.prevent>
        <header class="auth-header">
          <h1 class="auth-title"><img :src="logo" alt=""/>{{ title }}</h1>
          <button class="auth-theme" type="button" aria-label="主题模式" :aria-pressed="settings.isDark"
                  @click="settings.toggleTheme()">
            <svg-icon :icon-class="settings.isDark ? 'sunny' : 'moon'"/>
          </button>
        </header>
        <el-form-item label="账号" prop="username">
          <el-input
              v-model="registerForm.username"
              type="text"
              size="large"
              auto-complete="off"
              placeholder="账号"
          >
            <template #prefix>
              <svg-icon icon-class="user" class="input-icon"/>
            </template>
          </el-input>
        </el-form-item>
        <el-form-item label="密码" prop="password" :rules="registerPwdValidator">
          <el-input
              v-model="registerForm.password"
              type="password"
              size="large"
              auto-complete="off"
              placeholder="密码"
          >
            <template #prefix>
              <svg-icon icon-class="password" class="input-icon"/>
            </template>
          </el-input>
        </el-form-item>
        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input
              v-model="registerForm.confirmPassword"
              type="password"
              size="large"
              auto-complete="off"
              placeholder="确认密码"
          >
            <template #prefix>
              <svg-icon icon-class="password" class="input-icon"/>
            </template>
          </el-input>
        </el-form-item>
        <el-form-item v-if="captchaEnabled" label="验证码" prop="code" class="auth-captcha-field">
          <el-input
              size="large"
              v-model="registerForm.code"
              auto-complete="off"
              placeholder="验证码"
              class="auth-captcha-input"
          >
            <template #prefix>
              <svg-icon icon-class="validCode" class="input-icon"/>
            </template>
          </el-input>
          <div class="auth-captcha">
            <button type="button" aria-label="验证码" @click="getCode">
              <img :src="codeUrl" alt="" class="auth-captcha-image"/>
            </button>
          </div>
        </el-form-item>
        <el-form-item style="width:100%;">
          <async-button kind="confirm" :loading="loading" size="large" style="width:100%;"
                        @click.prevent="handleRegister">
            <span v-if="!loading">注 册</span>
            <span v-else>注 册 中...</span>
          </async-button>
          <div style="float: right;">
            <router-link class="link-type" :to="'/login'">使用已有账户登录</router-link>
          </div>
        </el-form-item>
      </el-form>
      <!--  底部  -->
      <div class="auth-footer">
        <span>{{ footerContent }}</span>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import type {FormInstance} from 'element-plus'
import {ElMessageBox} from "element-plus"
import LiquidMetal from '@/components/LiquidMetal.vue'
import {submitOnEnter, validForm} from '@/plugins/modal'
import logo from '@/assets/logo/logo.png'
import {accountLength} from '@shared/ui-fields'
import {getCodeImg, register} from "@/api/login"
import useSettingsStore from '@/store/modules/settings'
import defaultSettings from '@/settings'
import {usePasswordRule} from "@/utils/passwordRule"
import type {RegisterForm} from '@/types/api/login'

const settings = useSettingsStore()
const title = import.meta.env.VITE_APP_TITLE
const footerContent = defaultSettings.footerContent
const router = useRouter()
const registerRef = useTemplateRef<FormInstance>('registerRef')
const {registerPwdValidator} = usePasswordRule()

const registerForm = ref<RegisterForm>({
  username: "",
  password: "",
  confirmPassword: "",
  code: "",
  uuid: ""
})

const equalToPassword = (rule: any, value: string, callback: (error?: Error) => void): void => {
  if (registerForm.value.password !== value) {
    callback(new Error("两次输入的密码不一致"))
  } else {
    callback()
  }
}

const registerRules = {
  username: [
    {required: true, trigger: "blur", message: "请输入您的账号"},
    {...accountLength, message: "用户账号长度必须介于 2 和 20 之间", trigger: "blur"}
  ],
  confirmPassword: [
    {required: true, trigger: "blur", message: "请再次输入您的密码"},
    {required: true, validator: equalToPassword, trigger: "blur"}
  ],
  code: [{required: true, trigger: "change", message: "请输入验证码"}]
}

const codeUrl = ref<string>("")
const loading = ref<boolean>(false)
const captchaEnabled = ref<boolean>(true)

function onEnter(event: KeyboardEvent) {
  if (submitOnEnter(event)) void handleRegister()
}

async function handleRegister() {
  if (loading.value) return
  loading.value = true
  try {
    if (!await validForm(registerRef.value)) return
    const username = registerForm.value.username
    await register(registerForm.value)
    const confirmed = await ElMessageBox.alert('恭喜你，您的账号 ' + username + ' 注册成功！', '系统提示', {
      type: 'success'
    }).then(() => true, () => false)
    if (confirmed) await router.push('/login')
  } catch (error: any) {
    if (captchaEnabled.value) getCode()
    if (!error?.notified) throw error
  } finally {
    loading.value = false
  }
}

function getCode(): void {
  getCodeImg().then(({data}) => {
    captchaEnabled.value = data.captchaEnabled
    if (captchaEnabled.value) {
      codeUrl.value = "data:image/gif;base64," + data.img
      registerForm.value.uuid = data.uuid
    }
  })
}

getCode()
</script>
