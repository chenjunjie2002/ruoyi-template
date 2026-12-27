<template>
  <header class="navbar" :class="'nav' + settingsStore.navType">
    <hamburger v-if="mobile || !appStore.sidebar.hide" id="hamburger-container"
               :is-active="mobile ? mobileMenuOpen : appStore.sidebar.opened"
               :aria-controls="mobileMenuOpen ? 'mobile-navigation' : undefined" class="hamburger-container"
               @toggleClick="toggleSideBar"/>
    <breadcrumb v-if="mobile || settingsStore.navType === 1" id="breadcrumb-container" class="breadcrumb-container"/>
    <top-nav v-else-if="settingsStore.navType === 2" id="topmenu-container" class="topmenu-container"/>
    <template v-else>
      <logo v-show="settingsStore.sidebarLogo" :collapse="false"/>
      <top-bar id="topbar-container" class="topbar-container"/>
    </template>

    <span v-if="environment" class="build-label" :title="environment">
      <span>{{ environment.slice(0, 2) }}<span class="build-suffix">环境</span></span>
    </span>
    <div class="right-menu">
      <header-search id="header-search" class="right-menu-item"/>

      <template v-if="!mobile">
        <el-tooltip content="源码地址" effect="dark" placement="bottom">
          <ruo-yi-git id="ruoyi-git" class="right-menu-item hover-effect"/>
        </el-tooltip>

        <el-tooltip content="文档地址" effect="dark" placement="bottom">
          <ruo-yi-doc id="ruoyi-doc" class="right-menu-item hover-effect"/>
        </el-tooltip>

        <screenfull id="screenfull" class="right-menu-item hover-effect"/>

        <el-tooltip content="布局大小" effect="dark" placement="bottom">
          <size-select id="size-select" class="right-menu-item hover-effect"/>
        </el-tooltip>

        <header-notice id="header-notice" class="right-menu-item hover-effect"/>
      </template>

      <el-popover v-if="canOpenTasks || appStore.activeUploads.length || appStore.uploadTasks.length"
                  v-model:visible="showTransfers" trigger="click" placement="bottom-end"
                  :show-arrow="false" :width="'min(24rem, 92vw)'" popper-class="transfer-popover">
        <template #reference>
          <button type="button" class="right-menu-item hover-effect upload-indicator" aria-label="上传任务" title="上传任务">
            <el-icon><UploadFilled/></el-icon>
            <span v-if="appStore.activeUploads.length">{{ appStore.activeUploads.length }}</span>
          </button>
        </template>
        <section class="transfer-summary">
          <header>
            <strong>上传任务</strong>
            <el-button v-if="canOpenTasks" link type="primary" @click="goTransfers">查看全部<el-icon><ArrowRight/></el-icon></el-button>
          </header>
          <el-empty v-if="!recentUploads.length" :image-size="54" description="暂无上传任务"/>
          <div v-for="item in recentUploads" :key="item.id" class="recent-upload">
            <el-icon><Document/></el-icon>
            <div>
              <span :title="item.name">{{ item.name }}</span>
              <el-progress v-if="isUploading(item)" :percentage="uploadPercent(item)" :show-text="false" :stroke-width="4"/>
              <small v-else>{{ fileSizeLabel(item.size) }}</small>
            </div>
            <span :class="item.status">{{ isUploading(item) ? uploadPercent(item) + '%' : uploadStatuses[item.status as UploadStatus] }}</span>
            <async-button kind="cancelUpload" v-if="isUploading(item)" aria-label="取消上传" @click="appStore.cancelUpload(item)" icon-only/>
          </div>
        </section>
      </el-popover>

      <el-tooltip :content="settingsStore.isDark ? '切换至浅色' : '切换至深色'" effect="dark" placement="bottom">
        <button type="button" class="right-menu-item hover-effect theme-switch-wrapper" aria-label="主题模式"
                :aria-pressed="settingsStore.isDark" @click="toggleTheme">
          <svg-icon v-if="settingsStore.isDark" icon-class="sunny"/>
          <svg-icon v-if="!settingsStore.isDark" icon-class="moon"/>
        </button>
      </el-tooltip>

      <el-dropdown @command="handleCommand" class="avatar-container right-menu-item hover-effect" trigger="click">
        <button type="button" class="avatar-wrapper" :aria-label="userStore.nickName" :title="userStore.nickName">
          <img :src="userStore.avatar" class="user-avatar" alt=""/>
          <span v-if="!mobile" class="account-name">{{ userStore.nickName }}</span>
          <el-icon>
            <ArrowDown/>
          </el-icon>
        </button>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item command="profile" icon="User">个人中心</el-dropdown-item>
            <el-dropdown-item command="setLayout" icon="Setting" v-if="settingsStore.showSettings">
              <span>布局设置</span>
            </el-dropdown-item>
            <el-dropdown-item command="lockScreen" icon="Lock">
              <span>锁定屏幕</span>
            </el-dropdown-item>
            <el-dropdown-item divided command="logout" icon="SwitchButton" class="account-logout">
              <span>退出登录</span>
            </el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </div>
  </header>
