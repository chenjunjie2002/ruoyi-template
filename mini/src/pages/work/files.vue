<template>
  <!-- #ifdef MP-WEIXIN -->
  <page-meta :page-style="$appearance.pageStyle" :background-color="$appearance.navigationColor">
    <navigation-bar :background-color="$appearance.navigationColor" :front-color="$appearance.dark ? '#ffffff' : '#000000'"/>
  </page-meta>
  <!-- #endif -->
  <mobile-navigation title="文件资源中心" back fallback-tab="/pages/work/index">
    <view v-if="!authorized" class="page-state">{{ forbiddenMessage }}</view>
    <view v-else class="work-panel">
      <view class="work-tools-row">
        <view class="selector">
          <uni-data-select :localdata="categories" :model-value="scope" :clear="false" :disabled="busy" @change="switchScope"/>
        </view>
        <button class="mobile-action" :class="buttonActions.refresh.tone" :disabled="syncing || busy" :loading="syncing" @click="refresh">
          <uni-icons v-if="!syncing" :type="buttonActions.refresh.mobileIcon" size="18" color="var(--action-tone)"/>刷新
        </button>
        <button class="mobile-action" :class="buttonActions.columns.tone" :aria-pressed="gallery" @click="gallery = !gallery">
          <uni-icons :type="gallery ? 'list' : 'image'" size="18" color="var(--action-tone)"/>{{ gallery ? '列表' : '缩略图' }}
        </button>
      </view>
      <work-filters :key="revision" resource="files" :applied="filters" :trash="trash" :loading="busy || loading"
                    v-model:excluded="excluded" @search="search">
        <button v-if="!trash && can('upload')" class="mobile-action" :class="buttonActions.upload.tone"
                :disabled="!configured || selecting" @click="choose">
          <uni-icons :type="buttonActions.upload.mobileIcon" size="18" color="var(--action-tone)"/>上传文件
        </button>
        <button v-if="canViewTasks" class="mobile-action" :class="buttonActions.detail.tone" @click="tab.navigateTo('/pages/work/uploads')">
          <uni-icons type="list" size="18" color="var(--action-tone)"/>上传任务
        </button>
      </work-filters>
      <view v-if="!configured && can('upload')" role="status">文件存储配置不完整</view>
      <view class="work-tools-row">
        <view class="selector">
          <uni-data-select :model-value="sort" :localdata="sorts" :clear="false" :disabled="busy" @change="orderBy"/>
        </view>
        <button class="mobile-action" :class="buttonActions.sort.tone" :disabled="busy" @click="orderBy(sort)">
          <uni-icons :type="buttonActions.sort.mobileIcon" size="18" color="var(--action-tone)"/>{{ ascending ? '升序' : '降序' }}
        </button>
        <text class="count">共 {{ total }} 个</text>
      </view>
      <view v-if="rows.length && available.length" class="work-tools-row">
        <button class="mobile-action" :class="buttonActions.all.tone" :disabled="busy" @click="toggleAll">
          {{ selected.length === available.length ? '清空本页' : '全选本页' }} ({{ selected.length }})
        </button>
        <button v-for="action in bulk" :key="action" class="mobile-action" :class="buttonActions[action].tone"
                :disabled="busy || loading" @click="execute(action, chosen)">
          <uni-icons :type="buttonActions[action].mobileIcon" size="18" color="var(--action-tone)"/>{{ buttonActions[action].label }}
        </button>
      </view>
      <text v-if="progress" role="status">{{ progress }}</text>
      <view v-if="loading && !rows.length" class="page-state" role="status">加载中</view>
      <view v-else-if="failure" class="page-state">
        <text>{{ failure === 'forbidden' ? forbiddenMessage : '加载失败' }}</text>
        <button v-if="failure !== 'forbidden'" class="mobile-action" :class="buttonActions.retry.tone" @click="load()">重新加载</button>
      </view>
      <view v-else-if="!rows.length" class="page-state">
        <text>{{ filtered ? '没有符合条件的记录' : '暂无数据' }}</text>
        <button v-if="filtered" class="mobile-action" :class="buttonActions.reset.tone" @click="reset">重置筛选</button>
      </view>
      <view v-else :class="{gallery}" :aria-busy="loading">
        <view v-for="file in rows" :key="file.fileId" class="work-card" :class="{opened: expanded === file.fileId}">
          <view class="work-tools-row">
            <checkbox-group v-if="available.includes(file.fileId)" @change="toggle(file.fileId)">
              <label class="check" :aria-label="'选择' + file.fileName">
                <checkbox :value="file.fileId" :checked="selected.includes(file.fileId)" :disabled="busy"/>
              </label>
            </checkbox-group>
            <button class="name" :aria-expanded="expanded === file.fileId" @click="details(file)">
              <image v-if="gallery && thumbs[file.fileId]" class="thumb" :src="thumbs[file.fileId]" mode="aspectFit"/>
              <text v-else-if="gallery" class="format">{{ file.extension }}</text>
              {{ file.fileName }}
            </button>
          </view>
          <view class="work-tools-row metadata">
            <text v-if="!excluded.includes('extension')">{{ file.extension }}</text>
            <text v-if="!excluded.includes('fileSize')">{{ file.fileSize == null ? '—' : fileSizeLabel(file.fileSize) }}</text>
            <text v-if="!excluded.includes('sourceKey')">{{ uploadSources[file.sourceKey] }}</text>
            <text v-if="!excluded.includes('ownerName')">{{ file.ownerName || file.ownerId }}</text>
            <text v-if="!excluded.includes('referenceCount')">引用 {{ file.referenceCount }}</text>
            <text v-if="!excluded.includes('uploadTime')">{{ file.uploadTime || '—' }}</text>
            <text v-if="trash && !excluded.includes('trashTime')">{{ file.trashTime }}</text>
          </view>
          <view v-if="expanded === file.fileId" class="details">
            <view v-for="field in info(file)" :key="field.key" class="field">
              <field-label :label="field.label"/><text selectable>{{ field.value }}</text>
            </view>
            <view v-if="!trash && file.referenceCount">
              <field-label label="业务引用"/>
              <text v-if="checking">加载中</text>
              <button v-else-if="referenceError" class="mobile-action" :class="buttonActions.retry.tone" @click="readReferences(file)">重新加载</button>
              <text v-else-if="!references.length">暂无可见引用</text>
              <button v-for="link in references" :key="link.businessType + link.businessId" class="mobile-action"
                      :class="buttonActions.detail.tone" @click="openReference(link)">
                {{ uploadSources[link.businessType] }} · {{ link.businessName }} #{{ link.businessId }}
              </button>
            </view>
          </view>
          <view v-if="renaming === file.fileId" class="details">
            <field-label label="文件名称" form required/>
            <uni-easyinput v-model="newName" :maxlength="255" :disabled="busy" :error-message="!!nameError"
                           @blur="newName = $event.detail.value" @confirm="saveName(file)"/>
            <text v-if="nameError" role="alert" class="error">{{ nameError }}</text>
            <view class="work-tools-row">
              <button class="mobile-action" :disabled="busy" @click="renaming = ''">取消</button>
              <button class="mobile-action" :class="buttonActions.rename.tone" :disabled="busy" @click="saveName(file)">确定</button>
            </view>
          </view>
          <view class="work-tools-row actions">
            <button v-for="action in actions(file)" :key="action" class="mobile-action" :class="buttonActions[action].tone"
                    :disabled="busy || loading" @click="execute(action, [file])">
              <uni-icons :type="buttonActions[action].mobileIcon" size="18" color="var(--action-tone)"/>
              {{ action === 'detail' && expanded === file.fileId ? '收起' : buttonActions[action].label }}
            </button>
          </view>
        </view>
      </view>
      <uni-pagination v-if="total > pageSize" :current="page" :total="total" :page-size="pageSize" @change="changePage"/>
      <!-- #ifdef H5 -->
      <view v-if="preview" class="preview" role="dialog" aria-modal="true" aria-label="文件预览" @keydown.esc="closePreview">
        <button class="mobile-action" @click="closePreview">关闭</button>
        <video v-if="preview === 'video'" :src="media?.url" controls @error="previewError"/>
        <iframe v-else-if="preview === 'pdf'" title="PDF 预览" :src="media?.url"/>
        <scroll-view v-else scroll-x scroll-y class="sheet">
          <text>{{ sheet?.sheet }}</text>
          <view v-for="(row, i) in sheet?.values" :key="i" class="sheet-row">
            <text v-for="(cell, j) in row" :key="j" selectable>{{ cell }}</text>
          </view>
        </scroll-view>
      </view>
      <!-- #endif -->
    </view>
    <page-feedback/>
  </mobile-navigation>
