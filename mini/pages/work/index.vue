<template>
  <view class="work-page">
    <view v-if="loading && !entries.length" class="page-state">加载中</view>
    <button v-else-if="failed" class="page-retry" @click="loadMenus">重新加载</button>
    <view v-else-if="!entries.length" class="page-state">暂无数据</view>
    <view v-else class="work-grid">
      <button v-for="item in entries" :key="item.type" class="work-entry"
        hover-class="work-active" @click="openPage(item.type)">
        <view class="module-icon">
          <uni-icons :type="item.icon" size="28" color="inherit" />
        </view>
        <text>{{ item.title }}</text>
      </button>
    </view>
  </view>
</template>

<script setup>
  import { ref } from 'vue'
  import { onShow, onPullDownRefresh } from '@dcloudio/uni-app'
  import { getRouters } from '@/api/login'
  import { workPages, logPages } from '@/utils/constant'
  import { getToken } from '@/utils/auth'
  import { useUserStore } from '@/store'
  import auth from '@/plugins/auth'
  import tab from '@/plugins/tab'

  const entries = ref([])
  const loading = ref(false)
  const failed = ref(false)

  async function loadMenus() {
    if (loading.value || !getToken()) return
    loading.value = true
    failed.value = false
    try {
      const [{ data }] = await Promise.all([getRouters(), useUserStore().getInfo()])
      const result = []
      function visit(routes, parentTitle) {
        for (const route of routes) {
          if (route.hidden) continue
          if (route.children?.length) {
            visit(route.children, route.meta?.title)
            continue
          }
          const type = Object.keys(workPages).find(key => workPages[key].component === route.component)
          if (!type || !route.component || !auth.hasPermi(workPages[type].permission + ':list')) continue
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
    } catch {
      entries.value = []
      failed.value = true
    } finally {
      loading.value = false
    }
  }

  function openPage(type) {
    tab.navigateTo('/pages/work/list?type=' + type)
  }

  onShow(loadMenus)
  onPullDownRefresh(() => loadMenus().finally(() => uni.stopPullDownRefresh()))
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
    gap: clamp(10px, 3vw, 18px);
  }
  .work-entry {
    width: 100%;
    min-height: clamp(104px, 16vh, 148px);
    padding: 16px 4px;
    line-height: 1.5;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 12px;
    background: #fff;
    color: #142a46;
    border: 1px solid #e1e8f2;
    border-radius: 16px;
    font-size: 15px;
    font-weight: 600;
    box-shadow: 0 3px 10px rgba(12, 46, 102, .035);
  }
  .work-entry::after { border: none; }
  .work-active { background: #edf4ff; }
  .module-icon {
    display: grid;
    place-items: center;
    width: 48px;
    height: 48px;
    border-radius: 15px;
    background: #eaf2ff;
    color: #155dda;
  }
  .work-entry:nth-child(3n+2) .module-icon { background: #e2f7f6; color: #007b80; }
  .work-entry:nth-child(3n) .module-icon { background: #f0edff; color: #5a4dcb; }
  @media (min-width: 700px) {
    .work-grid { grid-template-columns: repeat(auto-fit, minmax(145px, 1fr)); }
  }
</style>