</template>

<script setup lang="ts">
import type {RouteLocationNormalizedLoaded, Router} from 'vue-router'
import type {Ref, ComputedRef} from 'vue'
const environment: "" | "测试环境" | "开发环境" = import.meta.env.VITE_APP_ENV === 'staging' ? '测试环境'
  : import.meta.env.VITE_APP_ENV === 'development' ? '开发环境' : ''

import {ElMessageBox} from 'element-plus'
import Breadcrumb from '@/components/Breadcrumb/index.vue'
import TopNav from './TopNav/index.vue'
import TopBar from './TopBar/index.vue'
import Logo from './Sidebar/Logo.vue'
import Hamburger from '@/components/Hamburger/index.vue'
import Screenfull from '@/components/Screenfull/index.vue'
import SizeSelect from '@/components/SizeSelect/index.vue'
import HeaderSearch from '@/components/HeaderSearch/index.vue'
import RuoYiGit from '@/components/RuoYi/Git/index.vue'
import RuoYiDoc from '@/components/RuoYi/Doc/index.vue'
import useAppStore, {fileSizeLabel, isUploading, uploadPercent, uploadStatuses} from '@/store/modules/app'
import {checkPermi} from '@/utils/permission'
import type {UploadStatus, UploadTask} from '@/types/api/common'
import useUserStore from '@/store/modules/user'
import useLockStore from '@/store/modules/lock'
import useSettingsStore from '@/store/modules/settings'
import HeaderNotice from './HeaderNotice/index.vue'

defineProps<{
  /** 移动端菜单当前是否展开。 */
  mobileMenuOpen: boolean
}>()

const route: RouteLocationNormalizedLoaded = useRoute()
const router: Router = useRouter()
const appStore: ReturnType<typeof useAppStore> = useAppStore()
const mobile: ComputedRef<boolean> = computed<boolean>((): boolean => appStore.device === 'mobile')
const userStore: ReturnType<typeof useUserStore> = useUserStore()
const lockStore: ReturnType<typeof useLockStore> = useLockStore()
const settingsStore: ReturnType<typeof useSettingsStore> = useSettingsStore()

const showTransfers: Ref<boolean> = ref<boolean>(false)
const canOpenTasks: ComputedRef<boolean> = computed<boolean>((): boolean => checkPermi(['system:upload:list']))
const recentUploads: ComputedRef<UploadTask[]> = computed<UploadTask[]>((): UploadTask[] => [
  ...appStore.activeUploads, ...appStore.uploadTasks.filter((item: UploadTask): boolean => !isUploading(item))
].slice(0, 5))

/** 关闭传输面板并进入上传任务页面。 */
function goTransfers(): void {
  showTransfers.value = false
  router.push('/tool/uploads')
}

/** 窄屏时切换移动菜单，桌面端切换侧栏。 */
function toggleSideBar(): void {
  if (mobile.value) emits('toggleMobileMenu')
  else appStore.toggleSideBar()
}

