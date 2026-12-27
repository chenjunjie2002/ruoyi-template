<template>
  <div class="lock-container">
    <div class="lock-content">

      <!-- 时钟 -->
      <div class="lock-time">{{ currentTime }}</div>
      <div class="lock-date">{{ currentDate }}</div>

      <!-- 锁屏卡片 -->
      <div class="lock-card">
        <div class="avatar-wrap">
          <img :src="userStore.avatar" class="lock-avatar" @error="onAvatarError"/>
          <el-icon class="lock-icon">
            <Lock/>
          </el-icon>
        </div>
        <div class="lock-username">{{ userStore.nickName }}</div>
        <div class="lock-hint">系统已锁定，请输入密码解锁</div>

        <div class="input-wrap" :class="{ shake: isShaking }">
          <span class="lock-required" aria-hidden="true">*</span>
          <input required aria-label="登录密码" ref="passwordInput" v-model="password" type="password"
                 :aria-invalid="!!errorMsg && !password" :aria-describedby="errorMsg ? 'unlock-error' : undefined"
                 placeholder="请输入登录密码" class="lock-input" @keydown.enter="handleUnlock" autocomplete="off"/>
          <button aria-label="解锁" class="unlock-btn" @click="handleUnlock" :disabled="loading">
            <span v-if="!loading">→</span>
            <span v-else class="loading-dot">···</span>
          </button>
        </div>

        <div v-if="errorMsg" id="unlock-error" class="error-msg" role="alert">{{ errorMsg }}</div>

        <div class="lock-footer">
          <a href="javascript:;" @click="goLogin">退出重新登录</a>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import {useRouter} from 'vue-router'
import useUserStore from '@/store/modules/user'
import useLockStore from '@/store/modules/lock'
import {unlockScreen} from '@/api/login'
import defAva from '@/assets/images/profile.jpg'

const router = useRouter()
const userStore = useUserStore()
const lockStore = useLockStore()

const password = ref<string>('')
const loading = ref<boolean>(false)
const errorMsg = ref<string>('')
const isShaking = ref<boolean>(false)
const currentTime = ref<string>('')
const currentDate = ref<string>('')
const passwordInput = ref<HTMLInputElement | null>(null)
let timer: ReturnType<typeof setInterval>

const onAvatarError = (e: Event) => {
  (e.target as HTMLImageElement).src = defAva
}

const startClock = () => {
  const update = () => {
    const now = new Date()
    const pad = (n: number) => String(n).padStart(2, '0')
    currentTime.value = `${pad(now.getHours())}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`
    const days = ['星期日', '星期一', '星期二', '星期三', '星期四', '星期五', '星期六']
    currentDate.value = `${now.getFullYear()}年${now.getMonth() + 1}月${now.getDate()}日 ${days[now.getDay()]}`
  }
  update()
  timer = setInterval(update, 1000)
}

const handleUnlock = async () => {
  if (loading.value) return
  if (!password.value) {
    showError('请输入密码')
    return
  }
  loading.value = true
  errorMsg.value = ''
  try {
    await unlockScreen(password.value)
    const lockPath = lockStore.lockPath
    lockStore.unlockScreen()
    router.replace(lockPath)
  } catch (err: any) {
    const msg = err.message || err.toString()
    showError(msg)
    password.value = ''
    nextTick(() => passwordInput.value?.focus())
  } finally {
    loading.value = false
  }
}

const showError = (msg: string) => {
  errorMsg.value = msg
  isShaking.value = true
  setTimeout(() => {
    isShaking.value = false
  }, 600)
}

const goLogin = async () => {
  if (loading.value) return
  loading.value = true
  try {
    await userStore.logOut()
  } catch (error: any) {
    if (!error?.notified) throw error
  } finally {
    location.replace(import.meta.env.BASE_URL + 'login')
  }
}

onMounted(() => {
  startClock()
  nextTick(() => passwordInput.value?.focus())
})

onBeforeUnmount(() => {
  clearInterval(timer)
})
</script>

<style lang="scss" scoped>
@use '../../../shared/platinum';

.lock-container {
  position: fixed;
  inset: 0;
  background: transparent;
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  align-items: safe center;
  z-index: var(--el-index-top);
  font-family: var(--admin-font);
  overflow: auto;
}

