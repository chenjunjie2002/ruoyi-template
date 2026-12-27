<template>
  <input v-if="type === 'url'" ref="uploadRef" type="file" accept="image/jpeg,image/png"
         class="editor-img-uploader" multiple @change="chooseImages"/>
  <div class="editor">
    <quill-editor
        ref="quillEditorRef"
        v-model:content="content"
        contentType="html"
        @textChange="contentChanged"
        @ready="onQuillReady"
        :toolbar="showToolbar ? toolbarOptions : false"
        :options="options"
        :style="styles"
    />
  </div>
</template>

<script setup lang="ts">
import type {UploadFileResult} from '@/types'
import type {Ref, ComputedRef} from 'vue'
import modal from '@/plugins/modal'
import type {default as Quill, QuillOptions} from 'quill'
import type {default as Toolbar, ToolbarConfig} from 'quill/modules/toolbar'
import {QuillEditor} from "@vueup/vue-quill"
import "@vueup/vue-quill/dist/vue-quill.snow.css"
import {uploadFile} from '@/api/common'
import axios from 'axios'

interface EditorEvents {
  (event: 'update:modelValue', value: string | undefined): void
  (event: 'uploading', busy: boolean): void
}

interface EditorProps {
  modelValue?: string
  height?: number | null
  minHeight?: number | null
  readOnly?: boolean
  fileSize?: number
  type?: 'url' | 'base64'
  showToolbar?: boolean
}

const emit: EditorEvents = defineEmits<EditorEvents>()
const uploadRef: Ref<HTMLInputElement | undefined> = ref<HTMLInputElement>()

type EditorSettings = Required<Omit<EditorProps, 'modelValue'>> & Pick<EditorProps, 'modelValue'>
const props: Readonly<EditorSettings> = withDefaults(defineProps<EditorProps>(), {
  height: null,
  minHeight: null,
  readOnly: false,
  fileSize: 5, // MB
  type: 'url',
  showToolbar: true
})

// 工具栏配置
const toolbarOptions: ToolbarConfig = [
  ['bold', 'italic', 'underline', 'strike'],
  ['blockquote', 'code-block'],
  [{list: 'ordered'}, {list: 'bullet'}],
  [{indent: '-1'}, {indent: '+1'}],
  [{size: ['small', false, 'large', 'huge']}],
  [{header: [1, 2, 3, 4, 5, 6, false]}],
  [{color: []}, {background: []}],
  [{align: []}],
  ['clean'],
  ['link', 'image', 'video']
]

type EditorOptions = Pick<QuillOptions, 'theme' | 'bounds' | 'debug' | 'modules' | 'placeholder' | 'readOnly'>
const options: Ref<EditorOptions> = ref<EditorOptions>({
  theme: "snow",
  bounds: document.body,
  debug: "warn",
  modules: {},
  placeholder: "请输入内容",
  readOnly: props.readOnly
})

const styles: ComputedRef<Record<string, string>> = computed<Record<string, string>>((): Record<string, string> => {
  const style: Record<string, string> = {}
  if (props.minHeight) {
    style.minHeight = `${props.minHeight}px`
  }
  if (props.height) {
    style.height = `${props.height}px`
  }
  return style
})

const content: Ref<string> = ref<string>("")
watch((): string | undefined => props.modelValue, (v: string | undefined): void => {
  if (v !== content.value) {
    content.value = v == undefined ? "<p></p>" : v
  }
}, {immediate: true})

// 如果设置了上传地址则自定义图片上传事件
let quillInstance: Quill | null = null
let quillRoot: HTMLElement | null = null
interface PendingImage {index: number, url?: string}
const pending: PendingImage[] = []

function adjustInsertions(delta: {transformPosition: (index: number, priority: boolean) => number}): void {
  for (const item of pending) item.index = delta.transformPosition(item.index, true)
}

function chooseImages(event: Event): void {
  const input: EventTarget | null = event.target
  if (!(input instanceof HTMLInputElement)) return
  Array.from(input.files || []).forEach(insertImage)
  input.value = ''
}

// 初始化时 Quill 会重排服务端 HTML，只有用户编辑才回写表单。
let initialHtml: string = ''
let initialValue: string | undefined
function contentChanged({source}: {source: string}): void {
  if (!quillInstance || source !== 'user') return
  emit('update:modelValue', content.value === initialHtml ? initialValue : content.value)
}

function onQuillReady(quill: Quill): void {
  if (!quill) return
  quill.update('silent')
  initialHtml = quill.root.innerHTML
  initialValue = props.modelValue
  quillInstance = quill
  if (!props.readOnly && props.type === 'url') {
    const toolbar: Toolbar | undefined = quill.getModule('toolbar') as Toolbar | undefined
    if (props.showToolbar && toolbar) {
      toolbar.addHandler('image', (value: boolean): void => {
        if (value) {
          uploadRef.value?.click()
        } else {
          quill.format('image', false)
        }
      })
    }
    quill.on('text-change', adjustInsertions)
    quillRoot = quill.root
    quillRoot.addEventListener('paste', handlePasteCapture, true)
    quillRoot.addEventListener('drop', handlePasteCapture, true)
  }
}

onBeforeUnmount((): void => {
  quillInstance?.off('text-change', adjustInsertions)
  pending.length = 0
  quillInstance = null
  if (quillRoot) {
    quillRoot.removeEventListener('paste', handlePasteCapture, true)
    quillRoot.removeEventListener('drop', handlePasteCapture, true)
    quillRoot = null
  }
})

