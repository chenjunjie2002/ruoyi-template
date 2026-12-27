<template>
  <div class="liquid-metal" ref="surface" aria-hidden="true"/>
</template>

<script setup lang="ts">
import type {Ref} from 'vue'
import {ShaderMount, liquidMetalFragmentShader, LiquidMetalShapes} from '@paper-design/shaders'
import {attachLiquidMetal} from '@shared/liquid-metal'

const surface: Ref<HTMLElement | undefined> = ref<HTMLElement>()
let release: (() => void) | undefined
onMounted((): void => {
  if (surface.value) release = attachLiquidMetal(surface.value, {ShaderMount, liquidMetalFragmentShader, LiquidMetalShapes}, 960000)
})
onBeforeUnmount((): void => release?.())
</script>

<style scoped lang="scss">
.liquid-metal {
  width: min(100%, 86dvh, 56rem);
  aspect-ratio: 1;
  pointer-events: none;
  filter: saturate(var(--reflection-saturation)) drop-shadow(0 24px 26px #0002);
  &:empty { background: url('@shared/assets/images/platinum-orb.webp') center / contain no-repeat; }
}
@media (max-width: 860px) {
  .liquid-metal { width: min(70vw, 24dvh, 15rem); }
}
</style>
