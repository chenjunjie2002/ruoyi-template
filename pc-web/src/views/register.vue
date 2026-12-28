<template>
  <div class="auth-page">
    <liquid-metal/>
    <div class="auth-content">
      <el-form ref="registerRef" :disabled="loading" :model="registerForm" :rules="registerRules" label-position="top" class="auth-form"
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
            <button type="button" aria-label="刷新验证码" :disabled="loading || configLoading" @click="getCode">
              <img :src="codeUrl" alt="" class="auth-captcha-image"/>
            </button>
          </div>
        </el-form-item>
        <el-form-item style="width:100%;">
          <async-button v-if="configFailed" kind="refresh" size="large" style="width:100%;" :action="getCode">
            重新加载验证码配置
          </async-button>
          <async-button v-else kind="confirm" :disabled="configLoading" :loading="loading" size="large" style="width:100%;" @click.prevent="handleRegister">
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
import {isNotified} from '@shared/error-code'
import type {Router} from 'vue-router'
import type {CaptchaInfoResult, R} from '@/types'
import type {FormRules, FormInstance} from 'element-plus'
import type {Ref, TemplateRef} from 'vue'
import LiquidMetal from '@/components/LiquidMetal.vue'
import {submitOnEnter, validForm} from '@/plugins/modal'
import logo from '@/assets/logo/logo.png'
import {captchaRequired, confirmationRequired, registerAccountRules} from '@shared/utils/form'
import {confirmPasswordRule, formRules} from '@/utils/validate'
import {ElMessageBox} from "element-plus"
import {getCodeImg, register} from "@/api/login"
import useSettingsStore from '@/store/modules/settings'
import defaultSettings from '@/settings'
import {usePasswordRule} from "@/utils/passwordRule"
import type {RegisterForm} from '@/types/api/login'

const settings: ReturnType<typeof useSettingsStore> = useSettingsStore()
/** 注册页展示的应用名称。 */
const title: string = import.meta.env.VITE_APP_TITLE
/** 注册页底部展示的站点信息。 */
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

/** 注册账号、密码、确认密码及验证码的表单校验规则。 */
const registerRules: FormRules = {
  username: formRules(registerAccountRules),
  confirmPassword: [
    {...confirmationRequired, trigger: 'blur'},
    confirmPasswordRule((): string => registerForm.value.password)
  ],
  code: [{...captchaRequired, trigger: 'change'}]
}

const codeUrl: Ref<string> = ref<string>("")
const loading: Ref<boolean> = ref<boolean>(false)
const captchaEnabled: Ref<boolean> = ref<boolean>(false)
const configLoading: Ref<boolean> = ref<boolean>(false)
const configFailed: Ref<boolean> = ref<boolean>(false)

/**
 * 回车符合提交条件时注册，跳过输入法组字过程。
 *
 * @param event - 注册表单键盘事件
 */
function onEnter(event: KeyboardEvent): void {
  if (submitOnEnter(event)) void handleRegister()
}

/**
 * 校验并提交注册资料，确认成功提示后跳转登录页，失败时按需刷新验证码。
 *
 * @returns 注册请求及后续页面处理任务
 */
async function handleRegister(): Promise<void> {
  if (loading.value || configLoading.value || configFailed.value) return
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
    if (!isNotified(error)) throw error
  } finally {
    loading.value = false
  }
}

/**
 * 读取注册验证码配置，清除上次答案并同步请求标识。
 *
 * @returns 配置加载结束，失败时允许重试
 */
async function getCode(): Promise<void> {
  if (configLoading.value) return
  configLoading.value = true
  configFailed.value = false
  try {
    const {data}: R<CaptchaInfoResult> = await getCodeImg()
    captchaEnabled.value = data.captchaEnabled
    registerForm.value.code = ''
    registerForm.value.uuid = data.captchaEnabled ? data.uuid : ''
    codeUrl.value = data.captchaEnabled ? "data:image/gif;base64," + data.img : ''
  } catch {
    // 请求层已提示错误，保留其余表单内容。
    configFailed.value = true
  } finally {
    configLoading.value = false
  }
}

getCode()
</script>
