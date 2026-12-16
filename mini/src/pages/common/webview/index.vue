<template>
  <!-- #ifdef MP-WEIXIN -->
  <page-meta :page-style="$appearance.pageStyle" :background-color="$appearance.navigationColor">
    <navigation-bar :background-color="$appearance.navigationColor" :front-color="$appearance.dark ? '#ffffff' : '#000000'"/>
  </page-meta>
  <!-- #endif -->
  <view v-if="params.url">
    <web-view :webview-styles="webviewStyles" :src="`${params.url}`"></web-view>
  </view>
</template>

<script>
export default {
  data() {
    return {
      params: {},
      webviewStyles: {
        progress: {
          color: "#0066ce"
        }
      }
    }
  },
  props: {
    src: {
      type: [String],
      default: null
    }
  },
  onLoad(event) {
    this.params = event
    if (event.title) {
      uni.setNavigationBarTitle({
        title: event.title
      })
    }
  }
}
</script>
