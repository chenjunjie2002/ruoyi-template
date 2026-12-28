<template>
  <!-- #ifdef MP-WEIXIN -->
  <page-meta :page-style="$appearance.pageStyle" :background-color="$appearance.navigationColor">
    <navigation-bar :background-color="$appearance.navigationColor" :front-color="$appearance.dark ? '#ffffff' : '#000000'"/>
  </page-meta>
  <!-- #endif -->
  <mobile-navigation title="锁定屏幕">
    <view class="auth-page">
      <view class="normal-login-container">
        <view class="identity">
          <image class="avatar" :src="user.avatar || defaultAvatar" mode="aspectFill" aria-hidden="true"/>
          <text class="name">{{ user.name }}</text>
        </view>
        <view class="input-item" :class="{'is-focused': focused}">
          <image class="icon" :src="colorIcon('locked')" mode="aspectFit" aria-hidden="true"/>
          <input class="input" v-model="password" :password="true" :disabled="busy" :maxlength="passwordLength.max"
                 confirm-type="done" placeholder="请输入登录密码" aria-label="登录密码"
                 @focus="focused = true" @blur="finishInput($event)" @confirm="confirmInput($event)"/>
        </view>
        <view class="action-btn">
          <button :loading="busy" :disabled="busy" @click="unlock">解锁</button>
        </view>
        <button class="logout" :disabled="busy" @click="logout">退出登录</button>
      </view>
    </view>
    <page-feedback/>
  </mobile-navigation>
</template>

<script setup lang="ts">
import {ref, type Ref} from 'vue'
import {onHide} from '@dcloudio/uni-app'
import {colorIcon} from '@shared/color-icons'
import {passwordLength, passwordPrompt} from '@shared/utils/form'
import {connectionError, isNotified} from '@shared/error-code'
import defaultAvatar from '@shared/assets/images/profile.jpg'
import {useUserStore} from '@/store'
import {unlockScreen} from '@/api/login'
import {setScreenLock} from '@/utils/auth'
import MobileNavigation from '@/components/MobileNavigation.vue'
import PageFeedback from '@/components/PageFeedback.vue'
import modal from '@/plugins/modal'
import tab from '@/plugins/tab'

const user: ReturnType<typeof useUserStore> = useUserStore()
const busy: Ref<boolean> = ref<boolean>(false)
const password: Ref<string> = ref<string>('')
const focused: Ref<boolean> = ref<boolean>(false)

/**
 * 同步最后一次输入，避免 H5 节流遗漏末尾字符。
 *
 * @param event - 输入框事件
 */
function finishInput(event: {detail: unknown}): void {
  focused.value = false
  const detail: unknown = event.detail
  if (!busy.value && detail && typeof detail === 'object' && 'value' in detail && typeof detail.value === 'string') {
    password.value = detail.value
  }
}

/**
 * 键盘确认后验证当前用户的密码。
 *
 * @param event - 输入框确认事件
 * @returns 解锁处理完成
 */
function confirmInput(event: {detail: {value: string}}): Promise<void> {
  finishInput(event)
  return unlock()
}

/**
 * 使用当前会话向服务端验证登录密码，刷新身份后恢复锁定前的个人中心。
 *
 * @returns 认证及页面恢复任务
 */
async function unlock(): Promise<void> {
  if (busy.value) return
  if (!password.value) {
    modal.msgWarning(passwordPrompt)
    return
  }
  const owner: string = user.token
  busy.value = true
  try {
    await unlockScreen(password.value)
    if (owner !== user.token) return
    await user.getInfo()
    if (setScreenLock(owner, false)) await tab.reLaunch('/pages/mine/index')
  } catch (error: unknown) {
    if (!isNotified(error)) modal.msgError(error instanceof Error ? error.message : connectionError)
  } finally {
    password.value = ''
    busy.value = false
  }
}

/**
 * 放弃当前锁屏会话，注销失败也按本地退出结果返回登录页。
 *
 * @returns 本地退出及页面切换任务
 */
async function logout(): Promise<void> {
  if (busy.value) return
  busy.value = true
  password.value = ''
  try {
    await user.logOut()
  } catch (error: unknown) {
    if (!isNotified(error)) modal.msgError(error instanceof Error ? error.message : connectionError)
  } finally {
    busy.value = false
    if (!user.token) await tab.reLaunch('/pages/login')
  }
}

onHide((): void => { password.value = '' })
</script>

<style scoped>
.identity {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  margin-bottom: 24px;
  color: var(--admin-fg);
}
.avatar {
  flex: none;
  width: 56px;
  height: 56px;
  border-radius: 50%;
  border: 1px solid var(--glass-edge);
  box-shadow: var(--glass-shadow);
}
.name {
  min-width: 0;
  overflow-wrap: anywhere;
  font-size: 18px;
  font-weight: 600;
}
.logout {
  margin-top: 12px;
  min-height: 44px;
  background: transparent;
  color: var(--admin-danger);
  font-size: 15px;
  line-height: 44px;
}
.logout::after { border: 0; }
</style>
