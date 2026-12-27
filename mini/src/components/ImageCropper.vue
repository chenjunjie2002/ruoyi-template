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

/** 裁剪框最小边长，单位为像素。 */
const MIN_CROP_SIZE: number = 44
/** 为底部裁剪操作区预留的高度，单位为像素。 */
const ACTIONS_SPACE: number = 110
/** 可拖动的框边和角点。 */
const edges: readonly ['top', 'right', 'bottom', 'left', 'corner'] = ['top', 'right', 'bottom', 'left', 'corner']
/** 裁剪框允许拖动的边角或整体移动模式。 */
type Edge = typeof edges[number] | 'move'
/** 拖动开始时的指针与裁剪区域快照。 */
type Drag = Crop & {
  /** 拖动起点的横坐标。 */
  pageX: number;
  /** 拖动起点的纵坐标。 */
  pageY: number;
  /** 操作的边角或移动模式。 */
  edge: Edge
}
/** 图片显示区域的尺寸样式。 */
type ImageStyle = {
  /** 水平尺寸样式。 */
  width: string;
  /** 垂直尺寸样式。 */
  height: string
}
/** 原始图片旋转后的显示样式。 */
type SourceStyle = ImageStyle & {
  /** 图片旋转变换。 */
  transform: string
}
/** 裁剪框的尺寸与偏移样式。 */
type CropStyle = ImageStyle & {
  /** 裁剪框左侧偏移。 */
  marginLeft: string;
  /** 裁剪框顶部偏移。 */
  marginTop: string
}
/** 触摸或鼠标驱动的拖动事件。 */
type DragEvent = TouchEvent | MouseEvent
/** 测量裁剪区域时使用的窗口尺寸。 */
type WindowSize = {
  /** 窗口宽度（像素）。 */
  windowWidth: number;
  /** 窗口高度（像素）。 */
  windowHeight: number
}
/** 裁剪框在图片上的位置与大小。 */
type Crop = {
  /** 裁剪区左上角横坐标。 */
  x: number;
  /** 裁剪区左上角纵坐标。 */
  y: number;
  /** 裁剪区宽度。 */
  width: number;
  /** 裁剪区高度。 */
  height: number
}

/** 移动端图片裁剪设置。 */
interface CropProps {
  /** 固定的裁剪宽高比。 */
  ratio?: number[];
  /** 是否禁止调整。 */
  disabled?: boolean
}
const props: Readonly<CropProps> = defineProps<CropProps>()
const emit: (evt: 'change', selection: string) => void = defineEmits<{
  /** 裁剪范围或旋转角度发生变化时通知父组件。 */
  change: [selection: string]
}>()
const component: ComponentInternalInstance = getCurrentInstance()!
const instance: ComponentPublicInstance = component.proxy!
/** 由组件实例编号区分的裁剪画布标识。 */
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

/**
 * 预留底部操作区后按窗口宽高计算可用的裁剪边长。
 *
 * @param event - 提供 windowWidth 和 windowHeight 的窗口尺寸
 * @returns 以像素计的裁剪框边长上限
 */
function cropFrameSize({windowWidth, windowHeight}: WindowSize): number {
  return Math.min(windowWidth, Math.max(MIN_CROP_SIZE, windowHeight - ACTIONS_SPACE))
}

/**
 * 等待布局完成后结合容器实测宽度限制裁剪区域。
 *
 * @param size - 当前窗口尺寸
 * @returns 可用于裁剪的最大边长，单位为像素
 */
async function availableSize(size: WindowSize): Promise<number> {
  await nextTick()
  const width: number = await new Promise<number>((resolve: (value: number) => void): void => {
    uni.createSelectorQuery().in(instance).select('.crop-area').boundingClientRect(
      (area: UniApp.NodeInfo | UniApp.NodeInfo[]): void => resolve((!Array.isArray(area) && area?.width) || size.windowWidth)
    ).exec()
  })
  return Math.min(Math.floor(width), cropFrameSize(size))
}

/**
 * 读取图片尺寸并重置旋转角度和裁剪框。
 *
 * @param src - 待编辑的图片路径
 * @returns 图片加载并完成初始定位的任务
 */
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

/** 按目标宽高比在图片中心放置裁剪框。 */
function center(): void {
  const ratio: number = aspect.value || 1
  const width: number = Math.max(1, Math.min(frame.width, Math.round(frame.height * ratio)))
  const height: number = Math.max(1, Math.min(frame.height, Math.round(width / ratio)))
  crop.value = {x: Math.floor((frame.width - width) / 2), y: Math.floor((frame.height - height) / 2), width, height}
  changed()
}

/** 将旋转角度和裁剪框坐标作为变更标识通知父组件。 */
function changed(): void {
  emit('change', [angle.value, crop.value.x, crop.value.y, crop.value.width, crop.value.height].join(','))
}

/**
 * 窗口变化时按新画布尺寸等比调整已有裁剪区域。
 *
 * @param size - 变化后的窗口尺寸
 * @returns 裁剪区域重新测量和调整的任务
 */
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

/**
 * 将图片旋转四分之一圈并同步裁剪框位置。
 *
 * @param direction - 旋转方向，1 为顺时针，-1 为逆时针
 */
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

/**
 * 记录拖动起点和当前裁剪区域，供连续位移计算使用。
 *
 * @param event - 鼠标或触摸起始事件
 * @param edge - 被拖动的边、角或移动区域
 */
function startDrag(event: DragEvent, edge: Edge): void {
  if (props.disabled) return
  const {pageX, pageY}: MouseEvent | Touch = 'touches' in event ? event.touches[0] : event
  drag.value = {...crop.value, edge, pageX, pageY}
}

/** 结束拖动并丢弃本次起点快照。 */
function endDrag(): void {
  drag.value = null
}

/**
 * 按指针位移移动或缩放裁剪框，并限制在图片范围内。
 *
 * @param event - 鼠标或触摸移动事件
 */
function moveCrop(event: DragEvent): void {
  if (!drag.value || props.disabled) return
  const {x, y, width, height, edge, pageX, pageY}: typeof drag.value = drag.value
  const point: MouseEvent | Touch = 'touches' in event ? event.touches[0] : event
  const dx: number = Math.round(point.pageX - pageX)
  const dy: number = Math.round(point.pageY - pageY)
  // 将数值限制在给定的闭区间内。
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

/**
 * 在画布上按当前角度绘制图片并导出所选区域。
 *
 * @returns 裁剪结果的临时文件路径
 */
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
      // 将画布导出的文件路径交给裁剪调用方。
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
