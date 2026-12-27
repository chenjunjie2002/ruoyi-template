<template>
  <!-- #ifdef H5 -->
  <view ref="surface" class="auth-metal" aria-hidden="true"/>
  <!-- #endif -->
  <!-- #ifdef MP-WEIXIN -->
  <view class="auth-metal" aria-hidden="true">
    <image class="metal-frames" :src="frames" mode="scaleToFill" webp/>
  </view>
  <!-- #endif -->
</template>

<script setup lang="ts">
// #ifdef MP-WEIXIN
import frames from '@/platinum-flow.webp'
// #endif
// #ifdef H5
import {onMounted, onBeforeUnmount, ref, type Ref} from 'vue'
import {ShaderMount, liquidMetalFragmentShader, LiquidMetalShapes} from '@paper-design/shaders'
import {attachLiquidMetal} from '@shared/liquid-metal'

const surface: Ref<{$el: HTMLElement} | undefined> = ref<{$el: HTMLElement}>()
let release: ReturnType<typeof attachLiquidMetal>
onMounted((): void => {
  release = attachLiquidMetal(surface.value!.$el, {ShaderMount, liquidMetalFragmentShader, LiquidMetalShapes}, 240000)
})
onBeforeUnmount((): void => release?.())
// #endif
</script>

<style lang="scss" scoped>
@use 'sass:math';

.auth-metal {
  display: block;
  flex: none;
  width: min(82vw, 400px);
  height: clamp(80px, 26vh, 260px);
  pointer-events: none;
  filter: saturate(var(--reflection-saturation)) drop-shadow(0 12px 14px rgba(15,15,16,.16));
  /* #ifdef H5 */
  &:empty { background: url('@shared/assets/images/platinum-orb.webp') center / contain no-repeat; }
  /* #endif */
}

/* #ifdef MP-WEIXIN */
// 着色器输出 8×8 帧图集。每步切到一张完整画面，微信端不创建 WebGL 上下文或逐帧 setData。
.auth-metal {
  width: clamp(80px, 26vh, 240px);
  height: clamp(80px, 26vh, 240px);
  overflow: hidden;
}

.metal-frames {
  display: block;
  max-width: none;
  width: 800%;
  height: 800%;
  animation: silver-flow 4.8s steps(1, end) alternate infinite;
}

@keyframes silver-flow {
  @for $frame from 0 through 63 {
    #{math.percentage(math.div($frame, 64))} {
      transform: translate(($frame % 8) * -12.5%, math.floor(math.div($frame, 8)) * -12.5%);
    }
  }
  to { transform: translate(-87.5%, -87.5%); }
}

@media (prefers-reduced-motion: reduce) {
  .metal-frames { animation: none; }
}
/* #endif */
</style>
