<template>
  <inner-link
      v-for="(item, index) in tagsViewStore.iframeViews"
      :key="item.path"
      :iframeId="'iframe' + index"
      v-show="route.path === item.path"
      :src="iframeUrl(item.meta.link, item.query)"
  ></inner-link>
</template>

<script setup lang="ts">
import type {RouteLocationNormalizedLoaded} from 'vue-router'
import InnerLink from "../InnerLink/index.vue"
import useTagsViewStore from "@/store/modules/tagsView"

const route: RouteLocationNormalizedLoaded = useRoute()
const tagsViewStore: ReturnType<typeof useTagsViewStore> = useTagsViewStore()

/**
 * 将路由查询参数附加到内嵌页面地址。
 *
 * @param url - 原始链接
 * @param query - 路由查询参数
 * @returns 内嵌页面的完整地址
 */
function iframeUrl(url: string = '', query: import('vue-router').LocationQueryRaw = {}): string {
  if (Object.keys(query).length > 0) {
    const params: string = Object.keys(query).map((key: string): string => key + "=" + query[key]).join("&")
    return url + "?" + params
  }
  return url
}
</script>
