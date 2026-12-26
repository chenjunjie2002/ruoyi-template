<template>
  <div class="app-container file-library" :class="{'is-dropping': dropping, 'is-grid': view === 'grid'}"
       @dragover.prevent="dragOver" @dragleave="dragLeave" @drop.prevent="drop">
    <header ref="navigation" class="library-navigation">
      <el-select v-if="compact" aria-label="文件分类" :model-value="scope" @change="openCategory">
        <el-option v-for="category in categories" :key="category.id" :label="category.title" :value="category.id"/>
      </el-select>
      <nav v-else aria-label="文件分类">
        <button v-for="category in categories" :key="category.id" type="button" :aria-pressed="scope === category.id"
                @click="openCategory(category.id)">
          <el-icon>
            <component :is="category.icon"/>
          </el-icon>
          {{ category.title }}
        </button>
      </nav>
      <el-radio-group v-model="view" aria-label="显示方式" class="library-view">
        <el-radio-button value="list" title="列表" aria-label="列表">
          <el-icon>
            <List/>
          </el-icon>
        </el-radio-button>
        <el-radio-button value="grid" title="缩略图" aria-label="缩略图">
          <el-icon>
            <Grid/>
          </el-icon>
        </el-radio-button>
      </el-radio-group>
    </header>
    <table-filters :loading="loading" ref="filters" v-show="showSearch" resource="files" :model="query"
                   :exclude="trash ? [] : ['trashTime']" @search="search" @reset="reset"/>
    <el-row class="mb8 library-tools">
      <template v-if="!trash">
        <async-button kind="upload" v-if="can('upload')" :disabled="!configured" @click="picker?.click()">上传文件
        </async-button>
        <async-button kind="download" v-if="can('download') && (!compact || selection.length)"
                      :disabled="!selection.length || downloading" @click="download(selection)">下载
        </async-button>
        <async-button kind="archive" v-if="can('download') && (!compact || selection.length)"
                      :disabled="!selection.length || downloading" @click="download(selection, true)">打包下载
        </async-button>
        <async-button kind="trash" v-if="can('remove') && (!compact || selection.length)" :disabled="!canRemove"
                      @click="move(selection)">移入回收站
        </async-button>
      </template>
      <template v-else>
        <async-button kind="restore" v-if="can('restore')" :disabled="!canRemove" @click="move(selection, true)">恢复
        </async-button>
        <async-button kind="purge" v-if="can('purge')"
                      :disabled="!canRemove || selection.length !== 1 || !selection[0].uploadTime"
                      @click="purge(selection[0])">彻底删除
        </async-button>
      </template>
      <span v-if="downloading" class="library-info" role="status">{{ downloadProgress }}</span>
      <span v-else-if="view === 'grid' && selection.length" class="library-info">已选 {{ selection.length }} 项</span>
      <span v-else-if="dropping" class="library-info">松开上传</span>
      <span v-else-if="syncing" class="library-info" role="status">正在读取文件目录</span>
      <span v-else-if="!configured && can('upload')" class="library-info">文件存储配置不完整</span>
      <el-dropdown v-if="compact && view === 'list'" trigger="click" @command="gallerySort">
        <async-button kind="sort" aria-label="排序" icon-only/>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item v-for="item in sortableColumns" :key="item.key" :command="item.key">
              {{ item.title }}
              <el-icon v-if="sortBy.key === item.key">
                <component :is="sortBy.order === 'desc' ? 'Bottom' : 'Top'"/>
              </el-icon>
            </el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
      <right-toolbar v-model:showSearch="showSearch" :columns="view === 'list' ? grid?.columnMenu : undefined"
                     @queryTable="refresh"/>
    </el-row>
    <virtual-table :reset-filters="filters?.resetApplied" v-if="view === 'list' || failure" :failure="failure"
                   :keywords="applied" @retry="getFiles()" ref="grid" v-model:selection="selection" v-loading="loading"
                   :data="rows" :columns="listColumns" :table-id="trash ? 'tool-files-trash' : 'tool-files'"
                   row-key="fileId" external-tools reserve-selection :sort-by="sortBy" :row-actions="rowActions"
                   :row-props="fileProps" @sort-change="sort">
      <template #fileName="{row}">
        <button class="file-identity" type="button" :title="row.fileName" @click="openFile(row)">
          <span class="format-tile" :data-ext="row.extension">{{ row.extension }}</span>
          <span><match-text :text="row.fileName" :keyword="applied.fileName"/></span>
        </button>
      </template>
      <template #extension="{row}">{{ row.extension.toUpperCase() }}</template>
      <template #fileSize="{row}">{{ fileSizeLabel(row.fileSize) }}</template>
      <template #ownerName="{row}">{{ row.ownerName || row.ownerId }}</template>
      <template #sourceKey="{row}">
        <span class="file-source"><el-icon><component :is="sources[row.sourceKey as UploadSource]"/></el-icon>
          {{ uploadSources[row.sourceKey as UploadSource] }}</span>
      </template>
      <template #referenceCount="{row}">
        <el-button v-if="row.referenceCount" type="primary" link icon="Link" @click="details(row, true)">
          {{ row.referenceCount }} 处
        </el-button>
        <span v-else class="library-info">未引用</span>
      </template>
      <template #uploadTime="{row}">{{ row.uploadTime || '—' }}</template>
    </virtual-table>
    <section v-else ref="gallery" v-loading="loading" class="file-gallery" aria-label="文件缩略图">
      <div class="gallery-bar">
        <el-checkbox :model-value="allSelected" :disabled="!rows.length"
                     :indeterminate="selection.length > 0 && !allSelected"
                     @change="selection = $event ? [...rows] : []">全选
        </el-checkbox>
        <el-dropdown trigger="click" @command="gallerySort">
          <async-button kind="sort">{{ sortLabel }}
            <el-icon>
              <ArrowDown/>
            </el-icon>
          </async-button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item v-for="item in sortableColumns" :key="item.key" :command="item.key">
                {{ item.title }}
                <el-icon v-if="sortBy.key === item.key">
                  <component :is="sortBy.order === 'desc' ? 'Bottom' : 'Top'"/>
                </el-icon>
              </el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
      <el-empty v-if="!rows.length" :description="filters?.resetApplied ? '没有符合条件的记录' : '暂无数据'">
        <el-button v-if="filters?.resetApplied" link type="primary" @click="filters.resetApplied">重置筛选</el-button>
      </el-empty>
      <el-scrollbar v-else :max-height="galleryHeight">
        <div class="thumbnail-grid" :style="{'--gallery-height': galleryHeight + 'px'}">
          <article v-for="file in rows" :key="file.fileId" :class="{selected: checked.has(file.fileId)}"
                   @contextmenu="showMenu($event, file)">
            <div class="thumbnail-actions">
              <el-checkbox :aria-label="'选择 ' + file.fileName" :model-value="checked.has(file.fileId)"
                           @change="toggle(file)"/>
              <async-button kind="more" aria-label="更多操作" @click="showMenu($event, file)" icon-only/>
            </div>
            <button type="button" class="thumbnail" :title="file.fileName" @click="openFile(file)">
              <img v-if="thumbs[file.fileId]" :src="thumbs[file.fileId]" alt="" referrerpolicy="no-referrer"
                   @error="delete thumbs[file.fileId]"/>
              <span v-else class="format-tile" :data-ext="file.extension">{{ file.extension }}</span>
              <strong>
                <match-text :text="file.fileName" :keyword="applied.fileName"/>
              </strong>
            </button>
            <span class="library-info">{{
                fileSizeLabel(file.fileSize)
              }} · {{ file.referenceCount ? file.referenceCount + ' 处引用' : '未引用' }}</span>
          </article>
        </div>
      </el-scrollbar>
    </section>
    <pagination v-show="total > 0" :total="total" v-model:page="page" v-model:limit="limit" @pagination="getFiles()"/>
    <input ref="picker" type="file" multiple hidden :accept="accept" @change="choose"/>

    <el-dropdown v-if="context" ref="menu" virtual-triggering :virtual-ref="context.anchor"
                 trigger="contextmenu" placement="bottom-start" popper-class="table-cell-menu row-action-menu"
                 :show-arrow="false" @command="command">
      <template #dropdown>
        <el-dropdown-menu>
          <el-dropdown-item v-if="!trash && can('download') && previewKind(context.file)"
                            class="tone-blue" command="preview" icon="View">预览
          </el-dropdown-item>
          <el-dropdown-item v-if="!trash && can('download')" class="tone-cyan" command="download" icon="Download"
                            :disabled="downloading">下载
          </el-dropdown-item>
          <el-dropdown-item class="tone-blue" command="details" icon="View">文件详情</el-dropdown-item>
          <el-dropdown-item v-if="context.file.manageable && !trash && can('rename')"
                            class="tone-yellow" command="rename" icon="Edit">重命名
          </el-dropdown-item>
          <el-dropdown-item v-if="context.file.manageable && !trash && can('remove')" class="tone-red" command="trash"
                            icon="Delete"
                            :disabled="!!context.file.referenceCount" divided>移入回收站
          </el-dropdown-item>
          <el-dropdown-item v-if="context.file.manageable && trash && can('restore')"
                            class="tone-green" command="restore" icon="RefreshLeft">恢复
          </el-dropdown-item>
          <el-dropdown-item v-if="context.file.manageable && trash && can('purge')" class="tone-red" command="purge"
                            :disabled="!context.file.uploadTime || !!context.file.referenceCount"
                            icon="DeleteFilled" divided>彻底删除
          </el-dropdown-item>
        </el-dropdown-menu>
      </template>
    </el-dropdown>

    <edit-dialog v-model="renameOpen" title="重命名" :record="newName" :submit="rename" width="min(92vw, 30rem)">
      <el-form v-if="selectedFile" label-position="top" @submit.prevent>
        <field-item label="文件名称" required>
          <el-input v-model="newName" maxlength="255" clearable/>
        </field-item>
      </el-form>
    </edit-dialog>

    <el-dialog v-model="detailsOpen" title="文件详情" width="min(92vw, 40rem)" append-to-body>
      <el-tabs v-if="selectedFile" v-model="detailTab">
        <el-tab-pane label="基本信息" name="info">
          <dl class="file-description">
            <dt>
              <field-label label="文件名称"/>
            </dt>
            <dd>{{ selectedFile.fileName }}</dd>
            <dt>
              <field-label label="文件编号"/>
            </dt>
            <dd>{{ selectedFile.fileId }}</dd>
            <dt>
              <field-label label="文件格式"/>
            </dt>
            <dd>{{ selectedFile.extension.toUpperCase() }}</dd>
            <dt>
              <field-label label="大小"/>
            </dt>
            <dd>{{ fileSizeLabel(selectedFile.fileSize) }}</dd>
            <dt>
              <field-label label="上传人"/>
            </dt>
            <dd>{{ selectedFile.ownerName || selectedFile.ownerId }}</dd>
            <dt>
              <field-label label="来源"/>
            </dt>
            <dd>{{ uploadSources[selectedFile.sourceKey as UploadSource] }}</dd>
            <dt>
              <field-label label="状态"/>
            </dt>
            <dd>{{ trash ? '回收站' : selectedFile.referenceCount ? '已引用' : '未引用' }}</dd>
            <dt>
              <field-label label="上传时间"/>
            </dt>
            <dd>{{ selectedFile.uploadTime || '—' }}</dd>
            <template v-if="trash">
              <dt>
                <field-label label="回收时间"/>
              </dt>
              <dd>{{ selectedFile.trashTime }}</dd>
            </template>
          </dl>
        </el-tab-pane>
        <el-tab-pane v-if="!trash" :label="'业务引用 (' + selectedFile.referenceCount + ')'" name="references">
          <div v-loading="loadingReferences">
            <el-empty v-if="!links.length" description="暂无可查看的引用"/>
            <ul v-else class="reference-list">
              <li v-for="link in links" :key="link.businessType + link.businessId">
                <span>{{ uploadSources[link.businessType as UploadSource] }}</span>
                <el-button type="primary" link @click="openBusiness(link)">{{ link.businessName }} · {{
                    link.businessId
                  }}
                </el-button>
              </li>
            </ul>
          </div>
        </el-tab-pane>
      </el-tabs>
      <template #footer>
        <async-button kind="close" @click="detailsOpen = false"/>
      </template>
    </el-dialog>

    <user-detail ref="userDetail"/>
    <notice-detail ref="noticeDetail"/>
    <el-dialog v-model="previewOpen" class="file-preview-dialog" append-to-body destroy-on-close
               :title="selectedFile?.fileName" width="min(94vw, 64rem)" @close="closePreview">
      <div v-loading="previewLoading" class="preview-stage">
        <el-empty v-if="previewError" :description="previewError"/>
        <template v-else-if="previewUrl">
          <img v-if="kind === 'image'" :src="previewUrl" :alt="selectedFile?.fileName" referrerpolicy="no-referrer"
               @error="previewFailed"/>
          <iframe v-if="kind === 'pdf'" :src="previewUrl" title="PDF 预览" referrerpolicy="no-referrer"/>
          <video v-if="kind === 'video'" :src="previewUrl" controls preload="metadata" @error="previewFailed"/>
        </template>
        <section v-if="sheetRows.length" class="sheet-sample">
          <p>{{ sheetName }} · 前 50 行，最多 20 列</p>
          <virtual-table :data="sheetRows" table-id="file-sheet" row-key="index" :columns="sheetColumns" wide/>
        </section>
      </div>
      <template #footer>
        <async-button kind="close" @click="previewOpen = false">关闭</async-button>
        <async-button kind="download" :disabled="downloading" @click="download([selectedFile!])">下载</async-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts" name="FileResources">
