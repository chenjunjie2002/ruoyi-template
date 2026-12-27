<template>
  <el-dialog :title="title" v-model="visible" append-to-body @close="handleClose"
             :close-on-press-escape="!isUploading" :close-on-click-modal="!isUploading" :show-close="!isUploading">
    <el-upload ref="uploadRef" :limit="1" accept=".xlsx, .xls" :action="action" :http-request="uploadExcel"
               :disabled="isUploading" :on-error="handleError" :on-change="handleFileChange"
               :on-remove="handleFileRemove" :on-success="handleResult" :auto-upload="false" drag>
      <el-icon class="el-icon--upload">
        <upload-filled/>
      </el-icon>
      <div class="el-upload__text">将文件拖到此处，或<em>点击上传</em></div>
      <template #tip>
        <div class="el-upload__tip text-center">
          <div class="el-upload__tip">
            <div>
              <div>{{ updateSupportLabel }}</div>
              <el-radio-group v-model="updateSupport" :disabled="isUploading" :aria-label="updateSupportLabel">
                <el-radio :value="true" class="tone-green">是</el-radio>
                <el-radio :value="false" class="tone-red">否</el-radio>
              </el-radio-group>
            </div>
          </div>
          <span>仅允许导入不超过 10 MB 的 xls、xlsx 文件。</span>
          <el-link v-if="templateUrl" type="primary" underline="never" style="font-size: 12px; vertical-align: baseline"
                   @click="handleDownloadTemplate">下载模板
          </el-link>
        </div>
      </template>
    </el-upload>
    <template #footer>
      <div class="dialog-footer">
        <async-button kind="cancel" :disabled="isUploading" @click="visible = false">取消</async-button>
        <async-button kind="confirm" :loading="isUploading" :disabled="isUploading" @click="handleSubmit">确定</async-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import type {Ref, ComputedRef, VNode} from 'vue'
import {ElMessageBox, type UploadInstance} from 'element-plus'
import modal from '@/plugins/modal'
import {download} from '@/utils/request'
import type {UploadFile} from 'element-plus/es/components/upload'
import {importExcel} from '@/api/common'
import {uploadLimit} from '@/store/modules/app'
import type {R} from '@/types/api/common'


/** 工作簿导入和模板下载配置。 */
interface ImportProps {
  /** 导入窗口标题。 */
  title?: string
  /** 工作簿导入接口路径。 */
  action: string
  /** 模板下载接口路径。 */
  templateAction?: string
  /** 模板下载时的文件名。 */
  templateFileName?: string
  /** 更新已有数据选项的文字。 */
  updateSupportLabel?: string
}

const props: Readonly<Required<ImportProps>> = withDefaults(defineProps<ImportProps>(), {
  title: '数据导入',
  templateAction: '',
  templateFileName: 'template',
  updateSupportLabel: '是否更新已经存在的数据'
})

const emit: (event: 'complete') => void = defineEmits<{
  /** 完成导入后通知父列表刷新。 */
  complete: []
}>()

const uploadRef: Ref<UploadInstance | undefined> = ref<UploadInstance>()
const visible: Ref<boolean> = ref<boolean>(false)
const selectedFile: Ref<UploadFile | null> = ref<UploadFile | null>(null)
const isUploading: Ref<boolean> = ref<boolean>(false)
const updateSupport: Ref<boolean> = ref<boolean>(false)

const templateUrl: ComputedRef<boolean> = computed<boolean>((): boolean => !!props.templateAction)

// 打开对话框（供父组件通过 ref 调用）
/** 重置更新选项和上传状态并打开导入弹窗。 */
function open(): void {
  updateSupport.value = false
  isUploading.value = false
  visible.value = true
  nextTick((): void => {
    selectedFile.value = null
    uploadRef.value?.clearFiles()
  })
}

// 关闭时清理
/** 清空所选文件及上传组件状态。 */
function handleClose(): void {
  isUploading.value = false
  selectedFile.value = null
  uploadRef.value?.clearFiles()
}

// 下载模板
/**
 * 用配置的接口和带时间标识的文件名下载导入模板。
 *
 * @returns 模板下载任务
 */
async function handleDownloadTemplate(): Promise<void> {
  await download(props.templateAction, {}, `${props.templateFileName}_${new Date().getTime()}.xlsx`)
}

/**
 * 将工作簿和是否覆盖现有数据的选项提交给导入接口。
 *
 * @param event - 包含 file 文件的上传参数
 * @returns 接口返回的导入结果和提示消息
 */
async function uploadExcel({file}: {file: File}): Promise<R<void>> {
  try {
    return await importExcel(props.action, file, updateSupport.value, (message: string): void => showResult(message, 'error'))
  } finally {
    isUploading.value = false
  }
}

/**
 * 仅提示尚未告知用户且未主动取消的导入错误。
 *
 * @param error - 上传或业务处理异常
 */
function handleError(error: Error & {notified?: boolean, code?: string}): void {
  if (error?.code === 'ERR_CANCELED') return
  if (!(error && typeof error === 'object' && 'notified' in error && error.notified)) modal.msgError('文件导入失败')
  // 部分记录可能已经导入，失败后仍需刷新。
  emit('complete')
}

/**
 * 只保留处于待上传状态的工作簿。
 *
 * @param file - 上传组件当前文件
 */
function handleFileChange(file: UploadFile): void {
  selectedFile.value = file.status === 'ready' ? file : null
}

/** 移除文件时清除待提交工作簿引用。 */
function handleFileRemove(): void {
  selectedFile.value = null
}

/**
 * 以保留换行的纯文本展示导入结果，避免解析用户输入的标记。
 *
 * @param message - 接口返回的结果说明
 * @param type - 提示框的消息类型
 */
function showResult(message: string, type: 'success' | 'error'): void {
  // 导入结果包含账号等用户输入，仅保留换行格式。
  const content: VNode = h('div', {style: {overflow: 'auto', maxHeight: '65vh', whiteSpace: 'pre-wrap', overflowWrap: 'anywhere'}},
    (message || '').replace(/<br\s*\/?>/gi, '\n'))
  ElMessageBox.alert(content, '导入结果', {type}).catch((): void => {})
}

/**
 * 清理导入列表、关闭弹窗并展示业务结果。
 *
 * @param response - 导入接口返回的响应
 */
function handleResult(response: R<void>): void {
  selectedFile.value = null
  uploadRef.value?.clearFiles()
  visible.value = false
  showResult(response.msg, 'success')
  emit('complete')
}

// 提交上传
/** 检查工作簿选择和上传状态后触发导入。 */
function handleSubmit(): void {
  if (isUploading.value || !uploadRef.value) return
  const file: UploadFile | null = selectedFile.value
  if (!file || !/\.xlsx?$/i.test(file.name)) {
    modal.msgError("请选择后缀为 “xls”或“xlsx”的文件。")
    return
  }
  if (!file.size || file.size > uploadLimit) {
    modal.msgError('导入文件不能为空，且不能超过 10 MB')
    return
  }
  isUploading.value = true
  uploadRef.value.submit()
}

defineExpose({open})
</script>
