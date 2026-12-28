<template>
  <!-- #ifdef MP-WEIXIN -->
  <page-meta :page-style="$appearance.pageStyle" :background-color="$appearance.navigationColor">
    <navigation-bar :background-color="$appearance.navigationColor" :front-color="$appearance.dark ? '#ffffff' : '#000000'"/>
  </page-meta>
  <!-- #endif -->
  <mobile-navigation title="工作台" active-tab="/pages/work/index">
    <view class="work-page">
      <view v-if="environment || entries.length > 1" class="work-tools">
        <uni-easyinput v-if="entries.length > 1" v-model="keyword" name="workSearch" class="work-search" prefix-icon="search"
                       confirm-type="search" placeholder="查找功能" aria-label="查找工作台功能" @confirm="openMatch"/>
        <text v-if="environment" class="environment-label">{{ environment }}</text>
      </view>
      <view v-if="loading && !entries.length" class="page-state">加载中</view>
      <view v-else-if="failed === 'forbidden'" class="page-state">{{ forbiddenMessage }}</view>
      <button v-else-if="failed" class="page-retry mobile-action" :class="buttonActions.refresh.tone" @click="loadMenus">
        <uni-icons :type="buttonActions.refresh.mobileIcon" size="18" color="var(--action-tone)"/>重新加载
      </button>
      <view v-else-if="!entries.length" class="page-state">暂无数据</view>
      <view v-else-if="!matches.length" class="page-state" role="status">
        <text>没有找到相关功能</text>
        <button class="mobile-action page-retry" :class="buttonActions.reset.tone" @click="keyword = ''">
          <uni-icons :type="buttonActions.reset.mobileIcon" size="18" color="var(--action-tone)"/>清空搜索
        </button>
      </view>
      <view v-else class="work-grid">
        <button v-for="item in matches" :key="item.type" class="work-entry"
                :disabled="loading || !!opening" hover-class="work-active" @click="openPage(item.type)">
          <view class="module-icon" :class="'module-' + item.type">
            <image v-if="item.artwork" class="module-glyph" :src="item.artwork" mode="aspectFit" aria-hidden="true"/>
            <uni-icons v-else :type="item.icon" size="28" color="inherit" aria-hidden="true"/>
          </view>
          <text>{{ item.title }}</text>
        </button>
      </view>
    </view>
    <page-feedback :show-top="showTop"/>
  </mobile-navigation>
</template>

<script setup lang="ts">
import type {R} from '@/utils/request'
import {colorIcon} from '@shared/color-icons'
import MobileNavigation from '@/components/MobileNavigation.vue'
import {buttonActions} from '@shared/button-actions'
import {loadFailure, pageTop, environment} from '@/utils/common'
import {forbiddenMessage} from '@shared/error-code'
import PageFeedback from '@/components/PageFeedback.vue'
import {computed, ref, type Ref, type ComputedRef} from 'vue'
import {onPageScroll, onPullDownRefresh, onShow} from '@dcloudio/uni-app'
import {type MenuRoute, getRouters, type LoginInfo} from '@/api/login'
import {type WorkPage, changePermissions, logPages, workPages, workTools} from '@/utils/constant'
import {getToken} from '@/utils/auth'
import {useUserStore} from '@/store'
import auth from '@/plugins/auth'
import tab from '@/plugins/tab'

/** 工作台中用户有权访问的功能入口。 */
type Entry = {
  /** 入口对应的工作台页面。 */
  type: string;
  /** 彩色入口图标资源。 */
  artwork: string;
  /** 备用图标名称。 */
  icon?: string;
  /** 入口标题。 */
  title: string;
  /** 页面所属功能分组。 */
  group?: string
}
const entries: Ref<Entry[]> = ref<Entry[]>([])
const keyword: Ref<string> = ref<string>('')
const opening: Ref<string | undefined> = ref<string>()
const loading: Ref<boolean> = ref<boolean>(false)
const failed: Ref<false | ReturnType<typeof loadFailure>> = ref<false | ReturnType<typeof loadFailure>>(false)

// 平时只保留一个日志入口，按具体日志名称查找时直达授权的子页。
const matches: ComputedRef<Entry[]> = computed<Entry[]>((): Entry[] => {
  const query: string = keyword.value.trim().toLowerCase()
  const result: Entry[] = []
  for (const entry of entries.value) {
    if (entry.group?.toLowerCase().includes(query)) {
      if (!result.some((item: Entry): string | undefined => item.group)) result.push({...entry, title: entry.group})
    } else if (entry.title.toLowerCase().includes(query)) {
      result.push(entry)
    }
  }
  return result
})

/**
 * 读取当前用户可见菜单及权限并更新工作台入口。
 *
 * @returns 工作台菜单刷新任务
 */