import {queryFailure} from '@/utils/ruoyi'
import {confirmAction} from '@/plugins/modal'
import {useElementSize, useMediaQuery, useResizeObserver, useWindowSize} from '@vueuse/core'
import {ElMessage, ElMessageBox} from 'element-plus'
import axios from 'axios'
import {saveAs} from 'file-saver'
import {checkPermi} from '@/utils/permission'
import useAppStore, {allowedExtensions} from '@/store/modules/app'
import {uploadFile} from '@/api/common'
import {
  changeFileTrash,
  fileLinks,
  fileReferences,
  listFiles,
  previewLink,
  purgeFile,
  readObject,
  renameFile,
  syncFiles
} from '@/api/system/file'
import type {FileReference, FileResource, TableColumnMenu, UploadSource} from '@/types/api/common'
import UserDetail from '@/views/system/user/view.vue'
import NoticeDetail from '@/layout/components/HeaderNotice/DetailView.vue'

const app = useAppStore()
const navigation = ref<HTMLElement>()
const {width: libraryWidth} = useElementSize(navigation)
const compact = useMediaQuery('(max-width: 768px)')
const route = useRoute()
const categories = [
  {id: 'all', title: '全部文件', icon: 'Folder'},
  {id: 'mine', title: '我的文件', icon: 'User'},
  {id: 'business', title: '业务引用', icon: 'Link'},
  {id: 'unused', title: '未引用', icon: 'Document'},
  {id: 'trash', title: '回收站', icon: 'Delete'}
]
const sources = {resource: 'FolderOpened', attachment: 'Paperclip', notice: 'Bell', avatar: 'User'}
const accept = allowedExtensions.map(extension => '.' + extension).join(',')
const gallery = ref<HTMLElement>()
const galleryHeight = ref(0)
const {height: windowHeight} = useWindowSize()

