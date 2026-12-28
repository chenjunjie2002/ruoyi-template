<template>
  <div class="auth-page">
    <liquid-metal/>
    <div class="auth-content">
      <el-form ref="loginRef" :disabled="loading" :model="loginForm" :rules="loginRules" label-position="top" class="auth-form"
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
              v-model="loginForm.username"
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
        <el-form-item label="密码" prop="password">
          <el-input
              v-model="loginForm.password"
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
        <el-form-item v-if="captchaEnabled" label="验证码" prop="code" class="auth-captcha-field">
          <el-input
              v-model="loginForm.code"
              size="large"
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
        <el-form-item label="记住密码">
          <el-radio-group v-model="loginForm.rememberMe">
            <el-radio :value="true" class="tone-green">是</el-radio>
            <el-radio :value="false" class="tone-red">否</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item style="width:100%;">
          <async-button v-if="configFailed" kind="refresh" size="large" style="width:100%;" @click="getCode">
            重新加载登录配置
          </async-button>
          <async-button v-else kind="confirm" :disabled="configLoading" :loading="loading" size="large" style="width:100%;" @click.prevent="handleLogin">
            <span v-if="!loading">登 录</span>
            <span v-else>登 录 中...</span>
          </async-button>
          <div style="float: right;" v-if="register">
            <router-link class="link-type" :to="'/register'">立即注册</router-link>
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
import {accountRequired, captchaRequired, passwordRequired} from '@shared/utils/form'
import type {RouteLocationNormalizedLoaded, Router, RouteLocationResolvedGeneric} from 'vue-router'
import type {CaptchaInfoResult, R} from '@/types'
import type {FormRules, FormInstance} from 'element-plus'
import type {Ref, TemplateRef} from 'vue'
import LiquidMetal from '@/components/LiquidMetal.vue'
import {submitOnEnter, validForm} from '@/plugins/modal'
import logo from '@/assets/logo/logo.png'
import {getCodeImg} from "@/api/login"
import Cookies from "js-cookie"
import {decrypt, encrypt} from "@/utils/jsencrypt"
import useUserStore from '@/store/modules/user'
import useSettingsStore from '@/store/modules/settings'
import defaultSettings from '@/settings'
import type {LoginForm} from '@/types/api/login'

const settings: ReturnType<typeof useSettingsStore> = useSettingsStore()
/** 登录页展示的应用名称。 */
const title: string = import.meta.env.VITE_APP_TITLE
/** 登录页底部展示的站点信息。 */
const footerContent: string = defaultSettings.footerContent
const userStore: ReturnType<typeof useUserStore> = useUserStore()
const route: RouteLocationNormalizedLoaded = useRoute()
const router: Router = useRouter()
const loginRef: TemplateRef<FormInstance> = useTemplateRef<FormInstance>('loginRef')

const loginForm: Ref<LoginForm> = ref<LoginForm>({
  username: "",
  password: "",
  rememberMe: false,
  code: "",
  uuid: ""
})

/** 登录表单中账号、密码和验证码的校验规则。 */
const loginRules: FormRules = {
  username: [{...accountRequired, trigger: 'blur'}],
  password: [{...passwordRequired, trigger: 'blur'}],
  code: [{...captchaRequired, trigger: 'change'}]
}

const codeUrl: Ref<string> = ref<string>("")
const loading: Ref<boolean> = ref<boolean>(false)
// 验证码开关
const captchaEnabled: Ref<boolean> = ref<boolean>(false)
const configLoading: Ref<boolean> = ref<boolean>(false)
const configFailed: Ref<boolean> = ref<boolean>(false)
// 注册开关
const register: Ref<boolean> = ref<boolean>(false)

/**
 * 回车符合提交条件时登录，跳过输入法组字过程。
 *
 * @param event - 登录表单键盘事件
 */
function onEnter(event: KeyboardEvent): void {
  if (submitOnEnter(event)) void handleLogin()
}

/**
 * 校验表单并按记住账号选项更新 Cookie，登录后跳转到站内目标页。
 *
 * @returns 登录及路由跳转任务
 */
async function handleLogin(): Promise<void> {
  if (loading.value || configLoading.value || configFailed.value) return
  loading.value = true
  try {
    if (!await validForm(loginRef.value)) return
    if (loginForm.value.rememberMe) {
      Cookies.set("username", loginForm.value.username, {expires: 30})
      Cookies.set("password", encrypt(loginForm.value.password), {expires: 30})
      Cookies.set("rememberMe", loginForm.value.rememberMe, {expires: 30})
    } else {
      Cookies.remove("username")
      Cookies.remove("password")
      Cookies.remove("rememberMe")
    }
    await userStore.login(loginForm.value)
    const {redirect, ...extra}: typeof route.query = route.query
    const target: RouteLocationResolvedGeneric = router.resolve(typeof redirect === 'string' && /^\/(?![\\/])/.test(redirect) ? redirect : '/')
    await router.replace({path: target.path, query: {...target.query, ...extra}, hash: target.hash})
  } catch (error: unknown) {
    if (captchaEnabled.value) getCode()
    if (!isNotified(error)) throw error
  } finally {
    loading.value = false
  }
}

/**
 * 读取验证码开关和图片，清除上次答案并同步请求标识。
 *
 * @returns 验证码配置及图片加载任务
 */
async function getCode(): Promise<void> {
  if (configLoading.value) return
  configLoading.value = true
  configFailed.value = false
  try {
    const {data}: R<CaptchaInfoResult> = await getCodeImg()
    captchaEnabled.value = data.captchaEnabled
    loginForm.value.code = ''
    loginForm.value.uuid = data.captchaEnabled ? data.uuid : ''
    codeUrl.value = data.captchaEnabled ? "data:image/gif;base64," + data.img : ''
  } catch {
    // 请求层已提示错误，保留输入内容并允许原地重试。
    configFailed.value = true
  } finally {
    configLoading.value = false
  }
}

/** 从 Cookie 恢复记住的账号并解密密码填入登录表单。 */
function getCookie(): void {
  const username: string | undefined = Cookies.get("username")
  const password: string | undefined = Cookies.get("password")
  const rememberMe: string | undefined = Cookies.get("rememberMe")
  loginForm.value = {
    ...loginForm.value,
    username: username === undefined ? loginForm.value.username : username,
    password: password === undefined ? loginForm.value.password : decrypt(password) || '',
    rememberMe: rememberMe === 'true'
  }
}

getCode()
getCookie()
</script>
