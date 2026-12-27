<template>
  <span v-if="word" class="match-text">
    <template v-for="(part, n) in textParts(text, word)" :key="n">
      <mark v-if="Number(n) % 2">{{ part }}</mark><template v-else>{{ part }}</template>
    </template>
  </span>
  <span v-else>{{ text }}</span>
</template>

<script setup lang="ts">
import type {ComputedRef} from 'vue'
import {textParts} from '@shared/ui-fields'
/** 待展示内容和需要高亮的查询文本。 */
interface Props {
  /** 原始展示文本。 */
  text?: unknown,
  /** 需要高亮的搜索词。 */
  keyword?: unknown
}
const props: Readonly<Props> = defineProps<Props>()
const word: ComputedRef<string> = computed<string>((): string => typeof props.keyword === 'string' ? props.keyword : '')
</script>

<style scoped>
.match-text mark {
  color: inherit;
  background: color-mix(in srgb, var(--mac-blue) 19%, transparent);
  border-radius: .2em;
}
</style>
