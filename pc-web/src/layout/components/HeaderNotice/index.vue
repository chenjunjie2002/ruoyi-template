<template>
  <div>
    <el-popover ref="noticePopover" placement="bottom-end" width="min(25rem, calc(100vw - 2rem))" trigger="hover"
                :show-after="0" :hide-after="200" popper-class="notice-popover" @before-enter="onOpen"
                @after-enter="focusNotice" @before-leave="expanded = false">
      <section ref="panel" tabindex="-1" aria-label="通知公告" :aria-busy="noticeLoading"
               @keydown.esc.stop.prevent="dismissNotice" @focusout="onFocusOut">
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
          <button v-for="item in noticeList" :key="item.noticeId" type="button" class="notice-item" :class="{ 'is-read': item.isRead }"
                  @click="previewNotice(item)">
            <el-tag size="small" :type="item.noticeType === '1' ? 'warning' : 'success'" class="notice-tag">
              {{ item.noticeType === '1' ? '通知' : '公告' }}
            </el-tag>
            <span class="notice-item-title">{{ item.noticeTitle }}</span>
            <span class="notice-item-date">{{ item.createTime }}</span>
          </button>
        </el-scrollbar>
      </section>

      <!-- 触发器 -->
      <template #reference>
        <button ref="noticeButton" type="button" class="notice-trigger" :aria-expanded="expanded"
                :aria-label="unreadCount ? '消息通知，' + unreadCount + ' 条未读' : '消息通知'">
          <svg-icon icon-class="bell"/>
          <span v-if="unreadCount > 0" class="notice-badge">{{ unreadCount }}</span>
        </button>
      </template>
    </el-popover>

    <!-- 预览弹窗 -->
    <notice-detail-view ref="noticeViewRef"/>
  </div>
</template>

<script setup lang="ts">
import type {TemplateRef, Ref} from 'vue'
import type {SysNoticeTopResult, R} from '@/types'
import {useEventBus} from '@vueuse/core'
import NoticeDetailView from './DetailView.vue'
import {listNoticeTop, markNoticeRead, markNoticeReadAll} from '@/api/system/notice'
import type {SysNotice} from '@/types/api/system/notice'

const panel: Ref<HTMLElement | undefined> = ref<HTMLElement>()
const noticeButton: Ref<HTMLButtonElement | undefined> = ref<HTMLButtonElement>()
const expanded: Ref<boolean> = ref<boolean>(false)
const noticePopover: TemplateRef<{
  /** 关闭顶部通知弹层。 */
  hide(): void
}> = useTemplateRef<{
  /** 关闭顶部通知弹层。 */
  hide(): void
}>('noticePopover')
const noticeList: Ref<SysNotice[]> = ref<SysNotice[]>([])
const unreadCount: Ref<number> = ref<number>(0)
const noticeLoading: Ref<boolean> = ref<boolean>(false)
const noticeViewRef: TemplateRef<InstanceType<typeof NoticeDetailView>> = useTemplateRef<InstanceType<typeof NoticeDetailView>>('noticeViewRef')

let latest: number = 0
/**
 * 加载最新通知摘要与未读数，只接收最近一次请求结果。
 *
 * @returns 通知列表刷新任务
 */
async function loadNoticeTop(): Promise<void> {
  const current: number = ++latest
  noticeLoading.value = true
  try {
    const {data}: R<SysNoticeTopResult> = await listNoticeTop()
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
/** 记录面板展开状态，空闲时刷新通知。 */
function onOpen(): void {
  expanded.value = true
  if (!noticeLoading.value) void loadNoticeTop()
}

// 继承 Popover 的回车和空格触发。鼠标悬停时保留页面原有焦点。
/** 由键盘打开时将焦点移到通知面板。 */
function focusNotice(): void {
  if (noticeButton.value?.matches(':focus-visible')) panel.value?.focus({preventScroll: true})
}

/** 关闭通知弹层并将焦点还给通知按钮。 */
function dismissNotice(): void {
  noticePopover.value?.hide()
  noticeButton.value?.focus({preventScroll: true})
}

/**
 * 当焦点移出通知面板时关闭弹层。
 *
 * @param event - 面板失焦事件
 */
function onFocusOut(event: FocusEvent): void {
  if (event.relatedTarget instanceof Node && !panel.value?.contains(event.relatedTarget)) noticePopover.value?.hide()
}

// 写入确认后从服务端读取未读计数，失败时保持原状态。
const marking: Ref<boolean> = ref<boolean>(false)
/**
 * 提交阅读记录并更新未读状态，避免并发重复提交。
 *
 * @param ids - 待标记的公告编号列表
 * @param all - 是否使用批量标记接口
 * @returns 已读标记和状态更新任务
 */
async function markRead(ids: string[], all: boolean): Promise<void> {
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

/**
 * 关闭摘要面板，成功打开详情后标记为已读。
 *
 * @param item - 被点击的公告
 * @returns 公告查看和阅读记录更新任务
 */
async function previewNotice(item: SysNotice): Promise<void> {
  if (!item.noticeId) return
  noticePopover.value?.hide()
  const opened: boolean | undefined = await noticeViewRef.value?.open(item.noticeId)
  if (opened && !item.isRead) void markRead([item.noticeId], false)
}

/** 把当前摘要中未读的公告批量标记为已读。 */
function markAllRead(): void {
  const ids: string[] = noticeList.value.filter((item: SysNotice): boolean => !item.isRead).map((item: SysNotice): string => item.noticeId!)
  void markRead(ids, true)
}
</script>

<style lang="scss" scoped>
@use '../../../../../shared/platinum';

.notice-trigger {
  display: inline-flex;
  align-items: center;
  gap: .15rem;
  min-height: 35px;
  min-width: 35px;
  justify-content: center;
  border: 0;
  padding: 0;
  background: transparent;
  color: inherit;
  font: inherit;
  border-radius: inherit;
  cursor: pointer;

  .svg-icon {
    width: 1.2em;
    height: 1.2em;
    vertical-align: -0.2em;
  }

  .notice-badge {
    --tag-tone: var(--btn-red);
    height: 16px;
    line-height: 14px;
    padding: 0 4px;
    min-width: 16px;
    text-align: center;
    white-space: nowrap;
    pointer-events: none;
    @include platinum.tag;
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
  padding: .2rem .45rem;
  font-size: var(--admin-font-sm);
  color: var(--btn-blue);
  font-weight: normal;
  cursor: pointer;
}

.notice-popover .notice-mark-all:disabled {
  color: var(--admin-muted);
  cursor: default;
}

.notice-popover .notice-mark-all:hover:not(:disabled) {
  @include platinum.liquid-hover;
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
  width: 100%;
  border: 0;
  background: transparent;
  text-align: left;
  font: inherit;
  align-items: center;
  gap: .125rem .75rem;
  padding: .75rem;
  border-radius: .75rem;
  cursor: pointer;
  transition: background-color .15s;
}

.notice-popover .notice-item:hover {
  @include platinum.liquid-hover(.75rem) { @include platinum.liquid-card; }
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
