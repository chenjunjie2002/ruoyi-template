<template>
  <main class="app-main">
    <header v-if="route.meta.title && !route.meta.link" class="page-header">
      <h1>{{ route.meta.title }}</h1>
    </header>
    <router-view v-slot="{ Component, route }">
      <transition name="fade-transform" mode="out-in">
        <keep-alive :include="tagsViewStore.cachedViews">
          <component v-if="!route.meta.link" :is="Component" :key="route.path"/>
        </keep-alive>
      </transition>
    </router-view>
    <iframe-toggle />
    <copyright />
  </main>
</template>

<script setup lang="ts">
import copyright from "./Copyright/index.vue"
import iframeToggle from "./IframeToggle/index.vue"
import useTagsViewStore from '@/store/modules/tagsView'

const route = useRoute()
const tagsViewStore = useTagsViewStore()

onMounted(() => {
  addIframe()
})

watchEffect(() => {
  addIframe()
})

function addIframe(): void {
  if (route.meta.link) {
    useTagsViewStore().addIframeView(route)
  }
}
</script>

<style lang="scss" scoped>
.app-main {
  min-width: 0;
  min-height: calc(100dvh - var(--admin-header-height));
  background: var(--admin-canvas);
}

.page-header {
  padding: var(--admin-space-4) var(--admin-space-6);
  border-bottom: 1px solid var(--admin-border);
  background: var(--admin-surface);
  color: var(--admin-fg);
}

.page-header h1 {
  margin: 0;
  font-size: var(--admin-font-lg);
  font-weight: 600;
  line-height: 1.75rem;
}

.hasTagsView .app-main {
  min-height: calc(100dvh - var(--admin-header-height) - var(--admin-tabbar-height));
}

.fixed-header ~ .app-main {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
}

.app-main:has(.copyright) {
  padding-bottom: 36px;
}

@media (max-width: 991px) {
  .page-header { padding: var(--admin-space-3); }

  .mobile .fixed-header ~ .app-main {
    overflow: visible;
    min-height: calc(100dvh - var(--admin-header-height) - var(--admin-tabbar-height));
  }
}
</style>
