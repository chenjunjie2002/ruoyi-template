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
import useAppStore from '@/store/modules/app'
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
.navbar {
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
  gap: .125rem;
  margin-inline-start: auto;
  flex: none;
}

.right-menu-item {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 36px;
  min-height: 34px;
  border: 0;
  border-radius: var(--admin-radius);
  transition: background-color .18s, color .18s;
  color: var(--admin-fg);
  background: transparent;
  font-size: 17px;

  &.hover-effect:hover {
    background: var(--admin-accent);
    color: var(--admin-active-fg);
    cursor: pointer;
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
