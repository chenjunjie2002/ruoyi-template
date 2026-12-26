<template>
  <vue-cropper ref="cropper" :img="src" auto-crop :auto-crop-width="initialWidth" :auto-crop-height="initialHeight"
               :fixed="!!ratio" :fixed-number="ratio || [1, 1]" :fixed-box="fixedBox" output-type="png"
               @real-time="preview" @img-moving="changed" @crop-moving="changed" @wheel="changed"/>
</template>

<script setup lang="ts">
import 'vue-cropper/dist/index.css'
import {VueCropper} from 'vue-cropper'

const props = defineProps<{ src: string, ratio?: [number, number], fixedBox?: boolean }>()
const emit = defineEmits<{ realTime: [data: any], change: [], ready: [ready: boolean] }>()
const cropper = ref()
const initialWidth = 200
const initialHeight = computed(() => props.ratio ? initialWidth * props.ratio[1] / props.ratio[0] : initialWidth)
const ready = ref(false)
watch(() => props.src, () => {
  ready.value = false
  emit('ready', false)
})

function preview(data: any) {
  if (data.url && !ready.value) {
    ready.value = true
    emit('ready', true)
  }
  emit('realTime', data)
}

function changed() {
  if (ready.value) emit('change')
}

function rotateLeft() {
  cropper.value.rotateLeft()
  changed()
}

function rotateRight() {
  cropper.value.rotateRight()
  changed()
}

function changeScale(amount: number) {
  cropper.value.changeScale(amount)
  changed()
}

function getCropBlob() {
  return new Promise<Blob>((resolve, reject) => {
    if (!ready.value) return reject(new Error('图片未加载'))
    cropper.value.getCropBlob((blob: Blob) => blob?.size ? resolve(blob) : reject(new Error('图片生成失败')))
  })
}

defineExpose({rotateLeft, rotateRight, changeScale, getCropBlob})
</script>
