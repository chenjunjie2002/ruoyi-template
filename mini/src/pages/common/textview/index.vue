<template>
  <!-- #ifdef MP-WEIXIN -->
  <page-meta :page-style="$appearance.pageStyle" :background-color="$appearance.navigationColor">
    <navigation-bar :background-color="$appearance.navigationColor" :front-color="$appearance.dark ? '#ffffff' : '#000000'"/>
  </page-meta>
  <!-- #endif -->
  <mobile-navigation :title="navigationTitle" back>
    <view class="mobile-panel">
      <text class="view-content">{{ content }}</text>
    </view>
    <page-feedback :show-top="showTop"/>
  </mobile-navigation>
</template>

<script setup lang="ts">
import MobileNavigation from '@/components/MobileNavigation.vue'
import {ref, type Ref} from 'vue'
import {onLoad, onPageScroll} from '@dcloudio/uni-app'
import {pageTop} from '@/utils/common'
import PageFeedback from '@/components/PageFeedback.vue'

// H5 的原始路由参数会透传到根组件，不能让未解码的 title 覆盖 onLoad 中的标题。
defineOptions({inheritAttrs: false})
const navigationTitle: Ref<string> = ref<string>('浏览文本')
const content: Ref<string | undefined> = ref<string | undefined>('')
const {visible: showTop, scroll}: ReturnType<typeof pageTop> = pageTop()
onPageScroll(scroll)
onLoad((options: {title?: string; content?: string} = {}): void => {
  content.value = options.content
  navigationTitle.value = options.title || navigationTitle.value
  uni.setNavigationBarTitle({title: navigationTitle.value})
})
</script>

<style scoped>
.view-content {
  overflow-wrap: anywhere;
  font-size: 15px;
  line-height: 1.75;
}
</style>
