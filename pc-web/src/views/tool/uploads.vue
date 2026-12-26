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
          <async-button kind="remove" title="移除记录" aria-label="移除记录" :action="() => removeAvatarTask(row)">移除记录</async-button>
        </template>
        <async-button kind="retry" v-else-if="row.status !== 'done'" :title="retryLabel(row)"
                      :aria-label="retryLabel(row)" @click="retry(row)">
          {{ retryLabel(row) }}
        </async-button>
        <async-button kind="detail" v-else-if="row.source === 'resource'" v-hasPermi="['system:file:list']"
                      title="查看" aria-label="查看" :action="() => showFile(row)">查看</async-button>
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
import {ElMessage} from 'element-plus'
import axios from 'axios'
import {findUploadedFile} from '@/api/system/file'
import CountValue from '@/components/CountValue.vue'
import {formatPercent, parseTime} from '@/utils/ruoyi'
import useAppStore, {fileSizeLabel, isUploading, uploadPercent, uploadSources, uploadStatuses, uploadTimeLeft} from '@/store/modules/app'
import type {TableColumnMenu, UploadSource, UploadStatus, UploadTask} from '@/types/api/common'

const app = useAppStore()
const router = useRouter()
const columns = [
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
const grid = ref<{columnMenu: TableColumnMenu}>()
const showSearch = ref(true)
const filters = useTemplateRef('filters')
const query = reactive<Record<string, string>>({})
const applied = ref<Record<string, string>>({})
const page = ref(1)
const limit = ref(20)
const selected = ref<UploadTask[]>([])
const picker = ref<HTMLInputElement>()
let retryTask: UploadTask | undefined
let lookup: AbortController | undefined

const waiting = computed(() => app.activeUploads.filter((t: UploadTask) => t.status === 'waiting').length)
const completed = computed(() => app.uploadTasks.filter((t: UploadTask) => t.status === 'done').length)
const filtered = computed(() => app.uploadTasks.filter((task: UploadTask) => {
  const q = applied.value
  const created = parseTime(task.createdAt) || ''
  return (!q.name || task.name.toLowerCase().includes(q.name.toLowerCase()))
      && (!q.size || task.size === Number(q.size))
      && (!q.source || task.source === q.source)
      && (!q.status || task.status === q.status)
      && (!q.beginCreatedAt || created >= q.beginCreatedAt)
      && (!q.endCreatedAt || created <= q.endCreatedAt)
}))
const paged = computed(() => filtered.value.slice((page.value - 1) * limit.value, page.value * limit.value))
watch(() => filtered.value.length, (count: number) => {
  page.value = Math.min(page.value, Math.max(1, Math.ceil(count / limit.value)))
})

function extension(name: string) {
  return name.split('.').pop()?.toLowerCase()
}

function search() {
  selected.value = []
  applied.value = {...query}
  page.value = 1
}
function reset() {
  filters.value?.resetFields()
  search()
}

async function clearCompleted() {
  const confirmed = await confirmAction('清空已完成的上传记录？', '清空已完成', {
    confirmButtonText: '清空', cancelButtonText: '取消', type: 'warning'
  }).catch(() => false)
  if (confirmed) {
    lookup?.abort()
    app.clearCompletedUploads()
  }
}

onDeactivated(() => lookup?.abort())
onBeforeUnmount(() => lookup?.abort())
async function showFile(task: UploadTask) {
  lookup?.abort()
  const controller = lookup = new AbortController()
  try {
    const file = await findUploadedFile(task, controller.signal)
    if (controller.signal.aborted) return
    if (!file) return ElMessage.warning('文件已删除或无权查看')
    await router.push({path:'/tool/files', query:{fileId:file.fileId, scope:file.trashTime ? 'trash' : undefined}})
  } catch (error) {
    if (!axios.isCancel(error) && !(error instanceof Error && 'notified' in error && error.notified)) {
      ElMessage.error('文件定位失败，请重试')
    }
  } finally {
    if (controller === lookup) lookup = undefined
  }
}

function cancelSelected() {
  for (const item of selected.value) app.cancelUpload(item)
  selected.value = []
}

async function recropAvatar() {
  await router.push({name: 'Profile', params: {activeTab: 'profile'}})
  ElMessage.info('请点击头像，重新选择原图并裁剪')
}

async function removeAvatarTask(task: UploadTask) {
  const confirmed = await confirmAction('仅移除此浏览器中的上传记录，已上传的文件和当前头像均会保留。', '移除记录', {
    confirmButtonText: '移除记录', cancelButtonText: '取消', type: 'warning'
  }).catch(() => false)
  if (confirmed) await app.removeAvatarTask(task)
}

function retryLabel(task: UploadTask) {
  return app.needsUploadFile(task) ? '重选文件' : '重试'
}

function retry(task: UploadTask, file?: File) {
  if (!file && app.needsUploadFile(task)) {
    retryTask = task
    picker.value?.click()
    return
  }
  app.retryUpload(task, file).catch((error: Error) => {
    if (!axios.isCancel(error)) ElMessage.error(error.message)
  })
}

function reselect(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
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
