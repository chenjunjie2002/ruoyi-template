<template>
  <!-- #ifdef MP-WEIXIN -->
  <page-meta :page-style="$appearance.pageStyle" :background-color="$appearance.navigationColor">
    <navigation-bar :background-color="$appearance.navigationColor" :front-color="$appearance.dark ? '#ffffff' : '#000000'"/>
  </page-meta>
  <!-- #endif -->
  <view class="mobile-panel">
    <text class="view-content">{{ content }}</text>
  </view>
</template>

<script>
export default {
  data() {
    return {
      title: '',
      content: ''
    }
  },
  onLoad(options) {
    this.content = options.content
    uni.setNavigationBarTitle({
      title: options.title
    })
  }
}
</script>

<style scoped>
.view-content {
  overflow-wrap: anywhere;
  font-size: 15px;
  line-height: 1.75;
}
</style>
