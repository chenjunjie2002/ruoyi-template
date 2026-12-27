<template>
  <main class="app-main" :aria-label="String(route.meta.title || title)">
    <header v-if="route.name === 'Index'" class="home-header">
      <img class="profile-avatar" v-if="user.avatar" :src="user.avatar" alt=""/>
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
import type {RouteLocationNormalizedLoaded} from 'vue-router'
import copyright from "./Copyright/index.vue"
import iframeToggle from "./IframeToggle/index.vue"
import useTagsViewStore from '@/store/modules/tagsView'

import useUserStore from '@/store/modules/user'

const user: ReturnType<typeof useUserStore> = useUserStore()
const title: string = import.meta.env.VITE_APP_TITLE
const route: RouteLocationNormalizedLoaded = useRoute()
const tagsViewStore: ReturnType<typeof useTagsViewStore> = useTagsViewStore()

onMounted((): void => {
  addIframe()
})

watchEffect((): void => {
  addIframe()
})

/** 将当前内链页面加入已打开的内嵌页面集合。 */
function addIframe(): void {
  if (route.meta.link) {
    useTagsViewStore().addIframeView(route)
  }
}
</script>

<style lang="scss" scoped>
@use '../../../../shared/platinum';

.app-main {
  min-width: 0;
  flex: 1 0 auto;
}

.home-header {
  margin: var(--admin-gap) 0 0;
  padding: .625rem .75rem;
  display: grid;
  grid-template-columns: auto minmax(0, 1fr) auto;
  align-items: center;
  gap: .25rem 1rem;

  .profile-avatar {
    grid-area: 1 / 1 / 3;
    width: clamp(3rem, 5vw, 4rem);
    aspect-ratio: 1;
    border-radius: 50%;
    object-fit: cover;
    border: 2px solid var(--glass-edge);
    box-shadow: var(--glass-shadow);
  }

  span {
    grid-column: 2;
    font-size: var(--admin-font-sm);
    color: var(--admin-muted);
  }

  h1 {
    grid-column: 2;
    margin: 0;
    font-weight: 600;
    font-size: clamp(1.4rem, 2vw, 1.75rem);
    overflow-wrap: anywhere;
  }

  a {
    grid-area: 1 / 3 / 3;
    display: inline-flex;
    align-items: center;
    gap: .5rem;
    color: var(--btn-blue);
    background: transparent;
    border: 1px solid transparent;
    padding: 0 .875rem;
    border-radius: .75rem;

    font-size: var(--admin-font-sm);
    min-height: max(var(--admin-control-height), 2.25rem);

    &:hover { @include platinum.liquid-hover; }
  }
}

@media (max-width: 768px) {
  .home-header {
    margin: .75rem .75rem 0;
    gap: .125rem .625rem;
    a { padding-inline: .625rem; min-height: 44px; }
  }
}

@media (max-width: 380px) {
  .home-header .profile-avatar { display: none; }
  .home-header { grid-template-columns: 0 minmax(0, 1fr) auto; }
}

.app-main:has(.copyright) {
  padding-bottom: 36px;
}
</style>
