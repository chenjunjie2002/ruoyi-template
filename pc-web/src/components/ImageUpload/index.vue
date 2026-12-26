<template>
  <div class="component-upload-image">
    <el-upload
        multiple
        :disabled="disabled"
        :http-request="uploadFile"
        list-type="picture-card"
        :on-success="handleUploadSuccess"
        :before-upload="handleBeforeUpload"
        :limit="limit"
        :on-error="handleUploadError"
        :on-exceed="handleExceed"
        ref="imageUpload"
        :before-remove="handleDelete"
        :show-file-list="true"
        :file-list="fileList"
        :on-preview="handlePictureCardPreview"
        :class="{ hide: fileList.length >= limit }"
    >
      <el-icon class="avatar-uploader-icon">
        <plus/>
      </el-icon>
    </el-upload>
    <!-- 上传提示 -->
    <div class="el-upload__tip" v-if="showTip && !disabled">
      请上传
      <template v-if="fileSize">
        大小不超过 <b style="color: var(--el-color-danger)">{{ fileSize }}MB</b>
      </template>
      <template v-if="fileType">
        格式为 <b style="color: var(--el-color-danger)">{{ fileType.join("/") }}</b>
      </template>
      的文件
    </div>

    <el-dialog
        v-model="dialogVisible"
        title="预览"
        append-to-body
    >
      <img
          :src="dialogImageUrl"
          style="display: block; max-width: 100%; margin: 0 auto"
      />
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import modal from '@/plugins/modal'
import axios from 'axios'
import type {UploadFile, UploadRawFile} from 'element-plus/es/components/upload'
import {uploadFile} from '@/api/common'
import Sortable from 'sortablejs'
import type {UploadFileResult} from '@/types/api/common'

interface UploadImageItem {
  uid?: number;
  name: string;
  url: string;
}

const props = defineProps({
  modelValue: [String, Object, Array],
  // 图片数量限制
  limit: {
    type: Number,
    default: 5
  },
  // 大小限制(MB)
  fileSize: {
    type: Number,
    default: 5
  },
  // 文件类型, 例如['png', 'jpg', 'jpeg']
  fileType: {
    type: Array as () => string[],
    default: () => ["png", "jpg", "jpeg"]
  },
  // 是否显示提示
  isShowTip: {
    type: Boolean,
    default: true
  },
  // 禁用组件（仅查看图片）
  disabled: {
    type: Boolean,
    default: false
  },
  // 拖动排序
  drag: {
    type: Boolean,
    default: true
  }
})

const imageUpload = useTemplateRef<{ $el: HTMLElement }>('imageUpload')
const emit = defineEmits()
// 只接受当前表单发起的上传回调，切换记录后旧文件仍可在任务列表完成。
const pending = reactive(new Set<number>())
onBeforeUnmount(() => pending.clear())
const uploading = computed(() => pending.size > 0)
watch(uploading, (busy: boolean) => emit('uploading', busy))
defineExpose({uploading})
const uploadList = ref<UploadImageItem[]>([])
const dialogImageUrl = ref("")
const dialogVisible = ref(false)
const fileList = ref<UploadImageItem[]>([])
const showTip = computed(
    () => props.isShowTip && (props.fileType || props.fileSize)
)

watch(() => props.modelValue, (val: any) => {
  pending.clear()
  uploadList.value = []
  if (val) {
    // 首先将值转为数组
    const list = Array.isArray(val) ? val : typeof val === 'string' ? val.split(',') : [val]
    // 然后将数组转为对象数组
    fileList.value = list.map((item: any) => {
      if (typeof item === "string") {
        item = {name: item, url: item}
      }
      return item
    })
  } else {
    fileList.value = []
    return []
  }
}, {deep: true, immediate: true})

// 上传前校验
function handleBeforeUpload(file: UploadRawFile): boolean {
  const extension = file.name.split('.').pop()?.toLowerCase()
  const allowed = !props.fileType.length || props.fileType.some((type: string) => type.toLowerCase() === extension)
  if (!allowed || !file.name.includes('.') || (file.type && !file.type.startsWith('image/'))) {
    modal.msgError(`文件格式不正确，请上传${props.fileType.join("/")}图片格式文件!`)
    return false
  }
  if (file.name.includes(',')) {
    modal.msgError('文件名不正确，不能包含英文逗号!')
    return false
  }
  if (props.fileSize) {
    const isLt = file.size <= props.fileSize * 1024 * 1024
    if (!isLt) {
      modal.msgError(`上传文件大小不能超过 ${props.fileSize} MB!`)
      return false
    }
  }
  pending.add(file.uid)
  return true
}

// 文件个数超出
function handleExceed(): void {
  modal.msgError(`上传文件数量不能超过 ${props.limit} 个!`)
}

// 上传成功回调
function handleUploadSuccess({url}: UploadFileResult, file: UploadFile): void {
  if (!pending.delete(file.uid)) return
  uploadList.value.push({name: url, url})
  uploadedSuccessfully()
}

// 删除图片
function handleDelete(file: UploadFile): boolean {
  if (file.status === 'uploading' || file.status === 'ready') {
    pending.delete(file.uid)
    uploadedSuccessfully()
    return true
  }
  if (uploading.value) return false
  const findex = fileList.value.map((f: UploadImageItem) => f.name).indexOf(file.name)
  if (findex > -1) {
    fileList.value.splice(findex, 1)
    emit("update:modelValue", listToString(fileList.value))
    return false
  }
  return true
}

// 上传结束处理
function uploadedSuccessfully(): void {
  if (!uploading.value && uploadList.value.length) {
    fileList.value = fileList.value.filter((f: UploadImageItem) => f.url !== undefined).concat(uploadList.value)
    uploadList.value = []
    emit("update:modelValue", listToString(fileList.value))
  }
}

// 上传失败
function handleUploadError(error: Error, file: UploadFile): void {
  if (!pending.delete(file.uid)) return
  if (!axios.isCancel(error)) modal.msgError(error.message || '上传图片失败')
  uploadedSuccessfully()
}

// 预览
function handlePictureCardPreview(file: any): void {
  dialogImageUrl.value = file.url || ''
  dialogVisible.value = true
}

// 对象转成指定字符串分隔
function listToString(list: UploadImageItem[], separator?: string): string {
  let strs = ""
  separator = separator || ","
  for (let i in list) {
    if (undefined !== list[i].url && list[i].url.indexOf("blob:") !== 0) {
      strs += list[i].url + separator
    }
  }
  return strs != "" ? strs.substr(0, strs.length - 1) : ""
}

// 初始化拖拽排序
onMounted(() => {
  if (props.drag && !props.disabled) {
    nextTick(() => {
      const element = imageUpload.value?.$el?.querySelector('.el-upload-list') as HTMLElement
      if (element) {
        Sortable.create(element, {
          onMove: () => !uploading.value,
          onEnd: (evt: any) => {
            const movedItem = fileList.value.splice(evt.oldIndex, 1)[0]
            fileList.value.splice(evt.newIndex, 0, movedItem)
            emit('update:modelValue', listToString(fileList.value))
          }
        })
      }
    })
  }
})
</script>

<style scoped lang="scss">
// .el-upload--picture-card 控制加号部分
:deep(.hide .el-upload--picture-card) {
  display: none;
}

:deep(.el-upload.el-upload--picture-card.is-disabled) {
  display: none !important;
}
</style>
