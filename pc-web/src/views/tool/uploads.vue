<template>
  <div class="app-container upload-center">
    <table-filters ref="filters" v-show="showSearch" resource="uploads" :model="query" @search="search" @reset="reset"/>
    <el-row class="mb8">
      <div class="transfer-counts">
        <el-icon><UploadFilled/></el-icon>
        <span>上传中 <count-value :value="app.activeUploads.length - waiting"/></span>
        <span v-if="waiting">等待 <count-value :value="waiting"/></span>
        <span>已完成 <count-value :value="completed"/></span>
      </div>
      <async-button kind="cancelUpload" :disabled="!selected.some(isUploading)" @click="cancelSelected">取消上传</async-button>
      <async-button kind="clear" :disabled="!completed" @click="clearCompleted">清空已完成</async-button>
      <right-toolbar v-model:showSearch="showSearch" :columns="grid?.columnMenu" :refresh="false"/>
    </el-row>

    <virtual-table :reset-filters="filters?.resetApplied" ref="grid" table-id="tool-uploads" :keywords="applied" row-key="id" external-tools :data="paged"
                   :columns="columns" v-model:selection="selected" :selectable="isUploading">
      <template #name="{row}">
        <div class="file-identity">
          <span class="format-tile" :data-ext="extension(row.name)">{{ extension(row.name) }}</span>
          <span :title="row.name"><match-text :text="row.name" :keyword="applied.name"/></span>
        </div>
      </template>
      <template #size="{row}">{{ fileSizeLabel(row.size) }}</template>
      <template #source="{row}">{{ uploadSources[row.source as UploadSource] }}</template>
      <template #status="{row}">
        <div class="transfer-progress" v-if="isUploading(row)">
          <el-progress :percentage="uploadPercent(row)" :show-text="false" :stroke-width="5"/>
          <span>{{ uploadStatuses[row.status as UploadStatus] }} · {{ formatPercent(uploadPercent(row)) }}</span>
        </div>
        <el-tooltip v-else-if="row.error" :content="row.error" placement="top">
          <el-tag type="danger"><el-icon><WarningFilled/></el-icon> {{ uploadStatuses.failed }}</el-tag>
        </el-tooltip>
        <el-tag v-else :type="row.status === 'done' ? 'success' : row.status === 'interrupted' ? 'warning' : 'info'">
          {{ uploadStatuses[row.status as UploadStatus] }}
        </el-tag>
      </template>
      <template #speed="{row}">{{ row.speed ? fileSizeLabel(row.speed) + '/s' : '—' }}</template>
      <template #remaining="{row}">{{ uploadTimeLeft(row) }}</template>
      <template #createdAt="{row}">{{ parseTime(row.createdAt) }}</template>
      <template #actions="{row}">
        <async-button kind="cancelUpload" v-if="isUploading(row)" title="取消上传" aria-label="取消上传"
                      @click="app.cancelUpload(row)">取消</async-button>
        <template v-else-if="app.needsAvatarCrop(row)">
          <async-button kind="retry" title="前往个人中心重新裁剪头像" aria-label="重新裁剪" :action="recropAvatar">重新裁剪</async-button>
          <async-button kind="remove" title="移除记录" aria-label="移除记录" :action="(): Promise<void> => removeAvatarTask(row)">移除记录</async-button>
        </template>
        <async-button kind="retry" v-else-if="row.status !== 'done'" :title="retryLabel(row)"
                      :aria-label="retryLabel(row)" @click="retry(row)">
          {{ retryLabel(row) }}
        </async-button>
        <async-button kind="detail" v-else-if="row.source === 'resource'" v-hasPermi="['system:file:list']"
                      title="查看" aria-label="查看" :action="(): Promise<MessageHandler | undefined> => showFile(row)">查看</async-button>
        <span v-else>—</span>
      </template>
    </virtual-table>
    <pagination v-show="filtered.length > 0" :total="filtered.length" v-model:page="page"
                v-model:limit="limit" @pagination="selected = []"/>
    <input ref="picker" type="file" hidden @change="reselect"/>
  </div>
</template>

