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
import {imageReadError, imageUploadError, isNotified} from '@shared/error-code'
import type {TemplateRef, Ref, CSSProperties} from 'vue'
import type {R} from '@/types'
import ImageCropper from '@/components/ImageCropper.vue'
import modal, {allowDiscard} from '@/plugins/modal'
import {uploadAvatar} from "@/api/system/user"
import axios from 'axios'
import useUserStore from "@/store/modules/user"

const emit: (evt: 'saved') => void = defineEmits<{
  /** 头像保存成功后通知个人中心刷新版本号 */
  saved: []
}>()
const userStore: ReturnType<typeof useUserStore> = useUserStore()
const cropper: TemplateRef<InstanceType<typeof ImageCropper>> = useTemplateRef<InstanceType<typeof ImageCropper>>('cropper')

const open: Ref<boolean> = ref<boolean>(false)
let visible: boolean = false
const uploading: Ref<boolean> = ref<boolean>(false)
/** 头像裁剪弹窗标题。 */
const title: Ref<string> = ref<string>("修改头像")

const image: Ref<string> = ref<string>('')
let loadingImage: boolean = false
let pendingFile: File | undefined
const previews: Ref<{url?: string, img?: CSSProperties}> = ref<{url?: string, img?: CSSProperties}>({})

/** 回收当前图片的临时对象地址并清空预览源。 */
function releaseImage(): void {
  if (image.value.startsWith('blob:')) URL.revokeObjectURL(image.value)
  image.value = ''
}
onBeforeUnmount(releaseImage)

/** 没有上传任务时打开头像裁剪器。 */
function editCropper(): void {
  if (uploading.value) return
  open.value = true
}

/** 弹窗完全展开后加载裁剪器图片。 */
function modalOpened(): void {
  visible = true
  loadImage()
}

/** 将裁剪器内的头像向左旋转。 */
function rotateLeft(): void {
  cropper.value?.rotateLeft()
}

/** 将裁剪器内的头像向右旋转。 */
function rotateRight(): void {
  cropper.value?.rotateRight()
}

/**
 * 按指定步长缩放裁剪器内的图片。
 *
 * @param num - 缩放步长，未传入时取 1
 */
function changeScale(num: number): void {
  num = num || 1
  cropper.value?.changeScale(num)
}

/**
 * 检查图片格式并将 JPEG 或 PNG 图片交给裁剪器。
 *
 * @param file - 用户选择的原图
 * @returns 始终返回 false，阻止直接上传原图
 */
function beforeUpload(file: File): boolean {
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
/** 优先载入新选择的图片，等待上一次加载结束再切换图片。 */
function loadImage(): void {
  ready.value = false
  previews.value = {}
  if (!visible || loadingImage) return
  releaseImage()
  image.value = pendingFile ? URL.createObjectURL(pendingFile) : userStore.avatar
  pendingFile = undefined
  loadingImage = !!image.value
}

/**
 * 处理裁剪器加载结果，检查期间是否更换了图片或关闭了弹窗。
 *
 * @param status - 裁剪器报告的加载状态
 */
function imageLoaded(status: string): void {
  loadingImage = false
  if (!visible || !open.value) return releaseImage()
  if (pendingFile || (!dirty.value && image.value !== userStore.avatar)) return loadImage()
  if (status !== 'success') {
    ready.value = false
    if (dirty.value) modal.msgError(imageReadError)
  }
}

const ready: Ref<boolean> = ref<boolean>(false)
const dirty: Ref<boolean> = ref<boolean>(false)
/**
 * 检查当前头像裁剪是否有未保存的修改。
 *
 * @returns 弹窗已打开且修改未保存时为 true
 */
function changed(): boolean {
  return open.value && dirty.value
}
/**
 * 上传期间阻止关闭，存在修改时询问是否放弃。
 *
 * @param done - 允许关闭时执行的回调
 * @returns 关闭确认任务
 */
async function requestClose(done: () => void): Promise<void> {
  if (!uploading.value && (!changed() || await allowDiscard())) done()
}
defineExpose({
  saving: uploading, changed,
  /** 关闭头像编辑弹窗。 */
  reset: (): void => { open.value = false }
})

/**
 * 上传裁剪结果，仅在当前账号未切换时更新头像并通知个人中心。
 *
 * @returns 头像裁剪和上传任务
 */
async function uploadImg(): Promise<void> {
  if (uploading.value || !ready.value || !cropper.value) return
  const owner: string = userStore.id
  uploading.value = true
  try {
    const data: Blob = await cropper.value.getCropBlob()
    const response: R<{ url: string }> = await uploadAvatar(data)
    if (owner !== userStore.id) return
    open.value = false
    userStore.avatar = response.data.url
    emit('saved')
    modal.msgSuccess("修改成功")
  } catch (error: unknown) {
    if (!axios.isCancel(error) && !isNotified(error)) modal.msgError(imageUploadError)
  } finally {
    uploading.value = false
  }
}

/**
 * 在裁剪器可见且图片加载完成后更新实时预览。
 *
 * @param data - 裁剪器生成的预览数据
 */
function realTime(data: typeof previews.value): void {
  if (visible && !loadingImage) previews.value = data
}

/** 重置裁剪状态，清空待处理图片并释放临时资源。 */
function closeDialog(): void {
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