</template>

<script setup lang="ts">
import {computed, ref, watch, type ComputedRef, type Ref} from 'vue'
import {onLoad, onHide, onShow, onUnload} from '@dcloudio/uni-app'
import {buttonActions, type ButtonAction} from '@shared/button-actions'
import {forbiddenMessage, isNotified, uploadError} from '@shared/error-code'
import {DEFAULT_PAGINATION, FIRST_PAGE} from '@shared/constants/pagination'
import {filterFields, recordFields, uploadSources, type FilterField, type FilterOption, type RecordField} from '@shared/table-filters'
import {loadAvailablePage} from '@shared/utils/pagination'
import type {QueryFailure} from '@shared/utils/query'
import type {FileLink, FileQuery, FileReference, FileResource} from '@shared/types/system/file'
import type {PageRes} from '@shared/types/common'
import {useTableQuery, type TableQuery} from '@shared/hooks/useTableQuery'
import {fileSizeLabel, toast} from '@/utils/common'
import {downloadFiles, previewKind, readFile, sheetLimit, temporary, type PreviewKind, type TemporaryFile} from '@/utils/files'
import {selectFiles, type SelectedFile} from '@/utils/upload'
import {workTools} from '@/utils/constant'
import {changeFileTrash, fileLinks, fileReferences, listFiles, purgeFile, renameFile, syncFiles} from '@/api/system/file'
import {useUploads} from '@/store/modules/uploads'
import modal, {ask} from '@/plugins/modal'
import auth from '@/plugins/auth'
import tab from '@/plugins/tab'
import MobileNavigation from '@/components/MobileNavigation.vue'
import PageFeedback from '@/components/PageFeedback.vue'
import FieldLabel from '@/components/FieldLabel.vue'
import WorkFilters from './WorkFilters.vue'

