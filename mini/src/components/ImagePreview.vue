<template>
  <view class="picture-frame" role="button" :aria-label="alt" @click="open" @longpress="save">
    <uni-icons v-if="failed || !src" type="image" size="24" color="var(--admin-muted)"/>
    <image v-else :src="src" :mode="mode" :alt="alt" lazy-load :show-menu-by-longpress="false"
           @error="failed = true"/>
  </view>
</template>

<script setup lang="ts">
import {ref, watch, type Ref} from 'vue'
import modal from '@/plugins/modal'

const props: { readonly mode: string; readonly src: string; readonly alt: string; readonly preview: boolean; readonly allowSave: boolean } = defineProps({
  src: {type: String, default: ''},
  alt: {type: String, default: ''},
  mode: {type: String, default: 'aspectFill'},
  preview: {type: Boolean, default: true},
  allowSave: Boolean
})
const emit: (event: 'activate') => void = defineEmits(['activate'])
const failed: Ref<boolean> = ref<boolean>(false)
let saving: boolean = false
let longPress: boolean = false
watch((): string => props.src, (): void => { failed.value = false })

function open(): void {
  if (longPress || saving) {
    longPress = false
    return
  }
  if (!props.preview) return emit('activate')
  if (!failed.value && props.src) {
    uni.previewImage({current: props.src, urls: [props.src], showmenu: props.allowSave})
  }
}

async function save(): Promise<void> {
  if (saving || !props.allowSave || !props.src || failed.value) return
  longPress = true
  saving = true
  try {
    const src: string = props.src
    if (!await modal.confirm('保存图片？')) return
    const {path}: UniApp.GetImageInfoSuccessData = await uni.getImageInfo({src})
    // #ifdef MP-WEIXIN
    await uni.saveImageToPhotosAlbum({filePath: path})
    modal.msgSuccess('保存成功')
    // #endif
    // #ifdef H5
    const file: Response = await fetch(path, {credentials: 'omit'})
    if (!file.ok) throw new Error()
    const blob: Blob = await file.blob()
    const url: string = URL.createObjectURL(blob)
    const link: HTMLAnchorElement = document.createElement('a')
    link.href = url
    link.download = 'image.' + (blob.type.split('/')[1] || 'png')
    link.click()
    setTimeout((): void => URL.revokeObjectURL(url), 1000)
    // #endif
  } catch {
    modal.msgError('保存失败')
  } finally {
    saving = false
    longPress = false
  }
}
</script>

<style scoped>
.picture-frame {
  display: grid;
  place-items: center;
  background: var(--glass-panel);
  overflow: hidden;
}
.picture-frame image { display: block; width: 100%; height: 100%; }
</style>
