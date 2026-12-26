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
import {computed, getCurrentInstance, nextTick, reactive, ref} from 'vue'
import {buttonActions} from '@shared/button-actions'

const MIN_CROP_SIZE = 44
const ACTIONS_SPACE = 110
const edges = ['top', 'right', 'bottom', 'left', 'corner'] as const
type Edge = typeof edges[number] | 'move'
type DragEvent = TouchEvent | MouseEvent
type WindowSize = {windowWidth: number; windowHeight: number}
type Crop = {x: number; y: number; width: number; height: number}

const props = defineProps<{ratio?: number[]; disabled?: boolean}>()
const emit = defineEmits<{change: [selection: string]}>()
const component = getCurrentInstance()!
const instance = component.proxy!
const canvasId = 'crop' + component.uid
const {rotateLeft, rotateRight} = buttonActions
const frameSize = ref(cropFrameSize(uni.getSystemInfoSync()))
const imageSrc = ref('')
const angle = ref(0)
const frame = reactive({width: 0, height: 0})
const crop = ref<Crop>({x: 0, y: 0, width: 0, height: 0})
const drag = ref<(Crop & {pageX: number; pageY: number; edge: Edge}) | null>(null)
const imageStyle = computed(() => ({width: frame.width + 'px', height: frame.height + 'px'}))
const aspect = computed(() => props.ratio?.[1] ? props.ratio[0] / props.ratio[1] : 0)
const sourceWidth = computed(() => angle.value % 2 ? frame.height : frame.width)
const sourceHeight = computed(() => angle.value % 2 ? frame.width : frame.height)
const sourceStyle = computed(() => ({
  width: sourceWidth.value + 'px', height: sourceHeight.value + 'px',
  transform: 'rotate(' + angle.value * 90 + 'deg)'
}))
const cropStyle = computed(() => {
  const {x, y, width, height} = crop.value
  return {marginLeft: x + 'px', marginTop: y + 'px', width: width + 'px', height: height + 'px'}
})

function cropFrameSize({windowWidth, windowHeight}: WindowSize) {
  return Math.min(windowWidth, Math.max(MIN_CROP_SIZE, windowHeight - ACTIONS_SPACE))
}

async function availableSize(size: WindowSize) {
  await nextTick()
  const width = await new Promise<number>(resolve => {
    uni.createSelectorQuery().in(instance).select('.crop-area').boundingClientRect(
      area => resolve((!Array.isArray(area) && area?.width) || size.windowWidth)
    ).exec()
  })
  return Math.min(Math.floor(width), cropFrameSize(size))
}

async function load(src: string) {
  endDrag()
  imageSrc.value = ''
  const image = await uni.getImageInfo({src})
  frameSize.value = await availableSize(uni.getSystemInfoSync())
  imageSrc.value = image.path || src
  angle.value = 0
  const scale = frameSize.value / Math.max(image.width, image.height)
  frame.width = Math.max(1, Math.round(image.width * scale))
  frame.height = Math.max(1, Math.round(image.height * scale))
  center()
  await nextTick()
}

function center() {
  const ratio = aspect.value || 1
  const width = Math.max(1, Math.min(frame.width, Math.round(frame.height * ratio)))
  const height = Math.max(1, Math.min(frame.height, Math.round(width / ratio)))
  crop.value = {x: Math.floor((frame.width - width) / 2), y: Math.floor((frame.height - height) / 2), width, height}
  changed()
}

function changed() {
  emit('change', [angle.value, crop.value.x, crop.value.y, crop.value.width, crop.value.height].join(','))
}

async function resize(size: WindowSize) {
  const nextSize = await availableSize(size)
  if (props.disabled || nextSize === frameSize.value) return
  const scale = nextSize / frameSize.value
  frameSize.value = nextSize
  if (!imageSrc.value) return
  endDrag()
  frame.width = Math.max(1, Math.round(frame.width * scale))
  frame.height = Math.max(1, Math.round(frame.height * scale))
  const width = Math.max(1, Math.min(frame.width, Math.round(crop.value.width * scale)))
  const height = Math.max(1, Math.min(frame.height, Math.round(crop.value.height * scale)))
  // 屏幕尺寸变化按比例保留选区，不算用户修改。
  crop.value = {
    x: Math.min(frame.width - width, Math.round(crop.value.x * scale)),
    y: Math.min(frame.height - height, Math.round(crop.value.y * scale)),
    width, height
  }
}

function rotate(direction: -1 | 1) {
  if (props.disabled || !imageSrc.value) return
  endDrag()
  const {x, y, width, height} = crop.value
  const oldWidth = frame.width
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

function startDrag(event: DragEvent, edge: Edge) {
  if (props.disabled) return
  const {pageX, pageY} = 'touches' in event ? event.touches[0] : event
  drag.value = {...crop.value, edge, pageX, pageY}
}

function endDrag() {
  drag.value = null
}

function moveCrop(event: DragEvent) {
  if (!drag.value || props.disabled) return
  const {x, y, width, height, edge, pageX, pageY} = drag.value
  const point = 'touches' in event ? event.touches[0] : event
  const dx = Math.round(point.pageX - pageX)
  const dy = Math.round(point.pageY - pageY)
  const clamp = (value: number, max: number, min = MIN_CROP_SIZE) => Math.min(max, Math.max(min, value))
  if (edge === 'move') {
    crop.value.x = clamp(x + dx, frame.width - width, 0)
    crop.value.y = clamp(y + dy, frame.height - height, 0)
    changed()
    return
  }
  const maxWidth = edge === 'left' ? x + width : frame.width - x
  const maxHeight = edge === 'top' ? y + height : frame.height - y
  let w = width
  let h = height
  if (edge === 'left') w -= dx
  if (edge === 'top') h -= dy
  if (edge === 'right' || edge === 'corner') w += dx
  if (edge === 'bottom' || edge === 'corner') h += dy
  if (aspect.value) {
    const vertical = edge === 'top' || edge === 'bottom' || (edge === 'corner' && Math.abs(dy) > Math.abs(dx))
    w = clamp(vertical ? h * aspect.value : w, Math.min(maxWidth, maxHeight * aspect.value))
    h = w / aspect.value
  }
  w = clamp(Math.round(w), maxWidth, aspect.value ? 1 : MIN_CROP_SIZE)
  h = clamp(Math.round(h), maxHeight, aspect.value ? 1 : MIN_CROP_SIZE)
  crop.value = {x: edge === 'left' ? x + width - w : x, y: edge === 'top' ? y + height - h : y, width: w, height: h}
  changed()
}

async function cropImage() {
  const ctx = uni.createCanvasContext(canvasId, instance)
  ctx.translate(frame.width / 2, frame.height / 2)
  ctx.rotate(angle.value * Math.PI / 2)
  ctx.drawImage(imageSrc.value, -sourceWidth.value / 2, -sourceHeight.value / 2, sourceWidth.value, sourceHeight.value)
  await new Promise<void>(resolve => ctx.draw(false, resolve))
  const {x, y, width, height} = crop.value
  return new Promise<string>((resolve, reject) => {
    uni.canvasToTempFilePath({
      canvasId, x, y, width, height,
      destWidth: width, destHeight: height, fileType: 'png',
      success: result => resolve(result.tempFilePath),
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
