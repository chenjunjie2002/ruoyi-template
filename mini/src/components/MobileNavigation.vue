<template>
  <view class="mobile-screen" :class="{'platinum-dark': $appearance.dark, 'has-tabs': activeTab}"
        :style="barStyle">
    <image class="mobile-reflection" mode="scaleToFill" src="/static/images/platinum-fold.webp" aria-hidden="true"/>
    <view class="mobile-header" :class="{'editor-header': !!beforeBack}">
      <view class="mobile-bar">
        <button v-if="back" class="nav-control mobile-back" aria-label="返回" @click="goBack">
          <uni-icons type="back" color="inherit" size="22" aria-hidden="true"/>
        </button>
        <image v-else-if="logo" class="mobile-logo" :src="logo" mode="aspectFit" aria-hidden="true"/>
        <text class="mobile-title">{{ title }}</text>
        <text v-if="modified" class="edit-indicator" role="status" aria-label="未保存">未保存</text>
        <button class="nav-control appearance-button" aria-label="深色模式" :aria-pressed="$appearance.dark"
                @click="$appearance.toggleTheme()">
          <image class="tab-symbol" :src="colorIcon($appearance.dark ? 'sunny' : 'color')" mode="aspectFit" aria-hidden="true"/>
        </button>
      </view>
    </view>
    <slot/>
    <view v-if="activeTab" class="mobile-tabs" role="navigation">
      <button v-for="item in tabs" :key="item.path" class="mobile-tab" hover-class="touch-wave"
              :class="{'is-current': activeTab === item.path}" :aria-current="activeTab === item.path ? 'page' : undefined"
              @click="switchPage(item.path)">
        <image class="tab-symbol" :src="item.icon" mode="aspectFit" aria-hidden="true"/>
        <text>{{ item.label }}</text>
      </button>
    </view>
  </view>
</template>

<script setup lang="ts">
import {colorIcon} from '@shared/color-icons'
import {onBeforeUnmount, ref, type PropType, type Ref} from 'vue'
import tab from '@/plugins/tab'

/** 移动端导航栏和底部页签的配置。 */
interface NavigationProps {
  /** 当前页面标题。 */
  title: string
  /** 当前底部页签路径。 */
  activeTab?: string
  /** 导航栏标志图片。 */
  logo?: string
  /** 是否显示返回入口。 */
  back: boolean
  /** 返回前执行的离开检查。 */
  beforeBack?: () => boolean | Promise<boolean>
  /** 编辑内容是否有未保存的变更。 */
  modified: boolean
  /** 无历史记录时返回的页签。 */
  fallbackTab?: string
  /** 无返回历史时是否重新进入登录页。 */
  auth: boolean
}

const props: Readonly<NavigationProps> = defineProps({
  title: {type: String, required: true},
  activeTab: String,
  logo: String,
  back: Boolean,
  beforeBack: Function as PropType<NavigationProps['beforeBack']>,
  modified: Boolean,
  fallbackTab: String,
  auth: Boolean
})
/** 移动端底部导航的页面、标题和图标。 */
const tabs: { path: string; label: string; icon: string }[] = [
  {path: '/pages/index', label: '首页', icon: colorIcon('home')},
  {path: '/pages/work/index', label: '工作台', icon: colorIcon('work')},
  {path: '/pages/mine/index', label: '我的', icon: colorIcon('person')}
]
const barStyle: Ref<Record<string, string>> = ref<Record<string, string>>({})

// #ifdef MP-WEIXIN
/** 根据状态栏和微信胶囊位置计算导航栏安全间距。 */
function measureBar(): void {
  const {statusBarHeight = 0, windowWidth}: UniApp.GetWindowInfoResult = uni.getWindowInfo()
  const rect: UniApp.GetMenuButtonBoundingClientRectRes = uni.getMenuButtonBoundingClientRect()
  const height: number = rect?.height ? Math.max(44, rect.height + 2 * (rect.top - statusBarHeight)) : 44
  barStyle.value = {
    '--mobile-status': statusBarHeight + 'px',
    '--mobile-bar': height + 'px',
    '--mobile-capsule': (rect?.left ? windowWidth - rect.left + 8 : 104) + 'px'
  }
}
measureBar()
uni.onWindowResize(measureBar)
onBeforeUnmount((): void => uni.offWindowResize(measureBar))
// #endif

