<template>
  <!-- #ifdef MP-WEIXIN -->
  <page-meta :page-style="$appearance.pageStyle" :background-color="$appearance.navigationColor">
    <navigation-bar :background-color="$appearance.navigationColor" :front-color="$appearance.dark ? '#ffffff' : '#000000'"/>
  </page-meta>
  <!-- #endif -->
  <mobile-navigation title="常见问题" back>
    <view class="help-container">
      <uni-segmented-control style-type="text" active-color="var(--mac-blue)" :current="current" :values="categories" @clickItem="current = $event.currentIndex"/>
      <view class="menu-list">
        <view v-for="item in list[current].childList" :key="item.title"
              class="question list-cell list-cell-arrow" hover-class="touch-wave" @click="handleText(item)">
          {{ item.title }}
        </view>
      </view>
    </view>
    <page-feedback :show-top="showTop"/>
  </mobile-navigation>
</template>

<script setup lang="ts">
import MobileNavigation from '@/components/MobileNavigation.vue'
import PageFeedback from '@/components/PageFeedback.vue'
import {onPageScroll} from '@dcloudio/uni-app'
import {pageTop} from '@/utils/common'
import {ref, type Ref} from 'vue'
import tab from '@/plugins/tab'

const current: Ref<number> = ref<number>(0)
/** 常见问题的分组、标题和解答。 */
const list: { title: string; childList: { title: string; content: string }[] }[] = [{
  title: '若依问题',
  childList: [{
    title: '若依开源吗？',
    content: '开源'
  }, {
    title: '若依可以商用吗？',
    content: '可以'
  }, {
    title: '若依官网地址多少？',
    content: 'http://ruoyi.vip'
  }, {
    title: '若依文档地址多少？',
    content: 'http://doc.ruoyi.vip'
  }]
},
  {
    title: '其他问题',
    childList: [{
      title: '如何退出登录？',
      content: '请点击[我的] - [应用设置] - [退出登录]即可退出登录',
    }, {
      title: '如何修改用户头像？',
      content: '请点击[我的] - [修改头像] - [选择头像] - [提交]即可更换用户头像',
    }, {
      title: '如何修改登录密码？',
      content: '请点击[我的] - [应用设置] - [修改密码]即可修改登录密码',
    }]
  }]
const categories: string[] = list.map((group: { title: string; childList: { title: string; content: string }[] }): string => group.title)

/**
 * 在文本详情页展示帮助条目的标题和内容。
 *
 * @param item - 点选的帮助问题
 */
function handleText(item: {title: string; content: string}): void {
  tab.navigateTo('/pages/common/textview/index?title=' + encodeURIComponent(item.title)
      + '&content=' + encodeURIComponent(item.content))
}

const {visible: showTop, scroll}: ReturnType<typeof pageTop> = pageTop()
onPageScroll(scroll)
</script>

<style scoped>
.help-container {
  max-width: 660px;
  margin: auto;
  padding: 16px;
}

.menu-list {
  margin-top: 16px;
}
</style>
