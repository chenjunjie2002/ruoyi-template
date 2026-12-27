<template>
  <vue-cropper ref="cropper" :img="src" auto-crop :auto-crop-width="initialWidth" :auto-crop-height="initialHeight"
               :fixed="!!ratio" :fixed-number="ratio || [1, 1]" :fixed-box="fixedBox" output-type="png"
               @real-time="preview" @img-moving="changed" @crop-moving="changed" @wheel="changed"/>
</template>

<script setup lang="ts">
import type {Ref, ComputedRef, CSSProperties} from 'vue'
import 'vue-cropper/dist/index.css'
import {VueCropper} from 'vue-cropper'

/** 实时裁剪预览所需的图片和样式。 */
interface CropPreview {
  /** 裁剪预览地址。 */
  url?: string,
  /** 预览图片的尺寸和定位样式。 */
  img?: CSSProperties
}
/** 底层裁剪实例对外提供的操作。 */
interface CropControl {
  /** 将当前裁剪图片向左旋转。 */
  rotateLeft(): void
  /** 将当前裁剪图片向右旋转。 */
  rotateRight(): void
  /**
   * 按给定增量调整裁剪图像的缩放比例。
   *
   * @param amount - 缩放步长
   */
  changeScale(amount: number): void
  /**
   * 通过回调提供底层裁剪结果。
   *
   * @param callback - 接收图片二进制内容的回调
   */
  getCropBlob(callback: (blob: Blob) => void): void
}
/** 图片来源与裁剪框比例限制。 */
interface Props {
  /** 待裁剪的图片地址。 */
  src: string,
  /** 目标宽高比。 */
  ratio?: [number, number],
  /** 是否固定裁剪框大小。 */
  fixedBox?: boolean
}
const props: Readonly<Props> = defineProps<Props>()
/** 裁剪变化、实时预览和就绪事件。 */
interface CropEvents {
  /** 通知裁剪区域发生变化。 */
  (event: 'change'): void
  /** 返回当前裁剪预览。 */
  (event: 'realTime', data: CropPreview): void
  /** 通知裁剪器的就绪状态。 */
  (event: 'ready', ready: boolean): void
}
const emit: CropEvents = defineEmits<CropEvents>()
const cropper: Ref<CropControl | undefined> = ref<CropControl>()
/** 裁剪框初始宽度，单位为像素。 */
const initialWidth: number = 200
const initialHeight: ComputedRef<number> = computed<number>((): number => props.ratio ? initialWidth * props.ratio[1] / props.ratio[0] : initialWidth)
const ready: Ref<boolean> = ref<boolean>(false)
watch((): string => props.src, (): void => {
  ready.value = false
  emit('ready', false)
})
/**
 * 在首次预览就绪时通知父组件，并转发实时预览内容。
 *
 * @param data - 裁剪器提供的预览数据
 */
function preview(data: CropPreview): void {
  if (data.url && !ready.value) {
    ready.value = true
    emit('ready', true)
  }
  emit('realTime', data)
}
/** 在预览就绪后发出裁剪区域变化通知。 */
function changed(): void {
  if (ready.value) emit('change')
}
/** 将当前裁剪图片向左旋转。 */
function rotateLeft(): void {
  cropper.value!.rotateLeft()
  changed()
}
/** 将当前裁剪图片向右旋转。 */
function rotateRight(): void {
  cropper.value!.rotateRight()
  changed()
}
/**
 * 按给定增量调整裁剪图像的缩放比例。
 *
 * @param amount - 缩放步长
 */
function changeScale(amount: number): void {
  cropper.value!.changeScale(amount)
  changed()
}
/**
 * 将底层裁剪回调转换为可等待的结果。
 *
 * @returns 裁剪后的图片二进制对象
 */
function getCropBlob(): Promise<Blob> {
  return new Promise<Blob>((resolve: (value: Blob | PromiseLike<Blob>) => void, reject: (reason?: unknown) => void): void => {
    if (!ready.value) return reject(new Error('图片未加载'))
    cropper.value!.getCropBlob((blob: Blob): void => blob?.size ? resolve(blob) : reject(new Error('图片生成失败')))
  })
}
defineExpose({rotateLeft, rotateRight, changeScale, getCropBlob})
</script>
