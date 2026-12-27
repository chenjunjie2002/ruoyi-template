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
import type {Ref, ComputedRef, TemplateRef, Reactive} from 'vue'
import modal from '@/plugins/modal'
import axios from 'axios'
import type {UploadFile, UploadRawFile} from 'element-plus/es/components/upload'
import {uploadFile} from '@/api/common'
import Sortable, {type SortableEvent} from 'sortablejs'
import type {UploadFileResult} from '@/types/api/common'

interface UploadImageItem {
  uid?: number;
  name: string;
  url: string;
}

type UploadValue = string | UploadImageItem | (string | UploadImageItem)[]
interface UploadProps {
  modelValue?: UploadValue
  limit?: number
  fileSize?: number
  fileType?: string[]
  isShowTip?: boolean
  disabled?: boolean
  drag?: boolean
}

interface UploadEvents {
  (event: 'uploading', busy: boolean): void
  (event: 'update:modelValue', value: string): void
}

type ResolvedUploadProps = Required<Omit<UploadProps, 'modelValue'>> & Pick<UploadProps, 'modelValue'>
const props: Readonly<ResolvedUploadProps> = withDefaults(defineProps<UploadProps>(), {
  limit: 5,
  fileSize: 5, // MB
  fileType: (): string[] => ["png", "jpg", "jpeg"],
  isShowTip: true,
  disabled: false,
  drag: true
})

const imageUpload: TemplateRef<{$el: HTMLElement}> = useTemplateRef<{$el: HTMLElement}>('imageUpload')
const emit: UploadEvents = defineEmits<UploadEvents>()
// 只接受当前表单发起的上传回调，切换记录后旧文件仍可在任务列表完成。
const pending: Reactive<Set<number>> = reactive<Set<number>>(new Set<number>())
onBeforeUnmount((): void => pending.clear())
const uploading: ComputedRef<boolean> = computed<boolean>((): boolean => pending.size > 0)
watch(uploading, (busy: boolean): void => emit('uploading', busy))
defineExpose({uploading})
const uploadList: Ref<UploadImageItem[]> = ref<UploadImageItem[]>([])
const dialogImageUrl: Ref<string> = ref<string>("")
const dialogVisible: Ref<boolean> = ref<boolean>(false)
const fileList: Ref<UploadImageItem[]> = ref<UploadImageItem[]>([])
const showTip: ComputedRef<boolean> = computed<boolean>(
    (): boolean => props.isShowTip && Boolean(props.fileType || props.fileSize)
)

watch((): UploadValue | undefined => props.modelValue, (val: UploadValue | undefined): void => {
  pending.clear()
  uploadList.value = []
  if (val) {
    // 首先将值转为数组
    const list: (string | UploadImageItem)[] = Array.isArray(val) ? val : typeof val === 'string' ? val.split(',') : [val]
    // 然后将数组转为对象数组
    fileList.value = list.map((item: string | UploadImageItem): UploadImageItem => {
      if (typeof item === "string") {
        item = {name: item, url: item}
      }
      return item
    })
  } else {
    fileList.value = []
  }
}, {deep: true, immediate: true})

// 上传前校验
function handleBeforeUpload(file: UploadRawFile): boolean {
  const extension: string | undefined = file.name.split('.').pop()?.toLowerCase()
  const allowed: boolean = !props.fileType.length || props.fileType.some((type: string): boolean => type.toLowerCase() === extension)
  if (!allowed || !file.name.includes('.') || (file.type && !file.type.startsWith('image/'))) {
    modal.msgError(`文件格式不正确，请上传${props.fileType.join("/")}图片格式文件!`)
    return false
  }
  if (file.name.includes(',')) {
    modal.msgError('文件名不正确，不能包含英文逗号!')
    return false
  }
  if (props.fileSize) {
    const isLt: boolean = file.size <= props.fileSize * 1024 * 1024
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
  const findex: number = fileList.value.map((f: UploadImageItem): string => f.name).indexOf(file.name)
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
    fileList.value = fileList.value.filter((f: UploadImageItem): boolean => f.url !== undefined).concat(uploadList.value)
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
function handlePictureCardPreview(file: UploadFile): void {
  dialogImageUrl.value = file.url || ''
  dialogVisible.value = true
}

// 对象转成指定字符串分隔
function listToString(list: UploadImageItem[], separator?: string): string {
  let strs: string = ""
  separator = separator || ","
  for (let i in list) {
    if (undefined !== list[i].url && list[i].url.indexOf("blob:") !== 0) {
      strs += list[i].url + separator
    }
  }
  return strs != "" ? strs.substr(0, strs.length - 1) : ""
}

// 初始化拖拽排序
onMounted((): void => {
  if (props.drag && !props.disabled) {
    nextTick((): void => {
      const element: HTMLElement | null | undefined = imageUpload.value?.$el.querySelector<HTMLElement>('.el-upload-list')
      if (element) {
        Sortable.create(element, {
          onMove: (): boolean => !uploading.value,
          onEnd: (evt: SortableEvent): void => {
            const movedItem: UploadImageItem = fileList.value.splice(evt.oldIndex, 1)[0]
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
