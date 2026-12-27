<template>
  <!-- #ifdef MP-WEIXIN -->
  <page-meta :page-style="$appearance.pageStyle" :background-color="$appearance.navigationColor">
    <navigation-bar :background-color="$appearance.navigationColor" :front-color="$appearance.dark ? '#ffffff' : '#000000'"/>
  </page-meta>
  <web-view v-if="params.url" :src="params.url" :webview-styles="webviewStyles"/>
  <!-- #endif -->
  <!-- #ifdef H5 -->
  <mobile-navigation :title="params.title || '浏览网页'" back auth>
    <view v-if="params.url" class="browser-content">
      <web-view :src="params.url" :fullscreen="false" style="width: 100%; height: 100%"/>
    </view>
  </mobile-navigation>
  <!-- #endif -->
</template>

<script setup lang="ts">
import {ref, type Ref} from 'vue'
import {onLoad} from '@dcloudio/uni-app'
// #ifdef H5
import MobileNavigation from '@/components/MobileNavigation.vue'
// #endif

/** 内嵌网页打开时接收的页面参数。 */
type WebViewParams = {
  /** 网页导航标题。 */
  title?: string;
  /** 需要加载的网页地址。 */
  url?: string
}
const params: Ref<WebViewParams> = ref<WebViewParams>({})
// #ifdef MP-WEIXIN
/** 内嵌网页加载进度条样式。 */
const webviewStyles: { progress: { color: string } } = {progress: {color: '#747476'}}
// #endif
onLoad((options: WebViewParams = {}): void => {
  params.value = options
  if (options.title) uni.setNavigationBarTitle({title: options.title})
})
</script>

<style scoped>
/* #ifdef H5 */
.browser-content {
  margin-top: 6px;
  height: calc(100vh - var(--mobile-status) - var(--mobile-bar) - 12px - var(--bottom-inset));
  height: calc(100dvh - var(--mobile-status) - var(--mobile-bar) - 12px - var(--bottom-inset));
}
.browser-content :deep(iframe) { display: block; border: 0; }
/* #endif */
</style>
