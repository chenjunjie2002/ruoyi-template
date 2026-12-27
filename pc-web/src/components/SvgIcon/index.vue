<template>
  <svg :class="svgClass" :data-icon="iconClass" aria-hidden="true">
    <image v-if="artwork" :href="artwork" width="100%" height="100%"/>
    <use v-else :xlink:href="iconName" :fill="color"/>
  </svg>
</template>

<script setup lang="ts">
import {colorIcon} from '@shared/color-icons'

const {iconClass, className = '', color = ''} = defineProps<{
  iconClass: string
  className?: string
  color?: string
}>()
const artwork = computed(() => color ? '' : colorIcon(iconClass))
const iconName = computed(() => '#icon-' + iconClass)
const svgClass = computed(() => className ? 'svg-icon ' + className : 'svg-icon')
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