/**
 * 按用户菜单命令执行对应操作。
 *
 * @param command - 用户选择的命令
 */
function handleCommand(command: string): void {
  switch (command) {
    case "profile":
      router.push('/user/profile')
      break
    case "setLayout":
      setLayout()
      break
    case "lockScreen":
      lockScreen()
      break
    case "logout":
      logout()
      break
    default:
      break
  }
}

/** 确认后清除当前登录状态并退出系统。 */
function logout(): void {
  ElMessageBox.confirm('确定注销并退出系统吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then((): Promise<void> => {
    return userStore.logOut().finally((): void => location.replace(import.meta.env.BASE_URL + 'login'))
  }).catch((): void => {
  })
}

/** 请求打开布局设置或切换窄屏菜单。 */
const emits: (event: 'setLayout' | 'toggleMobileMenu') => void = defineEmits(['setLayout', 'toggleMobileMenu'])

/** 通知布局组件打开界面设置。 */
function setLayout(): void {
  emits('setLayout')
}

/** 记录当前地址并进入锁屏界面。 */
function lockScreen(): void {
  const currentPath: string = route.fullPath
  lockStore.lockScreen(currentPath)
  router.push('/lock')
}

/**
 * 以点击位置或窗口中心为起点切换明暗外观。
 *
 * @param event - 用于定位的鼠标事件
 * @returns 主题切换任务
 */
async function toggleTheme(event?: MouseEvent): Promise<void> {
  const x: number = event?.clientX || window.innerWidth / 2
  const y: number = event?.clientY || window.innerHeight / 2
  const wasDark: boolean = settingsStore.isDark

  const isReducedMotion: boolean = window.matchMedia("(prefers-reduced-motion: reduce)").matches
  const isSupported: boolean = typeof document.startViewTransition === 'function' && !isReducedMotion

  if (!isSupported) {
    settingsStore.toggleTheme()
    return
  }

  try {
    const transition: ViewTransition = document.startViewTransition(async (): Promise<void> => {
      await new Promise<void>((resolve: () => void): void => { setTimeout(resolve, 10) })
      settingsStore.toggleTheme()
      await nextTick()
    })
    await transition.ready

    const endRadius: number = Math.hypot(Math.max(x, window.innerWidth - x), Math.max(y, window.innerHeight - y))
    const clipPath: string[] = [`circle(0px at ${x}px ${y}px)`, `circle(${endRadius}px at ${x}px ${y}px)`]
    document.documentElement.animate(
        {
          clipPath: !wasDark ? [...clipPath].reverse() : clipPath
        }, {
          duration: 200,
          easing: "cubic-bezier(0.4, 0, 0.2, 1)",
          fill: 'forwards',
          pseudoElement: !wasDark ? "::view-transition-old(root)" : "::view-transition-new(root)"
        }
    )
    await transition.finished
  } catch (error: unknown) {
    console.warn("View transition failed:", error)
    if (settingsStore.isDark === wasDark) settingsStore.toggleTheme()
  }
}
</script>

<style lang="scss" scoped>
@use '../../../../shared/platinum';

.build-label {
  align-self: center;
  flex: none;
  margin-inline: .5rem;
  @include platinum.environment;
}

.navbar {
  container: navigation / inline-size;
  display: flex;
  align-items: center;
  gap: var(--admin-space-2);
  min-width: 0;
  height: var(--admin-header-height);
  padding-inline: var(--admin-space-2) var(--admin-space-3);
  color: var(--admin-fg);
  background: transparent;
}

.account-logout { color: var(--btn-red); }

#header-search { margin-inline-end: .375rem; }

#header-notice {
  position: relative;
  margin-inline-start: .5rem;
  color: var(--btn-violet);
  &::before {
    content: '';
    position: absolute;
    inset-inline-start: -.375rem;
    height: 1.125rem;
    border-left: 1px solid var(--glass-line);
  }
}