// 跳转或等待放弃修改确认时忽略重复点击，避免连退两页。
let navigating: boolean = false
/**
 * 执行页面离开检查，历史栈为空时回到备用页签。
 *
 * @returns 离开检查和返回导航任务
 */
async function goBack(): Promise<void> {
  if (navigating) return
  navigating = true
  try {
    if (props.beforeBack && !await props.beforeBack()) return
    if (getCurrentPages().length > 1) await tab.navigateBack()
    else if (props.auth) await tab.reLaunch('/pages/login')
    else await tab.switchTab(props.fallbackTab || '/pages/mine/index')
  } finally {
    navigating = false
  }
}

/**
 * 切换到底部页签并阻止重复导航。
 *
 * @param path - 目标页签路径
 * @returns 页签切换任务
 */
async function switchPage(path: string): Promise<void> {
  if (navigating || path === props.activeTab) return
  navigating = true
  try {
    await tab.switchTab(path)
  } finally {
    navigating = false
  }
}
</script>

<style lang="scss" scoped>
@use '../../../shared/platinum';

.edit-indicator { @include platinum.edit-indicator; }
.mobile-screen {
  --mobile-status: env(safe-area-inset-top, 0px);
  --mobile-bar: 48px;
  --mobile-capsule: 12px;
  --left-inset: env(safe-area-inset-left, 0px);
  --right-inset: env(safe-area-inset-right, 0px);
  --bottom-inset: env(safe-area-inset-bottom, 0px);
  --mobile-tabs-space: 0px;
  --window-bottom: 0px;
  position: relative;
  isolation: isolate;
  box-sizing: border-box;
  min-height: 100vh;
  min-height: 100dvh;
  padding-inline: var(--left-inset) var(--right-inset);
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
  opacity: .10;
  mask-image: linear-gradient(160deg, #000c, #0007 27%, #0009 56%, #000 90%);
  filter: saturate(var(--reflection-saturation));
}

.mobile-header {
  padding: calc(var(--mobile-status) + 6px) 12px 0;
}

// 长表单滚动时返回入口与保存状态保持可见，顶栏下的字段不透字。
.editor-header {
  position: sticky;
  top: 0;
  z-index: 5;
  &::before {
    content: '';
    position: absolute;
    inset: 0 0 -8px;
    z-index: -1;
    pointer-events: none;
    background: var(--admin-sky);
    background-size: 100vw 100vh;
    mask-image: linear-gradient(#000 calc(100% - 8px), transparent);
  }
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

.tab-symbol { width: 23px; height: 23px; }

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

.mobile-back { margin-left: -12px; }
.mobile-tabs {
  position: fixed;
  left: calc(14px + var(--left-inset));
  right: calc(14px + var(--right-inset));
  bottom: calc(10px + var(--bottom-inset));
  z-index: 90;
  display: flex;
  gap: 4px;
  align-items: stretch;
  padding: 5px;
  margin-inline: auto;
  max-width: 520px;
  border: 1px solid var(--glass-edge);
  border-radius: 999px;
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
  border-radius: 999px;
}

/* #ifdef MP-WEIXIN */
.mobile-header {
  padding-top: var(--mobile-status);
  padding-right: max(12px, calc(var(--mobile-capsule) - var(--right-inset)));
}
.mobile-bar { padding-left: 10px; }
.mobile-title { font-size: 15px; }
@media (max-width: 375px) {
  .edit-indicator { font-size: 0; gap: 0; }
}
/* #endif */

@media (prefers-reduced-transparency: reduce), (prefers-contrast: more) {
  .mobile-reflection { display: none; }
}
</style>