.lock-time {
  position: relative;
  z-index: 1;
  font-size: clamp(2.5rem, 12vw, 4.5rem);
  font-weight: 200;
  color: var(--admin-fg);
  letter-spacing: 4px;
  text-shadow: 0 0 40px rgba(255, 255, 255, 0.3);
  margin-bottom: 8px;
  font-variant-numeric: tabular-nums;
}

.lock-date {
  position: relative;
  z-index: 1;
  font-size: 15px;
  color: var(--admin-muted);
  margin-bottom: 48px;
  letter-spacing: 2px;
}

.lock-card {
  position: relative;
  z-index: 1;
  background: var(--glass-sheen), var(--glass-panel);
  border: 1px solid var(--glass-edge);
  border-radius: 24px;
  padding: clamp(1.25rem, 4vw, 3rem);
  width: min(100%, 26rem);
  display: flex;
  flex-direction: column;
  align-items: center;
  box-shadow: var(--glass-shadow);
}

.avatar-wrap {
  position: relative;
  margin-bottom: 16px;
}

.lock-avatar {
  width: 80px;
  height: 80px;
  border-radius: 50%;
  border: 3px solid rgba(255, 255, 255, 0.3);
  object-fit: cover;
  display: block;
}

.lock-icon {
  grid-area: 1 / 1;
  place-self: end;
  background: var(--glass-dense);
  border-radius: 50%;
  width: 26px;
  height: 26px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;

}

.lock-username {
  color: var(--admin-fg);
  font-size: 18px;
  font-weight: 600;
  margin-bottom: 6px;
  letter-spacing: 1px;
}

.lock-hint {
  color: var(--admin-muted);
  font-size: 13px;
  margin-bottom: 28px;
}

.input-wrap {
  width: 100%;
  display: flex;
  align-items: center;
  @include platinum.dew-field;
  border: 1px solid transparent;
  border-radius: 50px;
  padding: 4px 4px 4px 20px;
  transition: border-color .2s, box-shadow .2s;
}

.input-wrap:has([aria-invalid=true]) {
  --field-focus: var(--btn-red);
}

.input-wrap:is(:focus-within, :has([aria-invalid=true])) {
  @include platinum.dew-focus;
}

.input-wrap.shake {
  animation: shake 0.5s ease;
}

@keyframes shake {
  0%, 100% {
    transform: translateX(0);
  }
  20% {
    transform: translateX(-8px);
  }
  40% {
    transform: translateX(8px);
  }
  60% {
    transform: translateX(-6px);
  }
  80% {
    transform: translateX(6px);
  }
}

.lock-input {
  min-width: 0;
  flex: 1;
  background: transparent;
  border: none;
  outline: none;
  color: var(--admin-fg);
  font-size: 15px;
  padding: 10px 0;
}

.lock-input::placeholder {
  color: var(--admin-muted);
}

.unlock-btn {
  width: 42px;
  height: 42px;
  @include platinum.auth-action;
  font-size: 18px;
  cursor: pointer;
  transition: box-shadow .15s, opacity .2s;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.unlock-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.loading-dot {
  font-size: 13px;
  letter-spacing: 1px;
}

.error-msg {
  margin-top: 14px;
  color: var(--admin-danger);
  font-size: 13px;
  text-align: center;
  animation: fadeIn .18s ease;
}

@keyframes fadeIn {
  from {
    opacity: 0;
    transform: translateY(-4px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.lock-footer {
  margin-top: 24px;
}

.lock-footer a {
  color: var(--admin-muted);
  font-size: 13px;
  text-decoration: none;
  transition: color 0.2s;
}

.lock-footer a:hover {
  color: var(--admin-active-fg);
}

.lock-content {
  grid-area: 1 / 1;
  position: relative;
  z-index: 1;
  display: grid;
  justify-items: center;
  min-width: 0;
  padding: 1rem;
}

.lock-card {
  max-width: 100%;
}

.avatar-wrap {
  display: inline-grid;
}

.lock-avatar {
  grid-area: 1 / 1;
}

.lock-required {
  color: var(--el-color-danger);
}
</style>
