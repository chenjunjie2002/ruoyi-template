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
          <async-button kind="confirm" :loading="loading" size="large" style="width:100%;" @click.prevent="handleRegister">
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
import type {Router} from 'vue-router'
import type {CaptchaInfoResult, R} from '@/types'
import type {FormRules, FormInstance} from 'element-plus'
import type {Ref, TemplateRef} from 'vue'
import LiquidMetal from '@/components/LiquidMetal.vue'
import {submitOnEnter, validForm} from '@/plugins/modal'
import logo from '@/assets/logo/logo.png'
import {accountLength} from '@shared/ui-fields'
import {ElMessageBox} from "element-plus"
import {getCodeImg, register} from "@/api/login"
import useSettingsStore from '@/store/modules/settings'
import defaultSettings from '@/settings'
import {usePasswordRule} from "@/utils/passwordRule"
import type {RegisterForm} from '@/types/api/login'

const settings: ReturnType<typeof useSettingsStore> = useSettingsStore()
const title: string = import.meta.env.VITE_APP_TITLE
const footerContent: string = defaultSettings.footerContent
const router: Router = useRouter()
const registerRef: TemplateRef<FormInstance> = useTemplateRef<FormInstance>('registerRef')
const {registerPwdValidator}: ReturnType<typeof usePasswordRule> = usePasswordRule()

const registerForm: Ref<RegisterForm> = ref<RegisterForm>({
  username: "",
  password: "",
  confirmPassword: "",
  code: "",
  uuid: ""
})

const equalToPassword: (rule: unknown, value: string, callback: (error?: Error) => void) => void = (_rule: unknown, value: string, callback: (error?: Error) => void): void => {
  if (registerForm.value.password !== value) {
    callback(new Error("两次输入的密码不一致"))
  } else {
    callback()
  }
}

const registerRules: FormRules = {
  username: [
    {required: true, trigger: 'blur', message: "请输入您的账号"},
    {...accountLength, message: "用户账号长度必须介于 2 和 20 之间", trigger: 'blur'}
  ],
  confirmPassword: [
    {required: true, trigger: 'blur', message: "请再次输入您的密码"},
    {required: true, validator: equalToPassword, trigger: 'blur'}
  ],
  code: [{required: true, trigger: 'change', message: "请输入验证码"}]
}

const codeUrl: Ref<string> = ref<string>("")
const loading: Ref<boolean> = ref<boolean>(false)
const captchaEnabled: Ref<boolean> = ref<boolean>(true)

function onEnter(event: KeyboardEvent): void {
  if (submitOnEnter(event)) void handleRegister()
}

async function handleRegister(): Promise<void> {
  if (loading.value) return
  loading.value = true
  try {
    if (!await validForm(registerRef.value)) return
    const username: string = registerForm.value.username
    await register(registerForm.value)
    const confirmed: boolean = await ElMessageBox.alert('恭喜你，您的账号 ' + username + ' 注册成功！', '系统提示', {
      type: 'success'
    }).then((): boolean => true, (): boolean => false)
    if (confirmed) await router.push('/login')
  } catch (error: unknown) {
    if (captchaEnabled.value) getCode()
    if (!(error && typeof error === 'object' && 'notified' in error && error.notified)) throw error
  } finally {
    loading.value = false
  }
}

function getCode(): void {
  getCodeImg().then(({data}: R<CaptchaInfoResult>): void => {
    captchaEnabled.value = data.captchaEnabled
    if (captchaEnabled.value) {
      codeUrl.value = "data:image/gif;base64," + data.img
      registerForm.value.uuid = data.uuid
    }
  })
}

getCode()
</script>
