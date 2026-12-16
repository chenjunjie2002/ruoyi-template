<template>
  <div class="app-container">
    <section class="cache-panel">
      <el-tabs v-model="activeTab">
        <el-tab-pane name="names">
          <template #label><el-icon aria-hidden="true"><Collection/></el-icon>缓存列表</template>
          <virtual-table table-id="monitor-cache-list-cacheNames" v-loading="loading" :data="cacheNames" row-key="id"
                         :columns="cacheNamesColumns" highlight @row-click="selectCacheName">
            <template #cacheName="{ row }">
              <span>{{ nameFormatter(row) }}</span>
            </template>
            <template #actions="{ row }">
              <el-button
                  link
                  type="danger"
                  icon="Delete"
                  aria-label="清理"
                  :disabled="!row.cacheName"
                  @click.stop="handleClearCacheName(row)"
              ></el-button>
            </template>
          </virtual-table>
        </el-tab-pane>

        <el-tab-pane name="keys">
          <template #label><el-icon aria-hidden="true"><Key/></el-icon>键名列表</template>
          <virtual-table table-id="monitor-cache-list-cacheRows" v-loading="subLoading" :data="cacheRows" row-key="cacheKey"
                         :columns="cacheKeysColumns" highlight @row-click="handleCacheValue($event.cacheKey)">
            <template #cacheKey="{ row }">
              <span>{{ keyFormatter(row.cacheKey) }}</span>
            </template>
            <template #actions="{ row }">
              <el-button
                  link
                  type="danger"
                  icon="Delete"
                  aria-label="清理"
                  @click.stop="handleClearCacheKey(row.cacheKey)"
              ></el-button>
            </template>
          </virtual-table>
        </el-tab-pane>

        <el-tab-pane name="value">
          <template #label><el-icon aria-hidden="true"><Document/></el-icon>缓存内容</template>
          <el-form :model="cacheForm">
            <el-form-item label="缓存名称:" prop="cacheName">
              <el-input v-model="cacheForm.cacheName" :readOnly="true"/>
            </el-form-item>
            <el-form-item label="缓存键名:" prop="cacheKey">
              <el-input v-model="cacheForm.cacheKey" :readOnly="true"/>
            </el-form-item>
            <el-form-item label="缓存内容:" prop="cacheValue">
              <el-input
                  v-model="cacheForm.cacheValue"
                  type="textarea"
                  :rows="8"
                  :readOnly="true"
              />
            </el-form-item>
          </el-form>
          <div class="clear-actions">
            <el-button type="danger" plain icon="Delete" @click="handleClearCacheAll()">清理全部</el-button>
          </div>
        </el-tab-pane>
      </el-tabs>
      <el-button v-if="activeTab === 'names'" plain type="primary" icon="Refresh" aria-label="刷新"
                 title="刷新" @click="refreshCacheNames()"/>
      <el-button v-else-if="activeTab === 'keys'" plain type="primary" icon="Refresh" aria-label="刷新"
                 title="刷新" @click="refreshCacheKeys()"/>
    </section>
  </div>
</template>

<script setup lang="ts" name="CacheList">
import {
  clearCacheAll,
  clearCacheKey,
  clearCacheName,
  getCacheValue,
  listCacheKey,
  listCacheName
} from "@/api/monitor/cache"
import type {SysCache} from '@/types/api/monitor/cache'

interface CacheName extends SysCache {
  id: string | number
}

interface CacheForm {
  cacheName?: string
  cacheKey?: string
  cacheValue?: string
}

const cacheNamesColumns = [
  {key: 'index', title: '序号', weight: 0.62},
  {key: 'cacheName', title: '缓存名称', weight: 1.85},
  {key: 'remark', icon: 'redis-list', title: '备注', weight: 1.3},
  {key: 'actions', title: '操作', weight: 0.7}
]

const cacheKeysColumns = [
  {key: 'index', title: '序号', weight: 0.62},
  {key: 'cacheKey', title: '缓存键名', weight: 3},
  {key: 'actions', title: '操作', weight: 0.7}
]

const {proxy} = getCurrentInstance()

const cacheNames = ref<CacheName[]>([])
const cacheKeys = ref<string[]>([])
const cacheRows = computed(() => cacheKeys.value.map((cacheKey: string) => ({cacheKey})))
const cacheForm = ref<CacheForm>({})
const loading = ref<boolean>(true)
const subLoading = ref<boolean>(false)
const nowCacheName = ref<string>("")
const activeTab = ref("names")

