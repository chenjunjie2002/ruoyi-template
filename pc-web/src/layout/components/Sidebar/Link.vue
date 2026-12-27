<template>
  <component :is="type" v-bind="linkProps()">
    <slot/>
  </component>
</template>

<script setup lang="ts">
import type {PropType, ComputedRef} from 'vue'
import type {RouteLocationRaw} from 'vue-router'
import {isExternal} from '@/utils/validate'

const props: Readonly<{
  /** 侧栏导航目标。 */
  to: RouteLocationRaw
}> = defineProps({
  to: {
    type: [String, Object] as PropType<RouteLocationRaw>,
    required: true
  }
})

const isExt: ComputedRef<boolean> = computed<boolean>((): boolean => {
  return typeof props.to === 'string' && isExternal(props.to)
})

const type: ComputedRef<"a" | "router-link"> = computed<"a" | "router-link">((): 'a' | 'router-link' => {
  if (isExt.value) {
    return 'a'
  }
  return 'router-link'
})

/**
 * 区分外部链接和应用内路由，提供对应的导航属性。
 *
 * @returns 外链地址和安全属性，或内部路由目标
 */
function linkProps(): {href: RouteLocationRaw, target: string, rel: string} | {to: RouteLocationRaw} {
  if (isExt.value) {
    return {
      href: props.to,
      target: '_blank',
      rel: 'noopener'
    }
  }
  return {
    to: props.to
  }
}
</script>