/** 文件范围。@see [FileScope](../../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/FileScope.java) */
const categories: FilterOption[] = [
  {value: 'all', text: '全部文件'}, {value: 'mine', text: '我的文件'}, {value: 'business', text: '业务引用'},
  {value: 'unused', text: '未引用'}, {value: 'trash', text: '回收站'}
]
/** 服务端支持的排序字段。@see [FileSortField](../../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/FileSortField.java) */
const sortKeys: string[] = ['fileName', 'extension', 'fileSize', 'ownerName', 'referenceCount', 'uploadTime', 'trashTime']
const scope: Ref<string> = ref<string>('all')
const trash: ComputedRef<boolean> = computed<boolean>((): boolean => scope.value === 'trash')
const sorts: ComputedRef<FilterOption[]> = computed<FilterOption[]>((): FilterOption[] =>
  filterFields('files').filter((field: FilterField): boolean => sortKeys.includes(field.key) && (trash.value || field.key !== 'trashTime'))
    .map((field: FilterField): FilterOption => ({value: field.key, text: field.label})))
const queue: ReturnType<typeof useUploads> = useUploads()
const authorized: ComputedRef<boolean> = computed<boolean>((): boolean => auth.hasPermi(workTools.files.permission))
const canViewTasks: ComputedRef<boolean> = computed<boolean>((): boolean => auth.hasPermi(workTools.uploads.permission))
const rows: Ref<FileResource[]> = ref<FileResource[]>([])
const loading: Ref<boolean> = ref<boolean>(false)
const failure: Ref<QueryFailure | undefined> = ref<QueryFailure>()
const query: TableQuery = useTableQuery({loading, failure})
const busy: Ref<boolean> = ref<boolean>(false)
const syncing: Ref<boolean> = ref<boolean>(false)
const selecting: Ref<boolean> = ref<boolean>(false)
const configured: Ref<boolean> = ref<boolean>(true)
const gallery: Ref<boolean> = ref<boolean>(false)
const excluded: Ref<string[]> = ref<string[]>([])
const expanded: Ref<string> = ref<string>('')
const renaming: Ref<string> = ref<string>('')
const newName: Ref<string> = ref<string>('')
const nameError: Ref<string> = ref<string>('')
const progress: Ref<string> = ref<string>('')
const references: Ref<FileReference[]> = ref<FileReference[]>([])
const checking: Ref<boolean> = ref<boolean>(false)
const referenceError: Ref<boolean> = ref<boolean>(false)
const revision: Ref<number> = ref<number>(0)
const filters: Ref<Record<string, string>> = ref<Record<string, string>>({})
const filtered: ComputedRef<boolean> = computed<boolean>((): boolean => !!Object.keys(filters.value).length)
const sort: Ref<string> = ref<string>('uploadTime')
const ascending: Ref<boolean> = ref<boolean>(false)
const selected: Ref<string[]> = ref<string[]>([])
const page: Ref<number> = ref<number>(FIRST_PAGE)
const pageSize: number = DEFAULT_PAGINATION.pageSize
const total: Ref<number> = ref<number>(0)
const chosen: ComputedRef<FileResource[]> = computed<FileResource[]>((): FileResource[] =>
  rows.value.filter((file: FileResource): boolean => selected.value.includes(file.fileId)))
