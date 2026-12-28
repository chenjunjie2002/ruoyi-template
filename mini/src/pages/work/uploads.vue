<template>
  <!-- #ifdef MP-WEIXIN -->
  <page-meta :page-style="$appearance.pageStyle" :background-color="$appearance.navigationColor">
    <navigation-bar :background-color="$appearance.navigationColor" :front-color="$appearance.dark ? '#ffffff' : '#000000'"/>
  </page-meta>
  <!-- #endif -->
  <mobile-navigation title="上传任务" back fallback-tab="/pages/work/index">
    <view v-if="!authorized" class="page-state">{{ forbiddenMessage }}</view>
    <view v-else class="work-panel">
      <view class="work-tools-row totals" role="status">
        <text>上传中 {{ active.length - waiting }}</text>
        <text v-if="waiting">等待 {{ waiting }}</text>
        <text>已完成 {{ completed }}</text>
      </view>
      <work-filters :key="revision" resource="uploads" :applied="filters" v-model:excluded="excluded" @search="search"/>
      <view class="work-tools-row">
        <button class="mobile-action" :class="buttonActions.cancelUpload.tone" :disabled="!selected.length" @click="cancelSelected">
          <uni-icons :type="buttonActions.cancelUpload.mobileIcon" size="18" color="var(--action-tone)"/>取消上传 ({{ selected.length }})
        </button>
        <button class="mobile-action" :class="buttonActions.clear.tone" :disabled="!completed" @click="clearCompleted">
          <uni-icons :type="buttonActions.clear.mobileIcon" size="18" color="var(--action-tone)"/>清空已完成
        </button>
        <button v-if="available.length" class="mobile-action" :class="buttonActions.all.tone" @click="toggleAll">
          {{ selected.length === available.length ? '清空本页' : '全选本页' }}
        </button>
      </view>
      <view v-if="!result.total" class="page-state">
        <text>{{ filtered ? '没有符合条件的记录' : '暂无上传记录' }}</text>
        <button v-if="filtered" class="mobile-action" :class="buttonActions.reset.tone" @click="reset">重置筛选</button>
      </view>
      <view v-for="task in result.data" :key="task.id" class="work-card">
        <view class="work-tools-row">
          <checkbox-group v-if="isUploading(task)" @change="toggle(task.id)">
            <label class="select"><checkbox :value="task.id" :checked="selected.includes(task.id)"/>{{ task.name }}</label>
          </checkbox-group>
          <text v-else class="name">{{ task.name }}</text>
          <text v-if="!excluded.includes('status')" :class="['status', task.status]">{{ uploadStatuses[task.status] }}</text>
        </view>
        <view class="work-tools-row meta">
          <text v-if="!excluded.includes('source')">{{ uploadSources[task.source] }}</text>
          <text v-if="!excluded.includes('size')">{{ fileSizeLabel(task.size) }}</text>
          <text v-if="!excluded.includes('createdAt')">{{ parseTime(task.createdAt) }}</text>
        </view>
        <view v-if="isUploading(task)">
          <progress :percent="uploadPercent(task)" show-info activeColor="var(--btn-green)" backgroundColor="var(--glass-line)"/>
          <view class="work-tools-row meta">
            <text v-if="!excluded.includes('speed')">上传速度 {{ task.speed ? fileSizeLabel(task.speed) + '/s' : '—' }}</text>
            <text v-if="!excluded.includes('remaining')">剩余时间 {{ uploadTimeLeft(task) }}</text>
          </view>
        </view>
        <text v-if="task.error" class="failed" role="alert">{{ task.error }}</text>
        <view class="work-tools-row">
          <button v-if="isUploading(task)" class="mobile-action" :class="buttonActions.cancelUpload.tone" @click="queue.cancel(task)">
            <uni-icons :type="buttonActions.cancelUpload.mobileIcon" size="18" color="var(--action-tone)"/>取消
          </button>
          <template v-else-if="recrop(task)">
            <button class="mobile-action" :class="buttonActions.retry.tone" @click="tab.navigateTo('/pages/mine/avatar/index')">
              <uni-icons :type="buttonActions.retry.mobileIcon" size="18" color="var(--action-tone)"/>重新裁剪
            </button>
            <button class="mobile-action" :class="buttonActions.remove.tone" @click="removeAvatar(task)">
              <uni-icons :type="buttonActions.remove.mobileIcon" size="18" color="var(--action-tone)"/>移除记录
            </button>
          </template>
          <button v-else-if="task.status !== 'done'" class="mobile-action" :class="buttonActions.retry.tone" :disabled="choosing" @click="retry(task)">
            <uni-icons :type="buttonActions.retry.mobileIcon" size="18" color="var(--action-tone)"/>
            {{ queue.retryInput(task.id) ? '重试' : '重选文件' }}
          </button>
          <button v-else-if="task.source === 'resource' && canView" class="mobile-action" :class="buttonActions.detail.tone"
                  :loading="locating === task.id" :disabled="!!locating" @click="showFile(task)">
            <uni-icons :type="buttonActions.detail.mobileIcon" size="18" color="var(--action-tone)"/>查看
          </button>
        </view>
      </view>
      <uni-pagination v-if="result.total > pageSize" :current="result.pageNum" :total="result.total" :page-size="pageSize" @change="changePage"/>
    </view>
    <page-feedback/>
  </mobile-navigation>
