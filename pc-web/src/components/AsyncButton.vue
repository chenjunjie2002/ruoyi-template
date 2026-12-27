<template>
  <el-button :class="item && ['ui-action', item.tone, {'icon-only': iconOnly}]" :data-action="kind"
             :icon="icon || item?.icon || undefined" :aria-label="iconOnly ? item?.label : undefined"
             :loading="busy || loading" :disabled="disabled || busy || loading" @click="run">
    <template v-if="!iconOnly && ($slots.default || item)" #default>
      <slot>{{ item?.label }}</slot>
    </template>
  </el-button>
</template>

<script setup lang="ts">
import type {ActionStyle} from '@shared/button-actions'
import type {ComputedRef, ModelRef} from 'vue'
import {buttonActions} from '@shared/button-actions'

/** 带防重复触发功能的异步操作按钮配置。 */
interface Props {
  /**
   * 共享按钮动作类型。
   *
   * @see [buttonActions](../../../shared/button-actions.ts)
   */
  kind?: keyof typeof buttonActions
  /** 自定义图标名称。 */
  icon?: string
  /** 是否只显示图标。 */
  iconOnly?: boolean
  /** 触发按钮时执行的任务。 */
  action?: () => unknown
  /** 是否禁用按钮。 */
  disabled?: boolean
  /** 外部传入的等待状态。 */
  loading?: boolean
}
const props: Readonly<Props> = defineProps<Props>()
const item: ComputedRef<ActionStyle | undefined> = computed<ActionStyle | undefined>((): ActionStyle | undefined => {
  const kind: keyof typeof buttonActions | undefined = props.kind
  return kind && buttonActions[kind]
})
const busy: ModelRef<boolean> = defineModel<boolean>('busy', {default: false})

let pending: boolean = false
/**
 * 仅在按钮可用且没有在途操作时执行动作，等待结束后解除忙碌状态。
 *
 * @returns 按钮动作及状态清理任务
 */
async function run(): Promise<void> {
  if (!props.action || pending || busy.value || props.loading || props.disabled) return
  pending = true
  busy.value = true
  try {
    await props.action()
  } catch (error: unknown) {
    // 请求拦截器已提示的业务错误不再上抛为未处理的点击事件。
    if (!(error && typeof error === 'object' && 'notified' in error && error.notified) && error !== 'cancel' && error !== 'close') throw error
  } finally {
    pending = false
    busy.value = false
  }
}
defineExpose({run})
</script>
