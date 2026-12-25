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

<script>
import {buttonActions} from '@shared/button-actions.js'

const MIN_CROP_SIZE = 44
const ACTIONS_SPACE = 110
let serial = 0

function cropFrameSize({windowWidth, windowHeight}) {
  return Math.min(windowWidth, Math.max(MIN_CROP_SIZE, windowHeight - ACTIONS_SPACE))
}

export default {
  props: {
    ratio: Array,
    disabled: Boolean
  },
  emits: ['change'],
  data() {
    return {
      rotateLeft: buttonActions.rotateLeft,
      rotateRight: buttonActions.rotateRight,
      canvasId: 'crop' + ++serial,
      frameSize: cropFrameSize(uni.getSystemInfoSync()),
      imageSrc: '',
      angle: 0,
      width: 0,
      height: 0,
      crop: {x: 0, y: 0, width: 0, height: 0},
      edges: ['top', 'right', 'bottom', 'left', 'corner'],
      drag: null
    }
  },
  computed: {
    imageStyle() {
      return {width: this.width + 'px', height: this.height + 'px'}
    },
    aspect() {
      return this.ratio?.[0] / this.ratio?.[1] || 0
    },
    sourceWidth() {
      return this.angle % 2 ? this.height : this.width
    },
    sourceHeight() {
      return this.angle % 2 ? this.width : this.height
    },
    sourceStyle() {
      return {
        width: this.sourceWidth + 'px',
        height: this.sourceHeight + 'px',
        transform: 'rotate(' + this.angle * 90 + 'deg)'
      }
    },
    cropStyle() {
      const {x, y, width, height} = this.crop
      return {
        marginLeft: x + 'px', marginTop: y + 'px',
        width: width + 'px', height: height + 'px'
      }
    }
  },
  methods: {
    async availableSize(size) {
      await this.$nextTick()
      const width = await new Promise(resolve => {
        uni.createSelectorQuery().in(this).select('.crop-area').boundingClientRect(
          area => resolve(area?.width || size.windowWidth)
        ).exec()
      })
      return Math.min(Math.floor(width), cropFrameSize(size))
    },
    async load(src) {
      const image = await uni.getImageInfo({src})
      this.frameSize = await this.availableSize(uni.getSystemInfoSync())
      this.imageSrc = image.path || src
      this.angle = 0
      const scale = this.frameSize / Math.max(image.width, image.height)
      this.width = Math.max(1, Math.round(image.width * scale))
      this.height = Math.max(1, Math.round(image.height * scale))
      this.center()
      await this.$nextTick()
    },
    center() {
      const aspect = this.aspect || 1
      const width = Math.max(1, Math.min(this.width, Math.round(this.height * aspect)))
      const height = Math.max(1, Math.min(this.height, Math.round(width / aspect)))
      this.crop = {x: Math.floor((this.width - width) / 2), y: Math.floor((this.height - height) / 2), width, height}
      this.changed()
    },
    changed() {
      this.$emit('change', [this.angle, this.crop.x, this.crop.y, this.crop.width, this.crop.height].join(','))
    },
    async resize(size) {
      const nextSize = await this.availableSize(size)
      if (this.disabled || nextSize === this.frameSize) return
      const scale = nextSize / this.frameSize
      this.frameSize = nextSize
      if (!this.imageSrc) return
      this.endDrag()
      this.width = Math.max(1, Math.round(this.width * scale))
      this.height = Math.max(1, Math.round(this.height * scale))
      const width = Math.max(1, Math.min(this.width, Math.round(this.crop.width * scale)))
      const height = Math.max(1, Math.min(this.height, Math.round(this.crop.height * scale)))
      // 屏幕尺寸变化按比例保留选区，不算用户修改。
      this.crop = {
        x: Math.min(this.width - width, Math.round(this.crop.x * scale)),
        y: Math.min(this.height - height, Math.round(this.crop.y * scale)),
        width, height
      }
    },
    rotate(direction) {
      if (this.disabled || !this.imageSrc) return
      this.endDrag()
      const {x, y, width, height} = this.crop
      const oldWidth = this.width
      this.width = this.height
      this.height = oldWidth
      this.angle = (this.angle + direction + 4) % 4
      if (this.aspect && this.aspect !== 1) return this.center()
      this.crop = {
        x: direction > 0 ? this.width - y - height : y,
        y: direction > 0 ? x : this.height - x - width,
        width: height, height: width
      }
      this.changed()
    },
    startDrag(event, edge) {
      if (this.disabled) return
      const {pageX, pageY} = event.touches?.[0] || event
      this.drag = {...this.crop, edge, pageX, pageY}
    },
    endDrag() {
      this.drag = null
    },
    moveCrop(event) {
      if (!this.drag || this.disabled) return
      const {x, y, width, height, edge, pageX, pageY} = this.drag
      const point = event.touches?.[0] || event
      const dx = Math.round(point.pageX - pageX)
      const dy = Math.round(point.pageY - pageY)
      const clamp = (value, max, min = MIN_CROP_SIZE) => Math.min(max, Math.max(min, value))
      if (edge === 'move') {
        this.crop.x = clamp(x + dx, this.width - width, 0)
        this.crop.y = clamp(y + dy, this.height - height, 0)
        this.changed()
        return
      }
      const maxWidth = edge === 'left' ? x + width : this.width - x
      const maxHeight = edge === 'top' ? y + height : this.height - y
      let w = width
      let h = height
      if (edge === 'left') w -= dx
      if (edge === 'top') h -= dy
      if (edge === 'right' || edge === 'corner') w += dx
      if (edge === 'bottom' || edge === 'corner') h += dy
      if (this.aspect) {
        const vertical = edge === 'top' || edge === 'bottom' || (edge === 'corner' && Math.abs(dy) > Math.abs(dx))
        w = clamp(vertical ? h * this.aspect : w, Math.min(maxWidth, maxHeight * this.aspect))
        h = w / this.aspect
      }
      w = clamp(Math.round(w), maxWidth, this.aspect ? 1 : MIN_CROP_SIZE)
      h = clamp(Math.round(h), maxHeight, this.aspect ? 1 : MIN_CROP_SIZE)
      this.crop = {x: edge === 'left' ? x + width - w : x, y: edge === 'top' ? y + height - h : y, width: w, height: h}
      this.changed()
    },
    async cropImage() {
      const ctx = uni.createCanvasContext(this.canvasId, this)
      ctx.translate(this.width / 2, this.height / 2)
      ctx.rotate(this.angle * Math.PI / 2)
      ctx.drawImage(this.imageSrc, -this.sourceWidth / 2, -this.sourceHeight / 2, this.sourceWidth, this.sourceHeight)
      await new Promise(resolve => ctx.draw(false, resolve))
      const {x, y, width, height} = this.crop
      const {tempFilePath} = await uni.canvasToTempFilePath({
        canvasId: this.canvasId, x, y, width, height,
        destWidth: width, destHeight: height, fileType: 'png'
      }, this)
      return tempFilePath
    }
  }
}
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