</template>

<script setup lang="ts">
import {computed, ref, watch, type ComputedRef, type Ref} from 'vue'
import {onHide} from '@dcloudio/uni-app'
import {buttonActions} from '@shared/button-actions'
import {forbiddenMessage, isNotified, uploadError} from '@shared/error-code'
import {DEFAULT_PAGINATION, FIRST_PAGE} from '@shared/constants/pagination'
import {uploadSources, uploadStatuses} from '@shared/table-filters'
import type {FileResource, UploadTask} from '@shared/types/system/file'
import {isUploading, uploadPercent, uploadTimeLeft} from '@shared/utils/files'
import {localPage, type LocalPage} from '@shared/utils/pagination'
import {fileSizeLabel, parseTime, toast} from '@/utils/common'
import {matchesUpload} from '@/utils/files'
import {selectFiles, type SelectedFile} from '@/utils/upload'
import {workTools} from '@/utils/constant'
import {findUploadedFile} from '@/api/system/file'
import {useUploads} from '@/store/modules/uploads'
import {ask} from '@/plugins/modal'
import auth from '@/plugins/auth'
import tab from '@/plugins/tab'
import MobileNavigation from '@/components/MobileNavigation.vue'
import PageFeedback from '@/components/PageFeedback.vue'
import WorkFilters from './WorkFilters.vue'

const queue: ReturnType<typeof useUploads> = useUploads()
const authorized: ComputedRef<boolean> = computed<boolean>((): boolean => auth.hasPermi(workTools.uploads.permission))
const canView: ComputedRef<boolean> = computed<boolean>((): boolean => auth.hasPermi(workTools.files.permission))
const revision: Ref<number> = ref<number>(0)
const excluded: Ref<string[]> = ref<string[]>([])
const filters: Ref<Record<string, string>> = ref<Record<string, string>>({})
const filtered: ComputedRef<boolean> = computed<boolean>((): boolean => !!Object.keys(filters.value).length)
const selected: Ref<string[]> = ref<string[]>([])
const page: Ref<number> = ref<number>(FIRST_PAGE)
const pageSize: number = DEFAULT_PAGINATION.pageSize
const locating: Ref<string> = ref<string>('')
const choosing: Ref<boolean> = ref<boolean>(false)
const active: ComputedRef<UploadTask[]> = computed<UploadTask[]>((): UploadTask[] => queue.tasks.filter(isUploading))
const waiting: ComputedRef<number> = computed<number>((): number => active.value.filter((task: UploadTask): boolean => task.status === 'waiting').length)
const completed: ComputedRef<number> = computed<number>((): number => queue.tasks.filter((task: UploadTask): boolean => task.status === 'done').length)
const result: ComputedRef<LocalPage<UploadTask>> = computed<LocalPage<UploadTask>>((): LocalPage<UploadTask> =>
  localPage(queue.tasks.filter((task: UploadTask): boolean => matchesUpload(task, filters.value)), page.value, pageSize))
const available: ComputedRef<string[]> = computed<string[]>((): string[] =>
  result.value.data.filter(isUploading).map((task: UploadTask): string => task.id))

watch(available, (ids: string[]): void => {
  selected.value = selected.value.filter((id: string): boolean => ids.includes(id))
  page.value = result.value.pageNum
})
onHide((): void => { locating.value = '' })

