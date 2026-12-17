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
import {QuillEditor} from "@vueup/vue-quill"
import "@vueup/vue-quill/dist/vue-quill.snow.css"
import {uploadFile} from '@/api/common'
import axios from 'axios'

const emit = defineEmits(['update:modelValue', 'uploading'])
const uploadRef = ref<HTMLInputElement>()

const {proxy} = getCurrentInstance()

const quillEditorRef = ref()

const props = defineProps({
  /* 编辑器的内容 */
  modelValue: {
    type: String
  },
  /* 高度 */
  height: {
    type: Number,
    default: null
  },
  /* 最小高度 */
  minHeight: {
    type: Number,
    default: null
  },
  /* 只读 */
  readOnly: {
    type: Boolean,
    default: false
  },
  /* 上传文件大小限制(MB) */
  fileSize: {
    type: Number,
    default: 5
  },
  /* 类型（base64格式、url格式） */
  type: {
    type: String,
    default: "url"
  },
  // 是否显示工具栏
  showToolbar: {
    type: Boolean,
    default: true
  }
})

// 工具栏配置
const toolbarOptions = [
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

const options = ref({
  theme: "snow",
  bounds: document.body,
  debug: "warn",
  modules: {},
  placeholder: "请输入内容",
  readOnly: props.readOnly
})

const styles = computed(() => {
  const style: Record<string, string> = {}
  if (props.minHeight) {
    style.minHeight = `${props.minHeight}px`
  }
  if (props.height) {
    style.height = `${props.height}px`
  }
  return style
})

const content = ref("")
watch(() => props.modelValue, (v: string) => {
  if (v !== content.value) {
    content.value = v == undefined ? "<p></p>" : v
  }
}, {immediate: true})

// 如果设置了上传地址则自定义图片上传事件
let quillInstance: any = null
let quillRoot: any = null
const pending: {index: number, url?: string}[] = []

function adjustInsertions(delta: {transformPosition: (index: number, priority: boolean) => number}) {
  for (const item of pending) item.index = delta.transformPosition(item.index, true)
}

function chooseImages(event: Event) {
  const input = event.target as HTMLInputElement
  Array.from(input.files || []).forEach(insertImage)
  input.value = ''
}

// 初始化时 Quill 会重排服务端 HTML，只有用户编辑才回写表单。
let initialHtml = ''
let initialValue: string | undefined
function contentChanged({source}: {source: string}) {
  if (!quillInstance || source !== 'user') return
  emit('update:modelValue', content.value === initialHtml ? initialValue : content.value)
}

function onQuillReady(quill: any) {
  if (!quill) return
  quill.update('silent')
  initialHtml = quill.root.innerHTML
  initialValue = props.modelValue
  quillInstance = quill
  if (!props.readOnly && props.type === 'url') {
    const toolbar = quill.getModule('toolbar')
    if (props.showToolbar && toolbar) {
      toolbar.addHandler('image', (value: any) => {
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

onBeforeUnmount(() => {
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
function handleBeforeUpload(file: File) {
  if (!["image/jpeg", "image/jpg", "image/png"].includes(file.type) || !/\.(jpe?g|png)$/i.test(file.name)) {
    proxy.$modal.msgError(`图片格式错误!`)
    return false
  }
  // 校检文件大小
  if (props.fileSize) {
    const isLt = file.size <= props.fileSize * 1024 * 1024
    if (!isLt) {
      proxy.$modal.msgError(`上传文件大小不能超过 ${props.fileSize} MB!`)
      return false
    }
  }
  return true
}

// 复制粘贴图片处理
function handlePasteCapture(e: ClipboardEvent | DragEvent) {
  const clipboard = 'dataTransfer' in e ? e.dataTransfer : e.clipboardData
  if (clipboard && clipboard.items) {
    for (let i = 0; i < clipboard.items.length; i++) {
      const item = clipboard.items[i]
      if (item.kind === 'file' && item.type.startsWith('image/')) {
        e.preventDefault()
        e.stopImmediatePropagation()
        const file = item.getAsFile()
        if (file) insertImage(file)
      }
    }
  }
}

async function insertImage(file: File) {
  const editor = quillInstance
  if (!editor || !handleBeforeUpload(file)) return
  const insertion = {index: editor.getSelection()?.index ?? editor.selection.savedRange.index, url: undefined as string | undefined}
  pending.push(insertion)
  emit('uploading', true)
  try {
    const {url} = await uploadFile({file}, 'notice')
    insertion.url = url
  } catch (error) {
    insertion.url = ''
    if (editor === quillInstance && !axios.isCancel(error)) proxy.$modal.msgError('图片插入失败')
  }
  if (editor !== quillInstance) return
  // 并发上传按选择顺序落位，不把完成较晚的图片插入新的光标位置或其他公告。
  while (pending.length && pending[0].url !== undefined) {
    const {index, url} = pending.shift()!
    if (!url) continue
    const focused = editor.getSelection()?.index === index
    editor.insertEmbed(index, 'image', url, 'user')
    pending.forEach(item => { if (item.index === index) item.index++ })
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
