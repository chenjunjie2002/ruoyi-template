<template>
  <div class="user-info-head">
    <img :src="userStore.avatar" role="button" tabindex="0" @click="editCropper" @keydown.enter="editCropper"
         @keydown.space.prevent="editCropper" alt="点击上传头像" title="点击上传头像" class="img-circle img-lg"/>
    <el-dialog :title="title" v-model="open" append-to-body :before-close="requestClose" @opened="modalOpened" @close="closeDialog">
      <el-row :inert="uploading || undefined">
        <el-col :xs="24" :md="12" :style="{ height: 'clamp(14rem, 40dvh, 24rem)' }">
          <image-cropper v-if="image" ref="cropper" :key="image" :src="image" :ratio="[1, 1]" fixed-box
                         @img-load="imageLoaded" @real-time="realTime" @ready="ready = $event && !loadingImage" @change="dirty = true"/>
        </el-col>
        <el-col :xs="24" :md="12" class="avatar-preview-column">
          <div class="avatar-upload-preview">
            <img :src="previews.url" :style="previews.img"/>
          </div>
        </el-col>
      </el-row>
      <div class="avatar-controls" :inert="uploading || undefined">
        <el-upload
            :show-file-list="false"
            :before-upload="beforeUpload"
            :disabled="uploading"
        >
          <async-button kind="upload" :disabled="uploading">选择</async-button>
        </el-upload>
        <async-button kind="zoomIn" :disabled="!ready" aria-label="放大" @click="changeScale(1)" icon-only/>
        <async-button kind="zoomOut" :disabled="!ready" aria-label="缩小" @click="changeScale(-1)" icon-only/>
        <async-button kind="rotateLeft" :disabled="!ready" aria-label="向左旋转" @click="rotateLeft" icon-only/>
        <async-button kind="rotateRight" :disabled="!ready" aria-label="向右旋转" @click="rotateRight" icon-only/>
        <async-button kind="confirm" :disabled="!ready" :loading="uploading" @click="uploadImg">提交</async-button>
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import type {CSSProperties} from 'vue'
import ImageCropper from '@/components/ImageCropper.vue'
import modal, {allowDiscard} from '@/plugins/modal'
import {uploadAvatar} from "@/api/system/user"
import axios from 'axios'
import useUserStore from "@/store/modules/user"

const emit = defineEmits<{saved: []}>()
const userStore = useUserStore()
const cropper = useTemplateRef('cropper')

const open = ref<boolean>(false)
let visible = false
const uploading = ref(false)
const title = ref<string>("修改头像")

const image = ref('')
let loadingImage = false
let pendingFile: File | undefined
const previews = ref<{url?: string, img?: CSSProperties}>({})

function releaseImage() {
  if (image.value.startsWith('blob:')) URL.revokeObjectURL(image.value)
  image.value = ''
}
onBeforeUnmount(releaseImage)

/** 编辑头像 */
function editCropper() {
  if (uploading.value) return
  open.value = true
}

/** 打开弹出层结束时的回调 */
function modalOpened() {
  visible = true
  loadImage()
}

/** 向左旋转 */
function rotateLeft() {
  cropper.value?.rotateLeft()
}

/** 向右旋转 */
function rotateRight() {
  cropper.value?.rotateRight()
}

/** 图片缩放 */
function changeScale(num: number) {
  num = num || 1
  cropper.value?.changeScale(num)
}

/** 上传预处理 */
function beforeUpload(file: File) {
  if (!["image/jpeg", "image/png"].includes(file.type)) {
    modal.msgError("文件格式错误，请上传图片类型,如：JPG，PNG后缀的文件。")
    return false
  }
  if (!open.value || uploading.value) return false
  dirty.value = true
  pendingFile = file
  loadImage()
  return false
}

// 裁剪器加载期间仍会读取容器尺寸。等本次加载完成再替换实例，只保留最后一次选择。
function loadImage() {
  ready.value = false
  previews.value = {}
  if (!visible || loadingImage) return
  releaseImage()
  image.value = pendingFile ? URL.createObjectURL(pendingFile) : userStore.avatar
  pendingFile = undefined
  loadingImage = !!image.value
}

function imageLoaded(status: string) {
  loadingImage = false
  if (!visible || !open.value) return releaseImage()
  if (pendingFile || (!dirty.value && image.value !== userStore.avatar)) return loadImage()
  if (status !== 'success') {
    ready.value = false
    if (dirty.value) modal.msgError("图片无法读取，请重新选择")
  }
}

const ready = ref(false)
const dirty = ref(false)
function changed() {
  return open.value && dirty.value
}
async function requestClose(done: () => void) {
  if (!uploading.value && (!changed() || await allowDiscard())) done()
}
defineExpose({saving: uploading, changed, reset: () => { open.value = false }})

async function uploadImg() {
  if (uploading.value || !ready.value || !cropper.value) return
  const owner = userStore.id
  uploading.value = true
  try {
    const data = await cropper.value.getCropBlob()
    const response = await uploadAvatar(data)
    if (owner !== userStore.id) return
    open.value = false
    userStore.avatar = response.data.url
    emit('saved')
    modal.msgSuccess("修改成功")
  } catch (error: any) {
    if (!axios.isCancel(error) && !error?.notified) modal.msgError("上传图片失败")
  } finally {
    uploading.value = false
  }
}

/** 实时预览 */
function realTime(data: typeof previews.value) {
  if (visible && !loadingImage) previews.value = data
}

/** 关闭窗口 */
function closeDialog() {
  ready.value = false
  dirty.value = false
  previews.value = {}
  visible = false
  pendingFile = undefined
  if (!loadingImage) releaseImage()
}
</script>

<style lang='scss' scoped>
.avatar-preview-column {
  display: grid;
  place-items: center;
  @media (max-width: 991px) {
    display: none;
  }
}

.avatar-controls {
  display: flex;
  align-items: center;
  justify-content: center;
  flex-wrap: wrap;
  gap: .5rem;
  margin-top: 1rem;

  .el-button {
    margin: 0;
    min-height: 44px;
  }
}

.user-info-head {
  position: relative;
  display: inline-grid;
  height: 120px;

  > img {
    grid-area: 1 / 1;
  }
}

.user-info-head:hover:after {
  pointer-events: none;
  content: "+";
  grid-area: 1 / 1;
  color: #eee;
  background: rgba(0, 0, 0, 0.5);
  font-size: 24px;
  font-style: normal;
  -webkit-font-smoothing: antialiased;
  -moz-osx-font-smoothing: grayscale;
  cursor: pointer;
  line-height: 110px;
  border-radius: 50%;
}
</style>