const bulk: ComputedRef<ButtonAction[]> = computed<ButtonAction[]>((): ButtonAction[] => availableActions(chosen.value, true))
const available: ComputedRef<string[]> = computed<string[]>((): string[] =>
  rows.value.filter((file: FileResource): boolean => availableActions([file], true).length > 0).map((file: FileResource): string => file.fileId))
let active: boolean = false
let syncAgain: boolean = false
let referenceRequest: number = 0

/**
 * 校验文件子权限，所有入口都需要列表权限。
 *
 * @param action - 文件权限后缀
 * @returns 当前账号能否使用该能力
 */
function can(action: string): boolean {
  return authorized.value && auth.hasPermi('system:file:' + action)
}

/**
 * 同时核对权限、文件状态和引用，彻底删除只接受单个有上传信息的文件。
 *
 * @param files - 当前要操作的文件
 * @param batch - 是否在批量操作区
 * @returns 可执行的动作
 */
function availableActions(files: FileResource[], batch: boolean): ButtonAction[] {
  if (!authorized.value || !files.length || files.some((file: FileResource): boolean => !!file.trashTime !== trash.value)) return []
  const result: ButtonAction[] = []
  const [first]: FileResource[] = files
  const manage: boolean = files.every((file: FileResource): boolean => file.manageable)
  const unused: boolean = manage && files.every((file: FileResource): boolean => !file.referenceCount)
  if (!batch) result.push('detail')
  if (trash.value) {
    if (manage && can('restore')) result.push('restore')
    if (unused && can('purge') && files.length === 1 && first.uploadTime) result.push('purge')
  } else {
    if (!batch && manage && can('rename')) result.push('rename')
    if (can('download')) {
      if (!batch && previewKind(first.extension)) result.push('preview')
      result.push('download')
      if (batch) result.push('archive')
    }
    if (unused && can('remove')) result.push('trash')
  }
  return result
}

/**
 * 列出选中文件的单行操作。
 *
 * @param file - 当前卡片
 * @returns 有权限执行的动作
 */
function actions(file: FileResource): ButtonAction[] {
  return availableActions([file], false)
}

/**
 * 按真实字段显示完整详情。
 *
 * @param file - 当前文件
 * @returns 不包含内部版本或临时访问链接的详情
 */
function info(file: FileResource): RecordField[] {
  return recordFields('files', {...file}).filter((field: RecordField): boolean => trash.value || field.key !== 'trashTime')
}

/**
 * 读取当前页并回退超出范围的页码，旧请求不会覆盖较新的查询。
 *
 * @param keep - 是否保留仍可操作的选中项
 * @returns 本次读取结束后的任务
 */
