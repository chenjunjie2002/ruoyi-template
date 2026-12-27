<template>
  <div class="upload-file">
    <el-upload
        multiple
        :http-request="uploadFile"
        :before-upload="handleBeforeUpload"
        :file-list="fileList"
        :limit="limit"
        :on-error="handleUploadError"
        :on-exceed="handleExceed"
        :on-success="handleUploadSuccess"
        :show-file-list="false"
        class="upload-file-uploader"
        ref="fileUpload"
        v-if="!disabled"
    >
      <!-- 上传按钮 -->
      <async-button kind="upload" :loading="uploading">选取文件</async-button>
    </el-upload>
    <!-- 上传提示 -->
    <div class="el-upload__tip" v-if="showTip && !disabled">
      请上传
      <template v-if="fileSize"> 大小不超过 <b style="color: var(--el-color-danger)">{{ fileSize }}MB</b></template>
      <template v-if="fileType"> 格式为 <b style="color: var(--el-color-danger)">{{ fileType.join("/") }}</b></template>
      的文件
    </div>
    <!-- 文件列表 -->
    <transition-group ref="uploadFileList" class="upload-file-list el-upload-list el-upload-list--text"
                      name="el-fade-in-linear" tag="ul">
      <li :key="file.uid" class="el-upload-list__item ele-upload-list__item-content" v-for="(file, index) in fileList">
        <el-link :href="file.url.startsWith('https://') ? file.url : undefined" underline="never" target="_blank">
          <span class="el-icon-document"> {{ getFileName(file.name) }} </span>
        </el-link>
        <div class="ele-upload-list__item-content-action">
          <el-link underline="never"  :disabled="uploading" @click="handleDelete(index)" type="danger" v-if="!disabled">&nbsp;删除</el-link>
        </div>
      </li>
    </transition-group>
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

/** 上传列表中的文件记录。 */
interface UploadFileItem {
  /** 文件在当前上传列表内的标识。 */
  uid?: number;
  /** 原始文件名。 */
  name: string;
  /** 文件访问地址。 */
  url: string;
}

/** 允许传入的文件地址、文件记录或混合列表。 */
type UploadValue = string | UploadFileItem | (string | UploadFileItem)[]
/** 文件数量、格式和上传交互限制。 */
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

/** 上传状态和文件值变更事件。 */
interface UploadEvents {
  /** 通知父组件上传状态发生变化。 */
  (event: 'uploading', busy: boolean): void
  /** 同步绑定值。 */
  (event: 'update:modelValue', value: string): void
}

