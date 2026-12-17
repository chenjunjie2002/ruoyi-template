<script setup>
import {onBeforeUnmount} from 'vue'
import modal from '@/plugins/modal'
import config from './config'
import {useConfigStore} from '@/store'
import {checkLogin} from './permission'
import {startVersionCheck, resumeVersionCheck, pauseVersionCheck} from '@/utils/version'
import {onLaunch, onShow, onHide} from '@dcloudio/uni-app'

// #ifdef H5
const motionTargets = [
  'uni-button', '.work-entry', '.list-cell', '.notice-row', '.profile-avatar', '.profile-info',
  '.checklist-box', '.appearance-choice uni-label', '.uni-tabbar__item', '.uni-page-head-btn',
  '.uni-pagination__btn', '.login-code-img', '.login-form-content .text-blue'
].join(',')

function showRipple(event) {
  if (!event.isPrimary || event.button !== 0 || !window.CSS?.registerProperty ||
      window.matchMedia('(prefers-reduced-motion: reduce)').matches) return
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

let online
let dismissNetworkMessage
function networkStatus({isConnected}) {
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
onShow(resumeVersionCheck)
onHide(pauseVersionCheck)

onLaunch(({path}) => {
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
  const settings = useConfigStore()
  startVersionCheck(() => {
    settings.setConfig(config)
    settings.applyTheme()
  })
  settings.setConfig(config)
  settings.applyTheme()
  // #ifdef H5
  document.addEventListener('pointerdown', showRipple, {capture: true, passive: true})
  if (path && path !== 'pages/login') checkLogin('/' + path)
  // #endif
})
</script>

<style lang="scss">
@import '@/static/scss/index.scss';

@mixin wallpapers {
  --day-wallpaper: radial-gradient(ellipse 176% 114% at -31% 128%, #54b9e7 5%, #86e4f1 48%, #c1f7fc 64%, #eafcff 64.18%, #77baff36 64.5%, transparent 79%),
    radial-gradient(ellipse 138% 133% at 122% 105%, #ffbaab 5%, #ffdad2 39%, #ead4fe 57%, #fcf5ff 57.18%, #a3a6ec3b 57.53%, transparent 73%),
    radial-gradient(ellipse 95% 85% at -4% -32%, #e8faff 16%, #a5dcff 72%, #daf0ff 81%, #e8f9ff 81.11%, #768bed45 81.48%, transparent 94%),
    linear-gradient(128deg, #a7d9ff 9%, #98b9ff 39%, #b6b5fb 71%, #ffdfed);
  --night-wallpaper: radial-gradient(ellipse 176% 114% at -31% 128%, #0d415c 5%, #146d86 42%, #3c8ea4 62%, #78b8cc 64%, #09273b99 64.6%, transparent 80%),
    radial-gradient(ellipse 138% 133% at 122% 105%, #702e52 10%, #613768 42%, #7d6cbe 56.9%, #9b83d6 57.1%, #120e3233 57.52%, transparent 72%),
    radial-gradient(ellipse 95% 85% at -4% -32%, #0f2348 4%, #255387 72%, #6889c9 81%, #121732b3 81.5%, transparent 94%),
    linear-gradient(132deg, #19243e, #283e7a 40%, #433773 78%, #81436d);
}

/* #ifdef H5 */
body { @include wallpapers; }
/* #endif */

/* #ifdef MP-WEIXIN */
page { @include wallpapers; }
/* #endif */

@font-face {
  font-family: "JetBrains Mono";
  font-weight: 100 800;
  font-display: swap;
  src: url('./JetBrainsMono.woff2') format('woff2');
}

@font-face {
  font-family: "Resource Han Rounded CN";
  font-weight: 200 900;
  font-display: swap;
  src: url('./ResourceHanRoundedCN-UI.woff2') format('woff2');
}
</style>