async function load(keep: boolean = false): Promise<void> {
  if (!active || !authorized.value) return
  if (!keep) selected.value = []
  expanded.value = ''
  referenceRequest++
  const params: FileQuery = {...filters.value, scope: scope.value, sort: sort.value, order: ascending.value ? 'asc' : 'desc',
    pageNum: page.value, pageSize}
  await query.load<PageRes<FileResource>>((): Promise<PageRes<FileResource>> => loadAvailablePage(listFiles, params),
    (result: PageRes<FileResource>): void => {
      rows.value = result.data
      total.value = result.total
      page.value = result.pageNum
      selected.value = selected.value.filter((id: string): boolean => available.value.includes(id))
    }, (): void => {
      rows.value = []
      total.value = 0
      selected.value = []
    })
}

/**
 * 合并上传结束时的同步请求，目录临时不可用时仍显示已登记的资源。
 *
 * @returns 目录刷新任务
 */
async function refresh(): Promise<void> {
  if (!authorized.value || !active) return
  if (syncing.value) {
    syncAgain = true
    return
  }
  syncing.value = true
  try {
    do {
      syncAgain = false
      try {
        configured.value = await syncFiles()
      } catch (error: unknown) {
        if (!isNotified(error)) toast('目录同步失败')
      }
      if (active) await load(true)
    } while (syncAgain && active)
  } finally {
    syncing.value = false
  }
}

/**
 * 根据筛选和排序重新加载。
 *
 * @param values - 已提交条件
 * @param clear - 是否恢复默认排序
 */
function search(values: Record<string, string>, clear: boolean = false): void {
  filters.value = values
  if (clear) {
    sort.value = trash.value ? 'trashTime' : 'uploadTime'
    ascending.value = false
  }
  changePage({current: FIRST_PAGE})
}

/** 清空筛选草稿并重置排序。 */
function reset(): void {
  revision.value++
  search({}, true)
}

/**
 * 切换分类时清除上一分类的条件和所选记录。
 *
 * @param next - 新分类
 */
function switchScope(next: string): void {
  if (busy.value || next === scope.value || !categories.some((option: FilterOption): boolean => option.value === next)) return
  scope.value = next
  rows.value = []
  reset()
}

/**
 * 更新排序字段，重复选择同一字段则切换升降序。
 *
 * @param field - 排序字段
 */
function orderBy(field: string): void {
  if (!sorts.value.some((entry: FilterOption): boolean => entry.value === field)) return
  ascending.value = field === sort.value ? !ascending.value : true
  sort.value = field
  changePage({current: FIRST_PAGE})
}

/**
 * 切页时清除勾选和重命名输入。
 *
 * @param event - 目标页码
 */
function changePage(event: {current: number}): void {
  page.value = event.current
  renaming.value = ''
  void load()
}

/**
 * 勾选或移除单个文件。
 *
 * @param id - 文件编号
 */
function toggle(id: string): void {
  if (!available.value.includes(id) || busy.value) return
  selected.value = selected.value.includes(id) ? selected.value.filter((value: string): boolean => value !== id) : [...selected.value, id]
}

/** 全选或清空本页可操作文件。 */
function toggleAll(): void {
  selected.value = selected.value.length === available.value.length ? [] : [...available.value]
}

/**
 * 为每个文件创建独立的后台上传任务。
 *
 * @param items - 本次选择的文件
 * @param owner - 开始选择时的账号
 */
function enqueue(items: SelectedFile[], owner: string): void {
  if (!can('upload') || trash.value || !configured.value || !active) return
  for (const item of items) {
    void queue.enqueue(item, 'resource', owner).catch((error: unknown): void => {
      if (active && !isNotified(error)) toast(error instanceof Error ? error.message : uploadError)
    })
  }
  if (items.length) modal.msg('请在上传任务中查看进度')
}

/**
 * 选择要加入资源中心的本地文件。
 *
 * @returns 文件选择任务，不阻塞后续导航
 */