function measureGallery() {
  const el = gallery.value
  const viewport = el?.closest('.workspace-viewport')
  const bar = el?.querySelector('.gallery-bar')
  if (!el || !bar || !viewport) return
  const footer = el.nextElementSibling?.getBoundingClientRect().height || 0
  const space = viewport.getBoundingClientRect().bottom - bar.getBoundingClientRect().bottom - viewport.scrollTop
  galleryHeight.value = Math.max(Math.min(225, windowHeight.value * .5), space - footer - 42)
}

useResizeObserver(() => gallery.value?.parentElement, measureGallery)
watch(windowHeight, measureGallery, {flush: 'post'})
const scope = ref('all')
const view = ref('list')
const trash = computed(() => scope.value === 'trash')
const can = (action: string) => checkPermi(['system:file:' + action])
const columns = computed(() => [
  {key: 'selection', weight: .45},
  {key: 'fileName', title: '文件名称', align: 'left', sortable: true, weight: 2.72},
  {key: 'extension', title: '格式', sortable: true, weight: .85},
  {key: 'fileSize', title: '大小', sortable: true, weight: 1.25},
  {key: 'ownerName', title: '上传人', sortable: true, weight: 1.36},
  {key: 'sourceKey', title: '来源', weight: 1.5},
  {key: 'referenceCount', title: '引用', sortable: true, weight: 1},
  {key: 'uploadTime', title: '上传时间', sortable: true, weight: 1.8},
  ...(trash.value ? [{key: 'trashTime', title: '回收时间', sortable: true, weight: 1.8}] : []),
  {key: 'actions', title: '操作', weight: 1}
])
const listColumns = computed(() => {
  // 文件名旁已有格式徽标，窄屏合并该列，保留大小、上传人和完整时间。
  const narrow = libraryWidth.value < (trash.value ? 1120 : 960)
  const fields = narrow ? columns.value.filter((col: { key: string }) => col.key !== 'extension') : columns.value
  return compact.value ? fields.map((col: { key: string }) => ({...col, sortable: false})) : fields
})
const sortableColumns = computed(() => columns.value.filter((col: { sortable?: boolean }) => col.sortable))
const grid = ref<{ columnMenu: TableColumnMenu }>()
const filters = useTemplateRef('filters')
const query = reactive<Record<string, string>>({})
if (typeof route.query.fileName === 'string') query.fileName = route.query.fileName
const applied = ref({...query})
const showSearch = ref(!compact.value)
const sortBy = ref({key: 'uploadTime', order: 'desc'})
const sortLabel = computed(() => columns.value.find((item: { key: string }) => item.key === sortBy.value.key)?.title)
const page = ref(1)
const limit = ref(20)
const total = ref(0)
const rows = ref<FileResource[]>([])
const loading = ref(false)
const failure = ref<'forbidden' | 'failed'>()
const syncing = ref(false)
const configured = ref(true)
const selection = ref<FileResource[]>([])
const checked = computed(() => new Set(selection.value.map((f: FileResource) => f.fileId)))
const allSelected = computed(() => rows.value.length > 0 && selection.value.length === rows.value.length)
const canRemove = computed(() => selection.value.length > 0 && selection.value.every((f: FileResource) => f.manageable && !f.referenceCount))
const thumbs = ref<Record<string, string>>({})
let revision = 0
let syncController: AbortController | undefined
let syncAgain = false
let active = false
let refreshTimer: number | undefined

