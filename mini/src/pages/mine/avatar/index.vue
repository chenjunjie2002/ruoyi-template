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
    modal.msgError('图片无法读取，请重新选择')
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

function choose(): void {
  if (busy.value) return
  uni.chooseImage({
    count: 1, sizeType: ['original'],
    success: (res: UniApp.ChooseImageSuccessCallbackResult): Promise<void> => load(res.tempFilePaths[0])
  })
}

async function submit(): Promise<void> {
  if (busy.value || !ready.value) return
  busy.value = true
  try {
    const file: string = await cropper.value!.cropImage()
    const {data}: R<{ url: string }> = await uploadAvatar(file)
    user.setAvatar(data.url)
    guard.finish()
    modal.msgSuccess('修改成功')
    tab.navigateBack('/pages/mine/index')
  } catch (error: unknown) {
    if (!(error as {notified?: boolean})?.notified) modal.msgError('上传图片失败')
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