/** 查询缓存名称列表 */
function getCacheNames(): void {
  loading.value = true
  listCacheName().then(response => {
    cacheNames.value = (response.data || []).map((item, index) => ({...item, id: item.cacheName || index}))
    loading.value = false
  })
}

/** 刷新缓存名称列表 */
function refreshCacheNames(): void {
  getCacheNames()
  proxy.$modal.msgSuccess("刷新缓存列表成功")
}

/** 清理指定名称缓存 */
function handleClearCacheName(row: SysCache): void {
  if (!row.cacheName) return
  clearCacheName(row.cacheName).then(() => {
    proxy.$modal.msgSuccess("清理缓存名称[" + row.cacheName + "]成功")
    getCacheKeys()
  })
}

function selectCacheName(row: SysCache): void {
  if (!row.cacheName) return
  getCacheKeys(row)
  activeTab.value = "keys"
}

/** 查询缓存键名列表 */
function getCacheKeys(row?: SysCache): void {
  const cacheName = row !== undefined ? row.cacheName : nowCacheName.value
  if (!cacheName) {
    return
  }
  nowCacheName.value = cacheName
  subLoading.value = true
  listCacheKey(cacheName).then(response => {
    if (cacheName === nowCacheName.value) cacheKeys.value = response.data!
  }).finally(() => {
    if (cacheName === nowCacheName.value) subLoading.value = false
  })
}

/** 刷新缓存键名列表 */
function refreshCacheKeys(): void {
  getCacheKeys()
  proxy.$modal.msgSuccess("刷新键名列表成功")
}

/** 清理指定键名缓存 */
function handleClearCacheKey(cacheKey: string): void {
  clearCacheKey(cacheKey).then(() => {
    proxy.$modal.msgSuccess("清理缓存键名[" + cacheKey + "]成功")
    getCacheKeys()
  })
}

/** 列表前缀去除 */
function nameFormatter(row: SysCache): string {
  if (!row.cacheName) return '—'
  return row.cacheName.replace(":", "")
}

/** 键名前缀去除 */
function keyFormatter(cacheKey: string): string {
  return cacheKey.replace(nowCacheName.value, "")
}

/** 查询缓存内容详细 */
function handleCacheValue(cacheKey: string): void {
  const cacheName = nowCacheName.value
  getCacheValue(cacheName, cacheKey).then(response => {
    if (cacheName !== nowCacheName.value || activeTab.value !== "keys") return
    cacheForm.value = response.data!
    activeTab.value = "value"
  })
}

/** 清理全部缓存 */
function handleClearCacheAll(): void {
  clearCacheAll().then(() => {
    proxy.$modal.msgSuccess("清理全部缓存成功")
  })
}

getCacheNames()
</script>

<style scoped lang="scss">
.cache-panel {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  align-items: center;
  gap: 1rem;
  padding: var(--admin-gap);
  background: var(--glass-sheen), var(--glass-panel);
  backdrop-filter: var(--glass-panel-filter);
  box-shadow: var(--glass-shadow);
  border: 1px solid var(--glass-edge);
  border-radius: var(--admin-panel-radius);

  > .el-tabs { display: contents; }
  :deep(.el-tabs__header) { grid-area: 1 / 1; margin: 0; }
  :deep(.el-tabs__content) { grid-area: 2 / 1 / auto / -1; min-width: 0; }
  :deep(.el-tabs__item) {
    gap: .5rem;
    .el-icon { color: var(--mac-teal); }
  }

  > .el-button { grid-area: 1 / 2; }
  .el-form { padding: .5rem; }
  .clear-actions {
    display: flex;
    justify-content: flex-end;
    padding: .875rem .5rem 0;
    border-top: 1px solid var(--glass-line);
  }
  &:not(:has(> .el-button)) :deep(.el-tabs__header) { grid-column-end: -1; }
}

@media (max-width: 600px) {
  .cache-panel {
    gap: .5rem;
    :deep(.el-tabs__item) {
      padding-inline: clamp(.3125rem, 1.6vw, .5rem);
      font-size: .8125rem;
      .el-icon { display: none; }
    }
    > .el-button { width: 44px; padding: 0; }
    .el-form { padding-inline: 0; }
  }
}
</style>
