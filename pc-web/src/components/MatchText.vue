<template>
  <span v-if="word" class="match-text">
    <template v-for="(part, n) in textParts(text, word)" :key="n">
      <mark v-if="Number(n) % 2">{{ part }}</mark><template v-else>{{ part }}</template>
    </template>
  </span>
  <span v-else>{{ text }}</span>
</template>

<script setup lang="ts">
import {textParts} from '@shared/ui-fields.js'
const props = defineProps<{text?: unknown, keyword?: unknown}>()
const word = computed(() => typeof props.keyword === 'string' ? props.keyword : '')
</script>

<style scoped>
.match-text mark {
  color: inherit;
  background: color-mix(in srgb, var(--mac-blue) 19%, transparent);
  border-radius: .2em;
}
</style>
