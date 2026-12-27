<template>
  <footer v-if="visible" class="copyright">
    <span>{{ content }}</span>
  </footer>
</template>

<script setup lang="ts">
import type {ComputedRef} from 'vue'
import useSettingsStore from '@/store/modules/settings'

const settingsStore: ReturnType<typeof useSettingsStore> = useSettingsStore()

const visible: ComputedRef<boolean> = computed<boolean>((): boolean => settingsStore.footerVisible)
const content: ComputedRef<string> = computed<string>((): string => settingsStore.footerContent)
</script>

<style scoped>
.copyright {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  height: 36px;
  padding: 10px 20px;
  text-align: right;
  background-color: var(--admin-surface);
  color: var(--admin-muted);
  font-size: 14px;
  border-top: 1px solid var(--admin-border);
  z-index: 999;
}
</style>