async function choose(): Promise<void> {
  if (!can('upload') || trash.value || !configured.value || selecting.value) return
  selecting.value = true
  const owner: string = queue.owner
  try {
    enqueue(await selectFiles(false), owner)
  } catch {
    toast('文件选择失败')
  } finally {
    selecting.value = false
  }
}

/**
 * 展开或关闭详情。
 *
 * @param file - 目标文件
 */
function details(file: FileResource): void {
  expanded.value = expanded.value === file.fileId ? '' : file.fileId
  if (expanded.value) void readReferences(file)
}

/**
 * 加载当前文件可见的引用，避免切换后回写旧值。
 *
 * @param file - 目标文件
 * @returns 本次查询完成后的任务
 */
async function readReferences(file: FileResource): Promise<void> {
  const current: number = ++referenceRequest
  references.value = []
  referenceError.value = false
  if (!file.referenceCount || file.trashTime || !authorized.value) return
  checking.value = true
  try {
    const result: Awaited<ReturnType<typeof fileReferences>> = await fileReferences(file.fileId)
    if (current === referenceRequest) references.value = result.data
  } catch {
    if (current === referenceRequest) referenceError.value = true
  } finally {
    if (current === referenceRequest) checking.value = false
  }
}

/**
 * 在用户管理或公告管理中定位引用记录。
 *
 * @param link - 服务端已做可见范围控制的引用
 */
function openReference(link: FileReference): void {
  const type: string = link.businessType === 'avatar' ? 'user' : 'notice'
  void tab.navigateTo('/pages/work/list?type=' + type + '&id=' + encodeURIComponent(link.businessId))
}

/**
 * 提交名称和原版本，冲突时保留可继续修改的输入。
 *
 * @param file - 待重命名文件
 * @returns 保存及刷新结果
 */
async function saveName(file: FileResource): Promise<void> {
  if (busy.value || !actions(file).includes('rename') || renaming.value !== file.fileId) return
  const value: string = newName.value.trim()
  if (!value || value.lastIndexOf('.') < 1 || !value.toLowerCase().endsWith('.' + file.extension.toLowerCase())) {
    nameError.value = '请输入文件名称并保留原扩展名'
    return
  }
  nameError.value = ''
  busy.value = true
  try {
    await renameFile(file, value)
    renaming.value = ''
    await load()
  } catch (error: unknown) {
    if (!isNotified(error)) toast('保存失败')
  } finally {
    busy.value = false
  }
}

/**
 * 按调用时权限执行单个或批量操作。
 *
 * @param action - 要执行的动作
 * @param files - 本次选中的文件
 * @returns 完成确认、操作及必要的刷新后结束
 */
async function execute(action: ButtonAction, files: FileResource[]): Promise<void> {
  if (busy.value || loading.value || !files.length || !availableActions(files, files.length > 1 || action === 'archive').includes(action)) return
  const [first]: FileResource[] = files
  if (action === 'detail') return details(first)
  if (action === 'rename') {
    renaming.value = first.fileId
    newName.value = first.fileName
    nameError.value = ''
    return
  }
  busy.value = true
  try {
    if (action === 'preview') return await openPreview(first)
    if (action === 'archive' || action === 'download') {
      const failed: string[] = await downloadFiles(files, action === 'archive', (value: string): void => { progress.value = value })
      if (failed.length) await modal.alert(failed.join('、'), '下载失败（' + failed.length + '）')
      return
    }
    if (action === 'purge') {
      if (!await ask('彻底删除“' + first.fileName + '”？删除后无法恢复。', '彻底删除', true, '彻底删除')) return
      await purgeFile(first.fileId)
    } else {
      if (action === 'trash' && !await ask('将选中的 ' + files.length + ' 个文件移入回收站？', '移入回收站', true, '移入回收站')) return
      await changeFileTrash(files.map((file: FileResource): string => file.fileId), action === 'restore')
    }
    await load()
  } catch (error: unknown) {
    if (!isNotified(error)) toast(error instanceof Error ? error.message : '操作失败，请重试')
    if (action !== 'preview') await load(true)
  } finally {
    progress.value = ''
    busy.value = false
  }
}

