<template>
  <!-- #ifdef MP-WEIXIN -->
  <page-meta :page-style="$appearance.pageStyle" :background-color="$appearance.navigationColor">
    <navigation-bar :background-color="$appearance.navigationColor" :front-color="$appearance.dark ? '#ffffff' : '#000000'"/>
  </page-meta>
  <!-- #endif -->
  <mobile-navigation title="工作台" active-tab="/pages/work/index">
    <view class="work-page">
      <text v-if="environment" class="environment-label">{{ environment }}</text>
      <view v-if="loading && !entries.length" class="page-state">加载中</view>
      <view v-else-if="failed === 'forbidden'" class="page-state">{{ forbiddenMessage }}</view>
      <button v-else-if="failed" class="page-retry mobile-action" :class="buttonActions.refresh.tone" @click="loadMenus">
        <uni-icons :type="buttonActions.refresh.mobileIcon" size="18" color="var(--action-tone)"/>重新加载
      </button>
      <view v-else-if="!entries.length" class="page-state">暂无数据</view>
      <view v-else class="work-grid">
        <button v-for="item in entries" :key="item.type" class="work-entry"
                hover-class="work-active" @click="openPage(item.type)">
          <view class="module-icon">
            <uni-icons :type="item.icon" size="28" color="inherit"/>
          </view>
          <text>{{ item.title }}</text>
        </button>
      </view>
    </view>
    <page-feedback :show-top="showTop"/>
  </mobile-navigation>
</template>

<script setup lang="ts">
import MobileNavigation from '@/components/MobileNavigation.vue'
import {buttonActions} from '@shared/button-actions'
import {loadFailure, pageTop, environment} from '@/utils/common'
import {forbiddenMessage} from '@shared/error-code'
import PageFeedback from '@/components/PageFeedback.vue'
import {onPageScroll} from '@dcloudio/uni-app'
import {ref} from 'vue'
import {onPullDownRefresh, onShow} from '@dcloudio/uni-app'
import {type MenuRoute, getRouters} from '@/api/login'
import {type WorkPage, changePermissions, logPages, workPages} from '@/utils/constant'
import {getToken} from '@/utils/auth'
import {useUserStore} from '@/store'
import auth from '@/plugins/auth'
import tab from '@/plugins/tab'

type Entry = {type: WorkPage; icon?: string; title: string}
const entries = ref<Entry[]>([])
const loading = ref(false)
const failed = ref<false | ReturnType<typeof loadFailure>>(false)

async function loadMenus() {
  if (loading.value || !getToken()) return
  loading.value = true
  failed.value = false
  try {
    const [{data}] = await Promise.all([getRouters(), useUserStore().getInfo()])
    const result: Entry[] = []

    function visit(routes: MenuRoute[], parentTitle?: string) {
      for (const route of routes) {
        if (route.hidden) continue
        if (route.children?.length) {
          visit(route.children, route.meta?.title)
          continue
        }
        const type = (Object.keys(workPages) as WorkPage[]).find(key => workPages[key].component === route.component)
        if (!type || !route.component || !auth.hasPermi(workPages[type].permission + ':list')) continue
        if (type === 'changes' && !auth.hasPermiOr(changePermissions)) continue
        const isLog = logPages.includes(type)
        if (result.some(item => isLog ? logPages.includes(item.type) : item.type === type)) continue
        result.push({
          type,
          title: isLog ? (parentTitle || '日志管理') : route.meta.title,
          icon: isLog ? 'calendar' : workPages[type].icon
        })
      }
    }

    visit(data)
    entries.value = result
  } catch (error) {
    entries.value = []
    failed.value = loadFailure(error)
  } finally {
    loading.value = false
  }
}

function openPage(type: WorkPage) {
  tab.navigateTo('/pages/work/list?type=' + type)
}

onShow(loadMenus)
onPullDownRefresh(() => loadMenus().finally(() => uni.stopPullDownRefresh()))
// #ifdef MP-WEIXIN
onShow(() => uni.hideTabBar({animation: false}))
// #endif

const {visible: showTop, scroll} = pageTop()
onPageScroll(scroll)
</script>

<style scoped>
.work-page {
  box-sizing: border-box;
  padding: clamp(12px, 4vw, 28px);
  max-width: 960px;
  margin: auto;
}

.work-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  padding: clamp(10px, 3.4vw, 24px);
  gap: clamp(6px, 2vw, 14px);
  border-radius: 22px;
}

.work-entry {
  width: 100%;
  min-height: clamp(98px, 13.6vh, 126px);
  padding: 12px 2px;
  line-height: 1.5;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 10px;
  background: transparent;
  color: var(--admin-fg);
  border-radius: 16px;
  font-size: clamp(13px, 3.6vw, 14.5px);
  font-weight: 500;
  overflow-wrap: anywhere;
}

.work-entry::after {
  border: none;
}

.work-active {
  background: var(--control-pressed);
}

/* #ifdef H5 */
@media (hover: hover) {
  .work-entry:hover {
    background: var(--glass-inset);
    box-shadow: var(--control-shadow);
  }
}
/* #endif */

.work-entry .module-icon {
  width: clamp(44px, 13.5vw, 60px);
  height: clamp(44px, 13.5vw, 60px);
  border-radius: 27%;
  box-shadow: var(--glass-rim), 0 4px 10px rgba(20,20,22,.12);
}

@media (min-width: 700px) {
  .work-grid {
    grid-template-columns: repeat(auto-fit, minmax(145px, 1fr));
  }
}
</style>
