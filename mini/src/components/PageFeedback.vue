<template>
  <view v-if="messages.length" class="message-stack" aria-live="polite">
    <view v-for="item in messages" :key="item.id" :class="['feedback-glass', 'feedback-toast', item.type]">
      <uni-icons :type="icons[item.type] || icons.info" size="21" color="var(--tone)" aria-hidden="true"/>
      <text>{{ item.title }}</text>
    </view>
  </view>
  <view v-if="prompt" class="confirm-mask" @touchmove.stop.prevent @click.self="cancel">
    <view ref="dialog" class="feedback-glass confirm-dialog" role="alertdialog" aria-modal="true"
          :aria-label="prompt.title + '。' + prompt.content">
      <text class="confirm-title">{{ prompt.title }}</text>
      <scroll-view class="confirm-message" scroll-y @touchmove.stop>
        <text>{{ prompt.content }}</text>
      </scroll-view>
      <view class="confirm-buttons">
        <button v-if="prompt.showCancel" class="confirm-cancel" tabindex="0" @click="decide(false)">{{ prompt.cancelText }}</button>
        <button class="primary" :class="{destructive: prompt.danger}" tabindex="0" @click="decide(true)">{{ prompt.confirmText }}</button>
      </view>
    </view>
  </view>
  <button v-if="showTop && !prompt" class="feedback-glass page-top" :class="{'above-actions': aboveActions}" aria-label="返回顶部" @click="toTop">
    <uni-icons type="arrow-up" color="var(--admin-primary)" size="22" aria-hidden="true"/>
  </button>
</template>

<script setup lang="ts">
import {messages, prompt, decide, type Prompt} from '@/plugins/modal'
// #ifdef H5
import {nextTick, watch, onBeforeUnmount, ref, type ComponentPublicInstance, type Ref} from 'vue'
// #endif
defineProps({
  /** 是否提供返回顶部按钮。 */
  showTop: Boolean,
  /** 反馈提示是否避开底部操作区。 */
  aboveActions: Boolean
})
/** 页面反馈状态与提示图标的对应关系。 */
const icons: { info: string; success: string; error: string; warning: string } = {info: 'info-filled', success: 'checkbox-filled', error: 'clear', warning: 'info-filled'}

/** 滚动至页首，用户偏好减少动效时直接定位。 */
function toTop(): void {
  let duration: number = 220
  // #ifdef H5
  if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) duration = 0
  // #endif
  uni.pageScrollTo({scrollTop: 0, duration})
}
/** 仅在当前对话框提供取消选项时结束确认。 */
function cancel(): void {
  if (prompt.value?.showCancel) decide(false)
}
// #ifdef H5
const dialog: Ref<HTMLElement | ComponentPublicInstance | undefined> = ref<HTMLElement | ComponentPublicInstance>()
let trigger: HTMLElement | null = null

/**
 * 从当前对话框内查找参与键盘导航的按钮。
 *
 * @returns 按页面顺序排列的可操作按钮
 */
function dialogButtons(): HTMLElement[] {
  const panel: HTMLElement | undefined = dialog.value instanceof HTMLElement ? dialog.value : dialog.value?.$el as HTMLElement | undefined
  if (!panel?.offsetWidth) return []
  return [...panel.querySelectorAll<HTMLElement>('.confirm-buttons uni-button')]
}

/**
 * 处理对话框内的按钮焦点切换和键盘确认，跳过输入法组字。
 *
 * @param event - 对话框键盘事件
 */
function onDialogKey(event: KeyboardEvent): void {
  if (!prompt.value || event.isComposing) return
  const buttons: HTMLElement[] = dialogButtons()
  if (!buttons.length) return
  const current: number = buttons.findIndex((button: HTMLElement): boolean => button === document.activeElement)
  if (event.key === 'Escape') {
    event.preventDefault()
    cancel()
  } else if (event.key === 'Tab') {
    event.preventDefault()
    const index: number = current < 0 ? 0 : (current + (event.shiftKey ? -1 : 1) + buttons.length) % buttons.length
    buttons[index].focus()
  } else if ((event.key === 'Enter' || event.key === ' ') && current >= 0) {
    event.preventDefault()
    if (!event.repeat) buttons[current].click()
  }
}

watch(prompt, async (active: Prompt | null): Promise<void> => {
  document.removeEventListener('keydown', onDialogKey)
  if (!active) {
    const previous: HTMLElement | null = trigger
    trigger = null
    await nextTick()
    if (!prompt.value && previous?.isConnected) previous.focus({preventScroll: true})
    return
  }
  const previous: Element | null = document.activeElement
  await nextTick()
  // 同时挂载的缓存页也能收到弹窗状态，仅当前可见页面接管键盘。
  const [first]: HTMLElement[] = dialogButtons()
  if (!first || active !== prompt.value) return
  trigger = previous instanceof HTMLElement ? previous : null
  document.addEventListener('keydown', onDialogKey)
  first.focus({preventScroll: true})
})
onBeforeUnmount((): void => document.removeEventListener('keydown', onDialogKey))
// #endif
</script>

<style scoped lang="scss">
@use '../../../shared/platinum';

.message-stack, .confirm-mask {
  position: fixed;
  z-index: 10010;
  left: 0;
  right: 0;
  display: grid;
  justify-items: center;
  gap: 10px;
  padding-inline: calc(16px + var(--left-inset)) calc(16px + var(--right-inset));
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
  @include platinum.dew-panel;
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
  box-shadow: var(--dew-rim), 0 24px 70px #05082138;
  width: min(100%, 24rem);
  max-height: 82vh;
  overflow: auto;
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  gap: 14px;
  padding: clamp(16px, 5vw, 24px);
  text-align: center;
  border-radius: 22px;
}
.confirm-title { font-weight: 600; font-size: 18px; }
.confirm-message {
  max-height: 45vh;
  max-height: 45dvh;
  font-size: 15px;
  line-height: 1.6;
  overflow-wrap: anywhere;
}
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
  right: calc(16px + var(--right-inset));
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