<script setup lang="ts" name="UploadTasks">
import {confirmAction} from '@/plugins/modal'
import {ElMessage, type MessageBoxData, type MessageHandler} from 'element-plus'
import type {ComputedRef, Ref, TemplateRef} from 'vue'
import axios from 'axios'
import {findUploadedFile} from '@/api/system/file'
import CountValue from '@/components/CountValue.vue'
import {formatPercent, parseTime} from '@/utils/ruoyi'
import useAppStore, {fileSizeLabel, isUploading, uploadPercent, uploadSources, uploadStatuses, uploadTimeLeft} from '@/store/modules/app'
import type {FileResource, TableColumn, FilterControls, TableColumnMenu, UploadSource, UploadStatus, UploadTask} from '@/types/api/common'

const app: ReturnType<typeof useAppStore> = useAppStore()
const router: ReturnType<typeof useRouter> = useRouter()
/** 上传任务列表中的文件、进度、状态和操作列。 */
const columns: TableColumn[] = [
  {key: 'selection', weight: .46},
  {key: 'name', title: '文件名称', align: 'left', weight: 2.45},
  {key: 'size', title: '大小', weight: .98},
  {key: 'source', title: '来源', weight: 1.24},
  {key: 'status', title: '上传状态', weight: 1.4},
  {key: 'speed', title: '上传速度', weight: 1.16},
  {key: 'remaining', title: '剩余时间', weight: .98},
  {key: 'createdAt', title: '创建时间', weight: 2.0},
  {key: 'actions', title: '操作', weight: 1.08}
]
const grid: Ref<{columnMenu: TableColumnMenu} | undefined> = ref<{columnMenu: TableColumnMenu}>()
const showSearch: Ref<boolean> = ref<boolean>(true)
const filters: TemplateRef<FilterControls> = useTemplateRef<FilterControls>('filters')
const query: Record<string, string> = reactive<Record<string, string>>({})
const applied: Ref<Record<string, string>> = ref<Record<string, string>>({})
const page: Ref<number> = ref<number>(1)
const limit: Ref<number> = ref<number>(20)
const selected: Ref<UploadTask[]> = ref<UploadTask[]>([])
const picker: Ref<HTMLInputElement | undefined> = ref<HTMLInputElement>()
let retryTask: UploadTask | undefined
let lookup: AbortController | undefined

const waiting: ComputedRef<number> = computed<number>((): number => app.activeUploads.filter((t: UploadTask): boolean => t.status === 'waiting').length)
const completed: ComputedRef<number> = computed<number>((): number => app.uploadTasks.filter((t: UploadTask): boolean => t.status === 'done').length)
const filtered: ComputedRef<UploadTask[]> = computed<UploadTask[]>((): UploadTask[] => app.uploadTasks.filter((task: UploadTask): boolean => {
  const q: Record<string, string> = applied.value
  const created: string = parseTime(task.createdAt) || ''
  return (!q.name || task.name.toLowerCase().includes(q.name.toLowerCase()))
      && (!q.size || task.size === Number(q.size))
      && (!q.source || task.source === q.source)
      && (!q.status || task.status === q.status)
      && (!q.beginCreatedAt || created >= q.beginCreatedAt)
      && (!q.endCreatedAt || created <= q.endCreatedAt)
}))
const paged: ComputedRef<UploadTask[]> = computed<UploadTask[]>((): UploadTask[] => filtered.value.slice((page.value - 1) * limit.value, page.value * limit.value))
watch((): number => filtered.value.length, (count: number): void => {
  page.value = Math.min(page.value, Math.max(1, Math.ceil(count / limit.value)))
})

/**
 * 取文件名最后一段并转换为小写扩展名。
 *
 * @param name - 原始文件名
 * @returns 小写后缀，取不到时为 undefined
 */
function extension(name: string): string | undefined {
  return name.split('.').pop()?.toLowerCase()
}

/** 应用上传记录筛选条件，清空勾选并回到第一页。 */
function search(): void {
  selected.value = []
  applied.value = {...query}
  page.value = 1
}
/** 清空上传记录筛选表单后重新筛选。 */
function reset(): void {
  filters.value?.resetFields()
  search()
}

/**
 * 确认后清空本地已完成的上传记录。
 *
 * @returns 记录清理确认任务
 */
async function clearCompleted(): Promise<void> {
  const confirmed: boolean | MessageBoxData = await confirmAction('清空已完成的上传记录？', '清空已完成', {
    confirmButtonText: '清空', cancelButtonText: '取消', type: 'warning'
  }).catch((): boolean => false)
  if (confirmed) {
    lookup?.abort()
    app.clearCompletedUploads()
  }
}

