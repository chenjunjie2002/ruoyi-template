<template>
  <el-dialog v-bind="$attrs" :model-value="open" append-to-body :before-close="requestClose"
             :close-on-press-escape="!saving" :close-on-click-modal="!saving" @opened="focusFirst">
    <div ref="body" class="edit-body" :inert="saving || undefined" @keydown.enter="enter"
         @keydown.esc.capture="escapeSelect" @submit.prevent>
      <slot/>
    </div>
    <template #footer>
      <div class="dialog-footer">
        <async-button ref="confirm" v-model:busy="saving" type="primary" :action="submit" :loading="busy">确 定</async-button>
        <el-button :disabled="saving" @click="requestClose">取 消</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import {allowDiscard, protectEditor, submitOnEnter} from '@/plugins/modal'

defineOptions({inheritAttrs: false})
const props = defineProps<{record: unknown, selection?: () => unknown[], submit: () => unknown, busy?: boolean}>()
const emit = defineEmits<{cancel: []}>()
const open = defineModel<boolean>({required: true})
const body = ref<HTMLElement>()
const confirm = ref<{run: () => Promise<void>}>()
const saving = ref(false)
// 输入后再清空，空串与后端返回的空值视作同一个空字段。
function snapshot() {
  return JSON.stringify(props.record, (_key, value) => value == null || value === '' ? undefined : value)
}
let original = ''
let tree = ''
watch(open, (visible: boolean) => {
  tree = ''
  original = visible ? snapshot() : ''
}, {immediate: true, flush: 'pre'})

function changed() {
  return open.value && (!!props.busy || snapshot() !== original
    || !!tree && tree !== JSON.stringify(props.selection?.()))
}

function close() {
  open.value = false
  emit('cancel')
}

async function requestClose() {
  if (!saving.value && (!changed() || await allowDiscard())) close()
}

protectEditor(changed, () => saving.value, () => { if (open.value) close() })

function focusFirst() {
  if (props.selection) tree = JSON.stringify(props.selection())
  const fields = body.value?.querySelectorAll<HTMLElement>('input:not([disabled],[readonly],[type=hidden],[type=radio],[type=checkbox]), textarea:not([disabled],[readonly])')
  const target = fields && Array.from(fields as NodeListOf<HTMLElement>).find(el => el.offsetWidth && !el.closest('.el-select,.el-date-editor'))
  target?.focus({preventScroll: true})
}
// Element Plus 的选择器收起后仍会消费 Esc，此时才交给编辑弹窗处理。
function escapeSelect(event: KeyboardEvent) {
  if (event.repeat || event.isComposing || !(event.target instanceof Element)) return
  const select = event.target.closest('.el-select, .el-select-v2, .el-cascader')
  if (!select || select.querySelector('[aria-expanded="true"]')) return
  event.preventDefault()
  event.stopPropagation()
  void requestClose()
}
function enter(event: KeyboardEvent) {
  if (submitOnEnter(event)) confirm.value?.run()
}
</script>
