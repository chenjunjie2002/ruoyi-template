<template>
  <!-- #ifdef MP-WEIXIN -->
  <page-meta :page-style="$appearance.pageStyle" :background-color="$appearance.navigationColor">
    <navigation-bar :background-color="$appearance.navigationColor" :front-color="$appearance.dark ? '#ffffff' : '#000000'"/>
  </page-meta>
  <web-view v-if="params.url" :src="params.url" :webview-styles="webviewStyles"/>
  <view v-else class="page-state">
    <button v-if="failure === 'failed'" class="page-retry mobile-action" :class="buttonActions.refresh.tone" @click="loadTool">重新加载</button>
    <text v-else>{{ failure ? forbiddenMessage : '加载中' }}</text>
  </view>
  <!-- #endif -->
  <!-- #ifdef H5 -->
  <mobile-navigation :title="params.title || '浏览网页'" back :auth="!tool" fallback-tab="/pages/work/index">
    <view v-if="params.url" class="browser-content">
      <web-view :src="params.url" :fullscreen="false" style="width: 100%; height: 100%"/>
    </view>
    <button v-else-if="failure === 'failed'" class="page-retry mobile-action" :class="buttonActions.refresh.tone" @click="loadTool">重新加载</button>
    <view v-else class="page-state">{{ failure ? forbiddenMessage : '加载中' }}</view>
  </mobile-navigation>
  <!-- #endif -->
</template>

<script setup lang="ts">
import {ref, type Ref} from 'vue'
import {onLoad} from '@dcloudio/uni-app'
import {buttonActions} from '@shared/button-actions'
import {forbiddenMessage} from '@shared/error-code'
import {getRouters, type MenuRoute, type LoginInfo} from '@/api/login'
import type {R} from '@/utils/request'
import config from '@/config'
import {getToken, screenLocked} from '@/utils/auth'
import {loadFailure} from '@/utils/common'
import {workTools} from '@/utils/constant'
import auth from '@/plugins/auth'
import {useUserStore} from '@/store'
// #ifdef H5
import MobileNavigation from '@/components/MobileNavigation.vue'
// #endif

defineOptions({inheritAttrs: false})
/** 内嵌网页打开时接收的页面参数。 */
type WebViewParams = {
  /** 网页导航标题。 */
  title?: string;
  /** 需要加载的网页地址。 */
  url?: string
  /** 仅允许已注册的监控和接口页面。 */
  tool?: string
}
const params: Ref<WebViewParams> = ref<WebViewParams>({})
const tool: Ref<string> = ref<string>('')
const failure: Ref<ReturnType<typeof loadFailure> | undefined> = ref<ReturnType<typeof loadFailure>>()
const loading: Ref<boolean> = ref<boolean>(false)
// #ifdef MP-WEIXIN
/** 内嵌网页加载进度条样式。 */
const webviewStyles: { progress: { color: string } } = {progress: {color: '#747476'}}
// #endif
/**
 * 从可见菜单中查找指定工具的标题，隐藏的祖先与子项一并忽略。
 *
 * @param routes - 服务端返回的菜单
 * @param component - 系统工具组件路径
 * @returns 已授权的页面标题
 */
function toolTitle(routes: MenuRoute[], component: string): string | undefined {
  for (const route of routes) {
    if (route.hidden) continue
    if (route.component === component && route.meta?.title) return route.meta.title
    const title: string | undefined = route.children && toolTitle(route.children, component)
    if (title) return title
  }
}

/**
 * 工具页只依据受信任的接口地址和固定路径加载，拒绝未授权、未启用及自定义地址。
 *
 * @returns 菜单与权限校验及网页地址更新任务
 */
async function loadTool(): Promise<void> {
  if (loading.value) return
  params.value = {}
  const key: string = tool.value
  if ((key !== 'druid' && key !== 'swagger') || !getToken() || screenLocked()) {
    failure.value = 'forbidden'
    return
  }
  loading.value = true
  failure.value = undefined
  try {
    const [{data}]: [R<MenuRoute[]>, LoginInfo] = await Promise.all([getRouters(), useUserStore().getInfo()])
    const title: string | undefined = toolTitle(data, workTools[key].component)
    if (!title || !auth.hasPermi(workTools[key].permission) || screenLocked()) {
      failure.value = 'forbidden'
      return
    }
    const path: string = key === 'druid' ? '/druid/login.html' : '/swagger-ui/index.html'
    params.value = {title, url: config.baseUrl.replace(/\/$/, '') + path}
    uni.setNavigationBarTitle({title})
  } catch (error: unknown) {
    failure.value = loadFailure(error)
  } finally {
    loading.value = false
  }
}

/**
 * 访客只可打开本地配置的协议，不直接使用路由传入的地址。
 *
 * @param options - 登录页传来的协议名与地址，兼容微信保留的 URI 编码
 */
function showAgreement(options: WebViewParams): void {
  const agreement: {title: string, url: string} | undefined = config.appInfo.agreements.find((item: {title: string, url: string}): boolean =>
    (options.title === item.title || options.title === encodeURIComponent(item.title)) &&
    (options.url === item.url || options.url === encodeURIComponent(item.url)))
  if (!agreement) {
    failure.value = 'forbidden'
    return
  }
  params.value = agreement
  uni.setNavigationBarTitle({title: agreement.title})
}

onLoad((options: WebViewParams = {}): void => {
  tool.value = options.tool || ''
  if (tool.value) void loadTool()
  else showAgreement(options)
})
</script>

<style scoped>
/* #ifdef H5 */
.browser-content {
  margin-top: 6px;
  height: calc(100vh - var(--mobile-status) - var(--mobile-bar) - 12px - var(--bottom-inset));
  height: calc(100dvh - var(--mobile-status) - var(--mobile-bar) - 12px - var(--bottom-inset));
}
.browser-content :deep(iframe) { display: block; border: 0; }
/* #endif */
</style>