function toggle(file: FileResource) {
  selection.value = checked.value.has(file.fileId)
      ? selection.value.filter((f: FileResource) => f.fileId !== file.fileId) : [...selection.value, file]
}

async function getFiles(keepSelection = false): Promise<void> {
  const requestId = ++revision
  if (!keepSelection) selection.value = []
  failure.value = undefined
  loading.value = true
  try {
    const result = await listFiles({
      ...applied.value, scope: scope.value, pageNum: page.value, pageSize: limit.value,
      sort: sortBy.value.key, order: sortBy.value.order
    })
    if (revision !== requestId) return
    if (!result.data.length && result.total && page.value > 1) {
      page.value = Math.ceil(result.total / limit.value)
      return getFiles()
    }
    // 目录读取可能晚于用户勾选。只保留本页可见的文件，并使用刚返回的权限和引用状态。
    selection.value = keepSelection ? result.data.filter((file: FileResource) => checked.value.has(file.fileId)) : []
    rows.value = result.data
    total.value = result.total
  } catch (error) {
    if (revision === requestId) {
      failure.value = queryFailure(error)
      rows.value = []
      selection.value = []
      total.value = 0
    }
  } finally {
    if (revision === requestId) loading.value = false
  }
}

async function refresh() {
  if (syncing.value) {
    syncAgain = true
    return
  }
  const controller = syncController = new AbortController()
  syncing.value = true
  try {
    configured.value = await syncFiles(controller.signal)
  } catch (error) {
    if (axios.isCancel(error)) return
    // 目录暂不可读仍可查看已登记的数据库记录。接口错误由统一请求层展示。
  } finally {
    if (controller === syncController) {
      syncing.value = false
      if (active) {
        await getFiles(true)
        if (syncAgain) {
          syncAgain = false
          void refresh()
        }
      }
    }
  }
}

function search() {
  page.value = 1
  applied.value = {...query}
  void getFiles()
}

function reset() {
  filters.value?.resetFields()
  sortBy.value = {key: trash.value ? 'trashTime' : 'uploadTime', order: 'desc'}
  search()
}

function openCategory(next: string) {
  if (scope.value === next) return
  filters.value?.resetFields()
  scope.value = next
  rows.value = []
  reset()
}

function sort({prop, order}: { prop: string, order: string }) {
  sortBy.value = {key: prop, order: order === 'ascending' ? 'asc' : 'desc'}
  page.value = 1
  void getFiles()
}