const preview: Ref<PreviewKind> = ref<PreviewKind>('')
const media: Ref<TemporaryFile | undefined> = ref<TemporaryFile>()
const thumbs: Ref<Record<string, string>> = ref<Record<string, string>>({})

// #ifdef H5
/** 工作表的只读首屏数据。 */
type SheetPreview = {
  /** 首个工作表名称。 */
  sheet: string
  /** 按行排列的单元格文本。 */
  values: string[][]
}
const sheet: Ref<SheetPreview | undefined> = ref<SheetPreview>()
/** 与 PC 相同的 Excel 解析超时时间，单位毫秒。 */
const sheetTimeout: number = 12_000

/**
 * 在独立线程读取工作簿的首张表。
 *
 * @param bytes - 已核对大小的工作簿
 * @returns 读取成功后的文本数据
 */
function parseSheet(bytes: ArrayBuffer): Promise<SheetPreview> {
  return new Promise<SheetPreview>((resolve: (value: SheetPreview) => void, reject: (error: Error) => void): void => {
    const worker: Worker = new Worker(new URL('./sheetPreview.worker.ts', import.meta.url), {type: 'module'})
    const timer: number = window.setTimeout(failed, sheetTimeout)
    // 解析器遇到损坏或过大的工作簿时释放线程。
    function failed(): void {
      worker.terminate()
      window.clearTimeout(timer)
      reject(new Error('预览失败，请下载后查看'))
    }
    worker.onerror = failed
    worker.onmessage = ({data}: MessageEvent<SheetPreview | null>): void => {
      if (!data?.values?.length) return failed()
      window.clearTimeout(timer)
      worker.terminate()
      resolve(data)
    }
    worker.postMessage(bytes, [bytes])
  })
}

/**
 * 拖放或粘贴本地文件时沿用上传队列。
 *
 * @param event - 当前可见页面的拖放或粘贴事件
 */
function receive(event: DragEvent | ClipboardEvent): void {
  if (!active || !can('upload') || trash.value || !configured.value) return
  const content: DataTransfer | null = 'clipboardData' in event ? event.clipboardData : event.dataTransfer
  if (!content?.types.includes('Files')) return
  event.preventDefault()
  if (event.type !== 'dragover') enqueue(Array.from(content.files).map((file: File): SelectedFile =>
    ({file, name: file.name, size: file.size})), queue.owner)
}
// #endif

/** 关闭媒体预览并回收本机缓存。 */
function closePreview(): void {
  preview.value = ''
  media.value?.release()
  media.value = undefined
  // #ifdef H5
  sheet.value = undefined
  // #endif
}

/** 当前系统无法解码时保留下载入口。 */
function previewError(): void {
  closePreview()
  toast('预览失败，请下载后查看')
}

/**
 * 预览支持的图片、视频、PDF 和 Excel。
 *
 * @param file - 非回收站中的可下载文件
 * @returns 本机预览面板打开后的任务
 */
async function openPreview(file: FileResource): Promise<void> {
  closePreview()
  const kind: PreviewKind = previewKind(file.extension)
  if (!kind) return
  if (kind === 'excel' && (file.fileSize || 0) > sheetLimit) throw new Error('仅支持预览 5 MB 以内的 Excel 文件')
  const link: FileLink | undefined = (await fileLinks([file.fileId], true)).get(file.fileId)
  if (!link) throw new Error('文件无法预览')
  const bytes: ArrayBuffer = await readFile(file, link, kind === 'excel' ? sheetLimit : Infinity)
  if (!active) return
  // #ifdef H5
  if (kind === 'excel') {
    const result: SheetPreview = await parseSheet(bytes)
    if (!active) return
    sheet.value = result
    preview.value = kind
    return
  }
  // #endif
  const local: TemporaryFile = temporary(bytes, file.extension)
  media.value = local
  if (kind === 'image') {
    await uni.previewImage({urls: [local.url]})
    return
  }
  // #ifdef H5
  preview.value = kind
  // #endif
  // #ifdef MP-WEIXIN
  if (kind === 'video') await wx.previewMedia({sources: [{url: local.url, type: 'video'}]})
  else await uni.openDocument({filePath: local.url, fileType: file.extension, showMenu: true})
  // #endif
}

