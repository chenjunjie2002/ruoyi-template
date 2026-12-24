<template>
  <el-dialog :title="title" v-model="visible" append-to-body @close="handleClose"
             :close-on-press-escape="!isUploading" :close-on-click-modal="!isUploading" :show-close="!isUploading">
    <el-upload ref="uploadRef" :limit="1" accept=".xlsx, .xls" :action="uploadUrl" :http-request="uploadExcel"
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
                <el-radio :value="true">是</el-radio>
                <el-radio :value="false">否</el-radio>
              </el-radio-group>
            </div>
          </div>
          <span>仅允许导入xls、xlsx格式文件。</span>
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
import {uploadProps} from 'element-plus'
import type {UploadFile} from 'element-plus/es/components/upload'
import {checkResponse} from '@/utils/request'
import {errorMessage} from '@shared/error-code.js'
import {guardRequest} from '@/utils/version'
import type {R} from '@/types/api/common'
import {getToken} from '@/utils/auth'

const {proxy} = getCurrentInstance()

const props = defineProps({
  // 对话框标题
  title: {
    type: String,
    default: '数据导入'
  },
  // 上传接口地址（必传）
  action: {
    type: String,
    required: true
  },
  // 模板下载接口地址，不传则不显示下载模板链接
  templateAction: {
    type: String,
    default: ''
  },
  // 模板文件名前缀
  templateFileName: {
    type: String,
    default: 'template'
  },
  // 覆盖更新勾选框的说明文字
  updateSupportLabel: {
    type: String,
    default: '是否更新已经存在的数据'
  }
})

const emit = defineEmits(['complete'])

const uploadRef = ref<any>()
const visible = ref<boolean>(false)
const selectedFile = ref<UploadFile | null>(null)
const isUploading = ref<boolean>(false)
const updateSupport = ref<boolean>(false)

const uploadUrl = computed(() => {
  return import.meta.env.VITE_APP_BASE_API + props.action + '?updateSupport=' + (updateSupport.value ? 1 : 0)
})

const templateUrl = computed(() => !!props.templateAction)

// 打开对话框（供父组件通过 ref 调用）
function open(): void {
  updateSupport.value = false
  isUploading.value = false
  visible.value = true
  nextTick(() => {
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
async function handleDownloadTemplate() {
  await proxy.download(props.templateAction, {}, `${props.templateFileName}_${new Date().getTime()}.xlsx`)
}

// 复用组件默认上传，交给 el-upload 根据 Promise 结果触发成功或失败回调。
function uploadExcel(options: Record<string, unknown>) {
  return guardRequest(() => new Promise((resolve, reject) => {
    const headers = {Authorization: 'Bearer ' + getToken()}
    const xhr = uploadProps.httpRequest.default({...options, headers, onSuccess: resolve, onError: reject})
    xhr.timeout = 120000
    xhr.ontimeout = xhr.onabort = reject
  })).finally(() => { isUploading.value = false })
}

function handleError(error: {type?: string, code?: string, status?: number}) {
  if (error?.code === 'ERR_CANCELED') return
  proxy.$modal.msgError(error?.type === 'timeout' ? '系统接口请求超时' : errorMessage(error?.status, '后端接口连接异常'))
}

/** 文件选择处理 */
const handleFileChange = (file: UploadFile): void => {
  selectedFile.value = file.status === 'ready' ? file : null
}

/** 文件删除处理 */
const handleFileRemove = () => {
  selectedFile.value = null
}

function showResult(message: string, type: 'success' | 'error') {
  // 导入结果包含账号等用户输入，仅保留换行格式。
  const content = h('div', {style: {overflow: 'auto', maxHeight: '65vh', whiteSpace: 'pre-wrap', overflowWrap: 'anywhere'}},
    (message || '').replace(/<br\s*\/?>/gi, '\n'))
  proxy.$alert(content, '导入结果', {type}).catch(() => {})
}

// el-upload 的成功回调仅代表请求已返回，仍需判断响应中的业务码。
function handleResult(response: R) {
  selectedFile.value = null
  uploadRef.value?.clearFiles()
  try {
    checkResponse(response, message => showResult(message, 'error'))
    visible.value = false
    showResult(response.msg, 'success')
  } catch (error: any) {
    if (!error?.notified) throw error
  } finally {
    // 同一份文件可能部分行成功，失败回执也需要刷新列表。
    emit('complete')
  }
}

// 提交上传
function handleSubmit() {
  if (isUploading.value) return
  const file = selectedFile.value
  if (!file || !/\.xlsx?$/i.test(file.name)) {
    proxy.$modal.msgError("请选择后缀为 “xls”或“xlsx”的文件。")
    return
  }
  isUploading.value = true
  uploadRef.value.submit()
}

defineExpose({open})
</script>
