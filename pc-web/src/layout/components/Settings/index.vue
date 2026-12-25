<template>
  <el-dialog v-model="showSettings" title="布局设置" append-to-body>
    <el-tabs>
      <el-tab-pane label="菜单导航设置">
        <el-radio-group :model-value="navType" aria-label="菜单导航设置" @change="handleNavType">
          <el-radio :value="1">左侧菜单</el-radio>
          <el-radio :value="2">混合菜单</el-radio>
          <el-radio :value="3">顶部菜单</el-radio>
        </el-radio-group>
      </el-tab-pane>
      <el-tab-pane label="主题风格设置">
        <el-form label-position="top">
          <el-form-item label="外观">
            <el-radio-group :model-value="settingsStore.appearanceMode" @change="settingsStore.setAppearance">
              <el-radio value="auto">跟随系统</el-radio>
              <el-radio value="light">浅色</el-radio>
              <el-radio value="dark">深色</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="侧栏风格">
            <el-radio-group :model-value="sideTheme" @change="handleTheme">
              <el-radio value="theme-dark">
                <img class="theme-preview" src="@/assets/images/dark.svg" alt="深色"/>
              </el-radio>
              <el-radio value="theme-light">
                <img class="theme-preview" src="@/assets/images/light.svg" alt="浅色"/>
              </el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="主题颜色">
            <el-color-picker v-model="theme" :predefine="predefineColors" @change="themeChange"/>
          </el-form-item>
        </el-form>
      </el-tab-pane>
      <el-tab-pane label="系统布局配置">
        <el-form label-position="top" class="layout-options">
          <el-form-item label="开启页签">
            <el-radio-group v-model="settingsStore.tagsView">
              <el-radio :value="true">是</el-radio>
              <el-radio :value="false">否</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="持久化标签页">
            <el-radio-group v-model="settingsStore.tagsViewPersist" :disabled="!settingsStore.tagsView"
                            @change="tagsViewPersistChange">
              <el-radio :value="true">是</el-radio>
              <el-radio :value="false">否</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="显示页签图标">
            <el-radio-group v-model="settingsStore.tagsIcon" :disabled="!settingsStore.tagsView">
              <el-radio :value="true">是</el-radio>
              <el-radio :value="false">否</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="标签页样式">
            <el-radio-group v-model="settingsStore.tagsViewStyle" :disabled="!settingsStore.tagsView">
              <el-radio value="card">卡片</el-radio>
              <el-radio value="chrome">谷歌</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="固定 Header">
            <el-radio-group v-model="settingsStore.fixedHeader">
              <el-radio :value="true">是</el-radio>
              <el-radio :value="false">否</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="显示 Logo">
            <el-radio-group v-model="settingsStore.sidebarLogo">
              <el-radio :value="true">是</el-radio>
              <el-radio :value="false">否</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="动态标题">
            <el-radio-group v-model="settingsStore.dynamicTitle" @change="dynamicTitleChange">
              <el-radio :value="true">是</el-radio>
              <el-radio :value="false">否</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="底部版权">
            <el-radio-group v-model="settingsStore.footerVisible">
              <el-radio :value="true">是</el-radio>
              <el-radio :value="false">否</el-radio>
            </el-radio-group>
          </el-form-item>
        </el-form>
      </el-tab-pane>
    </el-tabs>
    <template #footer>
      <async-button kind="reset" @click="resetSetting">重置配置</async-button>
      <async-button kind="save" @click="saveSetting">保存配置</async-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import useAppStore from '@/store/modules/app'
import useSettingsStore from '@/store/modules/settings'
import usePermissionStore from '@/store/modules/permission'
import {DEFAULT_THEME, handleThemeStyle} from '@/utils/theme'

const {proxy} = getCurrentInstance()
const appStore = useAppStore()
const settingsStore = useSettingsStore()
const permissionStore = usePermissionStore()
const showSettings = ref<boolean>(false)
const navType = ref<number>(settingsStore.navType)
const theme = ref<string>(settingsStore.theme)
const sideTheme = ref<string>(settingsStore.sideTheme)
const tagsViewPersist = ref(settingsStore.tagsViewPersist)
const storeSettings = computed(() => settingsStore)
const predefineColors = ref<string[]>([
  DEFAULT_THEME,
  "hsl(245 82% 67%)",
  "hsl(347 77% 60%)",
  "hsl(42 84% 61%)",
  "hsl(231 98% 65%)",
  "hsl(161 90% 43%)",
  "hsl(181 84% 32%)",
  "hsl(211 91% 39%)",
  "hsl(18 89% 40%)",
  "hsl(0 75% 42%)"
])

/** 是否需要dynamicTitle */
function dynamicTitleChange(): void {
  useSettingsStore().setTitle(useSettingsStore().title)
}

function tagsViewPersistChange(val: boolean): void {
  settingsStore.tagsViewPersist = val
  tagsViewPersist.value = val
}

function themeChange(value: string | null): void {
  theme.value = value || DEFAULT_THEME
  settingsStore.theme = theme.value
  handleThemeStyle(theme.value)
}

function handleTheme(val: string): void {
  settingsStore.sideTheme = val
  sideTheme.value = val
}

function handleNavType(val: number): void {
  settingsStore.navType = val
  navType.value = val
}

/** 菜单导航设置 */
watch(() => navType, (val: any) => {
      if (val.value == 1) {
        appStore.sidebar.opened = true
        appStore.toggleSideBarHide(false)
      }
      if (val.value == 2) {
        appStore.sidebar.opened = true
      }
      if (val.value == 3) {
        appStore.sidebar.opened = false
        appStore.toggleSideBarHide(true)
      }
      if ([1, 3].includes(val.value)) {
        permissionStore.setSidebarRouters(permissionStore.defaultRoutes)
      }
    }, {immediate: true, deep: true}
)

function saveSetting(): void {
  proxy.$modal.loading("正在保存到本地，请稍候...")
  if (!tagsViewPersist.value) {
    proxy.$cache.local.remove('tags-view-visited')
  }
  const layoutSetting = {
    "navType": storeSettings.value.navType,
    "tagsView": storeSettings.value.tagsView,
    "tagsIcon": storeSettings.value.tagsIcon,
    "tagsViewStyle": storeSettings.value.tagsViewStyle,
    "tagsViewPersist": storeSettings.value.tagsViewPersist,
    "fixedHeader": storeSettings.value.fixedHeader,
    "sidebarLogo": storeSettings.value.sidebarLogo,
    "dynamicTitle": storeSettings.value.dynamicTitle,
    "footerVisible": storeSettings.value.footerVisible,
    "sideTheme": storeSettings.value.sideTheme,
    "theme": storeSettings.value.theme
  }
  localStorage.setItem("layout-setting", JSON.stringify(layoutSetting))
  setTimeout(proxy.$modal.closeLoading(), 1000)
}

function resetSetting(): void {
  proxy.$cache.local.remove('tags-view-visited')
  proxy.$modal.loading("正在清除设置缓存并刷新，请稍候...")
  localStorage.removeItem("layout-setting")
  setTimeout(() => {
    window.location.reload()
  }, 1000)
}

function openSetting(): void {
  showSettings.value = true
}

defineExpose({
  openSetting
})
</script>

<style lang="scss" scoped>
.layout-options {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(100%, 12rem), 1fr));
  gap: 0 1rem;
}

.theme-preview {
  filter: grayscale(1);
  display: block;
  width: 3rem;
  height: auto;
}
</style>
