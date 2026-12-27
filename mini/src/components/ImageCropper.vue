<template>
  <view class="cropper">
    <view class="crop-area" :style="{ height: frameSize + 'px' }"
          @mousemove="moveCrop" @mouseup="endDrag" @mouseleave="endDrag">
      <view v-if="imageSrc" class="crop-image" :style="imageStyle">
        <image :src="imageSrc" mode="scaleToFill" :style="sourceStyle"/>
        <view
            class="crop-box" :style="cropStyle"
            @touchstart.stop="startDrag($event, 'move')"
            @mousedown.stop.prevent="startDrag($event, 'move')"
            @touchmove.stop.prevent="moveCrop" @touchend="drag = null" @touchcancel="drag = null"
        >
          <view class="grid-lines"></view>
          <view v-for="edge in edges" :key="edge" :class="['edge', edge]"
                @touchstart.stop="startDrag($event, edge)"
                @mousedown.stop.prevent="startDrag($event, edge)"></view>
        </view>
      </view>
    </view>
    <view class="crop-actions">
      <button class="mobile-action" :class="rotateLeft.tone" :disabled="disabled || !imageSrc"
              :aria-label="rotateLeft.label" @click="rotate(-1)">
        <uni-icons :type="rotateLeft.mobileIcon" size="21" color="inherit"/>
      </button>
      <button class="mobile-action" :class="rotateRight.tone" :disabled="disabled || !imageSrc"
              :aria-label="rotateRight.label" @click="rotate(1)">
        <uni-icons :type="rotateRight.mobileIcon" size="21" color="inherit"/>
      </button>
      <slot/>
    </view>
    <view class="canvas-container">
      <canvas :canvas-id="canvasId" :id="canvasId" :style="imageStyle"/>
    </view>
  </view>
</template>

<script setup lang="ts">
import {type ComponentPublicInstance, type ComponentInternalInstance, computed, getCurrentInstance, nextTick, reactive, ref, type Ref, type ComputedRef} from 'vue'
import {buttonActions} from '@shared/button-actions'

const MIN_CROP_SIZE: number = 44
const ACTIONS_SPACE: number = 110
const edges: readonly ['top', 'right', 'bottom', 'left', 'corner'] = ['top', 'right', 'bottom', 'left', 'corner']
type Edge = typeof edges[number] | 'move'
type Drag = Crop & {pageX: number; pageY: number; edge: Edge}
type ImageStyle = {width: string; height: string}
type SourceStyle = ImageStyle & {transform: string}
type CropStyle = ImageStyle & {marginLeft: string; marginTop: string}
type DragEvent = TouchEvent | MouseEvent
type WindowSize = {windowWidth: number; windowHeight: number}
type Crop = {x: number; y: number; width: number; height: number}

interface CropProps {ratio?: number[]; disabled?: boolean}
const props: Readonly<CropProps> = defineProps<CropProps>()
const emit: (evt: 'change', selection: string) => void = defineEmits<{change: [selection: string]}>()
const component: ComponentInternalInstance = getCurrentInstance()!
const instance: ComponentPublicInstance = component.proxy!
const canvasId: string = 'crop' + component.uid
const {rotateLeft, rotateRight}: typeof buttonActions = buttonActions
const frameSize: Ref<number> = ref<number>(cropFrameSize(uni.getSystemInfoSync()))
const imageSrc: Ref<string> = ref<string>('')
const angle: Ref<number> = ref<number>(0)
const frame: { width: number; height: number } = reactive<{ width: number; height: number }>({width: 0, height: 0})
const crop: Ref<Crop> = ref<Crop>({x: 0, y: 0, width: 0, height: 0})
const drag: Ref<Drag | null> = ref<Drag | null>(null)
const imageStyle: ComputedRef<ImageStyle> = computed<ImageStyle>((): ImageStyle => ({width: frame.width + 'px', height: frame.height + 'px'}))
const aspect: ComputedRef<number> = computed<number>((): number => props.ratio?.[1] ? props.ratio[0] / props.ratio[1] : 0)
const sourceWidth: ComputedRef<number> = computed<number>((): number => angle.value % 2 ? frame.height : frame.width)
const sourceHeight: ComputedRef<number> = computed<number>((): number => angle.value % 2 ? frame.width : frame.height)
const sourceStyle: ComputedRef<SourceStyle> = computed<SourceStyle>((): SourceStyle => ({
  width: sourceWidth.value + 'px', height: sourceHeight.value + 'px',
  transform: 'rotate(' + angle.value * 90 + 'deg)'
}))
const cropStyle: ComputedRef<CropStyle> = computed<CropStyle>((): CropStyle => {
  const {x, y, width, height}: typeof crop.value = crop.value
  return {marginLeft: x + 'px', marginTop: y + 'px', width: width + 'px', height: height + 'px'}
})

