<script setup lang="ts">
import {onBeforeUnmount} from 'vue'
import modal from '@/plugins/modal'
import config from './config'
import {useConfigStore} from '@/store'
import {checkLogin, loginRedirect} from './permission'
import {startVersionCheck, resumeVersionCheck, pauseVersionCheck} from '@/utils/version'
import {onLaunch, onShow, onHide} from '@dcloudio/uni-app'

// #ifdef H5
import {useRouter, type RouteLocationNormalizedGeneric} from 'vue-router'
import {playGlassRipple} from '@shared/liquid-metal'
import {sessionCurrent} from './utils/request'
import {screenLockKey} from './utils/auth'

// 地址栏、浏览器前进和后退不经过 uni 的方法拦截器，挂载目标页面前复用同一登录判断。
const removeLoginGuard: () => void = useRouter().beforeEach((to: RouteLocationNormalizedGeneric): true | { path: string; replace: true; force: true } => {
  const path: ReturnType<typeof loginRedirect> = loginRedirect(to.path)
  // 回退时可能仍显示登录页，需同时改写已改变的浏览器地址。
  return path ? {path, replace: true, force: true} : true
})
onBeforeUnmount(removeLoginGuard)

/**
 * H5 同源标签页切换锁屏状态时，同步检查当前页面。
 *
 * @param event - 存储变更事件
 */
function syncScreenLock(event: StorageEvent): void {
  if (event.key?.endsWith(screenLockKey) && sessionCurrent()) checkCurrentPage()
}

window.addEventListener('storage', syncScreenLock)
onBeforeUnmount((): void => window.removeEventListener('storage', syncScreenLock))

/** H5 中允许响应指针水波反馈的元素选择器。 */
const motionTargets: string = [
  'uni-button', '.list-cell-arrow', '.setting-action', '.notice-row', '.profile-avatar', '.profile-info',
  '.checklist-box', '.appearance-choice uni-label', '.column-choice', '.permission', '.uni-select__selector-item',
  '.uni-pagination--enabled', '.uni-pagination__num-tag', '.segmented-control__text', '.login-code-img',
  '.uni-calendar-item__weeks-box-item:not(.uni-calendar-item--disable)', '.login-form-content .auth-link'
].join(',')

/**
 * 在启用动效的 H5 交互元素上从主指针按下的位置播放水波。
 *
 * @param event - 指针按下事件
 */
function showRipple(event: PointerEvent): void {
  if (!event.isPrimary || event.button !== 0 ||
      window.matchMedia('(prefers-reduced-motion: reduce)').matches) return
  if (!(event.target instanceof Element)) return
  const item: HTMLElement | null = event.target.closest<HTMLElement>(motionTargets)
  if (!item || item.closest('[disabled], [aria-disabled="true"], .is-disable, .is-disabled, .is-loading')) return
  playGlassRipple(item, event)
}

onBeforeUnmount((): void => document.removeEventListener('pointerdown', showRipple, true))
// #endif

let online: boolean | undefined
let dismissNetworkMessage: (() => void) | undefined
/**
 * 仅在联网状态变化时替换网络提示。
 *
 * @param event - 包含 isConnected 连接状态的通知
 */
function networkStatus({isConnected}: {isConnected: boolean}): void {
  if (online === isConnected) return
  dismissNetworkMessage?.()
  if (!isConnected) dismissNetworkMessage = modal.msgWarning('网络连接已断开')
  else if (online === false) dismissNetworkMessage = modal.msgSuccess('网络连接已恢复')
  online = isConnected
}
// #ifdef H5
/** 按浏览器当前联网状态更新页面提示。 */
function browserNetworkStatus(): void {
  networkStatus({isConnected: navigator.onLine})
}
onBeforeUnmount((): void => {
  window.removeEventListener('offline', browserNetworkStatus)
  window.removeEventListener('online', browserNetworkStatus)
})
// #endif
// #ifndef H5
onBeforeUnmount((): void => uni.offNetworkStatusChange?.(networkStatus))
// #endif
const appearance: ReturnType<typeof useConfigStore> = useConfigStore()
const stopAppearance: () => void = appearance.followSystem()
onBeforeUnmount((): void => stopAppearance?.())

/** 恢复前台时检查已存在的页面，新启动时由启动路径和登录页负责。 */
function checkCurrentPage(): void {
  const pages: ReturnType<typeof getCurrentPages> = getCurrentPages()
  const route: string | undefined = pages[pages.length - 1]?.route
  if (route) checkLogin('/' + route)
}

onShow((): void => {
  // #ifdef H5
  if (!sessionCurrent()) return
  // #endif
  checkCurrentPage()
  appearance.applyTheme()
  resumeVersionCheck()
})
onHide(pauseVersionCheck)

onLaunch((options: App.LaunchShowOption | undefined): void => {
  // #ifdef H5
  window.addEventListener('offline', browserNetworkStatus)
  window.addEventListener('online', browserNetworkStatus)
  browserNetworkStatus()
  // #endif
  // #ifndef H5
  uni.onNetworkStatusChange(networkStatus)
  uni.getNetworkType({
    // 仅在尚未收到网络事件时用网络类型初始化连接状态。
    success: ({networkType}: UniApp.GetNetworkTypeSuccess): void => {
    if (online === undefined) networkStatus({isConnected: networkType !== 'none'})
  }
  })
  // #endif
  startVersionCheck((): void => {
    appearance.setConfig(config)
    appearance.applyTheme()
  })
  appearance.setConfig(config)
  appearance.applyTheme()
  // #ifdef H5
  document.addEventListener('pointerdown', showRipple, {capture: true, passive: true})
  // #endif
  if (options?.path && options.path !== 'pages/login') checkLogin('/' + options.path)
})
</script>

<style lang="scss">
@import '@/static/scss/index.scss';
</style>