function gallerySort(prop: string) {
  sort({prop, order: sortBy.value.key === prop && sortBy.value.order === 'desc' ? 'ascending' : 'descending'})
}

const picker = ref<HTMLInputElement>()
const dropping = ref(false)

function enqueue(files: File[]) {
  dropping.value = false
  if (!files.length || trash.value || !configured.value || !can('upload')) return
  for (const file of files) {
    uploadFile({file}, 'resource').catch((error: Error) => {
      if (!axios.isCancel(error)) ElMessage.error({message: error.message, grouping: true})
    })
  }
}

function choose(event: Event) {
  const input = event.target as HTMLInputElement
  enqueue(Array.from(input.files || []))
  input.value = ''
}

function dragOver(event: DragEvent) {
  if (event.dataTransfer?.types.includes('Files') && !trash.value && configured.value && can('upload')) {
    dropping.value = true
    event.dataTransfer.dropEffect = 'copy'
  }
}

function dragLeave(event: DragEvent) {
  if (!(event.currentTarget as HTMLElement).contains(event.relatedTarget as Node | null)) dropping.value = false
}

function drop(event: DragEvent) {
  enqueue(Array.from(event.dataTransfer?.files || []))
}

function paste(event: ClipboardEvent) {
  if (!active || trash.value || document.querySelector('.el-overlay:not([style*="display: none"])')
      || (event.target as HTMLElement)?.closest?.('input, textarea, [contenteditable]')) return
  if (event.clipboardData?.files.length && can('upload')) {
    event.preventDefault()
    enqueue(Array.from(event.clipboardData.files))
  }
}

watch(() => app.uploadVersion, () => {
  if (!active) return
  window.clearTimeout(refreshTimer)
  refreshTimer = window.setTimeout(refresh, 450)
})

function enter() {
  if (active) return
  active = true
  nextTick(measureGallery)
  window.addEventListener('paste', paste)
  void getFiles()
  void refresh()
}

function leave() {
  active = false
  ++revision
  syncController?.abort()
  syncController = undefined
  syncing.value = syncAgain = false
  window.clearTimeout(refreshTimer)
  window.removeEventListener('paste', paste)
  closePreview()
  clearThumbs()
}

onMounted(enter)
onActivated(enter)
onDeactivated(leave)
onBeforeUnmount(leave)

const context = ref<{ file: FileResource, anchor: { getBoundingClientRect: () => DOMRect } }>()
const menu = ref<{ handleClose: () => void, handleOpen: () => void }>()

function fileProps({rowData}: { rowData: FileResource }) {
  return {onContextmenuCapture: (event: MouseEvent) => showMenu(event, rowData)}
}

async function showMenu(event: MouseEvent, file: FileResource) {
  if (event.shiftKey) return
  event.preventDefault()
  event.stopPropagation()
  const bounds = (event.currentTarget as HTMLElement).getBoundingClientRect()
  const point = new DOMRect(event.clientX || bounds.left, event.clientY || bounds.bottom, 0, 0)
  menu.value?.handleClose()
  await nextTick()
  context.value = {file, anchor: {getBoundingClientRect: () => point}}
  await nextTick()
  menu.value?.handleOpen()
}

const selectedFile = ref<FileResource>()
const renameOpen = ref(false)
const newName = ref('')

function rowActions(file: FileResource) {
  const active = !trash.value
  const downloadable = active && can('download')
  return {
    detail: () => details(file),
    rename: active && file.manageable && can('rename') && (() => startRename(file)),
    preview: downloadable && !!previewKind(file) && (() => openFile(file)),
    download: downloadable && (downloading.value ? null : () => download([file])),
    restore: !active && file.manageable && can('restore') && (() => move([file], true)),
    trash: active && file.manageable && can('remove') && (file.referenceCount ? null : () => move([file])),
    purge: !active && file.manageable && can('purge') && (!file.uploadTime || file.referenceCount ? null : () => purge(file))
  }
}

function startRename(file: FileResource) {
  selectedFile.value = file
  newName.value = file.fileName
  renameOpen.value = true
}

function command(action: string) {
  const file = context.value?.file
  if (!file) return
  if (action === 'preview') openFile(file)
  if (action === 'details') void details(file)
  if (action === 'rename') startRename(file)
  if (action === 'trash' || action === 'restore') void move([file], action === 'restore')
  if (action === 'purge') void purge(file)
  if (action === 'download') void download([file])
}

async function rename() {
  const file = selectedFile.value
  if (!file) return
  const name = newName.value.trim()
  if (!name || name.lastIndexOf('.') < 1 || !name.toLowerCase().endsWith('.' + file.extension)) {
    return ElMessage.warning('请输入文件名称并保留原扩展名')
  }
  await renameFile(file, name)
  renameOpen.value = false
  await getFiles()
}

async function move(files: FileResource[], restore = false) {
  if (!restore && !await confirmAction('将选中的 ' + files.length + ' 个文件移入回收站？', '移入回收站', {
    confirmButtonText: '移入回收站', cancelButtonText: '取消', type: 'warning'
  }).catch(() => false)) return
  await changeFileTrash(files.map(file => file.fileId), restore).finally(getFiles).catch(() => undefined)
}

async function purge(file: FileResource) {
  if (!await confirmAction('彻底删除“' + file.fileName + '”？删除后无法恢复。', '彻底删除', {
    confirmButtonText: '彻底删除', cancelButtonText: '取消', type: 'warning', confirmButtonClass: 'el-button--danger'
  }).catch(() => false)) return
  await purgeFile(file.fileId).finally(getFiles).catch(() => undefined)
}