// 上传前校检格式和大小
function handleBeforeUpload(file: File): boolean {
  if (!["image/jpeg", "image/jpg", "image/png"].includes(file.type) || !/\.(jpe?g|png)$/i.test(file.name)) {
    modal.msgError(`图片格式错误!`)
    return false
  }
  // 校检文件大小
  if (props.fileSize) {
    const isLt: boolean = file.size <= props.fileSize * 1024 * 1024
    if (!isLt) {
      modal.msgError(`上传文件大小不能超过 ${props.fileSize} MB!`)
      return false
    }
  }
  return true
}

// 复制粘贴图片处理
function handlePasteCapture(e: ClipboardEvent | DragEvent): void {
  const clipboard: DataTransfer | null = 'dataTransfer' in e ? e.dataTransfer : e.clipboardData
  if (clipboard && clipboard.items) {
    for (let i: number = 0; i < clipboard.items.length; i++) {
      const item: DataTransferItem = clipboard.items[i]
      if (item.kind === 'file' && item.type.startsWith('image/')) {
        e.preventDefault()
        e.stopImmediatePropagation()
        const file: File | null = item.getAsFile()
        if (file) insertImage(file)
      }
    }
  }
}

async function insertImage(file: File): Promise<void> {
  const editor: Quill | null = quillInstance
  if (!editor || !handleBeforeUpload(file)) return
  const insertion: PendingImage = {index: editor.getSelection()?.index ?? editor.selection.savedRange.index}
  pending.push(insertion)
  emit('uploading', true)
  try {
    const {url}: UploadFileResult = await uploadFile({file}, 'notice')
    insertion.url = url
  } catch (error: unknown) {
    insertion.url = ''
    if (editor === quillInstance && !axios.isCancel(error)) modal.msgError('图片插入失败')
  }
  if (editor !== quillInstance) return
  // 并发上传按选择顺序落位，不把完成较晚的图片插入新的光标位置或其他公告。
  while (pending.length && pending[0].url !== undefined) {
    const {index, url}: PendingImage = pending[0]
    pending.shift()
    if (!url) continue
    const focused: boolean = editor.getSelection()?.index === index
    editor.insertEmbed(index, 'image', url, 'user')
    pending.forEach((item: PendingImage): void => { if (item.index === index) item.index++ })
    if (focused) editor.setSelection(index + 1, 0, 'silent')
  }
  emit('uploading', pending.length > 0)
}
</script>

<style>
.editor-img-uploader {
  display: none;
}

.editor, .ql-toolbar {
  white-space: pre-wrap !important;
  line-height: normal !important;
}

.quill-img {
  display: none;
}

.ql-snow .ql-tooltip[data-mode="link"]::before {
  content: "请输入链接地址:";
}

.ql-snow .ql-tooltip.ql-editing a.ql-action::after {
  border-right: 0px;
  content: "保存";
  padding-right: 0px;
}

.ql-snow .ql-tooltip[data-mode="video"]::before {
  content: "请输入视频地址:";
}

.ql-snow .ql-picker.ql-size .ql-picker-label::before,
.ql-snow .ql-picker.ql-size .ql-picker-item::before {
  content: "14px";
}

.ql-snow .ql-picker.ql-size .ql-picker-label[data-value="small"]::before,
.ql-snow .ql-picker.ql-size .ql-picker-item[data-value="small"]::before {
  content: "10px";
}

.ql-snow .ql-picker.ql-size .ql-picker-label[data-value="large"]::before,
.ql-snow .ql-picker.ql-size .ql-picker-item[data-value="large"]::before {
  content: "18px";
}

.ql-snow .ql-picker.ql-size .ql-picker-label[data-value="huge"]::before,
.ql-snow .ql-picker.ql-size .ql-picker-item[data-value="huge"]::before {
  content: "32px";
}

.ql-snow .ql-picker.ql-header .ql-picker-label::before,
.ql-snow .ql-picker.ql-header .ql-picker-item::before {
  content: "文本";
}

.ql-snow .ql-picker.ql-header .ql-picker-label[data-value="1"]::before,
.ql-snow .ql-picker.ql-header .ql-picker-item[data-value="1"]::before {
  content: "标题1";
}

.ql-snow .ql-picker.ql-header .ql-picker-label[data-value="2"]::before,
.ql-snow .ql-picker.ql-header .ql-picker-item[data-value="2"]::before {
  content: "标题2";
}

.ql-snow .ql-picker.ql-header .ql-picker-label[data-value="3"]::before,
.ql-snow .ql-picker.ql-header .ql-picker-item[data-value="3"]::before {
  content: "标题3";
}

.ql-snow .ql-picker.ql-header .ql-picker-label[data-value="4"]::before,
.ql-snow .ql-picker.ql-header .ql-picker-item[data-value="4"]::before {
  content: "标题4";
}

.ql-snow .ql-picker.ql-header .ql-picker-label[data-value="5"]::before,
.ql-snow .ql-picker.ql-header .ql-picker-item[data-value="5"]::before {
  content: "标题5";
}

.ql-snow .ql-picker.ql-header .ql-picker-label[data-value="6"]::before,
.ql-snow .ql-picker.ql-header .ql-picker-item[data-value="6"]::before {
  content: "标题6";
}

.ql-snow .ql-picker.ql-font .ql-picker-label::before,
.ql-snow .ql-picker.ql-font .ql-picker-item::before {
  content: "标准字体";
}

.ql-snow .ql-picker.ql-font .ql-picker-label[data-value="serif"]::before,
.ql-snow .ql-picker.ql-font .ql-picker-item[data-value="serif"]::before {
  content: "衬线字体";
}

.ql-snow .ql-picker.ql-font .ql-picker-label[data-value="monospace"]::before,
.ql-snow .ql-picker.ql-font .ql-picker-item[data-value="monospace"]::before {
  content: "等宽字体";
}
</style>
