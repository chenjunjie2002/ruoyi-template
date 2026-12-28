<template>
  <!-- #ifdef MP-WEIXIN -->
  <page-meta :page-style="$appearance.pageStyle" :background-color="$appearance.navigationColor">
    <navigation-bar :background-color="$appearance.navigationColor" :front-color="$appearance.dark ? '#ffffff' : '#000000'"/>
  </page-meta>
  <!-- #endif -->
  <mobile-navigation title="应用设置" back>
    <view class="setting-container">
      <view class="menu-list">
        <view class="list-cell list-cell-arrow" hover-class="touch-wave" @click="tab.navigateTo('/pages/mine/pwd/index')">
          <view class="module-icon"><image class="module-glyph" :src="colorIcon('locked')" mode="aspectFit" aria-hidden="true"/></view>
          <text>修改密码</text>
        </view>
        <view class="list-cell theme-setting">
          <view class="module-icon"><image class="module-glyph" :src="colorIcon('color')" mode="aspectFit" aria-hidden="true"/></view>
          <text>主题模式</text>
          <radio-group class="appearance-choice" @change="$appearance.toggleTheme($event.detail.value)">
            <label v-for="item in appearanceModes" :key="item.value" :class="{chosen: $appearance.mode === item.value}">
              <radio :value="item.value" :checked="$appearance.mode === item.value"/>{{ item.label }}
            </label>
          </radio-group>
        </view>
        <view class="list-cell setting-action" hover-class="touch-wave" @click="cleanCache">
          <view class="module-icon"><image class="module-glyph" :src="colorIcon('refresh')" mode="aspectFit" aria-hidden="true"/></view>
          <text>清理缓存</text>
        </view>
        <view class="list-cell setting-action logout" hover-class="touch-wave" @click="handleLogout">退出登录</view>
      </view>
    </view>
    <page-feedback/>
  </mobile-navigation>
</template>

<script setup lang="ts">
import {connectionError, isNotified} from '@shared/error-code'
import {colorIcon} from '@shared/color-icons'
import MobileNavigation from '@/components/MobileNavigation.vue'
import {appearanceModes} from '@/store/modules/config'
import PageFeedback from '@/components/PageFeedback.vue'
import {ref, type Ref} from 'vue'
import {useUserStore} from '@/store'
import useDictStore from '@/store/modules/dict'
import {showConfirm} from '@/utils/common'
import modal from '@/plugins/modal'
import tab from '@/plugins/tab'

const loggingOut: Ref<boolean> = ref<boolean>(false)

/** 清空当前字典缓存并显示成功提示。 */
function cleanCache(): void {
  useDictStore().cleanDict()
  modal.msgSuccess('清理成功')
}

/**
 * 确认后注销当前会话并阻止重复注销。
 *
 * @returns 注销和登录页跳转任务
 */
async function handleLogout(): Promise<void> {
  if (loggingOut.value) return
  loggingOut.value = true
  const user: ReturnType<typeof useUserStore> = useUserStore()
  try {
    if (!(await showConfirm('确定注销并退出系统吗？')).confirm) return
    await user.logOut()
  } catch (error: unknown) {
    if (!isNotified(error)) modal.msgError(error instanceof Error ? error.message : connectionError)
  } finally {
    loggingOut.value = false
    if (!user.token) await tab.reLaunch('/pages/login')
  }
}
</script>

<style scoped>
.setting-container {
  max-width: 660px;
  margin: auto;
  padding: 16px;
}

.theme-setting { flex-wrap: wrap; }

.logout {
  color: var(--admin-danger);
  justify-content: center;
}
</style>
