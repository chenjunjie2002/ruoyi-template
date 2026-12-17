<template>
  <header class="navbar" :class="'nav' + settingsStore.navType">
    <hamburger id="hamburger-container" :is-active="appStore.sidebar.opened" class="hamburger-container"
               @toggleClick="toggleSideBar"/>
    <breadcrumb v-if="settingsStore.navType == 1" id="breadcrumb-container" class="breadcrumb-container"/>
    <top-nav v-if="settingsStore.navType == 2" id="topmenu-container" class="topmenu-container"/>
    <template v-if="settingsStore.navType == 3">
      <logo v-show="settingsStore.sidebarLogo" :collapse="false"></logo>
      <top-bar id="topbar-container" class="topbar-container"/>
    </template>

    <span v-if="environment" class="build-label">{{ environment }}</span>
    <div class="right-menu">
      <template v-if="appStore.device !== 'mobile'">
        <header-search id="header-search" class="right-menu-item"/>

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

        <el-tooltip content="消息通知" effect="dark" placement="bottom">
          <header-notice id="header-notice" class="right-menu-item hover-effect"/>
        </el-tooltip>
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
            <el-button v-if="isUploading(item)" icon="Close" circle text aria-label="取消上传"
                       @click="appStore.cancelUpload(item)"/>
          </div>
        </section>
      </el-popover>

      <el-tooltip content="主题模式" effect="dark" placement="bottom">
        <button type="button" class="right-menu-item hover-effect theme-switch-wrapper" aria-label="主题模式"
                :aria-pressed="settingsStore.isDark" @click="toggleTheme">
          <svg-icon v-if="settingsStore.isDark" icon-class="sunny"/>
          <svg-icon v-if="!settingsStore.isDark" icon-class="moon"/>
        </button>
      </el-tooltip>

      <el-dropdown @command="handleCommand" class="avatar-container right-menu-item hover-effect" trigger="click">
        <button type="button" class="avatar-wrapper" :aria-label="userStore.nickName" :title="userStore.nickName">
          <img :src="userStore.avatar" class="user-avatar" alt=""/>
          <span v-if="appStore.device !== 'mobile'" class="account-name">{{ userStore.nickName }}</span>
          <el-icon>
            <ArrowDown/>
          </el-icon>
        </button>
        <template #dropdown>
          <el-dropdown-menu>
            <router-link to="/user/profile">
              <el-dropdown-item>个人中心</el-dropdown-item>
            </router-link>
            <el-dropdown-item command="setLayout" v-if="settingsStore.showSettings">
              <span>布局设置</span>
            </el-dropdown-item>
            <el-dropdown-item command="lockScreen">
              <span>锁定屏幕</span>
            </el-dropdown-item>
            <el-dropdown-item divided command="logout">
              <span>退出登录</span>
            </el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </div>
  </header>
</template>

<script setup lang="ts">
const environment = import.meta.env.VITE_APP_ENV === 'staging' ? '测试环境'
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

const route = useRoute()
const router = useRouter()
const appStore = useAppStore()
const userStore = useUserStore()
const lockStore = useLockStore()
const settingsStore = useSettingsStore()

const showTransfers = ref(false)
const canOpenTasks = computed(() => checkPermi(['system:upload:list']))
const recentUploads = computed(() => [
  ...appStore.activeUploads, ...appStore.uploadTasks.filter((item: UploadTask) => !isUploading(item))
].slice(0, 5))

function goTransfers() {
  showTransfers.value = false
  router.push('/tool/uploads')
}

function toggleSideBar(): void {
  appStore.toggleSideBar()
}

function handleCommand(command: string): void {
  switch (command) {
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

function logout(): void {
  ElMessageBox.confirm('确定注销并退出系统吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    userStore.logOut().then(() => {
      location.href = '/index'
    })
  }).catch(() => {
  })
}

const emits = defineEmits(['setLayout'])

function setLayout(): void {
  emits('setLayout')
}

function lockScreen() {
  const currentPath = route.fullPath
  lockStore.lockScreen(currentPath)
  router.push('/lock')
}

async function toggleTheme(event?: MouseEvent): Promise<void> {
  const x = event?.clientX || window.innerWidth / 2
  const y = event?.clientY || window.innerHeight / 2
  const wasDark = settingsStore.isDark

  const isReducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches
  const isSupported = typeof (document as any).startViewTransition === 'function' && !isReducedMotion

  if (!isSupported) {
    settingsStore.toggleTheme()
    return
  }

  try {
    const transition = document.startViewTransition(async () => {
      await new Promise((resolve) => setTimeout(resolve, 10))
      settingsStore.toggleTheme()
      await nextTick()
    })
    await transition.ready

    const endRadius = Math.hypot(Math.max(x, window.innerWidth - x), Math.max(y, window.innerHeight - y))
    const clipPath = [`circle(0px at ${x}px ${y}px)`, `circle(${endRadius}px at ${x}px ${y}px)`]
    document.documentElement.animate(
        {
          clipPath: !wasDark ? [...clipPath].reverse() : clipPath
        }, {
          duration: 200,
          easing: "cubic-bezier(0.4, 0, 0.2, 1)",
          fill: "forwards",
          pseudoElement: !wasDark ? "::view-transition-old(root)" : "::view-transition-new(root)"
        }
    )
    await transition.finished
  } catch (error) {
    console.warn("View transition failed:", error)
    if (settingsStore.isDark === wasDark) settingsStore.toggleTheme()
  }
}
</script>

<style lang="scss" scoped>
.build-label {
  align-self: center;
  flex: none;
  margin-inline: .5rem;
  padding: .15rem .45rem;
  background: color-mix(in srgb, var(--mac-orange) 9%, var(--glass-dense));
  color: var(--mac-orange);
  font-size: .75rem;
  font-weight: 600;
  border-radius: .5rem;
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

.nav3 .hamburger-container {
  display: none;
}

.hamburger-container {
  flex-shrink: 0;
  min-height: 44px;
  justify-content: center;
  border-radius: var(--admin-radius);
  cursor: pointer;

  &:hover {
    background: var(--admin-accent);
    color: var(--admin-active-fg);
  }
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
    background: var(--admin-control-hover);
    box-shadow: var(--admin-control-shadow);
    color: var(--admin-active-fg);
    cursor: pointer;
  }
}

.upload-indicator {
  gap: .28rem;
  color: var(--mac-blue);

  span {
    padding-inline: .34rem;
    border-radius: 1rem;
    background: var(--admin-primary);
    color: white;
    font-size: .7rem;
    line-height: 1.55;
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

@media (max-width: 560px) {
  .navbar {
    gap: var(--admin-space-1);
  }
  .breadcrumb-container {
    display: none;
  }
  .right-menu-item {
    min-width: 44px;
  }
}
</style>
