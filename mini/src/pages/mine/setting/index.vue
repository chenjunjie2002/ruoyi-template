<template>
  <!-- #ifdef MP-WEIXIN -->
  <page-meta :page-style="$appearance.pageStyle" :background-color="$appearance.navigationColor">
    <navigation-bar :background-color="$appearance.navigationColor" :front-color="$appearance.dark ? '#ffffff' : '#000000'"/>
  </page-meta>
  <!-- #endif -->
  <view class="setting-container">
    <view class="menu-list">
      <view class="list-cell list-cell-arrow" hover-class="touch-wave" @click="tab.navigateTo('/pages/mine/pwd/index')">
        <view class="module-icon symbol-locked"><uni-icons type="locked" color="#fff" size="19"/></view>
        <text>修改密码</text>
      </view>
      <view class="list-cell">
        <view class="module-icon symbol-color"><uni-icons type="color" color="#fff" size="19"/></view>
        <text>主题模式</text>
        <radio-group class="appearance-choice" @change="$appearance.toggleTheme($event.detail.value)">
          <label :class="{chosen: !$appearance.dark}">
            <radio value="light" :checked="!$appearance.dark"/>浅色
          </label>
          <label :class="{chosen: $appearance.dark}">
            <radio value="dark" :checked="$appearance.dark"/>深色
          </label>
        </radio-group>
      </view>
      <view class="list-cell" hover-class="touch-wave" @click="cleanCache">
        <view class="module-icon symbol-refresh"><uni-icons type="refresh" color="#fff" size="19"/></view>
        <text>清理缓存</text>
      </view>
      <view class="list-cell logout" hover-class="touch-wave" @click="handleLogout">退出登录</view>
    </view>
  </view>
  <page-feedback/>
</template>

<script setup>
import PageFeedback from '@/components/PageFeedback.vue'
import {ref} from 'vue'
import {useUserStore} from '@/store'
import useDictStore from '@/store/modules/dict'
import {showConfirm} from '@/utils/common'
import modal from '@/plugins/modal'
import tab from '@/plugins/tab'

const loggingOut = ref(false)

function cleanCache() {
  useDictStore().cleanDict()
  modal.msgSuccess('清理成功')
}

async function handleLogout() {
  if (loggingOut.value || !(await showConfirm('确定注销并退出系统吗？')).confirm) return
  loggingOut.value = true
  try {
    await useUserStore().logOut()
  } catch (error) {
    modal.msg(error.message || '后端接口连接异常')
  } finally {
    loggingOut.value = false
    tab.reLaunch('/pages/login')
  }
}
</script>

<style scoped>
.setting-container {
  max-width: 660px;
  margin: auto;
  padding: 16px;
}

.logout {
  color: var(--admin-danger);
  justify-content: center;
}
</style>
