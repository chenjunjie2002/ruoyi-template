<template>
  <view class="home-page">
    <view class="notices">
      <view class="notice-heading">
        <uni-icons type="notification" color="#99eafc" size="24" />
        <text>通知公告</text>
        <uni-badge v-if="unreadCount" :text="unreadCount" type="error" />
      </view>
      <view v-if="loading" class="page-state">加载中</view>
      <button v-else-if="failed" class="page-retry" @click="loadNotices">重新加载</button>
      <view v-else-if="!notices.length" class="page-state">暂无数据</view>
      <view v-for="item in notices" :key="item.noticeId" class="notice">
        <view class="notice-row" @click="openNotice(item)">
          <view class="notice-info">
            <text class="notice-title">{{ item.noticeTitle }}</text>
            <view class="notice-meta">
              <text v-if="!item.isRead" class="unread">未读</text>
              <text>{{ item.createBy }}</text>
              <text>{{ item.createTime }}</text>
            </view>
          </view>
          <uni-icons :type="selectedId === item.noticeId ? 'up' : 'down'" color="#697e9a" size="17" />
        </view>
        <view v-if="selectedId === item.noticeId" class="notice-body">
          <text v-if="reading">加载中</text>
          <rich-text v-else :nodes="content" />
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
  import { ref } from 'vue'
  import { onShow, onPullDownRefresh } from '@dcloudio/uni-app'
  import { getToken } from '@/utils/auth'
  import { workApi, listNoticeTop, markNoticeRead } from '@/api/system/work'

  const notices = ref([])
  const unreadCount = ref(0)
  const selectedId = ref()
  const content = ref('')
  const loading = ref(false)
  const reading = ref(false)
  const failed = ref(false)

  async function loadNotices() {
    if (!getToken() || loading.value) return
    loading.value = true
    failed.value = false
    selectedId.value = undefined
    try {
      const result = await listNoticeTop()
      notices.value = result.data
      unreadCount.value = result.unreadCount
    } catch {
      notices.value = []
      unreadCount.value = 0
      failed.value = true
    } finally {
      loading.value = false
    }
  }

  async function openNotice(item) {
    if (reading.value) return
    if (selectedId.value === item.noticeId) {
      selectedId.value = undefined
      return
    }
    selectedId.value = item.noticeId
    reading.value = true
    try {
      const { data } = await workApi.notice.get(item.noticeId)
      if (selectedId.value !== item.noticeId) return
      content.value = data.noticeContent
      if (!item.isRead) {
        await markNoticeRead(item.noticeId)
        if (selectedId.value !== item.noticeId) return
        item.isRead = true
        unreadCount.value = Math.max(0, unreadCount.value - 1)
      }
    } catch {
      selectedId.value = undefined
    } finally {
      reading.value = false
    }
  }

  onShow(loadNotices)
  onPullDownRefresh(() => loadNotices().finally(() => uni.stopPullDownRefresh()))
</script>

<style scoped>
  .home-page {
    max-width: 760px;
    margin: auto;
    padding: 16px;
    padding-top: calc(16px + var(--status-bar-height));
  }
  .notices {
    border: 1px solid #e0e8f3;
    border-radius: 18px;
    overflow: hidden;
    background: white;
    color: #162d4d;
  }
  .notice-heading {
    background: linear-gradient(115deg, #102d61, #175ac3 70%, #087e9e);
    display: flex;
    align-items: center;
    gap: 10px;
    color: #fff;
    padding: 24px 20px;
    font-size: 18px;
    font-weight: 600;
  }
  .notice { padding: 0 18px; }
  .notice + .notice { border-top: 1px solid #eaf0f7; }
  .notice-row { display: flex; align-items: center; gap: 12px; padding: 18px 0; }
  .notice-info { flex: 1; min-width: 0; overflow-wrap: anywhere; }
  .notice-title { font-size: 16px; font-weight: 600; line-height: 1.6; }
  .notice-meta {
    display: flex;
    gap: 10px;
    flex-wrap: wrap;
    margin-top: 8px;
    color: #526a85;
    font-size: 13px;
  }
  .unread { color: #175cc6; font-weight: 600; }
  .notice-body { overflow-wrap: anywhere; padding-bottom: 22px; line-height: 1.8; }
  /* #ifdef H5 */
  .notice-body :deep(img) { max-width: 100%; height: auto; }
  /* #endif */
</style>
