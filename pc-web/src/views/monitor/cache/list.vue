<template>
  <div class="app-container">
    <section class="cache-panel">
      <el-tabs v-model="activeTab">
        <el-tab-pane name="names">
          <template #label>
            <el-icon aria-hidden="true">
              <Collection/>
            </el-icon>
            缓存列表
          </template>
          <virtual-table table-id="monitor-cache-list-cacheNames" :failure="failure" @retry="getCacheNames"
                         v-loading="loading" :data="cacheNames" row-key="id"
                         :columns="cacheNamesColumns" highlight @row-click="selectCacheName">
            <template #cacheName="{ row }">
              <span>{{ nameFormatter(row) }}</span>
            </template>
            <template #actions="{ row }">
              <async-button kind="clear" aria-label="清理" title="清理" :disabled="!row.cacheName" @click.stop
                            :action="() => handleClearCacheName(row)" icon-only/>
            </template>
          </virtual-table>
        </el-tab-pane>

        <el-tab-pane name="keys">
          <template #label>
            <el-icon aria-hidden="true">
              <Key/>
            </el-icon>
            键名列表
          </template>
          <virtual-table table-id="monitor-cache-list-cacheRows" :failure="keyFailure" @retry="getCacheKeys()"
                         v-loading="subLoading" :data="cacheRows" row-key="cacheKey"
                         :columns="cacheKeysColumns" highlight @row-click="handleCacheValue($event.cacheKey)">
            <template #cacheKey="{ row }">
              <span>{{ keyFormatter(row.cacheKey) }}</span>
            </template>
            <template #actions="{ row }">
              <async-button kind="clear" aria-label="清理" title="清理" @click.stop
                            :action="() => handleClearCacheKey(row.cacheKey)" icon-only/>
            </template>
          </virtual-table>
        </el-tab-pane>

        <el-tab-pane name="value">
          <template #label>
            <el-icon aria-hidden="true">
              <Document/>
            </el-icon>
            缓存内容
          </template>
          <el-form :model="cacheForm">
            <field-item label="缓存名称:" prop="cacheName">
              <el-input v-model="cacheForm.cacheName" :readOnly="true"/>
            </field-item>
            <field-item label="缓存键名:" prop="cacheKey">
              <el-input v-model="cacheForm.cacheKey" :readOnly="true"/>
            </field-item>
            <field-item label="缓存内容:" prop="cacheValue">
              <el-input
                  v-model="cacheForm.cacheValue"
                  type="textarea"
                  :rows="8"
                  :readOnly="true"
              />
            </field-item>
          </el-form>
          <div class="clear-actions">
            <async-button kind="clear" :action="() => handleClearCacheAll()">清理全部</async-button>
          </div>
        </el-tab-pane>
      </el-tabs>
      <async-button kind="refresh" v-if="activeTab === 'names'" aria-label="刷新" title="刷新"
                    @click="refreshCacheNames()" icon-only/>
      <async-button kind="refresh" v-else-if="activeTab === 'keys'" aria-label="刷新" title="刷新"
                    @click="refreshCacheKeys()" icon-only/>
    </section>
  </div>
</template>

<script setup lang="ts" name="CacheList">
import modal from '@/plugins/modal'
import {useTableQuery} from '@/utils/ruoyi'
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


const cacheNames = ref<CacheName[]>([])
const cacheKeys = ref<string[]>([])
const cacheRows = computed(() => cacheKeys.value.map((cacheKey: string) => ({cacheKey})))
const cacheForm = ref<CacheForm>({})
const {loading, failure, loadTable} = useTableQuery()
const {loading: subLoading, failure: keyFailure, loadTable: loadKeys} = useTableQuery()
const nowCacheName = ref<string>("")
const activeTab = ref("names")
let detailRequest = 0

function resetValue() {
  ++detailRequest
  cacheForm.value = {}
}

/** 查询缓存名称列表 */
function getCacheNames() {
  return loadTable({}, listCacheName, response => {
    cacheNames.value = (response.data || []).map((item, index) => ({...item, id: item.cacheName || index}))
  }, () => {
    cacheNames.value = []
  })
}

async function refreshCacheNames() {
  if (loading.value) return
  await getCacheNames()
  if (!failure.value) modal.msgSuccess("刷新缓存列表成功")
}

