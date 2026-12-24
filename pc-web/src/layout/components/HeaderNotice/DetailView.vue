<template>
  <el-dialog v-model="visible" title="公告详情" append-to-body @closed="handleClose" class="notice-detail-dialog">
    <div v-loading="loading" class="notice-detail-dialog__body">
      <div v-if="!detail" class="notice-empty">
        <el-icon>
          <Document/>
        </el-icon>
        <span>暂无数据</span>
      </div>
      <div v-else class="notice-page">
        <div class="notice-type-wrap">
          <span v-if="detail.noticeType === '1'" class="notice-type-tag type-notify">
            <el-icon><Bell/></el-icon> 通知
          </span>
          <span v-else-if="detail.noticeType === '2'" class="notice-type-tag type-announce">
            <el-icon><Message/></el-icon> 公告
          </span>
          <span v-else class="notice-type-tag type-notify">
            <el-icon><Document/></el-icon> 消息
          </span>
        </div>

        <h1 class="notice-title">{{ detail.noticeTitle }}</h1>

        <div class="notice-meta">
          <span class="meta-item">
            <el-icon><User/></el-icon>
            <span>{{ detail.createBy || '—' }}</span>
          </span>
          <span class="meta-item">
            <el-icon><Clock/></el-icon>
            <span>{{ detail.createTime || '—' }}</span>
          </span>
          <span class="meta-item">
            <span :class="['status-dot', isStatusNormal ? 'status-ok' : 'status-off']"></span>
            <span>{{ isStatusNormal ? '正常' : '已关闭' }}</span>
          </span>
        </div>

        <div class="notice-body">
          <div v-if="hasContent" class="notice-content" v-html="detail.noticeContent"/>
          <div v-else class="notice-empty notice-empty--inner">
            <el-icon>
              <Document/>
            </el-icon>
            暂无内容
          </div>
        </div>
      </div>
    </div>
    <template #footer><async-button kind="close" @click="handleClose"/></template>
  </el-dialog>
</template>

<script setup lang="ts">
import {getNotice} from '@/api/system/notice'
import type {SysNotice} from '@/types/api/system/notice'

const visible = ref<boolean>(false)
const loading = ref<boolean>(false)
const detail: Ref<SysNotice | null> = ref<SysNotice | null>(null)

const isStatusNormal = computed<boolean>(() => {
  const status = detail.value && detail.value.status
  return status === '0' || status === 0
})

const hasContent = computed<boolean>(() => {
  const content = detail.value && detail.value.noticeContent
  return content != null && String(content).trim() !== ''
})

function open(payload: any) {
  let id = null
  let preset = null
  if (payload != null && typeof payload === 'object') {
    id = payload.noticeId
    if (payload.noticeContent != null) {
      preset = payload
    }
  } else {
    id = payload
  }
  visible.value = true
  if (preset) {
    detail.value = preset
    return
  }
  if (id == null || id === '') {
    detail.value = null
    return
  }
  loading.value = true
  detail.value = null
  getNotice(id).then(res => {
    detail.value = res.data
  }).catch(() => {
    detail.value = null
  }).finally(() => {
    loading.value = false
  })
}

function handleClose() {
  visible.value = false
  detail.value = null
  loading.value = false
}

defineExpose({
  open
})
</script>

<style lang="scss" scoped>
.notice-page {
  max-width: 760px;
  margin: 0 auto;
  padding: .25rem;
  overflow-wrap: anywhere;

  @media (prefers-reduced-motion: no-preference) {
    animation: notice-fade-up .24s ease both;
  }
}

@keyframes notice-fade-up {
  from {
    opacity: 0;
    transform: translateY(14px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.notice-type-tag {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: .25rem .75rem;
  border-radius: 1rem;
  font-size: var(--admin-font-sm);
  font-weight: 550;
  margin-bottom: .625rem;
}

.type-notify {
  background: var(--notice-tag-notify-bg, #fff8e6);
  color: var(--notice-tag-notify-color, #b7791f);
}

.type-announce {
  background: var(--notice-tag-announce-bg, #e8f5e9);
  color: var(--notice-tag-announce-color, #276749);
}

.notice-title {
  font-size: clamp(1.125rem, 3vw, 1.375rem);
  font-weight: 600;
  color: var(--notice-title-color, #1a202c);
  line-height: 1.45;
  margin: 0 0 .625rem;
}

.notice-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: .375rem 1rem;
  margin-bottom: 1rem;
}

.meta-item {
  display: flex;
  align-items: center;
  gap: 5px;
  font-size: var(--admin-font-sm);
  color: var(--notice-meta-color, #718096);
}

.meta-item .el-icon {
  font-size: var(--admin-font-sm);
  color: var(--notice-meta-icon-color, #a0aec0);
}

.status-dot {
  display: inline-block;
  width: 7px;
  height: 7px;
  border-radius: 50%;
  margin-right: 4px;
}

.status-ok {
  background: var(--el-color-success);
}

.status-off {
  background: var(--el-color-danger);
}

.notice-body {
  background: var(--glass-sheen), var(--notice-body-bg);
  border-radius: .875rem;
  padding: clamp(var(--admin-space-3), 3vw, var(--admin-space-5));
  border: 1px solid var(--glass-edge);
  min-height: 7.5rem;
}

.notice-content {
  font-size: var(--admin-font-md);
  line-height: 1.8;
  color: var(--notice-content-color, #2d3748);
  word-break: break-word;
}

.notice-content :deep(pre) {
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}

.notice-content :deep(p) {
  margin: 0 0 1em;
}

.notice-content :deep(h1),
.notice-content :deep(h2),
.notice-content :deep(h3) {
  font-weight: 700;
  color: var(--notice-title-color, #1a202c);
  margin: 1.4em 0 0.6em;
}

.notice-content :deep(h1) {
  font-size: 18px;
}

.notice-content :deep(h2) {
  font-size: 16px;
}

.notice-content :deep(h3) {
  font-size: 14px;
}

.notice-content :deep(a) {
  color: var(--el-color-primary);
  text-decoration: underline;
}

.notice-content :deep(a:hover) {
  color: var(--el-color-primary-dark-2);
}

.notice-content :deep(img) {
  max-width: 100%;
  height: auto;
  border-radius: var(--admin-radius);
  margin: 8px 0;
}

.notice-content :deep(ul),
.notice-content :deep(ol) {
  padding-left: 20px;
  margin: 0 0 1em;
}

.notice-content :deep(li) {
  margin-bottom: 4px;
}

.notice-content :deep(blockquote) {
  border-left: 3px solid var(--notice-blockquote-border, #cbd5e0);
  margin: 1em 0;
  padding: 6px 16px;
  color: var(--notice-meta-color, #718096);
  background: var(--notice-blockquote-bg, #f7fafc);
}

.notice-content :deep(table) {
  border-collapse: collapse;
  width: 100%;
  margin: 1em 0;
  font-size: 13px;
}

.notice-content :deep(table th),
.notice-content :deep(table td) {
  border: 1px solid var(--notice-table-border, #e2e8f0);
  padding: 7px 12px;
}

.notice-content :deep(table th) {
  background: var(--notice-table-header-bg, #f7fafc);
  font-weight: 600;
}

.notice-empty {
  text-align: center;
  padding: 40px 0;
  color: var(--notice-meta-icon-color, #a0aec0);
  font-size: 13px;
}

.notice-empty .el-icon {
  font-size: 28px;
  display: inline-flex;
  margin-bottom: 10px;
}

.notice-empty--inner {
  padding: 32px 0;
}

.notice-detail-dialog__body {
  min-width: 0;
}
</style>
