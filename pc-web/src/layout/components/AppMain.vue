<template>
  <main class="app-main" :aria-label="route.meta.title">
    <header v-if="route.name === 'Index'" class="home-header">
      <span>{{ title }}</span>
      <h1>{{ user.nickName || user.name }}</h1>
      <router-link to="/user/profile">个人中心
        <el-icon>
          <ArrowRight/>
        </el-icon>
      </router-link>
    </header>
    <router-view v-slot="{ Component, route }">
      <transition name="fade-transform" mode="out-in">
        <keep-alive :include="tagsViewStore.cachedViews">
          <component v-if="!route.meta.link" :is="Component" :key="route.path"/>
        </keep-alive>
      </transition>
    </router-view>
    <iframe-toggle/>
    <copyright/>
  </main>
</template>

<script setup lang="ts">
import copyright from "./Copyright/index.vue"
import iframeToggle from "./IframeToggle/index.vue"
import useTagsViewStore from '@/store/modules/tagsView'

import useUserStore from '@/store/modules/user'

const user = useUserStore()
const title = import.meta.env.VITE_APP_TITLE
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

.home-header {
  margin: 1rem 1rem 0;
  padding: clamp(1.25rem, 2.4vw, 2.4rem);
  color: white;
  background: url('@/assets/images/orbit.svg') right 7% center / auto 155% no-repeat,
  radial-gradient(ellipse at 82% 80%, #264ea2, transparent 58%),
  linear-gradient(110deg, #0b1f44, #142f64);
  border: 0;
  border-radius: 1rem;

  span {
    font-size: .9rem;
    color: #bcdcff;
    letter-spacing: .08em;
  }

  h1 {
    margin: .5rem 0 1rem;
    font-weight: 600;
    font-size: clamp(1.5rem, 2.2vw, 2.25rem);
    line-height: 1.24;
    overflow-wrap: anywhere;
    max-width: 54%;
  }

  a {
    display: inline-flex;
    align-items: center;
    gap: .75rem;
    background: #ffffff14;
    border: 1px solid #ffffff4a;
    padding: 0 1rem;
    border-radius: .6rem;
    font-size: var(--admin-font-sm);
    min-height: 44px;

    &:hover {
      background: #ffffff30;
    }
  }

  @media (max-width: 640px) {
    margin: .75rem .75rem 0;
    background-size: 65% auto, cover, cover;
    background-position: right -1rem center, center, center;
  }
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
  .mobile .fixed-header ~ .app-main {
    overflow: visible;
    min-height: calc(100dvh - var(--admin-header-height) - var(--admin-tabbar-height));
  }
}
</style>
