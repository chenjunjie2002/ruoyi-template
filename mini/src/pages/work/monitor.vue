<template>
  <!-- #ifdef MP-WEIXIN -->
  <page-meta :page-style="$appearance.pageStyle" :background-color="$appearance.navigationColor">
    <navigation-bar :background-color="$appearance.navigationColor" :front-color="$appearance.dark ? '#ffffff' : '#000000'"/>
  </page-meta>
  <!-- #endif -->
  <mobile-navigation :title="title" back fallback-tab="/pages/work/index">
    <view class="work-panel">
      <view v-if="!authorized || failure === 'forbidden'" class="page-state">{{ forbiddenMessage }}</view>
      <template v-else>
        <view class="work-tools-row">
          <button class="mobile-action" :class="buttonActions.refresh.tone" :disabled="busy || loading" @click="load">
            <uni-icons :type="buttonActions.refresh.mobileIcon" size="18" color="var(--action-tone)"/>
            {{ failure ? '重新加载' : '刷新' }}
          </button>
          <button v-if="type === 'cacheList'" class="mobile-action" :class="buttonActions.clear.tone"
                  :disabled="busy || loading" @click="clear('all')">
            <uni-icons :type="buttonActions.clear.mobileIcon" size="18" color="var(--action-tone)"/>清空全部
          </button>
        </view>
        <template v-if="type === 'cacheList'">
          <view v-if="group" class="work-tools-row">
            <button class="mobile-action" :class="buttonActions.back.tone" :disabled="busy" @click="openGroup('')">
              <uni-icons type="back" size="18" color="var(--action-tone)"/>缓存分组
            </button>
            <text>{{ group }}</text>
          </view>
          <uni-easyinput v-if="group" v-model="keyword" placeholder="筛选缓存键" prefix-icon="search" @input="current = 1"/>
        </template>
        <view v-if="loading" class="page-state" role="status">加载中</view>
        <view v-else-if="failure" class="page-state" role="alert">加载失败</view>
        <template v-else-if="type === 'cacheList'">
          <view v-if="!page.total" class="page-state">暂无数据</view>
          <view v-for="item in page.data" :key="item.id" class="work-card">
            <view class="work-tools-row">
              <button class="key" :disabled="busy" @click="group ? inspect(item.id) : openGroup(item.id)">
                {{ item.label }}
              </button>
              <button class="mobile-action" :class="buttonActions.clear.tone" :disabled="busy"
                      @click="clear(group ? 'key' : 'group', item.id)">
                <uni-icons :type="buttonActions.clear.mobileIcon" size="18" color="var(--action-tone)"/>清理
              </button>
            </view>
            <text v-if="!group">{{ item.description }}</text>
            <view v-if="detailKey === item.id">
              <text v-if="detailLoading">加载中</text>
              <button v-else-if="detailFailed" class="mobile-action" @click="inspect(item.id)">重新加载</button>
              <text v-else selectable class="code">{{ detail }}</text>
            </view>
          </view>
          <uni-pagination v-if="page.total > pageSize" :current="page.pageNum" :page-size="pageSize" :total="page.total"
                          @change="current = $event.current"/>
        </template>
        <template v-else-if="type === 'trace'">
          <text selectable class="code">{{ traceId }}</text>
          <view v-if="!graph.length" class="page-state">暂无数据</view>
          <view v-for="node in graph" :key="node.node.id" class="work-card trace-row" :style="{'--tree-depth': node.lines.length}">
            <tree-guides :branch="node" :active="node.node.id === detailKey" dot/>
            <button class="key" :disabled="!node.node.log" @click="inspect(node.node.id)">
              {{ node.node.log?.title || node.node.log?.serviceName || '缺失节点' }} · {{ node.node.id }}
            </button>
            <view v-if="node.node.log" class="trace-meta">
              <text>{{ node.node.log.requestMethod }} {{ node.node.log.operUrl }}</text>
              <text>耗时 {{ node.node.log.costTime }} ms</text>
              <text v-if="node.node.log.parentOperId">父节点 {{ node.node.log.parentOperId }}</text>
              <text v-if="node.node.log.previousOperId">前序节点 {{ node.node.log.previousOperId }}</text>
            </view>
            <view v-if="node.node.id === detailKey">
              <text v-if="detailLoading">加载中</text>
              <button v-else-if="detailFailed" class="mobile-action" @click="inspect(node.node.id)">重新加载</button>
              <text v-else selectable class="code">{{ detail }}</text>
            </view>
          </view>
        </template>
        <template v-else>
          <uni-segmented-control v-if="tabs.length" :values="tabs" :current="active" style-type="text"
                                 active-color="var(--mac-blue)" @clickItem="active = $event.currentIndex"/>
          <view v-if="!metrics.length" class="page-state">暂无数据</view>
          <view v-for="item in metrics" :key="item.id" class="work-card">
            <field-label :label="item.label"/>
            <text selectable class="code">{{ item.description }}</text>
          </view>
        </template>
      </template>
    </view>
    <page-feedback :show-top="showTop"/>
  </mobile-navigation>
