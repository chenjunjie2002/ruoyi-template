<template>
  <!-- #ifdef MP-WEIXIN -->
  <page-meta :page-style="$appearance.pageStyle" :background-color="$appearance.navigationColor">
    <navigation-bar :background-color="$appearance.navigationColor" :front-color="$appearance.dark ? '#ffffff' : '#000000'"/>
  </page-meta>
  <!-- #endif -->
  <mobile-navigation title="首页" active-tab="/pages/index">
    <view class="home-page">
      <text v-if="environment" class="environment-label">{{ environment }}</text>
      <view class="notices menu-list">
        <view class="notice-heading">
          <view class="module-icon"><image class="module-glyph" :src="colorIcon('notice')" mode="aspectFit" aria-hidden="true"/></view>
          <text>通知公告</text>
          <button v-if="unreadCount" class="mobile-action mark-all" :class="buttonActions.detail.tone"
                  :disabled="reading || loading" @click="markAll">
            <uni-icons type="checkmarkempty" size="18" color="var(--action-tone)"/>全部已读
          </button>
          <uni-badge v-if="unreadCount" :text="unreadCount" type="error"/>
        </view>
        <view v-if="loading" class="page-state">加载中</view>
        <view v-else-if="failed === 'forbidden'" class="page-state">{{ forbiddenMessage }}</view>
        <button v-else-if="failed" class="page-retry mobile-action" :class="buttonActions.refresh.tone" @click="loadNotices">
          <uni-icons :type="buttonActions.refresh.mobileIcon" size="18" color="var(--action-tone)"/>重新加载
        </button>
        <view v-else-if="!notices.length" class="page-state">暂无数据</view>
        <view v-for="item in notices" :key="item.noticeId" class="notice" :class="{ expanded: selectedId === item.noticeId }">
          <view class="notice-row" hover-class="touch-wave" @click="openNotice(item)">
            <view class="notice-info">
              <text class="notice-title">{{ item.noticeTitle }}</text>
              <view class="notice-meta">
                <text v-if="!item.isRead" class="unread">未读</text>
                <text>{{ item.createBy }}</text>
                <text>{{ item.createTime }}</text>
              </view>
            </view>
            <uni-icons :type="selectedId === item.noticeId ? 'up' : 'down'" color="var(--admin-muted)" size="17"/>
          </view>
          <view v-if="selectedId === item.noticeId" class="notice-body">
            <text v-if="reading">加载中</text>
            <rich-text v-else :nodes="content"/>
          </view>
        </view>
      </view>
    </view>
    <page-feedback :show-top="showTop"/>
  </mobile-navigation>
</template>

<script setup lang="ts">
import type {R} from '@/utils/request'
import {colorIcon} from '@shared/color-icons'
import MobileNavigation from '@/components/MobileNavigation.vue'
import {buttonActions} from '@shared/button-actions'
import {loadFailure, pageTop, environment} from '@/utils/common'
import {forbiddenMessage} from '@shared/error-code'
import PageFeedback from '@/components/PageFeedback.vue'
import {onPageScroll} from '@dcloudio/uni-app'
import {ref, type Ref} from 'vue'
import {onPullDownRefresh, onShow} from '@dcloudio/uni-app'
import {getToken} from '@/utils/auth'
import {type NoticeItem, listNoticeTop, markNoticeRead, markNoticeReadAll, workApi, type NoticeDetail} from '@/api/system/work'

const notices: Ref<NoticeItem[]> = ref<NoticeItem[]>([])
const unreadCount: Ref<number> = ref<number>(0)
const selectedId: Ref<string | undefined> = ref<string>()
const content: Ref<string> = ref<string>('')
const loading: Ref<boolean> = ref<boolean>(false)
const reading: Ref<boolean> = ref<boolean>(false)
const failed: Ref<false | ReturnType<typeof loadFailure>> = ref<false | ReturnType<typeof loadFailure>>(false)

