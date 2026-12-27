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

type WebViewParams = {title?: string; url?: string}
const params: Ref<WebViewParams> = ref<WebViewParams>({})
// #ifdef MP-WEIXIN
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
