<template>
  <svg :class="svgClass" :data-icon="iconClass" aria-hidden="true">
    <image v-if="artwork" :href="artwork" width="100%" height="100%"/>
    <use v-else :xlink:href="iconName" :fill="color"/>
  </svg>
</template>

<script setup lang="ts">
import type {ComputedRef} from 'vue'
import {colorIcon} from '@shared/color-icons'

/** SVG 符号名称、样式和颜色配置。 */
interface IconProps {
  /** 图标符号标识。 */
  iconClass: string
  /** 附加样式类名。 */
  className?: string
  /** 图标颜色。 */
  color?: string
}
const {iconClass, className = '', color = ''}: Readonly<IconProps> = defineProps<IconProps>()
const artwork: ComputedRef<string> = computed<string>((): string => color ? '' : colorIcon(iconClass))
const iconName: ComputedRef<string> = computed<string>((): string => '#icon-' + iconClass)
const svgClass: ComputedRef<string> = computed<string>((): string => className ? 'svg-icon ' + className : 'svg-icon')
</script>

<style lang="scss">
.sub-el-icon,
.nav-icon {
  display: inline-block;
  font-size: 15px;
  margin-right: 12px;
  position: relative;
}

.svg-icon {
  width: 1em;
  height: 1em;
  position: relative;
  fill: currentColor;
  vertical-align: -2px;
  --icon-tint: var(--admin-primary);
  --icon-color: currentColor;
}
</style>
