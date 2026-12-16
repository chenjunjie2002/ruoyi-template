<template>
  <!-- #ifdef MP-WEIXIN -->
  <page-meta :page-style="$appearance.pageStyle" :background-color="$appearance.navigationColor">
    <navigation-bar :background-color="$appearance.navigationColor" :front-color="$appearance.dark ? '#ffffff' : '#000000'"/>
  </page-meta>
  <!-- #endif -->
  <view class="avatar-page">
    <view class="crop-area" :style="{ height: frameSize + 'px' }"
          @mousemove="moveCrop" @mouseup="endDrag" @mouseleave="endDrag">
      <view v-if="imageSrc" class="crop-image" :style="imageStyle">
        <image :src="imageSrc" mode="scaleToFill" :style="imageStyle"/>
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
      <button type="default" :disabled="busy" @click="getImage">选择头像</button>
      <button type="primary" :disabled="busy || !imageSrc" :loading="busy" @click="getImageInfo">提交</button>
    </view>
    <view class="canvas-container">
      <canvas canvas-id="myCanvas" :style="imageStyle"></canvas>
    </view>
  </view>
</template>

<script>
import {useUserStore} from '@/store'
import {uploadAvatar} from '@/api/system/user'

const MIN_CROP_SIZE = 44
const ACTIONS_SPACE = 100

function cropFrameSize({windowWidth, windowHeight}) {
  return Math.min(windowWidth, Math.max(MIN_CROP_SIZE, windowHeight - ACTIONS_SPACE))
}

export default {
  data() {
    return {
      frameSize: cropFrameSize(uni.getSystemInfoSync()),
      imageSrc: '',
      width: 0,
      height: 0,
      crop: {x: 0, y: 0, width: 0, height: 0},
      edges: ['top', 'right', 'bottom', 'left', 'corner'],
      drag: null,
      busy: false
    }
  },
  computed: {
    imageStyle() {
      return {width: this.width + 'px', height: this.height + 'px'}
    },
    cropStyle() {
      const {x, y, width, height} = this.crop
      return {
        marginLeft: x + 'px', marginTop: y + 'px',
        width: width + 'px', height: height + 'px'
      }
    }
  },
  onReady() {
    this.loadImage(useUserStore().avatar)
  },
  onResize({size}) {
    if (this.busy) return
    const nextSize = cropFrameSize(size)
    if (nextSize === this.frameSize) return
    this.frameSize = nextSize
    this.endDrag()
    if (this.imageSrc) this.loadImage(this.imageSrc)
  },
  methods: {
    getImage() {
      if (this.busy) return
      uni.chooseImage({
        count: 1,
        success: res => this.loadImage(res.tempFilePaths[0])
      })
    },
    async loadImage(src) {
      if (!src) return
      this.busy = true
      try {
        const image = await uni.getImageInfo({src})
        const scale = this.frameSize / Math.max(image.width, image.height)
        this.width = Math.max(1, Math.round(image.width * scale))
        this.height = Math.max(1, Math.round(image.height * scale))
        const side = Math.min(this.width, this.height)
        this.crop = {
          x: Math.floor((this.width - side) / 2),
          y: Math.floor((this.height - side) / 2),
          width: side, height: side
        }
        this.imageSrc = image.path || src
      } catch {
        uni.showToast({title: '图片格式错误!', icon: 'none'})
      } finally {
        this.busy = false
      }
    },
    startDrag(event, edge) {
      if (this.busy) return
      const {pageX, pageY} = event.touches?.[0] || event
      this.drag = {...this.crop, edge, pageX, pageY}
    },
    endDrag() {
      this.drag = null
    },
    moveCrop(event) {
      if (!this.drag || this.busy) return
      const {x, y, width, height, edge, pageX, pageY} = this.drag
      const point = event.touches?.[0] || event
      const dx = Math.round(point.pageX - pageX)
      const dy = Math.round(point.pageY - pageY)
      if (edge === 'move') {
        this.crop.x = Math.max(0, Math.min(x + dx, this.width - width))
        this.crop.y = Math.max(0, Math.min(y + dy, this.height - height))
        return
      }
      if (edge === 'left') {
        this.crop.x = Math.max(0, Math.min(x + dx, x + width - MIN_CROP_SIZE))
        this.crop.width = x + width - this.crop.x
      }
      if (edge === 'top') {
        this.crop.y = Math.max(0, Math.min(y + dy, y + height - MIN_CROP_SIZE))
        this.crop.height = y + height - this.crop.y
      }
      if (edge === 'right' || edge === 'corner') {
        this.crop.width = Math.min(this.width - x, Math.max(MIN_CROP_SIZE, width + dx))
      }
      if (edge === 'bottom' || edge === 'corner') {
        this.crop.height = Math.min(this.height - y, Math.max(MIN_CROP_SIZE, height + dy))
      }
    },
    async getImageInfo() {
      if (this.busy || !this.imageSrc) return
      this.busy = true
      uni.showLoading({title: '图片生成中...', mask: true})
      try {
        const ctx = uni.createCanvasContext('myCanvas')
        ctx.drawImage(this.imageSrc, 0, 0, this.width, this.height)
        await new Promise(resolve => ctx.draw(false, resolve))
        const {x, y, width, height} = this.crop
        const {tempFilePath} = await uni.canvasToTempFilePath({
          canvasId: 'myCanvas', x, y, width, height,
          destWidth: width, destHeight: height, fileType: 'png'
        })
        const {data} = await uploadAvatar(tempFilePath)
        useUserStore().SET_AVATAR(data.url)
      } catch {
        uni.hideLoading()
        uni.showToast({title: '上传图片失败', icon: 'none'})
        return
      } finally {
        this.busy = false
      }
      uni.hideLoading()
      uni.showToast({title: '修改成功', icon: 'success'})
      uni.navigateBack()
    }
  }
}
</script>

<style scoped>
.crop-image image {
  pointer-events: none;
}

.crop-area {
  display: grid;
  place-items: center;
  overflow: hidden;
  background: #0b1934;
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
  gap: 14px;
  max-width: 640px;
  margin: 16px auto;
  background: var(--glass-panel);
  border-radius: 16px;
  box-shadow: var(--glass-shadow);
  padding: 16px 20px;
}

.crop-actions button {
  flex: 1;
  margin: 0;
  min-height: 46px;
  font-size: 16px;
  border-radius: 10px;
}

.canvas-container {
  height: 0;
  overflow: hidden;
}
</style>
