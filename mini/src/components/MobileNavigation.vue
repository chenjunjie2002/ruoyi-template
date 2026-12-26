<template>
  <view class="mobile-screen" :class="{'platinum-dark': $appearance.dark, 'has-tabs': activeTab}"
        :style="barStyle">
    <image class="mobile-reflection" mode="scaleToFill" src="/static/images/platinum-fold.webp" aria-hidden="true"/>
    <view class="mobile-header">
      <view class="mobile-bar">
        <button v-if="back" class="nav-control mobile-back" aria-label="返回" @click="goBack">
          <uni-icons type="back" color="inherit" size="22"/>
        </button>
        <image v-else-if="logo" class="mobile-logo" :src="logo" mode="aspectFit" aria-hidden="true"/>
        <text class="mobile-title">{{ title }}</text>
        <button class="nav-control appearance-button" aria-label="主题模式" :aria-pressed="$appearance.dark"
                @click="$appearance.toggleTheme()">
          <uni-icons type="color" color="inherit" size="21"/>
        </button>
      </view>
    </view>
    <slot/>
    <view v-if="activeTab" class="mobile-tabs" role="navigation">
      <button v-for="item in tabs" :key="item.path" class="mobile-tab" hover-class="touch-wave"
              :class="{'is-current': activeTab === item.path}" :aria-current="activeTab === item.path ? 'page' : undefined"
              @click="switchPage(item.path)">
        <uni-icons :type="item.icon" color="inherit" size="21"/>
        <text>{{ item.label }}</text>
      </button>
    </view>
  </view>
</template>

<script setup lang="ts">
import {onBeforeUnmount, ref} from 'vue'
import tab from '@/plugins/tab'

const props = defineProps({
  title: {type: String, required: true},
  activeTab: String,
  logo: String,
  back: Boolean,
  beforeBack: Function,
  fallbackTab: String,
  auth: Boolean
})
const tabs = [
  {path: '/pages/index', label: '首页', icon: 'home'},
  {path: '/pages/work/index', label: '工作台', icon: 'list'},
  {path: '/pages/mine/index', label: '我的', icon: 'person'}
]
const barStyle = ref({})

// #ifdef MP-WEIXIN
function measureBar() {
  const {statusBarHeight = 0, windowWidth} = uni.getWindowInfo()
  const rect = uni.getMenuButtonBoundingClientRect()
  const height = rect?.height ? Math.max(44, rect.height + 2 * (rect.top - statusBarHeight)) : 44
  barStyle.value = {
    '--mobile-status': statusBarHeight + 'px',
    '--mobile-bar': height + 'px',
    '--mobile-capsule': (rect?.left ? windowWidth - rect.left + 8 : 104) + 'px'
  }
}
measureBar()
uni.onWindowResize(measureBar)
onBeforeUnmount(() => uni.offWindowResize(measureBar))
// #endif

async function goBack() {
  if (props.beforeBack && !await props.beforeBack()) return
  if (getCurrentPages().length > 1) return tab.navigateBack()
  return props.auth ? tab.reLaunch('/pages/login') : tab.switchTab(props.fallbackTab || '/pages/mine/index')
}

function switchPage(path: string) {
  if (path !== props.activeTab) tab.switchTab(path)
}
</script>

<style lang="scss" scoped>
.mobile-screen {
  --mobile-status: env(safe-area-inset-top, 0px);
  --mobile-bar: 48px;
  --mobile-capsule: 12px;
  --bottom-inset: env(safe-area-inset-bottom, 0px);
  --mobile-tabs-space: 0px;
  --window-bottom: 0px;
  position: relative;
  isolation: isolate;
  box-sizing: border-box;
  min-height: 100vh;
  min-height: 100dvh;
  padding-bottom: calc(var(--bottom-inset) + var(--mobile-tabs-space));
  color: var(--admin-fg);
  background: var(--admin-sky);
  &.has-tabs { --mobile-tabs-space: 84px; }
}

.mobile-reflection {
  position: fixed;
  pointer-events: none;
  inset: 0;
  width: 100%;
  height: 100%;
  z-index: -1;
  opacity: .105;
  filter: saturate(.25);
}

.mobile-header {
  padding: calc(var(--mobile-status) + 6px) 12px 0;
}

.mobile-bar {
  display: flex;
  gap: 6px;
  align-items: center;
  box-sizing: border-box;
  min-height: var(--mobile-bar);
  padding: 0 4px 0 14px;
  border: 1px solid var(--glass-edge);
  border-radius: 17px;
  background: var(--glass-panel);
  box-shadow: var(--glass-shadow);
}

.mobile-logo {
  width: 28px;
  height: 28px;
  flex: none;
  filter: grayscale(1);
  border-radius: 8px;
  background: #fff;
}

.mobile-title {
  flex: 1;
  min-width: 0;
  font-size: 17px;
  font-weight: 650;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.nav-control, .mobile-tab {
  color: inherit;
  display: flex;
  justify-content: center;
  align-items: center;
  border: 0;
  padding: 0;
  margin: 0;
  background: transparent;
  line-height: 1.25;
  &::after { border: 0; }
}

.nav-control {
  flex: none;
  width: 44px;
  height: 44px;
  border-radius: 14px;
}

.appearance-button { color: var(--btn-violet); }
.mobile-back { margin-left: -12px; }
.mobile-tabs {
  position: fixed;
  left: 14px;
  right: 14px;
  bottom: calc(10px + var(--bottom-inset));
  z-index: 90;
  display: flex;
  gap: 4px;
  align-items: stretch;
  padding: 5px;
  margin-inline: auto;
  max-width: 520px;
  border: 1px solid var(--glass-edge);
  border-radius: 24px;
  background: var(--glass-panel);
  box-shadow: var(--glass-shadow);
}

.mobile-tab {
  flex: 1;
  flex-direction: column;
  gap: 3px;
  color: var(--admin-body);
  font-size: 12px;
  min-height: 52px;
  font-weight: 550;
  border-radius: 18px;
}

/* #ifdef MP-WEIXIN */
.mobile-header {
  padding-top: var(--mobile-status);
  padding-right: var(--mobile-capsule);
}
.mobile-bar { padding-left: 10px; }
.mobile-title { font-size: 15px; }
/* #endif */

@media (prefers-reduced-transparency: reduce), (prefers-contrast: more) {
  .mobile-reflection { display: none; }
}
</style>
