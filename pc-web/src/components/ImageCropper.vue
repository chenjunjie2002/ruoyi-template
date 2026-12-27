<template>
  <vue-cropper ref="cropper" :img="src" auto-crop :auto-crop-width="initialWidth" :auto-crop-height="initialHeight"
               :fixed="!!ratio" :fixed-number="ratio || [1, 1]" :fixed-box="fixedBox" output-type="png"
               @real-time="preview" @img-moving="changed" @crop-moving="changed" @wheel="changed"/>
</template>

<script setup lang="ts">
import type {Ref, ComputedRef, CSSProperties} from 'vue'
import 'vue-cropper/dist/index.css'
import {VueCropper} from 'vue-cropper'

interface CropPreview {url?: string, img?: CSSProperties}
interface CropControl {
  rotateLeft(): void
  rotateRight(): void
  changeScale(amount: number): void
  getCropBlob(callback: (blob: Blob) => void): void
}
interface Props {src: string, ratio?: [number, number], fixedBox?: boolean}
const props: Readonly<Props> = defineProps<Props>()
interface CropEvents {
  (event: 'change'): void
  (event: 'realTime', data: CropPreview): void
  (event: 'ready', ready: boolean): void
}
const emit: CropEvents = defineEmits<CropEvents>()
const cropper: Ref<CropControl | undefined> = ref<CropControl>()
const initialWidth: number = 200
const initialHeight: ComputedRef<number> = computed<number>((): number => props.ratio ? initialWidth * props.ratio[1] / props.ratio[0] : initialWidth)
const ready: Ref<boolean> = ref<boolean>(false)
watch((): string => props.src, (): void => {
  ready.value = false
  emit('ready', false)
})
function preview(data: CropPreview): void {
  if (data.url && !ready.value) {
    ready.value = true
    emit('ready', true)
  }
  emit('realTime', data)
}
function changed(): void {
  if (ready.value) emit('change')
}
function rotateLeft(): void {
  cropper.value!.rotateLeft()
  changed()
}
function rotateRight(): void {
  cropper.value!.rotateRight()
  changed()
}
function changeScale(amount: number): void {
  cropper.value!.changeScale(amount)
  changed()
}
function getCropBlob(): Promise<Blob> {
  return new Promise<Blob>((resolve: (value: Blob | PromiseLike<Blob>) => void, reject: (reason?: unknown) => void): void => {
    if (!ready.value) return reject(new Error('图片未加载'))
    cropper.value!.getCropBlob((blob: Blob): void => blob?.size ? resolve(blob) : reject(new Error('图片生成失败')))
  })
}
defineExpose({rotateLeft, rotateRight, changeScale, getCropBlob})
</script>