const detailTab = ref('info')
const detailsOpen = ref(false)
const loadingReferences = ref(false)
const links = ref<FileReference[]>([])
const userDetail = ref<{ open: (id: string) => void }>()
const noticeDetail = ref<{ open: (id: string) => void }>()

async function details(file: FileResource, showReferences = false) {
  selectedFile.value = file
  links.value = []
  detailTab.value = showReferences ? 'references' : 'info'
  detailsOpen.value = true
  loadingReferences.value = !!file.referenceCount && !file.trashTime
  if (!loadingReferences.value) return
  try {
    const result = await fileReferences(file.fileId)
    if (selectedFile.value?.fileId === file.fileId) links.value = result.data
  } catch {
    if (selectedFile.value?.fileId === file.fileId) detailsOpen.value = false
  } finally {
    if (selectedFile.value?.fileId === file.fileId) loadingReferences.value = false
  }
}

function openBusiness(link: FileReference) {
  if (link.businessType === 'avatar') userDetail.value?.open(link.businessId)
  else noticeDetail.value?.open(link.businessId)
}

const previewOpen = ref(false)
const previewUrl = ref('')
const previewLoading = ref(false)
const previewError = ref('')
const kind = ref('')
const sheetName = ref('')
const sheetRows = ref<Record<string, string | number>[]>([])
const sheetColumns = ref<{ key: string, title: string }[]>([])
let previewRequest: AbortController | undefined
let worker: Worker | undefined
let previewTimer: number | undefined
const excelLimit = 5 * 1024 * 1024
const excelTimeout = 12_000

function previewKind(file: FileResource) {
  if (['png', 'jpg', 'jpeg', 'gif', 'bmp'].includes(file.extension)) return 'image'
  if (['mp4', 'avi', 'rmvb'].includes(file.extension)) return 'video'
  if (['xls', 'xlsx'].includes(file.extension)) return 'excel'
  return file.extension === 'pdf' ? 'pdf' : ''
}

let thumbnailRequest: AbortController | undefined

function clearThumbs() {
  thumbnailRequest?.abort()
  thumbnailRequest = undefined
  for (const url of Object.values<string>(thumbs.value)) {
    if (url.startsWith('blob:')) URL.revokeObjectURL(url)
  }
  thumbs.value = {}
}

watch([view, rows], async (_values: unknown, _previous: unknown, cleanup: (fn: () => void) => void) => {
  clearThumbs()
  if (view.value !== 'grid' || trash.value || !can('download')) return
  const ids = rows.value.filter((file: FileResource) => previewKind(file) === 'image').map((f: FileResource) => f.fileId)
  if (!ids.length) return
  const controller = thumbnailRequest = new AbortController()
  cleanup(clearThumbs)
  try {
    const result = await fileLinks(ids, true, controller.signal)
    await Promise.allSettled(Array.from(result, async ([id, entry]) => {
      const url = await previewLink(entry, controller.signal)
      if (!controller.signal.aborted && active) thumbs.value[id] = url
      else if (url.startsWith('blob:')) URL.revokeObjectURL(url)
    }))
  } catch {
    // 无法取得缩略图时仍显示文件格式。
    if (!controller.signal.aborted) thumbs.value = {}
  }
})

function closePreview() {
  previewRequest?.abort()
  previewRequest = undefined
  worker?.terminate()
  worker = undefined
  window.clearTimeout(previewTimer)
  if (previewUrl.value.startsWith('blob:')) URL.revokeObjectURL(previewUrl.value)
  previewUrl.value = ''
  sheetRows.value = []
  previewLoading.value = false
}

function previewFailed() {
  closePreview()
  previewError.value = '无法预览，请下载后查看'
}

async function openFile(file: FileResource) {
  if (file.trashTime || !can('download') || !previewKind(file)) return details(file)
  closePreview()
  selectedFile.value = file
  kind.value = previewKind(file)
  previewOpen.value = true
  previewLoading.value = true
  previewError.value = ''
  const current = previewRequest = new AbortController()
  try {
    if (kind.value === 'excel' && (file.fileSize || 0) > excelLimit) {
      previewError.value = '仅支持预览 5 MB 以内的 Excel 文件'
      previewLoading.value = false
      return
    }
    const signed = await fileLinks([file.fileId], true, current.signal)
    if (current.signal.aborted) return
    const entry = signed.get(file.fileId)!
    if (kind.value !== 'excel') {
      const url = await previewLink(entry, current.signal)
      if (current.signal.aborted) {
        if (url.startsWith('blob:')) URL.revokeObjectURL(url)
        return
      }
      previewUrl.value = url
      previewLoading.value = false
      return
    }
    const body = await readObject(entry, current.signal, excelLimit)
    if (current.signal.aborted) return
    worker = new Worker(new URL('./sheetPreview.worker.ts', import.meta.url), {type: 'module'})
    worker.onerror = previewFailed
    previewTimer = window.setTimeout(previewFailed, excelTimeout)
    worker.onmessage = ({data}: MessageEvent<{ sheet: string, values: string[][] } | null>) => {
      if (current.signal.aborted) return
      if (!data?.values.length) return previewFailed()
      sheetName.value = data.sheet
      sheetColumns.value = data.values[0].map((_value, i) => ({key: 'c' + i, title: String.fromCharCode(65 + i)}))
      sheetRows.value = data.values.map((cells, index) => ({
        index, ...Object.fromEntries(cells.map((value, i) => ['c' + i, value]))
      }))
      worker?.terminate()
      window.clearTimeout(previewTimer)
      previewLoading.value = false
    }
    worker.postMessage(body, [body])
  } catch {
    if (!current.signal.aborted) previewFailed()
  }
}

