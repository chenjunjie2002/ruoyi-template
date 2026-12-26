<script setup lang="ts">
import {onBeforeUnmount} from 'vue'
import modal from '@/plugins/modal'
import config from './config'
import {useConfigStore} from '@/store'
import {checkLogin, loginRedirect} from './permission'
import {startVersionCheck, resumeVersionCheck, pauseVersionCheck} from '@/utils/version'
import {onLaunch, onShow, onHide} from '@dcloudio/uni-app'

// #ifdef H5
import {useRouter} from 'vue-router'
import {sessionCurrent} from './utils/request'

// 地址栏、浏览器前进和后退不经过 uni 的方法拦截器，挂载目标页面前复用同一登录判断。
const removeLoginGuard = useRouter().beforeEach(to => {
  const path = loginRedirect(to.path)
  // 回退时可能仍显示登录页，需同时改写已改变的浏览器地址。
  return path ? {path, replace: true, force: true} : true
})
onBeforeUnmount(removeLoginGuard)

const motionTargets = [
  'uni-button', '.work-entry', '.list-cell', '.notice-row', '.profile-avatar', '.profile-info',
  '.checklist-box', '.appearance-choice uni-label', '.mobile-tab', '.mobile-back',
  '.uni-pagination__btn', '.login-code-img', '.login-form-content .auth-link'
].join(',')

function showRipple(event: PointerEvent) {
  if (!event.isPrimary || event.button !== 0 || !window.CSS?.registerProperty ||
      window.matchMedia('(prefers-reduced-motion: reduce)').matches) return
  if (!(event.target instanceof Element)) return
  const item = event.target.closest(motionTargets)
  if (!item || item.closest('[disabled], [aria-disabled="true"], .is-disabled, .is-loading')) return
  const rect = item.getBoundingClientRect()
  item.getAnimations().find(a => a.id === 'mac-ripple')?.cancel()
  const ink = item.matches('uni-button:not(.appearance-button, .summary, .work-entry)') ? 'currentColor' : 'var(--mac-blue)'
  const glow = `color-mix(in srgb, ${ink} var(--wave-ink), transparent)`
  const center = `color-mix(in srgb, ${ink} calc(var(--wave-ink) * .45), transparent)`
  const backgroundImage = `radial-gradient(circle farthest-corner at ${event.clientX - rect.left}px ${event.clientY - rect.top}px,
    ${center} calc(var(--wave-size) - 12%), ${glow} var(--wave-size),
    transparent calc(var(--wave-size) + 10%)), ${getComputedStyle(item).backgroundImage}`
  item.animate([
    {backgroundImage, '--wave-size': '0%', '--wave-ink': '24%'},
    {backgroundImage, '--wave-size': '108%', '--wave-ink': '0%'}
  ], {id: 'mac-ripple', duration: 540, easing: 'cubic-bezier(.25,.42,.34,1)'})
}

onBeforeUnmount(() => document.removeEventListener('pointerdown', showRipple, true))
// #endif

let online: boolean | undefined
let dismissNetworkMessage: (() => void) | undefined
function networkStatus({isConnected}: {isConnected: boolean}) {
  if (online === isConnected) return
  dismissNetworkMessage?.()
  if (!isConnected) dismissNetworkMessage = modal.msgWarning('网络连接已断开')
  else if (online === false) dismissNetworkMessage = modal.msgSuccess('网络连接已恢复')
  online = isConnected
}
// #ifdef H5
function browserNetworkStatus() {
  networkStatus({isConnected: navigator.onLine})
}
onBeforeUnmount(() => {
  window.removeEventListener('offline', browserNetworkStatus)
  window.removeEventListener('online', browserNetworkStatus)
})
// #endif
// #ifndef H5
onBeforeUnmount(() => uni.offNetworkStatusChange?.(networkStatus))
// #endif
const appearance = useConfigStore()
const stopAppearance = appearance.followSystem()
onBeforeUnmount(() => stopAppearance?.())
onShow(() => {
  // #ifdef H5
  if (!sessionCurrent()) return
  // #endif
  appearance.applyTheme()
  resumeVersionCheck()
})
onHide(pauseVersionCheck)

onLaunch(options => {
  // #ifdef H5
  window.addEventListener('offline', browserNetworkStatus)
  window.addEventListener('online', browserNetworkStatus)
  browserNetworkStatus()
  // #endif
  // #ifndef H5
  uni.onNetworkStatusChange(networkStatus)
  uni.getNetworkType({success: ({networkType}) => {
    if (online === undefined) networkStatus({isConnected: networkType !== 'none'})
  }})
  // #endif
  startVersionCheck(() => {
    appearance.setConfig(config)
    appearance.applyTheme()
  })
  appearance.setConfig(config)
  appearance.applyTheme()
  // #ifdef H5
  document.addEventListener('pointerdown', showRipple, {capture: true, passive: true})
  if (options?.path && options.path !== 'pages/login') checkLogin('/' + options.path)
  // #endif
})
</script>

<style lang="scss">
@import '@/static/scss/index.scss';

page {
  --liquid-texture: url('./platinum-rim.webp');
}

@font-face {
  font-family: "JetBrains Mono";
  font-weight: 100 800;
  font-display: swap;
  src: url('./JetBrainsMono.woff2') format('woff2');
}

</style>