</template>

<script setup lang="ts">
import {computed, ref, type ComputedRef, type Ref} from 'vue'
import {onLoad, onPageScroll, onUnload} from '@dcloudio/uni-app'
import {createCacheApi, type CacheApi} from '@shared/api/monitor/cache'
import {createServerApi, type ServerInfo} from '@shared/api/monitor/server'
import {type R, apiClient} from '@/utils/request'
import {operlog} from '@/api/system/work'
import type {CacheInfo, SysCache, SysOperLog} from '@shared/types'
import {useTableQuery, type TableQuery} from '@shared/hooks/useTableQuery'
import {localPage, type LocalPage} from '@shared/utils/pagination'
import {DEFAULT_PAGINATION} from '@shared/constants/pagination'
import {listedTreeRows, type TreeRow} from '@shared/tree-branches'
import {type QueryFailure} from '@shared/utils/query'
import {buttonActions} from '@shared/button-actions'
import {forbiddenMessage, isNotified} from '@shared/error-code'
import {pageTop, showConfirm} from '@/utils/common'
import modal from '@/plugins/modal'
import auth from '@/plugins/auth'
import FieldLabel from '@/components/FieldLabel.vue'
import TreeGuides from '@/components/TreeGuides.vue'
import MobileNavigation from '@/components/MobileNavigation.vue'
import PageFeedback from '@/components/PageFeedback.vue'

/** 工作台监控页面白名单。 */
const monitors: Record<string, {title: string; permission: string}> = {
  cacheList: {title: '缓存列表', permission: 'monitor:cache:list'},
  cache: {title: '缓存监控', permission: 'monitor:cache:list'},
  server: {title: '服务监控', permission: 'monitor:server:list'},
  trace: {title: '调用拓扑', permission: 'monitor:operlog:query'}
}
/** 监控行使用原始键作为唯一标识。 */
interface Item {
  /** 缓存完整键名或指标键名。 */
  id: string
  /** 供界面展示的短名称。 */
  label: string
  /** 指标值或分组说明。 */
  description: string
}
/** 缺失前序调用只补占位，不允许读取不存在的日志。 */
interface Vertex {
  /** 操作编号。 */
  id: string
  /** 前序操作优先，否则为父级操作。 */
  parentId?: string
  /** 实际日志记录。 */
  log?: SysOperLog
}
const cache: CacheApi = createCacheApi(apiClient())
const {getServer}: ReturnType<typeof createServerApi> = createServerApi(apiClient())
const authorized: Ref<boolean> = ref<boolean>(false)
const type: Ref<string> = ref<string>('')
const title: Ref<string> = ref<string>('系统监控')
const busy: Ref<boolean> = ref<boolean>(false)
const loading: Ref<boolean> = ref<boolean>(false)
const failure: Ref<QueryFailure | undefined> = ref<QueryFailure>()
const query: TableQuery = useTableQuery({loading, failure})
const group: Ref<string> = ref<string>('')
const keyword: Ref<string> = ref<string>('')
const entries: Ref<Item[]> = ref<Item[]>([])
const current: Ref<number> = ref<number>(1)
const pageSize: number = DEFAULT_PAGINATION.pageSize
const page: ComputedRef<LocalPage<Item>> = computed<LocalPage<Item>>((): LocalPage<Item> => localPage(
  entries.value.filter((item: Item): boolean => item.id.toLowerCase().includes(keyword.value.trim().toLowerCase())), current.value, pageSize))
const detailKey: Ref<string> = ref<string>('')
const detail: Ref<string> = ref<string>('')
const detailLoading: Ref<boolean> = ref<boolean>(false)
const detailFailed: Ref<QueryFailure | undefined> = ref<QueryFailure>()
const detailQuery: TableQuery = useTableQuery({loading: detailLoading, failure: detailFailed})
const traceId: Ref<string> = ref<string>('')
const graph: Ref<TreeRow<Vertex>[]> = ref<TreeRow<Vertex>[]>([])
const active: Ref<number> = ref<number>(0)
const server: Ref<ServerInfo | undefined> = ref<ServerInfo>()
const overview: Ref<CacheInfo | undefined> = ref<CacheInfo>()
const tabs: ComputedRef<string[]> = computed<string[]>((): string[] => type.value === 'server'
  ? ['处理器', '内存', 'JVM', '主机', '磁盘'] : ['实例信息', '命令统计'])