.right-menu .theme-switch-wrapper {
  color: var(--btn-violet);
  &[aria-pressed=true] { color: var(--btn-yellow); }
}

.hamburger-container {
  flex-shrink: 0;
  min-height: 44px;
  justify-content: center;
  border-radius: var(--admin-radius);
  cursor: pointer;

  &:hover { @include platinum.liquid-hover; }
}

.breadcrumb-container {
  min-width: 0;
  overflow: hidden;
}

.topbar-container,
.topmenu-container {
  flex: 1;
  min-width: 0;
}

.right-menu {
  display: flex;
  align-items: center;
  gap: clamp(.125rem, .26vw, .3rem);
  margin-inline-start: auto;
  flex: none;
}

.right-menu-item {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 35px;
  min-height: 35px;
  border: 0;
  border-radius: var(--admin-radius);
  transition: background-color .18s, color .18s;
  color: var(--admin-fg);
  background: transparent;
  font-size: 17px;

  &.hover-effect:hover {
    cursor: pointer;
    @include platinum.liquid-hover;
  }
}

.upload-indicator {
  gap: .28rem;
  color: var(--btn-cyan);

  span {
    --tag-tone: var(--btn-cyan);
    padding-inline: .34rem;
    line-height: 1.4;
    @include platinum.tag;
  }
}

.transfer-summary {
  color: var(--admin-fg);

  header, .recent-upload {
    display: flex;
    align-items: center;
    gap: .7rem;
  }

  header {
    padding: .25rem .25rem .65rem;
    justify-content: space-between;
  }

  .recent-upload {
    padding: .65rem .25rem;
    font-size: .83rem;
    border-top: 1px solid var(--admin-border);

    > .el-icon { color: var(--admin-primary); font-size: 1.2rem; }
    > div { flex: 1; min-width: 0; display: grid; gap: .25rem; }
    > div span { white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
    small, > span { color: var(--admin-muted); }
    .done { color: var(--el-color-success); }
    .failed { color: var(--el-color-danger); }
    .uploading { color: var(--admin-primary); }
  }
}

.avatar-wrapper {
  display: inline-flex;
  align-items: center;
  gap: var(--admin-space-2);
  min-height: 44px;
  padding: 0 var(--admin-space-1);
  border: 0;
  border-radius: var(--admin-radius);
  background: transparent;
  color: inherit;
  cursor: pointer;
}

.account-name {
  max-width: 8em;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--admin-font-sm);
  font-weight: 600;
}

.user-avatar {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  object-fit: cover;
  outline: 1px solid var(--glass-edge);
}

@container navigation (width < 58rem) {
  .right-menu :deep(.search-trigger) {
    min-width: 0;
    kbd { display: none; }
  }
}

@container navigation (width < 51rem) {
  .account-name { display: none; }
  .breadcrumb-container :deep(.el-breadcrumb__item:not(:last-child):not(:nth-last-child(2))) {
    display: none;
  }
}

@container navigation (width < 44rem) {
  .right-menu :deep(.search-trigger) {
    width: 44px;
    min-height: 44px;
    justify-content: center;
    border: 0;
    padding: 0;
    box-shadow: none;
    background: transparent;
    span { display: none; }
    &:hover { @include platinum.liquid-hover; }
    .svg-icon { font-size: 1.125rem; }
  }
  #header-search { margin: 0; }
}

@container navigation (width < 24rem) {
  .build-label {
    margin: 0;
    padding-inline: .375rem;
    .build-suffix, &::before { display: none; }
  }
  .avatar-wrapper .el-icon { display: none; }
  .avatar-wrapper { justify-content: center; min-width: 44px; padding: 0; }
}

@media (max-width: 768px) {
  .navbar { gap: var(--admin-space-1); padding-inline: .25rem; }
  .right-menu-item { min-width: 44px; min-height: 44px; }
  .breadcrumb-container { display: none; }
}

@media (max-width: 310px) {
  .navbar { padding-inline: 0; }
  .navbar, .right-menu { gap: 0; }
  .build-label { padding-inline: .125rem; }
}
</style>
