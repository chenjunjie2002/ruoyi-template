<template>
  <!-- #ifdef MP-WEIXIN -->
  <page-meta :page-style="$appearance.pageStyle" :background-color="$appearance.navigationColor">
    <navigation-bar :background-color="$appearance.navigationColor" :front-color="$appearance.dark ? '#ffffff' : '#000000'"/>
  </page-meta>
  <!-- #endif -->
  <view class="mobile-panel">
    <text class="view-content">{{ content }}</text>
  </view>
  <page-feedback :show-top="showTop"/>
</template>

<script setup>
import {ref} from 'vue'
import {onLoad, onPageScroll} from '@dcloudio/uni-app'
import {pageTop} from '@/utils/common'
import PageFeedback from '@/components/PageFeedback.vue'

const content = ref('')
const {visible: showTop, scroll} = pageTop()
onPageScroll(scroll)
onLoad(options => {
  content.value = options.content
  uni.setNavigationBarTitle({title: options.title})
})
</script>

<style scoped>
.view-content {
  overflow-wrap: anywhere;
  font-size: 15px;
  line-height: 1.75;
}
</style>