function cropFrameSize({windowWidth, windowHeight}: WindowSize): number {
  return Math.min(windowWidth, Math.max(MIN_CROP_SIZE, windowHeight - ACTIONS_SPACE))
}

async function availableSize(size: WindowSize): Promise<number> {
  await nextTick()
  const width: number = await new Promise<number>((resolve: (value: number) => void): void => {
    uni.createSelectorQuery().in(instance).select('.crop-area').boundingClientRect(
      (area: UniApp.NodeInfo | UniApp.NodeInfo[]): void => resolve((!Array.isArray(area) && area?.width) || size.windowWidth)
    ).exec()
  })
  return Math.min(Math.floor(width), cropFrameSize(size))
}

async function load(src: string): Promise<void> {
  endDrag()
  imageSrc.value = ''
  const image: UniApp.GetImageInfoSuccessData = await uni.getImageInfo({src})
  frameSize.value = await availableSize(uni.getSystemInfoSync())
  imageSrc.value = image.path || src
  angle.value = 0
  const scale: number = frameSize.value / Math.max(image.width, image.height)
  frame.width = Math.max(1, Math.round(image.width * scale))
  frame.height = Math.max(1, Math.round(image.height * scale))
  center()
  await nextTick()
}

function center(): void {
  const ratio: number = aspect.value || 1
  const width: number = Math.max(1, Math.min(frame.width, Math.round(frame.height * ratio)))
  const height: number = Math.max(1, Math.min(frame.height, Math.round(width / ratio)))
  crop.value = {x: Math.floor((frame.width - width) / 2), y: Math.floor((frame.height - height) / 2), width, height}
  changed()
}

function changed(): void {
  emit('change', [angle.value, crop.value.x, crop.value.y, crop.value.width, crop.value.height].join(','))
}

async function resize(size: WindowSize): Promise<void> {
  const nextSize: number = await availableSize(size)
  if (props.disabled || nextSize === frameSize.value) return
  const scale: number = nextSize / frameSize.value
  frameSize.value = nextSize
  if (!imageSrc.value) return
  endDrag()
  frame.width = Math.max(1, Math.round(frame.width * scale))
  frame.height = Math.max(1, Math.round(frame.height * scale))
  const width: number = Math.max(1, Math.min(frame.width, Math.round(crop.value.width * scale)))
  const height: number = Math.max(1, Math.min(frame.height, Math.round(crop.value.height * scale)))
  // 屏幕尺寸变化按比例保留选区，不算用户修改。
  crop.value = {
    x: Math.min(frame.width - width, Math.round(crop.value.x * scale)),
    y: Math.min(frame.height - height, Math.round(crop.value.y * scale)),
    width, height
  }
}

function rotate(direction: -1 | 1): void {
  if (props.disabled || !imageSrc.value) return
  endDrag()
  const {x, y, width, height}: typeof crop.value = crop.value
  const oldWidth: number = frame.width
  frame.width = frame.height
  frame.height = oldWidth
  angle.value = (angle.value + direction + 4) % 4
  if (aspect.value && aspect.value !== 1) return center()
  crop.value = {
    x: direction > 0 ? frame.width - y - height : y,
    y: direction > 0 ? x : frame.height - x - width,
    width: height, height: width
  }
  changed()
}

function startDrag(event: DragEvent, edge: Edge): void {
  if (props.disabled) return
  const {pageX, pageY}: MouseEvent | Touch = 'touches' in event ? event.touches[0] : event
  drag.value = {...crop.value, edge, pageX, pageY}
}

function endDrag(): void {
  drag.value = null
}