const downloading = ref(false)
const downloadProgress = ref('')
const maxFiles = 100
const packLimit = 200 * 1024 * 1024

async function download(files: FileResource[], archive = false) {
  if (!files.length || downloading.value) return
  const size = files.reduce((sum, f) => sum + (f.fileSize || 0), 0)
  if (archive && (files.length > maxFiles || size > packLimit)) return ElMessage.warning('打包下载最多 100 个文件、200 MB')
  downloading.value = true
  const failed: string[] = []
  const chunks: Blob[] = []
  const names = new Set<string>()
  let used = 0
  let complete = 0
  try {
    downloadProgress.value = '正在获取下载地址'
    const zip = archive ? await import('fflate') : null
    // 以原始字节流写入 ZIP，按文件依次读取，不在内存中同时保留全部源文件。
    const writer = zip ? new zip.Zip((error, part) => {
      if (error) throw error
      chunks.push(new Blob([new Uint8Array(part)]))
    }) : null
    let signed = await fileLinks(files.map(f => f.fileId), false)
    for (const [i, file] of files.entries()) {
      downloadProgress.value = (archive ? '打包下载 ' : '下载 ') + (i + 1) + ' / ' + files.length
      const controller = new AbortController()
      const timeout = window.setTimeout(() => controller.abort(), 120_000)
      try {
        const entry = signed.get(file.fileId)
        if (!entry || entry.expiresAt <= Date.now()) {
          signed = await fileLinks(files.slice(i).map(f => f.fileId), false, controller.signal)
        }
        const data = await readObject(signed.get(file.fileId)!, controller.signal, archive ? packLimit - used : Infinity)
        if (file.fileSize != null && data.byteLength !== file.fileSize) throw new Error('文件大小不一致')
        let name = file.fileName
        const dot = name.lastIndexOf('.')
        for (let index = 2; names.has(name.toLowerCase()); index++) {
          name = file.fileName.slice(0, dot) + ' (' + index + ')' + file.fileName.slice(dot)
        }
        names.add(name.toLowerCase())
        if (writer && zip) {
          const item = new zip.ZipPassThrough(name)
          writer.add(item)
          item.push(new Uint8Array(data), true)
          used += data.byteLength
        } else {
          saveAs(new Blob([data]), name)
        }
        complete++
      } catch {
        failed.push(file.fileName)
      } finally {
        window.clearTimeout(timeout)
      }
    }
    if (writer) {
      writer.end()
      if (complete) saveAs(new Blob(chunks, {type: 'application/zip'}), '文件资源_' + Date.now() + '.zip')
    }
    if (failed.length) {
      await ElMessageBox.alert(failed.join('、'), '下载失败（' + failed.length + '）', {
        type: 'warning', confirmButtonText: '确定', customClass: 'file-download-errors'
      }).catch(() => undefined)
    }
  } catch (error) {
    if (!axios.isCancel(error)) ElMessage.error('下载失败')
  } finally {
    downloading.value = false
  }
}
</script>

<style scoped lang="scss">
@use '../../../../shared/platinum';

.file-library {
  min-height: 65dvh;

  &.is-dropping {
    outline: 2px dashed var(--admin-primary);
    outline-offset: -.4rem;
    background: var(--admin-active-bg);
    border-radius: var(--admin-panel-radius);
  }
}

.library-navigation, .library-navigation nav, .gallery-bar, .thumbnail-actions, .file-source {
  display: flex;
  align-items: center;
}

.library-navigation {
  justify-content: space-between;
  margin-bottom: var(--admin-space-3);
  gap: .6rem;
  flex-wrap: wrap;

  nav {
    flex-wrap: wrap;
    border: 1px solid var(--glass-edge);
    border-radius: calc(var(--admin-radius) + .25rem);
    gap: .18rem;
    padding: .23rem;
    background: var(--glass-panel);
    box-shadow: var(--glass-shadow);
  }

  button {
    display: inline-flex;
    gap: .36rem;
    align-items: center;
    justify-content: center;
    padding: .5rem .92rem;
    border: none;
    border-radius: var(--admin-radius);
    background: none;
    color: var(--admin-muted);
    font: inherit;
    font-size: .88rem;
    font-weight: 500;
    cursor: pointer;

    &:hover {
      background: var(--admin-accent);
      color: var(--admin-fg);
    }

    &[aria-pressed=true] {
      @include platinum.liquid-selection;
    }
  }
}

.library-view {
  --segment-padding: .78rem;
}

.library-view :deep(.el-radio-button__inner) {
  display: inline-flex;
  justify-content: center;
  align-items: center;
  font-size: 1rem;
  padding: 0;
}

.library-info {
  color: var(--admin-muted);
  font-size: .82rem;
}

.file-source {
  justify-content: center;
  gap: .3rem;

  .el-icon {
    color: var(--mac-blue);
  }
}

.library-tools {
  .el-button + .el-button {
    margin: 0;
  }
}

