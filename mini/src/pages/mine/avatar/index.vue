<template>
  <!-- #ifdef MP-WEIXIN -->
  <page-meta :page-style="$appearance.pageStyle" :background-color="$appearance.navigationColor">
    <navigation-bar :background-color="$appearance.navigationColor" :front-color="$appearance.dark ? '#ffffff' : '#000000'"/>
  </page-meta>
  <!-- #endif -->
  <mobile-navigation title="修改头像" back :before-back="guard.leave" :modified="guard.dirty.value">
    <view class="avatar-page">
      <image-cropper ref="cropper" :disabled="busy" :ratio="[1, 1]" @change="selection = $event">
        <button class="mobile-action" :class="buttonActions.upload.tone" :disabled="busy" @click="choose">
          <uni-icons :type="buttonActions.upload.mobileIcon" size="18" color="var(--action-tone)"/>选择头像
        </button>
        <button class="primary" :disabled="busy || !ready" :loading="busy" @click="submit">提交</button>
      </image-cropper>
    </view>
    <page-feedback/>
  </mobile-navigation>
</template>

<script setup lang="ts">
import {imageReadError, imageUploadError, isNotified} from '@shared/error-code'
import type {R} from '@/utils/request'
import MobileNavigation from '@/components/MobileNavigation.vue'
import {buttonActions} from '@shared/button-actions'
import {ref, type Ref} from 'vue'
import {onReady, onResize} from '@dcloudio/uni-app'
import {useUserStore} from '@/store'
import {uploadAvatar} from '@/api/system/user'
import {protectEditor} from '@/utils/common'
import modal from '@/plugins/modal'
import tab from '@/plugins/tab'
import ImageCropper from '@/components/ImageCropper.vue'
import PageFeedback from '@/components/PageFeedback.vue'

const user: ReturnType<typeof useUserStore> = useUserStore()
const cropper: Ref<InstanceType<typeof ImageCropper> | undefined> = ref<InstanceType<typeof ImageCropper>>()
const busy: Ref<boolean> = ref<boolean>(false)
const ready: Ref<boolean> = ref<boolean>(false)
const selected: Ref<string> = ref<string>('')
const selection: Ref<string> = ref<string>('')
const guard: ReturnType<typeof protectEditor> = protectEditor((): string => selected.value + '|' + selection.value, (): boolean => busy.value)

/**
 * 将初始头像或新选图片加载到裁剪器并更新就绪状态。
 *
 * @param src - 头像图片路径
 * @param initial - 是否为首次回显原头像
 * @returns 头像加载和裁剪器初始化任务
 */
async function load(src: string, initial: boolean = false): Promise<void> {
  if (!src || busy.value) return
  busy.value = true
  ready.value = false
  try {
    await cropper.value!.load(src)
    selected.value = src
    ready.value = true
  } catch {
    selected.value = ''
    selection.value = ''
    modal.msgError(imageReadError)
  } finally {
    busy.value = false
    if (initial || !ready.value) guard.begin()
  }
}
onReady((): void => {
  guard.begin()
  load(user.avatar, true)
})
onResize(({size}: Page.ResizeOption): void => { if (size) cropper.value?.resize(size) })

/** 从相册或相机选取一张原图作为待裁剪头像。 */
function choose(): void {
  if (busy.value) return
  uni.chooseImage({
    count: 1, sizeType: ['original'],
    // 将选择结果中的第一张图片载入裁剪器。
    success: (res: UniApp.ChooseImageSuccessCallbackResult): Promise<void> => load(res.tempFilePaths[0])
  })
}

/**
 * 裁剪并上传头像，保存后同步账号头像。
 *
 * @returns 裁剪、上传及用户状态更新任务
 */
async function submit(): Promise<void> {
  if (busy.value || !ready.value) return
  const owner: string = user.token
  busy.value = true
  try {
    const file: string = await cropper.value!.cropImage()
    if (!owner || owner !== user.token) return
    const {data}: R<{ url: string }> = await uploadAvatar(file)
    if (owner !== user.token) return
    user.setAvatar(data.url)
    guard.finish()
    modal.msgSuccess('修改成功')
    tab.navigateBack('/pages/mine/index')
  } catch (error: unknown) {
    if (!isNotified(error)) modal.msgError(imageUploadError)
  } finally {
    busy.value = false
  }
}
</script>

<style scoped>
.avatar-page button {
  flex: 1;
  margin: 0;
  min-height: 46px;
  padding: 0 8px;
  font-size: 15px;
  border-radius: 10px;
}
</style>
