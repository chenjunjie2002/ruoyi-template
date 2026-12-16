<template>
  <div>
    <el-popover ref="noticePopover" placement="bottom-end" width="min(25rem, calc(100vw - 2rem))" trigger="manual" v-model:visible="noticeVisible"
                popper-class="notice-popover">
      <!-- 弹出内容 -->
      <div class="notice-header">
        <span class="notice-title">通知公告</span>
        <span class="notice-mark-all" @click="markAllRead">全部已读</span>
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
        <div class="right-menu-item hover-effect notice-trigger" @mouseenter="onNoticeEnter"
             @mouseleave="onNoticeLeave">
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
import NoticeDetailView from './DetailView.vue'
import {listNoticeTop, markNoticeRead, markNoticeReadAll} from '@/api/system/notice'
import type {SysNotice} from '@/types/api/system/notice'

interface PopperElement extends HTMLElement {
  _noticeBound?: boolean
}

const noticePopover = ref<InstanceType<typeof import('element-plus')['ElPopover']> | null>(null)
const noticeList = ref<SysNotice[]>([])
const unreadCount = ref<number>(0)
const noticeLoading = ref<boolean>(false)
const noticeVisible = ref<boolean>(false)
const noticeLeaveTimer = ref<ReturnType<typeof setTimeout> | null>(null)
const {proxy} = getCurrentInstance()

// 加载顶部公告列表
function loadNoticeTop(): void {
  noticeLoading.value = true
  listNoticeTop().then(res => {
    noticeList.value = res.data || []
    unreadCount.value = res.unreadCount !== undefined ? res.unreadCount : noticeList.value.filter((n: SysNotice) => !n.isRead).length
  }).finally(() => {
    noticeLoading.value = false
  })
}

onMounted(() => loadNoticeTop())

// 鼠标移入铃铛区域
function onNoticeEnter(): void {
  clearTimeout(noticeLeaveTimer.value ?? undefined)
  noticeVisible.value = true
  nextTick(() => {
    const popper = (noticePopover.value as any)?.popperRef?.contentRef as PopperElement | undefined
    if (popper && !popper._noticeBound) {
      popper._noticeBound = true
      popper.addEventListener('mouseenter', () => clearTimeout(noticeLeaveTimer.value ?? undefined))
      popper.addEventListener('mouseleave', () => {
        noticeLeaveTimer.value = setTimeout(() => {
          noticeVisible.value = false
        }, 100)
      })
    }
  })
}

// 鼠标离开铃铛区域
function onNoticeLeave(): void {
  noticeLeaveTimer.value = setTimeout(() => {
    noticeVisible.value = false
  }, 150)
}

// 预览公告详情
function previewNotice(item: SysNotice): void {
  if (!item.isRead) {
    markNoticeRead(item.noticeId!).catch(() => {
    })
    const idx = noticeList.value.indexOf(item)
    if (idx !== -1) noticeList.value[idx] = {...item, isRead: true}
    unreadCount.value = Math.max(0, unreadCount.value - 1)
  }
  proxy.$refs["noticeViewRef"].open(item.noticeId)
}

// 全部已读
function markAllRead(): void {
  const ids = noticeList.value.map((n: SysNotice) => n.noticeId).join(',')
  if (!ids) return
  markNoticeReadAll(ids).catch(() => {
  })
  noticeList.value = noticeList.value.map((n: SysNotice) => ({...n, isRead: true}))
  unreadCount.value = 0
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
  font-size: var(--admin-font-sm);
  color: var(--mac-blue);
  font-weight: normal;
  cursor: pointer;
}

.notice-popover .notice-mark-all:hover {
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
  border-radius: 1rem;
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
