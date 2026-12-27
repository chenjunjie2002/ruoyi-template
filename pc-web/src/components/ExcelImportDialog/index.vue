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


interface ImportProps {
  title?: string
  action: string
  templateAction?: string
  templateFileName?: string
  updateSupportLabel?: string
}

const props: Readonly<Required<ImportProps>> = withDefaults(defineProps<ImportProps>(), {
  title: '数据导入',
  templateAction: '',
  templateFileName: 'template',
  updateSupportLabel: '是否更新已经存在的数据'
})

const emit: (event: 'complete') => void = defineEmits<{complete: []}>()

const uploadRef: Ref<UploadInstance | undefined> = ref<UploadInstance>()
const visible: Ref<boolean> = ref<boolean>(false)
const selectedFile: Ref<UploadFile | null> = ref<UploadFile | null>(null)
const isUploading: Ref<boolean> = ref<boolean>(false)
const updateSupport: Ref<boolean> = ref<boolean>(false)

const templateUrl: ComputedRef<boolean> = computed<boolean>((): boolean => !!props.templateAction)

// 打开对话框（供父组件通过 ref 调用）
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
function handleClose(): void {
  isUploading.value = false
  selectedFile.value = null
  uploadRef.value?.clearFiles()
}

// 下载模板
async function handleDownloadTemplate(): Promise<void> {
  await download(props.templateAction, {}, `${props.templateFileName}_${new Date().getTime()}.xlsx`)
}

async function uploadExcel({file}: {file: File}): Promise<R<void>> {
  try {
    return await importExcel(props.action, file, updateSupport.value, (message: string): void => showResult(message, 'error'))
  } finally {
    isUploading.value = false
  }
}

function handleError(error: Error & {notified?: boolean, code?: string}): void {
  if (error?.code === 'ERR_CANCELED') return
  if (!(error && typeof error === 'object' && 'notified' in error && error.notified)) modal.msgError('文件导入失败')
  // 部分记录可能已经导入，失败后仍需刷新。
  emit('complete')
}

/** 文件选择处理 */
function handleFileChange(file: UploadFile): void {
  selectedFile.value = file.status === 'ready' ? file : null
}

/** 文件删除处理 */
function handleFileRemove(): void {
  selectedFile.value = null
}

function showResult(message: string, type: 'success' | 'error'): void {
  // 导入结果包含账号等用户输入，仅保留换行格式。
  const content: VNode = h('div', {style: {overflow: 'auto', maxHeight: '65vh', whiteSpace: 'pre-wrap', overflowWrap: 'anywhere'}},
    (message || '').replace(/<br\s*\/?>/gi, '\n'))
  ElMessageBox.alert(content, '导入结果', {type}).catch((): void => {})
}

function handleResult(response: R<void>): void {
  selectedFile.value = null
  uploadRef.value?.clearFiles()
  visible.value = false
  showResult(response.msg, 'success')
  emit('complete')
}

// 提交上传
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