.is-grid {
  .library-tools, .file-gallery, :deep(.pagination-container) {
    padding: var(--admin-space-3) var(--admin-space-4);
    border: 1px solid var(--glass-edge);
    border-radius: var(--admin-panel-radius);
    background: var(--glass-sheen), var(--glass-panel);
    box-shadow: var(--glass-rim);
  }

  .library-tools {
    gap: .5rem;
    align-items: center;
    margin-bottom: 0;
    border-bottom-width: 0;
    border-end-start-radius: 0;
    border-end-end-radius: 0;
  }

  .file-gallery {
    border-radius: 0;
    min-width: 0;
    padding-top: .5rem;
  }

  :deep(.pagination-container) {
    margin: 0;
    border-start-start-radius: 0;
    border-start-end-radius: 0;
    border-top-width: 0;
  }
}

.gallery-bar, .thumbnail-actions {
  justify-content: space-between;
}

.thumbnail-grid {
  --thumb-height: clamp(4.5rem, calc(var(--gallery-height) / 2 - 7.9rem), 6.5rem);
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(min(12rem, 100%), 1fr));
  padding: .65rem .5rem;
  gap: .8rem;

  article {
    display: grid;
    justify-items: center;
    min-width: 0;
    padding: .35rem .75rem .55rem;
    border-radius: var(--admin-panel-radius);
    border: 1px solid var(--glass-edge);
    gap: .25rem;
    background: var(--glass-panel);
    box-shadow: var(--glass-rim);
    transition: transform .2s ease .5s, box-shadow .2s ease .5s;

    &:hover {
      box-shadow: var(--glass-shadow);
      transform: translateY(-4px);
    }

    &.selected {
      @include platinum.liquid-row;
    }
  }

  .thumbnail-actions {
    width: 100%;
  }

  .thumbnail {
    display: grid;
    grid-template-rows: var(--thumb-height) auto;
    width: 100%;
    min-width: 0;
    justify-items: center;
    align-items: center;
    gap: .4rem;
    font: inherit;
    cursor: pointer;
    border: none;
    background: none;
    color: var(--admin-fg);

    img {
      max-width: 100%;
      max-height: var(--thumb-height);
      object-fit: contain;
      border-radius: var(--admin-radius);
    }

    strong {
      font-weight: 550;
      font-size: .88rem;
      width: 100%;
      overflow: hidden;
      white-space: nowrap;
      text-overflow: ellipsis;
    }

    .format-tile {
      font-size: .91rem;
      height: min(5.15rem, var(--thumb-height));
      width: auto;
      aspect-ratio: .825;
      border-radius: .64rem;
      padding-top: .7rem;
      background: linear-gradient(225deg, transparent 50%, color-mix(in srgb, var(--format-color) 30%, var(--admin-surface)) 51%) top right / 1.16rem 1.16rem no-repeat,
      linear-gradient(145deg, var(--admin-surface), color-mix(in srgb, var(--format-color) 16%, var(--admin-surface)));
      clip-path: polygon(0 0, calc(100% - 1.16rem) 0, 100% 1.16rem, 100% 100%, 0 100%);
      box-shadow: inset 0 -4px 10px color-mix(in srgb, var(--format-color) 6%, transparent);
    }
  }
}

.file-description {
  display: grid;
  grid-template-columns: auto minmax(0, 1fr);
  column-gap: 1.5rem;
  row-gap: 1rem;

  dt {
    color: var(--admin-muted);
  }

  dd {
    margin: 0;
    color: var(--admin-fg);
    overflow-wrap: anywhere;
  }
}

.reference-list {
  padding: 0;
  list-style: none;

  li {
    display: flex;
    align-items: baseline;
    gap: 1rem;
    padding: .9rem 0;
    border-bottom: 1px solid var(--admin-border);
  }

  .el-button {
    min-width: 0;
    white-space: normal;
    overflow-wrap: anywhere;
  }
}

.preview-stage {
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  align-items: center;
  justify-items: center;
  min-height: 28dvh;

  img, video {
    max-width: 100%;
    max-height: 65dvh;
    border-radius: var(--admin-radius);
  }

  iframe {
    width: 100%;
    height: 61dvh;
    border: none;
  }

  .sheet-sample {
    width: 100%;
  }
}

@media (min-width: 769px) and (max-width: 1100px) {
  .file-source .el-icon, :deep(.el-table-v2__row-cell.referenceCount .el-icon) {
    display: none;
  }
  .file-source, :deep(.el-table-v2__row-cell:is(.fileSize, .ownerName)) {
    font-size: .8rem;
  }
  :deep(.el-table-v2__row-cell.referenceCount .el-button > span) {
    margin-left: 0;
  }
}

@media (max-width: 768px) {
  .library-navigation .el-select {
    flex: 1;
    min-width: 0;
  }
  .library-navigation :deep(.el-select__wrapper) {
    min-height: 44px;
  }
  .thumbnail-grid .library-info {
    text-align: center;
    font-size: .75rem;
  }
  .thumbnail-grid article {
    padding-inline: .4rem;
  }
  .library-view {
    margin-inline-start: auto;
  }
  .thumbnail-grid {
    grid-template-columns: repeat(auto-fill, minmax(min(8rem, 100%), 1fr));
  }
}

@media (prefers-reduced-motion: reduce) {
  .thumbnail-grid article:hover {
    transform: none;
    transition: none;
  }
}
</style>
