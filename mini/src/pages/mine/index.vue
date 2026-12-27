<template>
  <!-- #ifdef MP-WEIXIN -->
  <page-meta :page-style="$appearance.pageStyle" :background-color="$appearance.navigationColor">
    <navigation-bar :background-color="$appearance.navigationColor" :front-color="$appearance.dark ? '#ffffff' : '#000000'"/>
  </page-meta>
  <!-- #endif -->
  <mobile-navigation title="我的" active-tab="/pages/mine/index">
    <view class="mine-container">
      <text v-if="environment" class="environment-label">{{ environment }}</text>
      <view class="menu-list">
        <view class="profile">
          <image-preview class="profile-avatar" :src="user.avatar" alt="修改头像" :preview="false" @activate="open('avatar/index')"/>
          <view class="profile-info" hover-class="touch-wave" @click="open('info/index')">
            <text class="user-name">{{ user.name }}</text>
            <text>个人信息</text>
          </view>
          <uni-icons type="right" size="18" color="var(--admin-primary)" @click="open('info/index')"/>
        </view>
        <view v-for="item in items" :key="item.path" class="list-cell list-cell-arrow" hover-class="touch-wave" @click="open(item.path)">
          <view class="module-icon"><image class="module-glyph" :src="item.icon" mode="aspectFit" aria-hidden="true"/></view>
          <text>{{ item.title }}</text>
        </view>
      </view>
    </view>
    <page-feedback/>
  </mobile-navigation>
</template>

<script setup lang="ts">
import {colorIcon} from '@shared/color-icons'
import MobileNavigation from '@/components/MobileNavigation.vue'
import ImagePreview from '@/components/ImagePreview.vue'
import PageFeedback from '@/components/PageFeedback.vue'
import {environment} from '@/utils/common'
// #ifdef MP-WEIXIN
import {onShow} from '@dcloudio/uni-app'
// #endif
import {useUserStore} from '@/store'
import tab from '@/plugins/tab'

const user: ReturnType<typeof useUserStore> = useUserStore()
/** 个人中心的功能入口及跳转地址。 */
const items: { title: string; icon: string; path: string }[] = [
  {title: '编辑资料', icon: colorIcon('compose'), path: 'info/edit'},
  {title: '修改头像', icon: colorIcon('camera'), path: 'avatar/index'},
  {title: '常见问题', icon: colorIcon('help'), path: 'help/index'},
  {title: '关于我们', icon: colorIcon('documentation'), path: 'about/index'},
  {title: '应用设置', icon: colorIcon('gear'), path: 'setting/index'}
]

/**
 * 打开个人中心下指定的功能页面。
 *
 * @param path - 相对于个人中心的页面路径
 */
function open(path: string): void {
  tab.navigateTo('/pages/mine/' + path)
}
// #ifdef MP-WEIXIN
onShow((): Promise<unknown> => uni.hideTabBar({animation: false}))
// #endif
</script>

<style scoped>
.mine-container {
  max-width: 660px;
  margin: auto;
  padding: 16px;
}

.profile {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 28px 20px;
  border-bottom: 1px solid var(--glass-line);
  color: var(--admin-fg);
}

.profile-avatar {
  flex-shrink: 0;
  width: 64px;
  height: 64px;
  border: 2px solid var(--glass-edge);
  box-shadow: var(--glass-shadow);
  border-radius: 50%;
}

.profile-info {
  flex: 1;
  min-width: 0;
  font-size: 14px;
}

.user-name {
  display: block;
  font-size: 21px;
  font-weight: 600;
  margin-bottom: 4px;
  overflow-wrap: anywhere;
}
</style>
