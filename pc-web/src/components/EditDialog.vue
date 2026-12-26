<template>
  <el-dialog v-bind="$attrs" :model-value="open" append-to-body :before-close="requestClose"
             :close-on-press-escape="!saving" :close-on-click-modal="!saving" @opened="focusFirst">
    <el-skeleton v-if="detail && loading" :rows="4" animated/>
    <div v-else-if="detail && (failure || !fields.length)" class="readonly-state" role="status">
      <span>{{ failure === 'forbidden' ? '无权限访问' : failure ? '加载失败' : '暂无数据' }}</span>
      <async-button v-if="failure === 'failed'" kind="retry" :action="readDetail"/>
    </div>
    <dl v-else-if="detail" class="readonly-fields">
      <div v-for="field in fields" :key="field.key">
        <dt>
          <field-label :label="field.label"/>
        </dt>
        <dd>{{ field.value }}</dd>
      </div>
    </dl>
    <div v-else ref="body" class="edit-body" :inert="saving || undefined" @keydown.enter="enter"
         @keydown.esc.capture="escapeSelect" @submit.prevent>
      <slot/>
    </div>
    <template #footer>
      <div class="dialog-footer">
        <async-button v-if="detail" kind="close" @click="close"/>
        <template v-else>
          <span v-if="!saving && !busy && modified" class="edit-indicator" role="status">未保存</span>
          <async-button kind="cancel" :disabled="saving" @click="requestClose"/>
          <async-button ref="confirm" v-model:busy="saving" kind="confirm" :action="submit" :loading="busy"/>
        </template>
      </div>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import {allowDiscard, protectEditor, submitOnEnter} from '@/plugins/modal'
import {useTableQuery} from '@/utils/ruoyi'
import type {R} from '@/types/api/common'
import {recordFields} from '@shared/table-filters'

defineOptions({inheritAttrs: false})
const props = defineProps<{
  record?: unknown
  selection?: () => unknown[]
  submit?: () => unknown
  busy?: boolean
  detail?: Parameters<typeof recordFields>[0]
  detailId?: string
  loadDetail?: (id: string) => Promise<R<unknown>>
  dicts?: Parameters<typeof recordFields>[2]
}>()
const {loading, failure, loadTable} = useTableQuery()
const inspection = shallowRef<unknown>()
const fields = computed(() => {
  const record = props.loadDetail ? inspection.value : props.record
  return props.detail && record && typeof record === 'object'
      ? recordFields(props.detail, {...record}, props.dicts) : []
})

// 对话框先打开，查询结果只属于当前弹窗。关闭后晚到的响应不会再次打开它。
function readDetail() {
  const {detailId, loadDetail} = props
  if (!detailId || !loadDetail) return
  return loadTable<R<unknown>>({}, () => loadDetail(detailId), result => {
    inspection.value = result.data
  }, () => {
    inspection.value = undefined
  })
}

watch(() => props.detailId, readDetail, {immediate: true})
const emit = defineEmits<{ cancel: [] }>()
const open = defineModel<boolean>({required: true})
const body = ref<HTMLElement>()
const confirm = ref<{ run: () => Promise<void> }>()
const saving = ref(false)

// 输入后再清空，空串与后端返回的空值视作同一个空字段。
function snapshot() {
  return JSON.stringify(props.record, (_key, value) => value == null || value === '' ? undefined : value)
}

const original = ref('')
const tree = ref('')
const modified = computed(() => !props.detail && open.value &&
    (snapshot() !== original.value || !!tree.value && tree.value !== JSON.stringify(props.selection?.())))
watch(open, (visible: boolean) => {
  tree.value = ''
  original.value = visible && !props.detail ? snapshot() : ''
}, {immediate: true, flush: 'pre'})

function changed() {
  return modified.value || !!props.busy && !props.detail && open.value
}

function close() {
  open.value = false
  emit('cancel')
}

async function requestClose() {
  if (!saving.value && (!changed() || await allowDiscard())) close()
}

protectEditor(changed, () => saving.value, () => {
  if (open.value) close()
})

function focusFirst() {
  if (props.selection) tree.value = JSON.stringify(props.selection())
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

<style scoped lang="scss">
@use '../../../shared/platinum';

.edit-indicator {
  @include platinum.edit-indicator;
  margin-inline: .25rem auto;
}

.readonly-state {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 1rem;
  padding: 2rem 0;
  color: var(--admin-muted);
}
</style>