watch([gallery, rows], async (_next: unknown, _old: unknown, cleanup: (dispose: () => void) => void): Promise<void> => {
  const files: FileResource[] = rows.value.filter((file: FileResource): boolean => previewKind(file.extension) === 'image')
  if (!gallery.value || !files.length || trash.value || !can('download')) return
  let cancelled: boolean = false
  const items: TemporaryFile[] = []
  cleanup((): void => {
    cancelled = true
    thumbs.value = {}
    for (const item of items) item.release()
  })
  try {
    const links: Map<string, FileLink> = await fileLinks(files.map((file: FileResource): string => file.fileId), true)
    for (const file of files) {
      if (cancelled) break
      const link: FileLink | undefined = links.get(file.fileId)
      if (!link) continue
      try {
        const bytes: ArrayBuffer = await readFile(file, link)
        if (cancelled) break
        const item: TemporaryFile = temporary(bytes, file.extension)
        items.push(item)
        thumbs.value[file.fileId] = item.url
      } catch {
        // 缩略图不可用时保留格式标签，继续加载其余图片。
      }
    }
  } catch (error: unknown) {
    if (!cancelled && !isNotified(error)) toast('缩略图加载失败')
  }
})

watch((): number => queue.version, (): void => { if (active) void refresh() })
onLoad((options: {scope?: string; fileId?: string} = {}): void => {
  if (options.scope === 'trash') {
    scope.value = 'trash'
    sort.value = 'trashTime'
  }
  if (options.fileId && /^[0-9]{1,20}$/.test(options.fileId)) {
    filters.value = {fileId: options.fileId}
    revision.value++
  }
})
onShow((): void => {
  active = true
  void load()
  void refresh()
  // #ifdef H5
  window.addEventListener('dragover', receive)
  window.addEventListener('drop', receive)
  window.addEventListener('paste', receive)
  // #endif
})

/** 页面隐藏后停止回写分页和引用，注销 H5 粘贴和拖放监听。 */
function leave(): void {
  active = false
  query.cancel()
  referenceRequest++
  // #ifdef H5
  window.removeEventListener('dragover', receive)
  window.removeEventListener('drop', receive)
  window.removeEventListener('paste', receive)
  // #endif
}
onHide(leave)
onUnload((): void => {
  leave()
  closePreview()
})
</script>

<style scoped>
.selector { flex: 1 1 120px; min-width: 0; }
.count, .metadata { color: var(--admin-muted); font-size: 13px; }
.check { display: flex; justify-content: center; align-items: center; width: 44px; height: 44px; }
.name { flex: 1; min-width: 0; color: var(--admin-fg); background: transparent; text-align: left; font-weight: 600; padding: 0; word-break: break-all; }
.gallery { display: grid; gap: 10px; grid-template-columns: repeat(auto-fit, minmax(min(100%, 164px), 1fr)); }
.gallery .work-card { margin: 0; }
.gallery .opened { grid-column: 1 / -1; }
.gallery .name { flex-basis: 100%; text-align: center; font-size: 14px; }
.thumb, .format { width: 100%; height: 92px; display: block; }
.format { text-transform: uppercase; font: 600 24px/92px var(--data-font); color: var(--admin-muted); }
.actions { gap: 4px; }
.actions button.mobile-action { padding: 0 6px; }
.details, .field { margin: 10px 0; font-size: 14px; }
.field { display: flex; align-items: center; justify-content: space-between; gap: 12px; }
.field text { min-width: 0; text-align: right; }
.field field-label { flex: none; }
.error { color: var(--btn-red); }
.preview { position: fixed; inset: 0; display: flex; flex-direction: column; padding: calc(12px + env(safe-area-inset-top)) 12px calc(12px + env(safe-area-inset-bottom)); background: var(--modal-surface); z-index: 1000; }
.preview video, .preview iframe, .sheet { flex: 1; min-height: 0; width: 100%; border: 0; }
.sheet-row { display: flex; }
.sheet-row text { flex: none; width: 9em; overflow-wrap: anywhere; padding: 6px; border: 1px solid var(--glass-line); }
</style>
