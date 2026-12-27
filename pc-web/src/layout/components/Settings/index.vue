<template>
  <el-dialog v-model="showSettings" title="布局设置" append-to-body>
    <el-tabs>
      <el-tab-pane label="菜单导航设置">
        <el-radio-group :model-value="navType" aria-label="菜单导航设置" @change="handleNavType(Number($event))">
          <el-radio :value="1">左侧菜单</el-radio>
          <el-radio :value="2">混合菜单</el-radio>
          <el-radio :value="3">顶部菜单</el-radio>
        </el-radio-group>
      </el-tab-pane>
      <el-tab-pane label="主题风格设置">
        <el-form label-position="top">
          <el-form-item label="外观">
            <el-radio-group :model-value="settingsStore.appearanceMode" @change="changeAppearance">
              <el-radio v-for="item in appearanceModes" :key="item.value" :value="item.value">{{ item.label }}</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="侧栏风格">
            <el-radio-group :model-value="sideTheme" @change="handleTheme(String($event))">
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
              <el-radio :value="true" class="tone-green">是</el-radio>
              <el-radio :value="false" class="tone-red">否</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="持久化标签页">
            <el-radio-group v-model="settingsStore.tagsViewPersist" :disabled="!settingsStore.tagsView">
              <el-radio :value="true" class="tone-green">是</el-radio>
              <el-radio :value="false" class="tone-red">否</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="显示页签图标">
            <el-radio-group v-model="settingsStore.tagsIcon" :disabled="!settingsStore.tagsView">
              <el-radio :value="true" class="tone-green">是</el-radio>
              <el-radio :value="false" class="tone-red">否</el-radio>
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
              <el-radio :value="true" class="tone-green">是</el-radio>
              <el-radio :value="false" class="tone-red">否</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="显示 Logo">
            <el-radio-group v-model="settingsStore.sidebarLogo">
              <el-radio :value="true" class="tone-green">是</el-radio>
              <el-radio :value="false" class="tone-red">否</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="动态标题">
            <el-radio-group v-model="settingsStore.dynamicTitle" @change="dynamicTitleChange">
              <el-radio :value="true" class="tone-green">是</el-radio>
              <el-radio :value="false" class="tone-red">否</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="底部版权">
            <el-radio-group v-model="settingsStore.footerVisible">
              <el-radio :value="true" class="tone-green">是</el-radio>
              <el-radio :value="false" class="tone-red">否</el-radio>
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
import {appearanceModes, isAppearanceMode} from '@shared/constants/appearance'
import type {ComputedRef, Ref} from 'vue'
import modal from '@/plugins/modal'
import useTagsViewStore from '@/store/modules/tagsView'
import useAppStore from '@/store/modules/app'
import useSettingsStore from '@/store/modules/settings'
import usePermissionStore from '@/store/modules/permission'
import {DEFAULT_THEME, handleThemeStyle} from '@/utils/theme'

const appStore: ReturnType<typeof useAppStore> = useAppStore()
const settingsStore: ReturnType<typeof useSettingsStore> = useSettingsStore()
const permissionStore: ReturnType<typeof usePermissionStore> = usePermissionStore()
const showSettings: Ref<boolean> = ref<boolean>(false)
const navType: Ref<number> = ref<number>(settingsStore.navType)
const theme: Ref<string> = ref<string>(settingsStore.theme)
const sideTheme: Ref<string> = ref<string>(settingsStore.sideTheme)
const storeSettings: ComputedRef<typeof settingsStore> = computed<typeof settingsStore>((): typeof settingsStore => settingsStore)
const predefineColors: Ref<string[]> = ref<string[]>([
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

function changeAppearance(mode: string | number | boolean | undefined): void {
  if (isAppearanceMode(mode)) settingsStore.setAppearance(mode)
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
watch(navType, (mode: number, previous: number | undefined): void => {
  // 首次挂载沿用已保存的侧栏状态，主动切换布局时再展开新菜单。
  if (previous !== undefined && mode !== 3) appStore.sidebar.opened = true
  if (mode === 1 || mode === 3) {
    appStore.toggleSideBarHide(mode === 3)
    permissionStore.setSidebarRouters(permissionStore.defaultRoutes)
  }
}, {immediate: true})

function saveSetting(): void {
  modal.loading("正在保存到本地，请稍候...")
  useTagsViewStore().persistViews()
  const layoutSetting: Record<string, string | boolean | number> = {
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
  setTimeout(modal.closeLoading, 1000)
}

function resetSetting(): void {
  useTagsViewStore().clearVisitedViews()
  modal.loading("正在清除设置缓存并刷新，请稍候...")
  localStorage.removeItem("layout-setting")
  setTimeout((): void => {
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