onDeactivated((): void | undefined => lookup?.abort())
onBeforeUnmount((): void | undefined => lookup?.abort())
/**
 * 定位上传文件并跳转到对应分类，取消上次未完成的定位请求。
 *
 * @param task - 待定位的上传任务
 * @returns 找不到文件或无权查看时返回警告提示句柄
 */
async function showFile(task: UploadTask): Promise<MessageHandler | undefined> {
  lookup?.abort()
  const controller: AbortController = lookup = new AbortController()
  try {
    const file: FileResource | undefined = await findUploadedFile(task, controller.signal)
    if (controller.signal.aborted) return
    if (!file) return ElMessage.warning('文件已删除或无权查看')
    await router.push({path:'/tool/files', query:{fileId:file.fileId, scope:file.trashTime ? 'trash' : undefined}})
  } catch (error: unknown) {
    if (!axios.isCancel(error) && !(error instanceof Error && 'notified' in error && error.notified)) {
      ElMessage.error('文件定位失败，请重试')
    }
  } finally {
    if (controller === lookup) lookup = undefined
  }
}

/** 逐个取消已选上传任务并清空勾选。 */
function cancelSelected(): void {
  for (const item of selected.value) app.cancelUpload(item)
  selected.value = []
}

/**
 * 打开个人中心并提示重新选择原图裁剪头像。
 *
 * @returns 个人中心跳转任务
 */
async function recropAvatar(): Promise<void> {
  await router.push({name: 'Profile', params: {activeTab: 'profile'}})
  ElMessage.info('请点击头像，重新选择原图并裁剪')
}

/**
 * 确认后仅移除浏览器中的头像上传记录，保留文件和当前头像。
 *
 * @param task - 待移除的头像上传任务
 * @returns 记录移除确认任务
 */
async function removeAvatarTask(task: UploadTask): Promise<void> {
  const confirmed: boolean | MessageBoxData = await confirmAction('仅移除此浏览器中的上传记录，已上传的文件和当前头像均会保留。', '移除记录', {
    confirmButtonText: '移除记录', cancelButtonText: '取消', type: 'warning'
  }).catch((): boolean => false)
  if (confirmed) await app.removeAvatarTask(task)
}

/**
 * 按重试时是否需要补选本地文件确定按钮文案。
 *
 * @param task - 待重试的任务
 * @returns 重选文件或重试的提示文字
 */
function retryLabel(task: UploadTask): '重选文件' | '重试' {
  return app.needsUploadFile(task) ? '重选文件' : '重试'
}

/**
 * 需要补充原文件时打开选择器，否则直接重试上传。
 *
 * @param task - 待重试的任务
 * @param file - 重新选择的本地文件
 */
function retry(task: UploadTask, file?: File): void {
  if (!file && app.needsUploadFile(task)) {
    retryTask = task
    picker.value?.click()
    return
  }
  app.retryUpload(task, file).catch((error: Error): void => {
    if (!axios.isCancel(error)) ElMessage.error(error.message)
  })
}

/**
 * 取出重新选择的文件并继续待重试的上传任务。
 *
 * @param event - 文件输入框的变更事件
 */
function reselect(event: Event): void {
  const input: EventTarget | null = event.target
  if (!(input instanceof HTMLInputElement)) return
  const file: File | undefined = input.files?.[0]
  if (file && retryTask) retry(retryTask, file)
  input.value = ''
  retryTask = undefined
}
</script>

<style scoped lang="scss">
.upload-center > .el-row .el-button + .el-button { margin: 0; }
.transfer-counts {
  display: inline-flex;
  align-items: center;
  gap: .8rem;
  margin-inline-end: .5rem;
  font-size: .86rem;
  color: var(--admin-muted);
  strong { margin-left: .25rem; color: var(--admin-fg); font-variant-numeric: tabular-nums; }
  .el-icon { color: var(--admin-primary); font-size: 1.22rem; }
}
.transfer-progress {
  width: 100%;
  display: grid;
  gap: .32rem;
  font-size: .76rem;
  color: var(--admin-primary);
  font-variant-numeric: tabular-nums;
}
</style>