/** 清理指定名称缓存 */
async function handleClearCacheName(row: SysCache) {
  if (!row.cacheName) return
  const name = nameFormatter(row)
  if (!await modal.confirm(`确认清空「${name}」下的全部缓存？`, '清空').catch(() => false)) return
  await clearCacheName(row.cacheName)
  if (row.cacheName === nowCacheName.value) {
    resetValue()
    await getCacheKeys()
  }
  modal.msgSuccess(`已清空「${name}」缓存`)
}

function selectCacheName(row: SysCache): void {
  if (!row.cacheName) return
  getCacheKeys(row)
  activeTab.value = "keys"
}

/** 查询缓存键名列表 */
function getCacheKeys(row?: SysCache) {
  const cacheName = row?.cacheName ?? nowCacheName.value
  if (!cacheName) return
  if (cacheName !== nowCacheName.value) {
    cacheKeys.value = []
    resetValue()
  }
  nowCacheName.value = cacheName
  return loadKeys({}, () => listCacheKey(cacheName), response => {
    if (cacheName !== nowCacheName.value) return
    cacheKeys.value = response.data ?? []
    if (cacheForm.value.cacheKey && !cacheKeys.value.includes(cacheName + cacheForm.value.cacheKey)) resetValue()
  }, () => {
    cacheKeys.value = []
  })
}

async function refreshCacheKeys() {
  if (subLoading.value || !nowCacheName.value) return
  await getCacheKeys()
  if (!keyFailure.value) modal.msgSuccess("刷新键名列表成功")
}

/** 清理指定键名缓存 */
async function handleClearCacheKey(cacheKey: string) {
  const key = keyFormatter(cacheKey)
  if (!await modal.confirm(`确认删除缓存键「${key}」？`, '删除').catch(() => false)) return
  await clearCacheKey(cacheKey)
  if (key === cacheForm.value.cacheKey) resetValue()
  await getCacheKeys()
  modal.msgSuccess('缓存键已删除')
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
async function handleCacheValue(cacheKey: string) {
  const cacheName = nowCacheName.value
  const request = ++detailRequest
  try {
    const response = await getCacheValue(cacheName, cacheKey)
    if (request !== detailRequest || activeTab.value !== "keys") return
    cacheForm.value = response.data ?? {}
    activeTab.value = "value"
  } catch {
    // 接口层已提示错误，停留在键名列表以便重试。
    if (request === detailRequest) resetValue()
  }
}

/** 清理全部缓存 */
async function handleClearCacheAll() {
  if (!await modal.confirm('清空全部缓存会使所有登录会话失效，包括当前会话。确认清空？', '清空').catch(() => false)) return
  await clearCacheAll()
  resetValue()
  cacheKeys.value = []
  nowCacheName.value = ''
  activeTab.value = 'names'
  modal.msgSuccess('缓存已清空，请重新登录')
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
  box-shadow: var(--glass-shadow);
  border: 1px solid var(--glass-edge);
  border-radius: var(--admin-panel-radius);

  > .el-tabs {
    display: contents;
  }

  :deep(.el-tabs__header) {
    grid-area: 1 / 1;
    margin: 0;
  }

  :deep(.el-tabs__content) {
    grid-area: 2 / 1 / auto / -1;
    min-width: 0;
  }

  :deep(.el-tabs__item) {
    gap: .5rem;

    .el-icon {
      color: var(--mac-teal);
    }
  }

  > .el-button {
    grid-area: 1 / 2;
  }

  .el-form {
    padding: .5rem;
  }

  .clear-actions {
    display: flex;
    justify-content: flex-end;
    padding: .875rem .5rem 0;
    border-top: 1px solid var(--glass-line);
  }

  &:not(:has(> .el-button)) :deep(.el-tabs__header) {
    grid-column-end: -1;
  }
}

@media (max-width: 600px) {
  .cache-panel {
    gap: .5rem;

    :deep(.el-tabs__item) {
      padding-inline: clamp(.3125rem, 1.6vw, .5rem);
      font-size: .8125rem;

      .el-icon {
        display: none;
      }
    }

    > .el-button {
      width: 44px;
      padding: 0;
    }

    .el-form {
      padding-inline: 0;
    }
  }
}
</style>
