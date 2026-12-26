<template>
  <view v-if="messages.length" class="message-stack" aria-live="polite">
    <view v-for="item in messages" :key="item.id" :class="['feedback-glass', 'feedback-toast', item.type]">
      <uni-icons :type="icons[item.type] || icons.info" size="21" color="var(--tone)"/>
      <text>{{ item.title }}</text>
    </view>
  </view>
  <view v-if="prompt" class="confirm-mask" @touchmove.stop.prevent @click.self="cancel">
    <view class="feedback-glass confirm-dialog" role="alertdialog" aria-modal="true" :aria-label="prompt.title">
      <text class="confirm-title">{{ prompt.title }}</text>
      <text class="confirm-message">{{ prompt.content }}</text>
      <view class="confirm-buttons">
        <button v-if="prompt.showCancel" class="confirm-cancel" tabindex="0" @click="decide(false)">取消</button>
        <button class="primary" :class="{destructive: prompt.danger}" tabindex="0" @click="decide(true)">{{ prompt.confirmText }}</button>
      </view>
    </view>
  </view>
  <button v-if="showTop && !prompt" class="feedback-glass page-top" :class="{'above-actions': aboveActions}" aria-label="返回顶部" @click="toTop">
    <uni-icons type="arrow-up" color="var(--admin-primary)" size="22"/>
  </button>
</template>

<script setup lang="ts">
import {messages, prompt, decide} from '@/plugins/modal'
// #ifdef H5
import {nextTick, watch, onBeforeUnmount} from 'vue'
// #endif
defineProps({showTop: Boolean, aboveActions: Boolean})
const icons = {info: 'info-filled', success: 'checkbox-filled', error: 'clear', warning: 'info-filled'}

function toTop() {
  let duration = 220
  // #ifdef H5
  if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) duration = 0
  // #endif
  uni.pageScrollTo({scrollTop: 0, duration})
}
function cancel() {
  if (prompt.value?.showCancel) decide(false)
}
// #ifdef H5
function escape(event: KeyboardEvent) {
  if (event.key === 'Escape') cancel()
}
watch(prompt, async active => {
  document.removeEventListener('keydown', escape)
  if (!active) return
  document.addEventListener('keydown', escape)
  await nextTick()
  const buttons = [...document.querySelectorAll<HTMLElement>('.confirm-buttons uni-button')].filter(button => button.offsetWidth)
  buttons[0]?.focus()
})
onBeforeUnmount(() => document.removeEventListener('keydown', escape))
// #endif
</script>

<style scoped>
.message-stack, .confirm-mask {
  position: fixed;
  z-index: 10010;
  left: 0;
  right: 0;
  display: grid;
  justify-items: center;
  gap: 10px;
  padding-inline: 16px;
  box-sizing: border-box;
}
.message-stack {
  top: calc(var(--mobile-status) + var(--mobile-bar) + 16px);
  pointer-events: none;
}
.feedback-glass {
  color: var(--admin-fg);
  background: var(--glass-sheen), var(--glass-dense);
  border: 1px solid var(--glass-edge);
  box-shadow: var(--glass-shadow);
  box-sizing: border-box;
}
.feedback-toast {
  --tone: var(--btn-blue);
  border-left: 3px solid var(--tone);
  display: flex;
  gap: 9px;
  align-items: center;
  padding: 11px 18px;
  max-width: min(100%, 32rem);
  font-size: 14px;
  line-height: 1.5;
  border-radius: 18px;
  overflow-wrap: anywhere;
}
.feedback-toast.success { --tone: var(--admin-success); }
.feedback-toast.error { --tone: var(--admin-danger); }
.feedback-toast.warning { --tone: var(--admin-warning); }
.confirm-mask {
  z-index: 10000;
  top: 0;
  bottom: 0;
  align-items: center;
  background: var(--modal-veil);
}
.confirm-dialog {
  background: var(--modal-surface);
  box-shadow: var(--glass-rim), 0 24px 70px #05082138;
  width: min(100%, 24rem);
  max-height: 82vh;
  overflow: auto;
  display: grid;
  gap: 14px;
  padding: clamp(16px, 5vw, 24px);
  text-align: center;
  border-radius: 22px;
}
.confirm-title { font-weight: 600; font-size: 18px; }
.confirm-message { font-size: 15px; line-height: 1.6; overflow-wrap: anywhere; }
.confirm-buttons { display: flex; gap: 10px; }
.confirm-buttons button {
  margin: 0;
  flex: 1;
  font-size: 15px;
  min-height: 44px;
  border-radius: 12px;
  box-shadow: var(--control-shadow);
  color: var(--admin-fg);
  background: var(--control-fill);
}
.confirm-buttons .confirm-cancel { background: var(--btn-gray-bg); color: var(--btn-gray); }
.confirm-buttons button.primary { color: var(--btn-primary); background: var(--primary-face); }
.confirm-buttons button.destructive { background: var(--danger-face); color: var(--btn-destructive); }
.confirm-buttons button:focus-visible { outline: 2px solid var(--btn-blue); outline-offset: 2px; }
.page-top {
  position: fixed;
  z-index: 41;
  bottom: calc(var(--mobile-tabs-space) + var(--bottom-inset) + 18px);
  right: 16px;
  margin: 0;
  padding: 0;
  display: grid;
  place-items: center;
  width: 46px;
  height: 46px;
  border-radius: 50%;
}
.page-top.above-actions {
  bottom: calc(var(--bottom-inset) + 82px);
}
</style>