const metrics: ComputedRef<Item[]> = computed<Item[]>((): Item[] => {
  const info: ServerInfo | undefined = server.value
  const redis: CacheInfo | undefined = overview.value
  if (redis) {
    if (active.value) return redis.commandStats.map((cmd: CacheInfo['commandStats'][number]): Item => ({
      id: cmd.name, label: cmd.name, description: cmd.value
    }))
    return fields({...redis.info, dbSize: redis.dbSize}, {dbSize: '键总数', redis_version: 'Redis 版本', redis_mode: '运行模式',
      tcp_port: '端口', connected_clients: '连接数', uptime_in_days: '运行天数', used_memory_human: '内存使用',
      used_cpu_user_children: '子进程 CPU 时间', maxmemory_human: '内存上限', aof_enabled: 'AOF 持久化',
      rdb_last_bgsave_status: 'RDB 保存状态', instantaneous_input_kbps: '入站 KB/s', instantaneous_output_kbps: '出站 KB/s'})
  }
  if (!info) return []
  const cpu: Record<string, string> = {cpuNum: '核心数', used: '用户占用 %', sys: '系统占用 %', free: '空闲 %'}
  const memory: Record<string, string> = {total: '总量 GiB', used: '已用 GiB', free: '空闲 GiB', usage: '使用率 %'}
  const jvm: Record<string, string> = {name: '虚拟机', version: 'Java 版本', startTime: '启动时间', runTime: '运行时长',
    home: '安装目录', inputArgs: '启动参数', total: '总量 MiB', used: '已用 MiB', free: '空闲 MiB', usage: '使用率 %'}
  const host: Record<string, string> = {computerName: '主机名', computerIp: '主机 IP', osName: '操作系统', osArch: '系统架构', userDir: '工作目录'}
  const values: Item[][] = [fields(info.cpu, cpu), fields(info.mem, memory), fields(info.jvm, jvm), fields(info.sys, host)]
  return values[active.value] ?? info.sysFiles.map((disk: ServerInfo['sysFiles'][number]): Item => ({
    id: disk.dirName, label: disk.dirName, description: [disk.sysTypeName, disk.typeName, '总量 ' + disk.total,
      '已用 ' + disk.used, '可用 ' + disk.free, '使用率 ' + disk.usage + '%'].join(' · ')
  }))
})

/**
 * 以固定字段顺序显示服务和缓存指标。
 *
 * @param data - 指标快照
 * @param labels - 字段标题
 * @returns 可读的字段列表
 */
function fields(data: object, labels: Record<string, string>): Item[] {
  return Object.entries(labels).map(([id, label]: [string, string]): Item => ({id, label, description: String(Reflect.get(data, id) ?? '—')}))
}

/**
 * 连接前序调用或父调用。补全缺失节点，不依赖接口返回顺序。
 *
 * @param logs - 同一调用链的日志
 * @returns 附带连线的拓扑节点
 */
function topology(logs: SysOperLog[]): TreeRow<Vertex>[] {
  const nodes: Map<string, Vertex> = new Map<string, Vertex>()
  for (const log of logs) {
    if (!log.operId) continue
    const parentId: string | undefined = log.previousOperId || log.parentOperId
    if (parentId && !nodes.has(parentId)) nodes.set(parentId, {id: parentId})
    nodes.set(log.operId, {id: log.operId, parentId, log})
  }
  return listedTreeRows([...nodes.values()], 'id')
}

/**
 * 刷新当前监控视图，切换分组时取消过期详情回写。
 *
 * @returns 当前视图读取任务
 */
