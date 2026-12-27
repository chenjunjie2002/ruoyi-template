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
        <dt><field-label :label="field.label"/></dt>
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
import type {Ref, ShallowRef, ComputedRef, ModelRef} from 'vue'
import {allowDiscard, protectEditor, submitOnEnter} from '@/plugins/modal'
import {useTableQuery} from '@/utils/ruoyi'
import type {R} from '@/types/api/common'
import {recordFields, type RecordField} from '@shared/table-filters'

defineOptions({inheritAttrs: false})
interface Props {
  record?: unknown
  selection?: () => unknown[]
  submit?: () => unknown
  busy?: boolean
  detail?: Parameters<typeof recordFields>[0]
  detailId?: string
  loadDetail?: (id: string) => Promise<R<unknown>>
  dicts?: Parameters<typeof recordFields>[2]
}
const props: Readonly<Props> = defineProps<Props>()
const {loading, failure, loadTable}: ReturnType<typeof useTableQuery> = useTableQuery()
const inspection: ShallowRef<unknown | undefined> = shallowRef<unknown>()
const fields: ComputedRef<RecordField[]> = computed<RecordField[]>((): RecordField[] => {
  const record: unknown = props.loadDetail ? inspection.value : props.record
  return props.detail && record && typeof record === 'object'
      ? recordFields(props.detail, {...record}, props.dicts) : []
})

// 对话框先打开，查询结果只属于当前弹窗。关闭后晚到的响应不会再次打开它。
function readDetail(): Promise<void> | undefined {
  const {detailId, loadDetail}: typeof props = props
  if (!detailId || !loadDetail) return
  return loadTable<R<unknown>>({}, (): Promise<R<unknown>> => loadDetail(detailId), (result: R<unknown>): void => {
    inspection.value = result.data
  }, (): void => { inspection.value = undefined })
}
watch((): string | undefined => props.detailId, readDetail, {immediate: true})
const emit: (evt: 'cancel') => void = defineEmits<{cancel: []}>()
const open: ModelRef<boolean> = defineModel<boolean>({required: true})
const body: Ref<HTMLElement | undefined> = ref<HTMLElement>()
const confirm: Ref<{run: () => Promise<void>} | undefined> = ref<{run: () => Promise<void>}>()
const saving: Ref<boolean> = ref<boolean>(false)
// 输入后再清空，空串与后端返回的空值视作同一个空字段。
function snapshot(): string {
  return JSON.stringify(props.record, (_key: string, value: unknown): unknown => value == null || value === '' ? undefined : value)
}
const original: Ref<string> = ref<string>('')
const tree: Ref<string> = ref<string>('')
const modified: ComputedRef<boolean> = computed<boolean>((): boolean => !props.detail && open.value &&
  (snapshot() !== original.value || !!tree.value && tree.value !== JSON.stringify(props.selection?.())))
watch(open, (visible: boolean): void => {
  tree.value = ''
  original.value = visible && !props.detail ? snapshot() : ''
}, {immediate: true, flush: 'pre'})

function changed(): boolean {
  return modified.value || !!props.busy && !props.detail && open.value
}

function close(): void {
  open.value = false
  emit('cancel')
}

async function requestClose(): Promise<void> {
  if (!saving.value && (!changed() || await allowDiscard())) close()
}

protectEditor(changed, (): boolean => saving.value, (): void => { if (open.value) close() })

function focusFirst(): void {
  if (props.selection) tree.value = JSON.stringify(props.selection())
  const fields: NodeListOf<HTMLElement> | undefined = body.value?.querySelectorAll<HTMLElement>('input:not([disabled],[readonly],[type=hidden],[type=radio],[type=checkbox]), textarea:not([disabled],[readonly])')
  const target: HTMLElement | undefined = fields && Array.from(fields as NodeListOf<HTMLElement>).find((el: HTMLElement): boolean | 0 => el.offsetWidth && !el.closest('.el-select,.el-date-editor'))
  target?.focus({preventScroll: true})
}
// Element Plus 的选择器收起后仍会消费 Esc，此时才交给编辑弹窗处理。
function escapeSelect(event: KeyboardEvent): void {
  if (event.repeat || event.isComposing || !(event.target instanceof Element)) return
  const select: Element | null = event.target.closest('.el-select, .el-select-v2, .el-cascader')
  if (!select || select.querySelector('[aria-expanded="true"]')) return
  event.preventDefault()
  event.stopPropagation()
  void requestClose()
}
function enter(event: KeyboardEvent): void {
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