/**
 * 登录后刷新首页公告和未读数，并收起先前的公告。
 *
 * @returns 读取公告和更新未读数的任务
 */
async function loadNotices(): Promise<void> {
  if (!getToken() || loading.value || reading.value) return
  loading.value = true
  failed.value = false
  selectedId.value = undefined
  try {
    const {data}: R<{ notices: NoticeItem[]; unreadCount: number }> = await listNoticeTop()
    notices.value = data.notices
    unreadCount.value = data.unreadCount
  } catch (error: unknown) {
    notices.value = []
    unreadCount.value = 0
    failed.value = loadFailure(error)
  } finally {
    loading.value = false
  }
}

/**
 * 切换公告正文的展开状态并处理未读标记。
 *
 * @param item - 点击的公告摘要
 * @returns 公告展示和已读状态更新任务
 */
async function openNotice(item: NoticeItem): Promise<void> {
  if (reading.value || loading.value) return
  if (selectedId.value === item.noticeId) {
    selectedId.value = undefined
    return
  }
  selectedId.value = item.noticeId
  reading.value = true
  try {
    const {data}: R<NoticeDetail> = await workApi.notice.get(item.noticeId)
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

/**
 * 只标记本次展示的未读公告，服务端确认成功后更新徽标。
 *
 * @returns 批量标记任务
 */
async function markAll(): Promise<void> {
  if (reading.value || loading.value) return
  const unread: NoticeItem[] = notices.value.filter((item: NoticeItem): boolean => !item.isRead)
  if (!unread.length) return
  reading.value = true
  try {
    await markNoticeReadAll(unread.map((item: NoticeItem): string => item.noticeId))
    unread.forEach((item: NoticeItem): void => { item.isRead = true })
    unreadCount.value = 0
  } catch {
    // 请求层已提示，保留未读状态供重试。
  } finally {
    reading.value = false
  }
}

onShow(loadNotices)
onPullDownRefresh((): Promise<void> => loadNotices().finally((): void => uni.stopPullDownRefresh()))
// #ifdef MP-WEIXIN
onShow((): Promise<unknown> => uni.hideTabBar({animation: false}))
// #endif

const {visible: showTop, scroll}: ReturnType<typeof pageTop> = pageTop()
onPageScroll(scroll)
</script>

<style scoped lang="scss">
@use '../../../shared/platinum';

.home-page {
  max-width: 760px;
  margin: auto;
  padding: 16px;
}

.notices {
  color: var(--admin-fg);
}

.mark-all { margin-left: auto; font-size: 14px; }

.notice-heading {
  flex-wrap: wrap;
  display: flex;
  align-items: center;
  gap: 10px;
  color: var(--admin-fg);
  padding: 16px 18px;
  border-bottom: 1px solid var(--admin-border);
  font-size: 18px;
  font-weight: 600;
}

.notice {
  margin: 8px;
  padding: 0 14px;
  border-radius: 14px;
}
.notice:not(.expanded) {
  background: var(--glass-inset);
  box-shadow: inset 0 0 0 1px var(--glass-line);
}

.notice-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 15px 0;
}

.notice-info {
  flex: 1;
  min-width: 0;
  overflow-wrap: anywhere;
}

.notice-title {
  font-size: 15px;
  font-weight: 570;
  line-height: 1.6;
}

.notice-meta {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  margin-top: 6px;
  color: var(--admin-muted);
  font-size: 13px;
}

.unread {
  --tag-tone: var(--btn-blue);
  padding: 0 7px;
  @include platinum.tag;
}

.notice-body {
  overflow-wrap: anywhere;
  border-top: 1px solid var(--glass-line);
  padding: 14px 0 18px;
  line-height: 1.8;
}

/* #ifdef H5 */
.notice-body :deep(img) {
  max-width: 100%;
  height: auto;
}

/* #endif */
</style>
