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
import {imageUploadError} from '@shared/error-code'
import type {Ref, ComputedRef, TemplateRef, Reactive} from 'vue'
import modal from '@/plugins/modal'
import axios from 'axios'
import type {UploadFile, UploadRawFile} from 'element-plus/es/components/upload'
import {uploadFile} from '@/api/common'
import Sortable, {type SortableEvent} from 'sortablejs'
import type {UploadFileResult} from '@/types/api/common'

/** 上传列表中的图片记录。 */
interface UploadImageItem {
  /** 文件在当前上传列表内的标识。 */
  uid?: number;
  /** 原始文件名。 */
  name: string;
  /** 文件访问地址。 */
  url: string;
}

/** 允许传入的图片地址、图片记录或混合列表。 */
type UploadValue = string | UploadImageItem | (string | UploadImageItem)[]
/** 图片数量、格式和上传交互限制。 */
interface UploadProps {
  /** 当前绑定的文件值。 */
  modelValue?: UploadValue
  /** 允许的文件数量。 */
  limit?: number
  /** 单个文件大小上限（MiB）。 */
  fileSize?: number
  /** 允许的文件扩展名。 */
  fileType?: string[]
  /** 是否显示上传限制说明。 */
  isShowTip?: boolean
  /** 是否禁用上传操作。 */
  disabled?: boolean
  /** 是否启用拖动排序。 */
  drag?: boolean
}

/** 上传状态和图片值变更事件。 */
interface UploadEvents {
  /** 通知父组件上传状态发生变化。 */
  (event: 'uploading', busy: boolean): void
  /** 同步绑定值。 */
  (event: 'update:modelValue', value: string): void
}

/** 合并默认值后的图片上传配置。 */
type ResolvedUploadProps = Required<Omit<UploadProps, 'modelValue'>> & Pick<UploadProps, 'modelValue'>
const props: Readonly<ResolvedUploadProps> = withDefaults(defineProps<UploadProps>(), {
  limit: 5,
  fileSize: 5, // MB
  /**
   * 创建当前上传组件默认允许的扩展名列表。
   *
   * @returns 默认扩展名数组
   */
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
/**
 * 按组件的文件类型和大小限制校验本次选择。
 *
 * @param file - 待上传的原始文件
 * @returns 满足上传条件时为 true
 */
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
/** 在选择数量超过组件限制时提示最大文件数。 */
function handleExceed(): void {
  modal.msgError(`上传文件数量不能超过 ${props.limit} 个!`)
}

// 上传成功回调
/**
 * 仅接收仍在等待的上传结果，并在批次完成后合并文件地址。
 *
 * @param event - 包含 url 的上传结果
 * @param file - 对应的上传文件
 */
function handleUploadSuccess({url}: UploadFileResult, file: UploadFile): void {
  if (!pending.delete(file.uid)) return
  uploadList.value.push({name: url, url})
  uploadedSuccessfully()
}

// 删除图片
/**
 * 移除待上传图片或已完成图片，避免并发上传期间错删列表项。
 *
 * @param file - 请求移除的图片
 * @returns 允许上传组件移除该条目时为 true
 */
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
/** 所有在途上传结束后将本批成功项合并到列表并同步绑定值。 */
function uploadedSuccessfully(): void {
  if (!uploading.value && uploadList.value.length) {
    fileList.value = fileList.value.filter((f: UploadImageItem): boolean => f.url !== undefined).concat(uploadList.value)
    uploadList.value = []
    emit("update:modelValue", listToString(fileList.value))
  }
}

// 上传失败
/**
 * 结束失败文件的等待状态，忽略主动取消并检查本批是否完成。
 *
 * @param error - 上传失败原因
 * @param file - 失败的文件
 */
function handleUploadError(error: Error, file: UploadFile): void {
  if (!pending.delete(file.uid)) return
  if (!axios.isCancel(error)) modal.msgError(error.message || imageUploadError)
  uploadedSuccessfully()
}

// 预览
/**
 * 使用选中的图片地址打开预览弹窗。
 *
 * @param file - 需要预览的图片
 */
function handlePictureCardPreview(file: UploadFile): void {
  dialogImageUrl.value = file.url || ''
  dialogVisible.value = true
}

// 对象转成指定字符串分隔
/**
 * 按当前展示顺序将文件地址拼接为表单值。
 *
 * @param list - 已上传文件列表
 * @param separator - 地址间隔符，缺省使用逗号
 * @returns 拼接后的文件地址文本
 */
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
          // 检查当前上传状态是否允许拖动排序。
          onMove: (): boolean => !uploading.value,
          // 按拖动前后的下标移动条目并同步新的文件顺序。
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