/** 合并默认值后的文件上传配置。 */
type ResolvedUploadProps = Required<Omit<UploadProps, 'modelValue'>> & Pick<UploadProps, 'modelValue'>
const props: Readonly<ResolvedUploadProps> = withDefaults(defineProps<UploadProps>(), {
  limit: 5,
  fileSize: 5, // MB
  /**
   * 创建当前上传组件默认允许的扩展名列表。
   *
   * @returns 默认扩展名数组
   */
  fileType: (): string[] => ["doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "pdf"],
  isShowTip: true,
  disabled: false,
  drag: true
})

const uploadFileList: TemplateRef<{$el: HTMLElement}> = useTemplateRef<{$el: HTMLElement}>('uploadFileList')
const emit: UploadEvents = defineEmits<UploadEvents>()
// 只接受当前表单发起的上传回调，切换记录后旧文件仍可在任务列表完成。
const pending: Reactive<Set<number>> = reactive<Set<number>>(new Set<number>())
onBeforeUnmount((): void => pending.clear())
const uploading: ComputedRef<boolean> = computed<boolean>((): boolean => pending.size > 0)
watch(uploading, (busy: boolean): void => emit('uploading', busy))
defineExpose({uploading})
const uploadList: Ref<UploadFileItem[]> = ref<UploadFileItem[]>([])
const fileList: Ref<UploadFileItem[]> = ref<UploadFileItem[]>([])
const showTip: ComputedRef<boolean> = computed<boolean>(
    (): boolean => props.isShowTip && Boolean(props.fileType || props.fileSize)
)

watch((): UploadValue | undefined => props.modelValue, (val: UploadValue | undefined): void => {
  pending.clear()
  uploadList.value = []
  if (val) {
    let temp: number = 1
    // 首先将值转为数组
    const list: (string | UploadFileItem)[] = Array.isArray(val) ? val : typeof val === 'string' ? val.split(',') : [val]
    // 然后将数组转为对象数组
    fileList.value = list.map((item: string | UploadFileItem): UploadFileItem => {
      if (typeof item === "string") {
        item = {name: item, url: item}
      }
      item.uid = item.uid || new Date().getTime() + temp++
      return item
    })
  } else {
    fileList.value = []
  }
}, {deep: true, immediate: true})

// 上传前校检格式和大小
/**
 * 按组件的文件类型和大小限制校验本次选择。
 *
 * @param file - 待上传的原始文件
 * @returns 满足上传条件时为 true
 */
function handleBeforeUpload(file: UploadRawFile): boolean {
  // 校检文件类型
  if (props.fileType.length > 0) {
    const extension: string | undefined = file.name.split('.').pop()?.toLowerCase()
    if (!file.name.includes('.') || !props.fileType.some((type: string): boolean => type.toLowerCase() === extension)) {
      modal.msgError(`文件格式不正确，请上传${props.fileType.join("/")}格式文件!`)
      return false
    }
  }
  // 校检文件名是否包含特殊字符
  if (file.name.includes(',')) {
    modal.msgError('文件名不正确，不能包含英文逗号!')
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
  pending.add(file.uid)
  return true
}

// 文件个数超出
/** 在选择数量超过组件限制时提示最大文件数。 */
function handleExceed(): void {
  modal.msgError(`上传文件数量不能超过 ${props.limit} 个!`)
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
  if (!axios.isCancel(error)) modal.msgError(error.message || '上传文件失败')
  uploadedSuccessfully()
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

// 删除文件
/**
 * 按列表位置删除文件并同步剩余地址。
 *
 * @param index - 要删除的文件下标
 */
function handleDelete(index: number): void {
  fileList.value.splice(index, 1)
  emit("update:modelValue", listToString(fileList.value))
}

// 上传结束处理
/** 所有在途上传结束后将本批成功项合并到列表并同步绑定值。 */
function uploadedSuccessfully(): void {
  if (!uploading.value && uploadList.value.length) {
    fileList.value = fileList.value.filter((f: UploadFileItem): boolean => f.url !== undefined).concat(uploadList.value)
    uploadList.value = []
    emit("update:modelValue", listToString(fileList.value))
  }
}

// 获取文件名称
/**
 * 从文件路径中提取用于展示的末段文件名。
 *
 * @param name - 文件名称或完整地址
 * @returns 适合列表展示的文件名
 */
function getFileName(name: string): string {
  // 如果是url那么取最后的名字 如果不是直接返回
  if (name.lastIndexOf("/") > -1) {
    const tail: string = name.slice(name.lastIndexOf("/") + 1)
    try {
      return decodeURIComponent(tail)
    } catch {
      return tail
    }
  } else {
    return name
  }
}

// 对象转成指定字符串分隔
/**
 * 按当前展示顺序将文件地址拼接为表单值。
 *
 * @param list - 已上传文件列表
 * @param separator - 地址间隔符，缺省使用逗号
 * @returns 拼接后的文件地址文本
 */
function listToString(list: UploadFileItem[], separator?: string): string {
  let strs: string = ""
  separator = separator || ","
  for (let i in list) {
    if (list[i].url) {
      strs += list[i].url + separator
    }
  }
  return strs != '' ? strs.substr(0, strs.length - 1) : ''
}

// 初始化拖拽排序
onMounted((): void => {
  if (props.drag && !props.disabled) {
    nextTick((): void => {
      const element: HTMLElement | undefined = uploadFileList.value?.$el
      if (element) {
        Sortable.create(element, {
          ghostClass: 'file-upload-darg',
          // 检查当前上传状态是否允许拖动排序。
          onMove: (): boolean => !uploading.value,
          // 按拖动前后的下标移动条目并同步新的文件顺序。
          onEnd: (evt: SortableEvent): void => {
            const movedItem: UploadFileItem = fileList.value.splice(evt.oldIndex, 1)[0]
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
.file-upload-darg {
  opacity: 0.5;
  background: var(--admin-active-bg);
}

.upload-file-uploader {
  margin-bottom: 5px;
}

.upload-file-list .el-upload-list__item {
  border: 1px solid var(--admin-border);
  line-height: 2;
  margin-bottom: 10px;
  position: relative;
  transition: none !important;
}

.upload-file-list .ele-upload-list__item-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
  color: inherit;
}

.ele-upload-list__item-content-action .el-link {
  margin-right: 10px;
}
</style>
