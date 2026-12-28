<template>
  <!-- #ifdef MP-WEIXIN -->
  <page-meta :page-style="$appearance.pageStyle" :background-color="$appearance.navigationColor">
    <navigation-bar :background-color="$appearance.navigationColor" :front-color="$appearance.dark ? '#ffffff' : '#000000'"/>
  </page-meta>
  <!-- #endif -->
  <mobile-navigation title="关于我们" back>
    <view class="about-container">
      <view class="menu-list">
        <view class="list-cell">
          <image class="logo" :src="appInfo.logo" mode="aspectFit"/>
          <text>{{ appInfo.name }}</text>
        </view>
        <view class="list-cell">
          <text>版本信息</text>
          <text>v{{ appInfo.version }}</text>
        </view>
        <view class="list-cell">
          <text>公司网站</text>
          <uni-link :href="appInfo.site_url" :text="appInfo.site_url" color="var(--btn-blue)" :showUnderLine="false"/>
        </view>
      </view>
    </view>
    <page-feedback/>
  </mobile-navigation>
</template>

<script setup lang="ts">
import type {AppConfig} from '@/config'
import MobileNavigation from '@/components/MobileNavigation.vue'
import PageFeedback from '@/components/PageFeedback.vue'
import {useConfigStore} from '@/store'

const {appInfo}: AppConfig = useConfigStore().config
</script>

<style scoped>
.about-container {
  max-width: 660px;
  margin: auto;
  padding: 16px;
}

.logo {
  width: 40px;
  height: 40px;
  filter: grayscale(1);
  border-radius: 12px;
}

.list-cell + .list-cell {
  justify-content: space-between;
}
</style>
