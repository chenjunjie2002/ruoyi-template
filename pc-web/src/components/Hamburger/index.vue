<template>
  <button type="button" class="menu-toggle" aria-label="菜单" :aria-expanded="isActive" @click="toggleClick">
    <svg aria-hidden="true" class="hamburger" viewBox="0 0 24 24" fill="none"
         stroke="currentColor" stroke-width="1.7" stroke-linecap="round">
      <rect x="2.5" y="4" width="19" height="16" rx="3.5"/>
      <path d="M9 4v16"/>
      <path v-if="isActive" d="M5.5 8h.7M5.5 11h.7M5.5 14h.7"/>
    </svg>
  </button>
</template>

<script setup lang="ts">
defineProps({
  /** 侧栏是否展开。 */
  isActive: {
    type: Boolean,
    default: false
  }
})

const emit: (event: 'toggleClick') => void = defineEmits<{
  /** 切换侧边栏时发出的通知。 */
  toggleClick: []
}>()
/** 通知父组件切换侧边栏的折叠状态。 */
function toggleClick(): void {
  emit('toggleClick')
}
</script>

<style scoped>
.menu-toggle {
  min-width: 44px;
  padding: 0 12px;
  border: 0;
  background: transparent;
  color: inherit;
}

.hamburger {
  display: inline-block;
  vertical-align: middle;
  width: 20px;
  height: 20px;
}
</style>