function moveCrop(event: DragEvent): void {
  if (!drag.value || props.disabled) return
  const {x, y, width, height, edge, pageX, pageY}: typeof drag.value = drag.value
  const point: MouseEvent | Touch = 'touches' in event ? event.touches[0] : event
  const dx: number = Math.round(point.pageX - pageX)
  const dy: number = Math.round(point.pageY - pageY)
  const clamp: (value: number, max: number, min?: number) => number = (value: number, max: number, min: number = MIN_CROP_SIZE): number => Math.min(max, Math.max(min, value))
  if (edge === 'move') {
    crop.value.x = clamp(x + dx, frame.width - width, 0)
    crop.value.y = clamp(y + dy, frame.height - height, 0)
    changed()
    return
  }
  const maxWidth: number = edge === 'left' ? x + width : frame.width - x
  const maxHeight: number = edge === 'top' ? y + height : frame.height - y
  let w: number = width
  let h: number = height
  if (edge === 'left') w -= dx
  if (edge === 'top') h -= dy
  if (edge === 'right' || edge === 'corner') w += dx
  if (edge === 'bottom' || edge === 'corner') h += dy
  if (aspect.value) {
    const vertical: boolean = edge === 'top' || edge === 'bottom' || (edge === 'corner' && Math.abs(dy) > Math.abs(dx))
    w = clamp(vertical ? h * aspect.value : w, Math.min(maxWidth, maxHeight * aspect.value))
    h = w / aspect.value
  }
  w = clamp(Math.round(w), maxWidth, aspect.value ? 1 : MIN_CROP_SIZE)
  h = clamp(Math.round(h), maxHeight, aspect.value ? 1 : MIN_CROP_SIZE)
  crop.value = {x: edge === 'left' ? x + width - w : x, y: edge === 'top' ? y + height - h : y, width: w, height: h}
  changed()
}

async function cropImage(): Promise<string> {
  const ctx: UniApp.CanvasContext = uni.createCanvasContext(canvasId, instance)
  ctx.translate(frame.width / 2, frame.height / 2)
  ctx.rotate(angle.value * Math.PI / 2)
  ctx.drawImage(imageSrc.value, -sourceWidth.value / 2, -sourceHeight.value / 2, sourceWidth.value, sourceHeight.value)
  await new Promise<void>((resolve: (value: void) => void): void => ctx.draw(false, resolve))
  const {x, y, width, height}: typeof crop.value = crop.value
  return new Promise<string>((resolve: (value: string) => void, reject: (reason?: unknown) => void): void => {
    uni.canvasToTempFilePath({
      canvasId, x, y, width, height,
      destWidth: width, destHeight: height, fileType: 'png',
      success: (result: UniApp.CanvasToTempFilePathRes): void => resolve(result.tempFilePath),
      fail: reject
    }, instance)
  })
}

defineExpose({load, resize, cropImage})
</script>

<style scoped>
.crop-image image {
  pointer-events: none;
  place-self: center;
}

.crop-area {
  display: grid;
  place-items: center;
  overflow: hidden;
  background: #111113;
}

.crop-image, .crop-box {
  display: grid;
  grid-template: minmax(0, 1fr) / minmax(0, 1fr);
  overflow: hidden;
}

.crop-image image, .crop-box, .edge, .grid-lines {
  grid-area: 1 / 1;
}

.crop-box {
  z-index: 1;
  align-self: start;
  justify-self: start;
  touch-action: none;
  user-select: none;
  cursor: move;
  outline: 1px solid white;
  box-shadow: 0 0 0 100vmax rgba(0, 0, 0, .5);
}

.grid-lines {
  place-self: center;
  width: 33.333%;
  height: 100%;
  border-inline: 1px dashed rgba(255, 255, 255, .65);
}

.crop-box::before {
  content: "";
  grid-area: 1 / 1;
  align-self: center;
  height: 33.333%;
  border-block: 1px dashed rgba(255, 255, 255, .65);
}

.edge {
  z-index: 1;
}

.top, .bottom {
  height: 20px;
  cursor: ns-resize;
}

.left, .right {
  width: 20px;
  cursor: ew-resize;
}

.top {
  align-self: start;
}

.bottom {
  align-self: end;
}

.left {
  justify-self: start;
}

.right {
  justify-self: end;
}

.corner {
  place-self: end;
  cursor: nwse-resize;
  width: 24px;
  height: 24px;
  border-right: 4px solid white;
  border-bottom: 4px solid white;
}

.crop-actions {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  margin: 14px auto;
  width: min(96%, 40rem);
  background: var(--glass-panel);
  border-radius: 16px;
  box-shadow: var(--glass-shadow);
  padding: 12px;
  box-sizing: border-box;
}
.crop-actions button {
  margin: 0;
  min-width: 44px;
  padding: 0 10px;
  min-height: 46px;
  font-size: 16px;
  border-radius: 10px;
}

.canvas-container {
  height: 0;
  overflow: hidden;
}
</style>