async function load(): Promise<void> {
  if (!authorized.value) return
  detailQuery.cancel()
  detailKey.value = ''
  detail.value = ''
  if (type.value === 'trace') return query.load((): Promise<R<SysOperLog[]>> => operlog.getTrace(traceId.value),
    ({data}: R<SysOperLog[]>): void => { graph.value = topology(data) })
  if (type.value === 'server') return query.load(getServer, ({data}: R<ServerInfo>): void => { server.value = data })
  if (type.value === 'cache') return query.load(cache.getCache, ({data}: R<CacheInfo>): void => { overview.value = data })
  const prefix: string = group.value
  entries.value = []
  if (!prefix) return query.load(cache.listCacheName, ({data}: R<SysCache[]>): void => {
    entries.value = data.flatMap((item: SysCache): Item[] => item.cacheName
      ? [{id: item.cacheName, label: item.cacheName, description: item.remark ?? ''}] : [])
  })
  return query.load((): Promise<R<string[]>> => cache.listCacheKey(prefix), ({data}: R<string[]>): void => {
    entries.value = data.filter((key: string): boolean => key.startsWith(prefix))
      .map((key: string): Item => ({id: key, label: key.slice(prefix.length) || key, description: ''}))
  })
}

/**
 * 仅允许进入已读取的缓存分组。
 *
 * @param prefix - 完整前缀，空字符串返回分组列表
 */
function openGroup(prefix: string): void {
  if (busy.value || prefix && (group.value || !entries.value.some((item: Item): boolean => item.id === prefix))) return
  group.value = prefix
  keyword.value = ''
  current.value = 1
  void load()
}

/**
 * 按完整缓存键或操作编号读取详情。
 *
 * @param id - 原始标识
 * @returns 详情读取任务
 */
async function inspect(id: string): Promise<void> {
  const close: boolean = detailKey.value === id && !detailFailed.value
  detailQuery.cancel()
  detailKey.value = close ? '' : id
  detail.value = ''
  if (close) return
  if (type.value === 'trace') return detailQuery.load((): Promise<R<SysOperLog>> => operlog.getOperlog(id),
    ({data}: R<SysOperLog>): void => { detail.value = JSON.stringify(data, null, 2) })
  const prefix: string = group.value
  if (!prefix || !id.startsWith(prefix)) return
  return detailQuery.load((): Promise<R<SysCache>> => cache.getCacheValue(prefix, id),
    ({data}: R<SysCache>): void => { detail.value = data.cacheValue ?? '—' })
}

/**
 * 分别确认单键、分组和整库清理，始终使用原始完整标识。
 *
 * @param scope - 清理范围
 * @param id - 键名或分组名
 * @returns 清理及重新加载任务
 */
async function clear(scope: 'key' | 'group' | 'all', id: string = ''): Promise<void> {
  if (busy.value || loading.value || !authorized.value || type.value !== 'cacheList') return
  if (scope !== 'all' && (!id || !entries.value.some((item: Item): boolean => item.id === id))) return
  if (scope === 'key' && (!group.value || !id.startsWith(group.value)) || scope === 'group' && group.value) return
  busy.value = true
  try {
    const prompt: string = scope === 'all' ? '确认清空全部缓存？所有登录会话和验证码都将失效。'
      : '确认清空' + (scope === 'key' ? '缓存键' : '缓存分组') + '“' + id + '”？'
    if (!(await showConfirm(prompt, '清空')).confirm) return
    if (scope === 'all') await cache.clearCacheAll()
    else if (scope === 'group') await cache.clearCacheName(id)
    else await cache.clearCacheKey(id)
    modal.msgSuccess('清理成功')
    await load()
  } catch (error: unknown) {
    if (!isNotified(error)) modal.msgError('清理失败')
  } finally {
    busy.value = false
  }
}

onLoad((params: {type?: string; id?: string} = {}): void => {
  if (!params.type || !Object.prototype.hasOwnProperty.call(monitors, params.type)) return
  const entry: typeof monitors[string] = monitors[params.type]
  if (params.type === 'trace' && !params.id) return
  type.value = params.type
  traceId.value = params.id ?? ''
  title.value = entry.title
  uni.setNavigationBarTitle({title: title.value})
  authorized.value = auth.hasPermi(entry.permission)
  void load()
})
onUnload((): void => { query.cancel(); detailQuery.cancel() })
const {visible: showTop, scroll}: ReturnType<typeof pageTop> = pageTop()
onPageScroll(scroll)
</script>

<style scoped>
.key {
  flex: 1;
  min-width: 0;
  margin: 0;
  padding: 8px 0;
  text-align: left;
  color: var(--admin-fg);
  background: transparent;
  overflow-wrap: anywhere;
}
.trace-row { position: relative; margin-left: min(25%, calc(12px * var(--tree-depth))); }
.trace-meta { display: flex; flex-direction: column; gap: 4px; color: var(--admin-muted); }
.code { display: block; padding-top: 6px; white-space: pre-wrap; font-family: var(--data-font); user-select: text; }
</style>