/**
 * 应用筛选条件。
 *
 * @param values - 已提交的筛选值
 */
function search(values: Record<string, string>): void {
  filters.value = values
  changePage({current: FIRST_PAGE})
}

/** 恢复未筛选状态并更新草稿。 */
function reset(): void {
  revision.value++
  search({})
}

/**
 * 本地切页，清除先前勾选。
 *
 * @param event - 目标页码
 */
function changePage(event: {current: number}): void {
  selected.value = []
  page.value = event.current
}

/**
 * 切换当前任务的勾选。
 *
 * @param id - 任务编号
 */
function toggle(id: string): void {
  if (!available.value.includes(id)) return
  selected.value = selected.value.includes(id) ? selected.value.filter((value: string): boolean => value !== id) : [...selected.value, id]
}

/** 全选或清空当前页可取消的任务。 */
function toggleAll(): void {
  selected.value = selected.value.length === available.value.length ? [] : [...available.value]
}

/** 只取消仍在本页传输的勾选任务。 */
function cancelSelected(): void {
  for (const task of result.value.data) if (selected.value.includes(task.id) && isUploading(task)) queue.cancel(task)
  selected.value = []
}

/**
 * 清空本机当前账号已完成的上传记录。
 *
 * @returns 确认完成后的任务
 */
async function clearCompleted(): Promise<void> {
  if (!completed.value || !await ask('清空已完成的上传记录？', '清空已完成', true, '清空')) return
  locating.value = ''
  queue.clear()
}

/**
 * 判断缓存已失效的头像是否需要重新裁剪。
 *
 * @param task - 上传任务
 * @returns 是否已无法直接重试
 */
function recrop(task: UploadTask): boolean {
  return task.source === 'avatar' && !isUploading(task) && task.status !== 'done' && !queue.retryInput(task.id)
}

/**
 * 删除本机失效的头像记录。
 *
 * @param task - 已失效的头像任务
 * @returns 用户确认结果处理任务
 */
async function removeAvatar(task: UploadTask): Promise<void> {
  if (recrop(task) && await ask('仅移除此设备中的上传记录，已上传的文件和当前头像均会保留。', '移除记录', true, '移除记录')) queue.clear(task)
}

/**
 * 会话内复用所选文件，会话外需重新选择。
 *
 * @param task - 需要重试的任务
 * @returns 文件选择和入队任务
 */
async function retry(task: UploadTask): Promise<void> {
  if (choosing.value || isUploading(task) || task.status === 'done' || recrop(task)) return
  choosing.value = true
  const owner: string = queue.owner
  try {
    const item: SelectedFile | undefined = queue.retryInput(task.id) ?? (await selectFiles(true))[0]
    if (item) {
      void queue.enqueue(item, task.source, owner, task).catch((error: unknown): void => {
        if (!isNotified(error)) toast(error instanceof Error ? error.message : uploadError)
      })
    }
  } catch {
    toast('文件选择失败')
  } finally {
    choosing.value = false
  }
}

/**
 * 按原任务定位资源，恢复回收站上下文。
 *
 * @param task - 已完成的独立上传任务
 * @returns 定位和导航结果
 */
async function showFile(task: UploadTask): Promise<void> {
  if (!canView.value || locating.value || task.status !== 'done' || task.source !== 'resource') return
  locating.value = task.id
  try {
    const file: FileResource | undefined = await findUploadedFile(task)
    if (locating.value !== task.id) return
    if (!file) toast('文件已删除或无权查看')
    else await tab.navigateTo('/pages/work/files?fileId=' + encodeURIComponent(file.fileId) + (file.trashTime ? '&scope=trash' : ''))
  } catch (error: unknown) {
    if (!isNotified(error)) toast('文件定位失败，请重试')
  } finally {
    if (locating.value === task.id) locating.value = ''
  }
}
</script>

<style scoped>
.totals { justify-content: space-between; font-size: 15px; font-weight: 600; }
.name, .select { min-width: 0; font-weight: 600; }
.select { display: flex; align-items: center; min-height: 44px; gap: 6px; }
.status, .meta { font-size: 13px; color: var(--admin-muted); }
.meta { margin: 8px 0; }
.failed { color: var(--btn-red); }
.done { color: var(--btn-green); }
</style>
