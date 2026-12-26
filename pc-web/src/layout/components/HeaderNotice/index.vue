<template>
  <div>
    <el-popover ref="noticePopover" placement="bottom-end" width="min(25rem, calc(100vw - 2rem))" trigger="hover"
                :show-after="0" :hide-after="200" popper-class="notice-popover" @before-enter="onOpen">
      <!-- 弹出内容 -->
      <div class="notice-header">
        <span class="notice-title">通知公告</span>
        <button type="button" class="notice-mark-all" :disabled="marking || noticeLoading || !unreadCount" @click="markAllRead">全部已读</button>
      </div>
      <div v-if="noticeLoading" class="notice-loading">
        <el-icon class="is-loading">
          <Loading/>
        </el-icon>
        加载中...
      </div>
      <div v-else-if="noticeList.length === 0" class="notice-empty">
        <el-icon style="font-size:24px;display:block;margin-bottom:6px;">
          <Postcard/>
        </el-icon>
        暂无公告
      </div>
      <el-scrollbar v-else max-height="min(58dvh, 25rem)">
        <div v-for="item in noticeList" :key="item.noticeId" class="notice-item" :class="{ 'is-read': item.isRead }"
             @click="previewNotice(item)">
          <el-tag size="small" :type="item.noticeType === '1' ? 'warning' : 'success'" class="notice-tag">
            {{ item.noticeType === '1' ? '通知' : '公告' }}
          </el-tag>
          <span class="notice-item-title">{{ item.noticeTitle }}</span>
          <span class="notice-item-date">{{ item.createTime }}</span>
        </div>
      </el-scrollbar>

      <!-- 触发器 -->
      <template #reference>
        <div class="right-menu-item hover-effect notice-trigger" aria-label="消息通知">
          <svg-icon icon-class="bell"/>
          <span v-if="unreadCount > 0" class="notice-badge">{{ unreadCount }}</span>
        </div>
      </template>
    </el-popover>

    <!-- 预览弹窗 -->
    <notice-detail-view ref="noticeViewRef"/>
  </div>
</template>

<script setup lang="ts">
import {useEventBus} from '@vueuse/core'
import NoticeDetailView from './DetailView.vue'
import {listNoticeTop, markNoticeRead, markNoticeReadAll} from '@/api/system/notice'
import type {SysNotice} from '@/types/api/system/notice'

const noticePopover = useTemplateRef('noticePopover')
const noticeList = ref<SysNotice[]>([])
const unreadCount = ref<number>(0)
const noticeLoading = ref<boolean>(false)
const noticeViewRef = useTemplateRef('noticeViewRef')

let latest = 0
async function loadNoticeTop() {
  const current = ++latest
  noticeLoading.value = true
  try {
    const {data} = await listNoticeTop()
    if (current !== latest) return
    noticeList.value = data.notices
    unreadCount.value = data.unreadCount
  } catch {
    // 刷新失败保留上次成功读取的内容，重新打开时重试。
  } finally {
    if (current === latest) noticeLoading.value = false
  }
}

onMounted(loadNoticeTop)
useEventBus('notice-list-changed').on(loadNoticeTop)
function onOpen() {
  if (!noticeLoading.value) void loadNoticeTop()
}

// 写入确认后从服务端读取未读计数，失败时保持原状态。
const marking = ref(false)
async function markRead(ids: string[], all: boolean) {
  if (marking.value || !ids.length) return
  marking.value = true
  try {
    if (all) await markNoticeReadAll(ids)
    else await markNoticeRead(ids[0])
    await loadNoticeTop()
  } catch {
    // 错误由请求拦截器统一提示。
  } finally {
    marking.value = false
  }
}

async function previewNotice(item: SysNotice) {
  if (!item.noticeId) return
  noticePopover.value?.hide()
  const opened = await noticeViewRef.value?.open(item.noticeId)
  if (opened && !item.isRead) void markRead([item.noticeId], false)
}

function markAllRead() {
  const ids = noticeList.value.filter(item => !item.isRead).map(item => item.noticeId!)
  void markRead(ids, true)
}
</script>

<style lang="scss" scoped>
.notice-trigger {
  display: inline-flex;
  align-items: center;
  gap: .15rem;

  .svg-icon {
    width: 1.2em;
    height: 1.2em;
    vertical-align: -0.2em;
  }

  .notice-badge {

    background: var(--admin-danger);
    color: var(--admin-surface);
    border-radius: 10px;
    font-size: 10px;
    height: 16px;
    line-height: 16px;
    padding: 0 4px;
    min-width: 16px;
    text-align: center;
    white-space: nowrap;
    pointer-events: none;
  }
}

:global(.el-popover.notice-popover) {
  padding: .375rem;
  border-radius: 1rem;
}

.notice-popover .notice-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: .75rem;
  background: var(--glass-sheen), var(--admin-toolbar);
  border-radius: .75rem;
  font-size: var(--admin-font-md);
  font-weight: 600;
  color: var(--admin-fg);
}

.notice-popover .notice-mark-all {
  border: none;
  background: transparent;
  padding: 0;
  font-size: var(--admin-font-sm);
  color: var(--mac-blue);
  font-weight: normal;
  cursor: pointer;
}

.notice-popover .notice-mark-all:disabled {
  color: var(--admin-muted);
  cursor: default;
}

.notice-popover .notice-mark-all:hover:not(:disabled) {
  color: var(--el-color-primary-dark-2);
}

.notice-popover .notice-loading,
.notice-popover .notice-empty {
  padding: 24px;
  text-align: center;
  color: var(--admin-muted);
  font-size: 12px;
  line-height: 1.8;
}

.notice-popover .notice-item {
  display: grid;
  grid-template-columns: auto minmax(0, 1fr);
  align-items: center;
  gap: .125rem .75rem;
  padding: .75rem;
  border-radius: .75rem;
  cursor: pointer;
  transition: background-color .15s;
}

.notice-popover .notice-item:hover {
  background: var(--admin-hover-row);
}

.notice-popover .notice-item.is-read .notice-item-title {
  font-weight: 400;
  color: var(--admin-muted);
}

.notice-popover .notice-tag {
  grid-row: span 2;
}

.notice-popover .notice-item-title {
  font-weight: 600;
  font-size: var(--admin-font-sm);
  color: var(--admin-fg);
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.notice-popover .notice-item-date {
  font-size: .8125rem;
  color: var(--admin-muted);
  overflow-wrap: anywhere;
}
</style>
