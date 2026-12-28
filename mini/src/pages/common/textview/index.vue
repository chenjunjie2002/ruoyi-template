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
/**
 * 微信端读取详情参数时还原标题与正文，H5 路由已解码。
 *
 * @param value - 帮助页传入的参数
 * @returns 供界面展示的内容，错误转义保留原文
 */
function textValue(value: string = ''): string {
  // #ifdef MP-WEIXIN
  try {
    return decodeURIComponent(value)
  } catch {
    return value
  }
  // #endif
  // #ifdef H5
  return value
  // #endif
}

onLoad((options: {title?: string; content?: string} = {}): void => {
  content.value = textValue(options.content)
  navigationTitle.value = textValue(options.title) || navigationTitle.value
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
