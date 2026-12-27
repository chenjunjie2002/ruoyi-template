<template>
  <div class="sidebar-logo-container" :class="{ 'collapse': collapse }">
    <router-link v-if="collapse" key="collapse" class="sidebar-logo-link" :aria-label="title" to="/">
      <img v-if="logo" :src="logo" class="sidebar-logo" alt=""/>
      <h1 v-else class="sidebar-title">{{ title }}</h1>
    </router-link>
    <router-link v-else key="expand" class="sidebar-logo-link" :aria-label="title" to="/">
      <img v-if="logo" :src="logo" class="sidebar-logo" alt=""/>
      <h1 class="sidebar-title">{{ title }}</h1>
    </router-link>
  </div>
</template>

<script setup lang="ts">
import logo from '@/assets/logo/logo.png'

defineProps({
  /** 侧栏是否已折叠。 */
  collapse: {
    type: Boolean,
    required: true
  }
})

const title: string = import.meta.env.VITE_APP_TITLE
</script>

<style lang="scss" scoped>
.sidebar-logo-container {
  flex: none;
  height: var(--admin-header-height);
  min-width: 0;
  overflow: hidden;
  color: var(--sidebar-foreground, var(--admin-fg));
}

.sidebar-logo-link {
  display: flex;
  align-items: center;
  height: 100%;
  gap: var(--admin-space-2);
  padding-inline: 1.125rem;
}

.collapse .sidebar-logo-link {
  justify-content: center;
  padding: 0;
}

.sidebar-logo {
  flex: none;
  width: 32px;
  height: 32px;
  border: 1px solid #ffffffd9;
  border-radius: .65rem;
  padding: 2px;
  filter: grayscale(1) contrast(1.25);
  background: var(--admin-surface);
  box-shadow: 0 1px 2px #14141612, inset 0 -1px 1px #15151714;
  object-fit: contain;
}

.sidebar-title {
  overflow: hidden;
  margin: 0;
  font-size: var(--admin-font-size);
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