async function loadMenus(): Promise<void> {
  if (loading.value || !getToken()) return
  loading.value = true
  failed.value = false
  try {
    const [{data}]: [R<MenuRoute[]>, LoginInfo] = await Promise.all([getRouters(), useUserStore().getInfo()])
    const result: Entry[] = []

    // 递归收集可见的叶子菜单并记录所属分组。
    function visit(routes: MenuRoute[], parentTitle?: string): void {
      for (const route of routes) {
        if (route.hidden) continue
        if (route.children?.length) {
          visit(route.children, route.meta?.title)
          continue
        }
        if (!route.component || !route.meta?.title) continue
        const tool: string | undefined = Object.keys(workTools).find((key: string): boolean => workTools[key].component === route.component)
        if (tool) {
          if (auth.hasPermi(workTools[tool].permission) && !result.some((entry: Entry): boolean => entry.type === tool)) {
            result.push({type: tool, title: route.meta.title, artwork: colorIcon(tool), icon: workTools[tool].icon})
          }
          continue
        }
        const type: WorkPage | undefined = (Object.keys(workPages) as WorkPage[]).find((key: WorkPage): boolean => workPages[key].component === route.component)
        if (!type || !auth.hasPermi(workPages[type].permission + ':list')) continue
        if (type === 'changes' && !auth.hasPermiOr(changePermissions)) continue
        const isLog: boolean = logPages.includes(type)
        if (result.some((item: Entry): boolean => item.type === type)) continue
        result.push({
          type,
          title: route.meta.title,
          group: isLog ? (parentTitle || '日志管理') : undefined,
          artwork: colorIcon(isLog ? 'log' : type),
          icon: isLog ? 'calendar' : workPages[type].icon
        })
      }
    }

    visit(data)
    entries.value = result
    if (result.length <= 1) keyword.value = ''
  } catch (error: unknown) {
    entries.value = []
    failed.value = loadFailure(error)
  } finally {
    loading.value = false
  }
}

/** 搜索词仅匹配一个工作台入口时直接进入。 */
function openMatch(): void {
  if (keyword.value.trim() && matches.value.length === 1) openPage(matches.value[0].type)
}

/**
 * 打开对应业务列表并阻止重复跳转。
 *
 * @param type - 工作台页面类型
 * @returns 业务列表导航任务
 */
async function openPage(type: string): Promise<void> {
  if (loading.value || opening.value || !entries.value.some((entry: Entry): boolean => entry.type === type)) return
  opening.value = type
  try {
    const path: string = type === 'druid' || type === 'swagger' ? '/pages/common/webview/index?tool=' + type
      : '/pages/work/' + (workTools[type]?.path ?? 'list?type=' + type)
    await tab.navigateTo(path)
  } finally {
    opening.value = undefined
  }
}

onShow(loadMenus)
onPullDownRefresh((): Promise<void> => loadMenus().finally((): void => uni.stopPullDownRefresh()))
// #ifdef MP-WEIXIN
onShow((): Promise<unknown> => uni.hideTabBar({animation: false}))
// #endif

const {visible: showTop, scroll}: ReturnType<typeof pageTop> = pageTop()
onPageScroll(scroll)
</script>

<style lang="scss" scoped>
.work-page {
  box-sizing: border-box;
  padding: clamp(12px, 4vw, 28px);
  max-width: 960px;
  margin: auto;
}

.work-tools {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
}

.work-search { min-width: 0; flex: 1; }
.work-tools .environment-label { flex: none; margin-bottom: 0; }

.work-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  padding: clamp(10px, 3.4vw, 24px);
  gap: clamp(6px, 2vw, 14px);
  border-radius: 22px;
}

.work-entry {
  width: 100%;
  min-height: clamp(92px, 13.2vh, 126px);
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

.module-glyph { width: 32px; height: 32px; }

.work-entry .module-icon {
  width: clamp(44px, 13.5vw, 60px);
  height: clamp(44px, 13.5vw, 60px);
  border-radius: 27%;
  box-shadow: var(--glass-rim), 0 4px 10px rgba(20,20,22,.12);
}

// 图标色跟随功能，搜索和权限变化不会改变同一入口的颜色。
@each $module, $tone in (role: violet, menu: cyan, dept: green, post: yellow, dict: slate,
                        config: violet, notice: yellow, logininfor: cyan, operlog: cyan, changes: cyan) {
  .module-icon.module-#{$module} {
    --module-tone: var(--btn-#{$tone});
  }
}

@media (min-width: 700px) {
  .work-grid {
    grid-template-columns: repeat(auto-fit, minmax(145px, 1fr));
  }
}
</style>
