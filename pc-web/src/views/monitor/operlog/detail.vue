<template>
  <el-dialog title="操作日志详细" v-model="dialogVisible" append-to-body destroy-on-close @open="open">
    <div class="detail-wrap">
      <div class="trace-header">
        <field-label class="trace-key" label="Trace ID"/>
        <code>{{ row.traceId }}</code>
        <async-button kind="copy" v-if="row.traceId" title="复制 Trace ID" aria-label="复制 Trace ID" @click="copyText(row.traceId)" icon-only/>
      </div>
      <el-tabs v-model="tab">
        <el-tab-pane label="基本信息" name="overview"/>
        <el-tab-pane label="调用拓扑" name="topology"/>
        <el-tab-pane :label="isJob ? '调度参数' : '请求信息'" name="request"/>
        <el-tab-pane :label="isJob ? '执行结果' : '响应信息'" name="response"/>
        <el-tab-pane v-if="form.errorMsg" label="异常信息" name="error"/>
      </el-tabs>
      <section v-if="tab === 'topology'" class="topology" v-loading="traceLoading">
        <div v-if="!traceFailure" class="trace-tools">
          <span>{{ nodes.length }} 个调用</span>
          <async-button kind="refresh" :loading="traceLoading" @click="refreshTrace">刷新</async-button>
        </div>
        <el-scrollbar class="graph" max-height="41dvh" v-if="nodes.length">
          <svg :viewBox="'0 0 ' + graph.width + ' ' + graph.height"
               :style="{width: graph.width / 16 + 'rem', minWidth: graph.width * .82 / 16 + 'rem'}"
               role="group" aria-label="调用拓扑">
            <defs>
              <marker id="operlog-arrow" refX="9" refY="5" markerWidth="7" markerHeight="7"
                      viewBox="0 0 10 10" orient="auto-start-reverse">
                <path class="arrow" d="M0 0L10 5L0 10L2 5Z"/>
              </marker>
            </defs>
            <path v-for="line in graph.edges" :key="line.id" :d="line.d" class="edge"
                  marker-end="url(#operlog-arrow)"/>
            <g v-for="node in graph.vertices" :key="node.id" :transform="'translate(' + node.x + ' ' + node.y + ')'"
               :class="['node', {selected: node.id === selectedId, missing: !node.log,
                         feign: node.log?.logSource === 'FEIGN', job: node.log?.logSource === 'XXL_JOB',
                         failed: node.log?.status === 1}]"
               :tabindex="node.log ? 0 : undefined" :role="node.log ? 'button' : 'img'"
               :aria-label="nodeLabel(node)" :aria-pressed="node.log && node.id === selectedId"
               @click="choose(node)" @keydown.enter.prevent="choose(node)" @keydown.space.prevent="choose(node)">
              <title>{{ nodeLabel(node) }}</title>
              <rect :width="box.width" :height="box.height" rx="14"/>
              <template v-if="node.log">
                <path v-if="node.log.status === 1" class="error-mark" d="M13 13L21 21M21 13L13 21"/>
                <circle v-else cx="17" cy="17" r="4"/>
                <text x="28" y="21" class="source">{{ source(node.log) }}</text>
                <text :x="box.width - 12" y="21" text-anchor="end" class="duration">{{ duration(node.log) }}</text>
                <text x="13" y="45" class="node-name">{{ compact(node.log.title || node.log.serviceName) }}</text>
                <text x="13" y="65">{{ compact(methodName(node.log)) }}</text>
              </template>
              <template v-else>
                <text x="13" y="32">上游日志缺失</text>
                <text x="13" y="55">{{ node.id }}</text>
              </template>
            </g>
          </svg>
        </el-scrollbar>
        <el-empty v-else-if="!traceLoading" role="status"
                  :description="traceFailure === 'forbidden' ? '无权限访问' : traceFailure ? '加载失败' : '暂无数据'">
          <async-button v-if="traceFailure === 'failed'" kind="retry" :action="refreshTrace"/>
        </el-empty>
        <div v-if="selected" class="node-detail">
          <el-tag class="status-tag" :type="selected.status === 0 ? 'success' : 'danger'">{{ selected.status === 0 ? '正常' : '异常' }}</el-tag>
          <span>{{ selected.serviceName }} · {{ selected.method }}</span>
          <async-button kind="detail" @click="tab = 'overview'">详情</async-button>
        </div>
      </section>
      <section v-else v-loading="loading" class="log-detail">
        <el-empty v-if="!loading && !form.operId" role="status"
                  :description="detailFailure === 'forbidden' ? '无权限访问' : detailFailure ? '加载失败' : '暂无数据'">
          <async-button v-if="detailFailure === 'failed'" kind="retry" :action="loadDetail"/>
        </el-empty>
        <template v-else-if="form.operId">
          <div class="node-detail">
            <el-tag class="status-tag" :type="form.status === 0 ? 'success' : 'danger'">{{ form.status === 0 ? '正常' : '异常' }}</el-tag>
            <strong>{{ form.title }}</strong>
            <span>{{ source(form) }} · {{ form.serviceName }}</span>
            <span>{{ duration(form) }}</span>
            <el-tag v-if="!form.clearable" type="warning">不可清除</el-tag>
          </div>
          <dl v-if="tab === 'overview'" class="overview">
            <div v-for="item in fields" :key="item[0]" :class="{wide: item[2]}">
              <dt><field-label :label="item[0]"/></dt>
              <dd>{{ item[1] ?? '—' }}</dd>
            </div>
            <div v-if="form.changeEventId" class="wide">
              <dt><field-label label="变更操作编号"/></dt>
              <dd>
                <async-button kind="history" v-if="canOpenChanges" @click="openChanges">
                  {{ form.changeEventId }}
                </async-button>
                <template v-else>{{ form.changeEventId }}</template>
              </dd>
            </div>
          </dl>
          <template v-else>
            <div class="payload-tools">
              <el-radio-group v-if="tab !== 'error' && !isJob" v-model="part" :aria-label="tab === 'request' ? '请求信息' : '响应信息'">
                <el-radio-button v-for="[key, label] in options" :key="key" :value="key">{{ label }}</el-radio-button>
              </el-radio-group>
              <async-button kind="copy" :disabled="!content" @click="copyText(content)">复制</async-button>
            </div>
            <el-scrollbar :key="tab + part" max-height="42dvh" class="payload">
              <pre>{{ displayContent || '（无数据）' }}</pre>
            </el-scrollbar>
          </template>
        </template>
      </section>
    </div>
    <template #footer><async-button kind="close" @click="dialogVisible = false"/></template>
  </el-dialog>
</template>

<script setup lang="ts">
import {copyError} from '@shared/error-code'
import type {Router} from 'vue-router'
import type {R} from '@/types'
import type {Ref, ComputedRef, WritableComputedRef} from 'vue'
import type {DictOption} from '@/store/modules/dict'
import modal from '@/plugins/modal'
import {queryFailure} from '@/utils/ruoyi'
import {operLogSources, operLogClearable, operLogOperators} from '@shared/table-filters'
import {formatLogJson} from '@shared/ui-fields'
import {useClipboard} from '@vueuse/core'
import {getOperlog, getTrace} from '@/api/monitor/operlog'
import {changePermissions} from '@/router'
import type {SysOperLog} from '@/types/api/monitor/operlog'
import {checkPermi} from '@/utils/permission'

/** 操作日志详情弹窗接收的参数。 */
interface Props {
  /** 当前是否显示弹窗 */
  visible: boolean,
  /** 选中的操作日志 */
  row: SysOperLog,
  /** 初始页签，overview 为概览，topology 为调用拓扑 */
  initialTab: 'overview' | 'topology'
}
const props: Readonly<Props> = defineProps<Props>()
const emit: (event: 'update:visible', value: boolean) => void = defineEmits<{
  /**
   * 通知父组件同步日志详情弹窗的显示状态。
   *
   * @param e - 弹窗显隐更新事件名
   * @param val - 新的显示状态
   */
  (e: 'update:visible', val: boolean): void
}>()
const dialogVisible: WritableComputedRef<boolean> = computed<boolean>({
  /**
   * 读取父组件传入的弹窗显示状态。
   *
   * @returns 当前是否打开详情弹窗
   */
  get: (): boolean => props.visible,
  /**
   * 将弹窗的显示状态同步给父组件。
   *
   * @param val - 新的显示状态
   */
  set: (val: boolean): void => emit('update:visible', val)
})
const {sys_oper_type}: Record<"sys_oper_type", ComputedRef<DictOption[]>> = useDict('sys_oper_type')
const router: Router = useRouter()
const canOpenChanges: ComputedRef<boolean> = computed<boolean>((): boolean => router.hasRoute('ChangeLog') && checkPermi(changePermissions))
const {copy}: import('@vueuse/core').UseClipboardReturn<false> = useClipboard({legacy: true})
const tab: Ref<string> = ref<string>('overview')
const selectedId: Ref<string> = ref<string>('')
const form: Ref<SysOperLog> = ref<SysOperLog>({})
const nodes: Ref<SysOperLog[]> = ref<SysOperLog[]>([])
const selected: ComputedRef<SysOperLog | undefined> = computed<SysOperLog | undefined>((): SysOperLog | undefined => nodes.value.find((item: SysOperLog): boolean => item.operId === selectedId.value))
const isJob: ComputedRef<boolean> = computed<boolean>((): boolean => (form.value.logSource ?? selected.value?.logSource ?? props.row.logSource) === 'XXL_JOB')
const loading: Ref<boolean> = ref<boolean>(false)
const traceLoading: Ref<boolean> = ref<boolean>(false)
const detailFailure: Ref<'forbidden' | 'failed' | undefined> = ref<'forbidden' | 'failed'>()
const traceFailure: Ref<'forbidden' | 'failed' | undefined> = ref<'forbidden' | 'failed'>()
let detailRequest: number = 0
let traceRequest: number = 0
/** 请求参数、请求头和请求体的字段名与展示标题。 */
const requestParts: readonly [readonly ["operParam", "请求参数"], readonly ["requestHeaders", "请求头"], readonly ["requestBody", "请求体"]] = [['operParam', '请求参数'], ['requestHeaders', '请求头'], ['requestBody', '请求体']] as const
/** 响应头和响应体的字段名与展示标题。 */
const responseParts: readonly [readonly ["responseHeaders", "响应头"], readonly ["jsonResult", "响应体"]] = [['responseHeaders', '响应头'], ['jsonResult', '响应体']] as const
const options: ComputedRef<typeof requestParts | typeof responseParts> = computed<typeof requestParts | typeof responseParts>((): typeof requestParts | typeof responseParts => tab.value === 'request' ? requestParts : responseParts)
const part: Ref<typeof requestParts[number][0] | typeof responseParts[number][0]> = ref<typeof requestParts[number][0] | typeof responseParts[number][0]>('operParam')
const content: ComputedRef<string> = computed<string>((): string => (tab.value === 'error' ? form.value.errorMsg : form.value[part.value]) || '')
const displayContent: ComputedRef<string | null | undefined> = computed<string | null | undefined>((): string | null | undefined => formatLogJson(content.value))
/** 日志详情字段，依次存放标签、显示值和可选的显示标记。 */
type LogField = readonly [string, string | number | undefined | null, boolean?]
const fields: ComputedRef<readonly LogField[]> = computed<readonly LogField[]>((): readonly LogField[] => {
  const item: typeof form.value = form.value
  const operator: string = operLogOperators[String(item.operatorType) as keyof typeof operLogOperators]
  if (isJob.value) {
    return [
      ['日志编号', item.operId], ['触发方式', operator], ['调度平台', item.operName],
      ['执行时间', item.operTime], ['执行结果码', item.businessCode], ['清除类型', operLogClearable[item.clearable ? 1 : 0]],
      ['执行方法', item.method, true]
    ] as const
  }
  return [
    ['日志编号', item.operId], ['操作类型', selectDictLabel(sys_oper_type.value, item.businessType)],
    ['操作类别', operator],
    ['操作人员', item.operName], ['所属部门', item.deptName], ['操作地址', item.operIp],
    ['操作地点', item.operLocation], ['操作时间', item.operTime], ['清除类型', operLogClearable[item.clearable ? 1 : 0]],
    ['HTTP 状态码', item.httpStatus], ['业务码', item.businessCode],
    ['父日志编号', item.parentOperId], ['前序日志编号', item.previousOperId],
    ['操作方法', item.method, true], ['请求地址', [item.requestMethod, item.operUrl].filter(Boolean).join(' '), true]
  ] as const
})

/** 关闭详情弹窗，按关联事件编号跳转到变更日志。 */
function openChanges(): void {
  dialogVisible.value = false
  router.push({name: 'ChangeLog', query: {operationId: form.value.changeEventId}})
}

/**
 * 复制当前日志片段并反馈复制结果。
 *
 * @param text - 待复制的日志文本
 * @returns 剪贴板写入和提示任务
 */
async function copyText(text: string): Promise<void> {
  try {
    await copy(text)
    modal.msgSuccess('已复制')
  } catch {
    modal.msgError(copyError)
  }
}

/** 按传入日志和初始页签初始化详情弹窗。 */
function open(): void {
  selectedId.value = props.row.operId!
  tab.value = props.initialTab
  displayTab()
}

watch(dialogVisible, (visible: boolean): void => {
  if (!visible) {
    ++traceRequest
    traceFailure.value = undefined
    nodes.value = []
    form.value = {}
    selectedId.value = ''
    traceLoading.value = loading.value = false
  }
})
watch(tab, displayTab)
watch(selectedId, (): void => {
  ++detailRequest
  detailFailure.value = undefined
  loading.value = false
  if (selectedId.value !== form.value.operId) form.value = {}
}, {flush: 'sync'})

/** 切换日志页签时按需加载调用链或当前节点的报文明细。 */
function displayTab(): void {
  if (!dialogVisible.value) return
  if (tab.value === 'topology') {
    if (!nodes.value.length && !traceLoading.value && !traceFailure.value) refreshTrace()
    return
  }
  part.value = tab.value === 'response' ? 'jsonResult' : 'operParam'
  if (selectedId.value !== form.value.operId && !loading.value && !detailFailure.value) loadDetail()
}

/**
 * 请求所选节点的完整日志，仅回填最近一次请求的结果。
 *
 * @returns 节点详情加载任务
 */
async function loadDetail(): Promise<void> {
  const id: string = selectedId.value
  const request: number = ++detailRequest
  detailFailure.value = undefined
  loading.value = true
  form.value = {}
  try {
    const {data}: R<SysOperLog> = await getOperlog(id)
    if (request === detailRequest) form.value = data || {}
  } catch (error: unknown) {
    if (request === detailRequest) detailFailure.value = queryFailure(error)
  } finally {
    if (request === detailRequest) loading.value = false
  }
}

/**
 * 按入口日志的链路编号重新加载调用拓扑。
 *
 * @returns 调用链查询及节点更新任务
 */
async function refreshTrace(): Promise<void> {
  const trace: string | undefined = props.row.traceId
  if (!trace) return
  const request: number = ++traceRequest
  traceFailure.value = undefined
  traceLoading.value = true
  try {
    const {data}: R<SysOperLog[]> = await getTrace(trace)
    if (request !== traceRequest) return
    nodes.value = data || []
    if (!selected.value && nodes.value.length) selectedId.value = nodes.value[0].operId!
  } catch (error: unknown) {
    if (request !== traceRequest) return
    traceFailure.value = queryFailure(error)
    nodes.value = []
  } finally {
    if (request === traceRequest) traceLoading.value = false
  }
}

// 位置按前序关系计算，不根据完成时间猜测并发顺序。被独立清理的上游节点保留断点。
/** 操作日志调用拓扑中的节点。 */
interface Vertex {
  /** 操作日志编号 */
  id: string
  /** 节点日志，上游记录缺失时为空 */
  log?: SysOperLog
  /** 直接连接的后续节点 */
  children: Vertex[]
  /** 节点横坐标 */
  x: number
  /** 节点纵坐标 */
  y: number
}
/** 调用拓扑节点尺寸、水平和垂直间距及画布边距。 */
const box: { width: number; height: number; gap: number; rowGap: number; padding: number } = {width: 172, height: 80, gap: 46, rowGap: 22, padding: 17}
/** 调用拓扑布局完成后的绘制数据。 */
type TraceGraph = {
  /** 已定位的节点 */
  vertices: Vertex[],
  /** 连接节点的路径列表 */
  edges: {
    /** 连线唯一标识 */
    id: string,
    /** SVG 路径数据 */
    d: string
  }[],
  /** 拓扑画布宽度 */
  width: number,
  /** 拓扑画布高度 */
  height: number
}
const graph: ComputedRef<TraceGraph> = computed<TraceGraph>((): TraceGraph => {
  const vertices: Map<string, Vertex> = new Map<string, Vertex>()
  // 按日志编号复用或补建拓扑节点，允许先处理缺失的上游节点。
  function ensure(id: string): Vertex {
    if (!vertices.has(id)) vertices.set(id, {id, children: [], x: 0, y: 0})
    return vertices.get(id)!
  }
  const children: Set<string> = new Set<string>()
  for (const entry of nodes.value) {
    if (!entry.operId) continue
    const vertex: Vertex = ensure(entry.operId)
    vertex.log = entry
    const before: string | undefined = entry.previousOperId || entry.parentOperId
    if (before && before !== vertex.id) {
      ensure(before).children.push(vertex)
      children.add(vertex.id)
    }
  }
  // 非递归遍历，长串行调用也无需占用 JS 调用栈。
  const roots: Vertex[] = [...vertices.values()].filter((node: Vertex): boolean => !children.has(node.id))
  const stack: Vertex[] = roots.reverse()
  const order: Vertex[] = []
  let width: number = 0
  let height: number = box.padding
  while (stack.length) {
    const node: Vertex = stack.pop()!
    if (!node.x) node.x = box.padding
    width = Math.max(width, node.x + box.width + box.padding)
    order.push(node)
    if (!node.children.length) {
      node.y = height
      height += box.height + box.rowGap
    }
    for (const child of [...node.children].reverse()) {
      child.x = node.x + box.width + box.gap
      stack.push(child)
    }
  }
  const edges: {id: string, d: string}[] = []
  for (let i: number = order.length - 1; i >= 0; i--) {
    const node: Vertex = order[i]
    if (!node.children.length) continue
    node.y = (node.children[0].y + node.children[node.children.length - 1].y) / 2
    const x: number = node.x + box.width
    const y: number = node.y + box.height / 2
    const mid: number = x + box.gap / 2
    for (const child of node.children) {
      const end: number = child.y + box.height / 2
      edges.push({id: child.id, d: ['M', x, y, 'C', mid, y, mid, end, child.x - 4, end].join(' ')})
    }
  }
  return {vertices: order, edges, width, height: height + box.padding - box.rowGap}
})

/**
 * 解析操作日志的来源名称。
 *
 * @param item - 操作日志
 * @returns 来源名称，未指定时返回占位符
 */
const source: (item: SysOperLog) => string = (item: SysOperLog): string => item.logSource ? operLogSources[item.logSource] : '—'
/**
 * 将节点耗时格式化为毫秒文本。
 *
 * @param item - 操作日志
 * @returns 带毫秒单位的耗时，缺失时返回占位符
 */
const duration: (item: SysOperLog) => string = (item: SysOperLog): string => item.costTime == null ? '—' : item.costTime + ' ms'
/**
 * 截取完整调用路径末尾的方法名。
 *
 * @param item - 操作日志
 * @returns 方法短名，缺少调用路径时返回 undefined
 */
const methodName: (item: SysOperLog) => string | undefined = (item: SysOperLog): string | undefined => item.method?.split('.').pop()
/**
 * 按字符显示宽度截断过长的拓扑节点文本。
 *
 * @param value - 原始节点文本
 * @returns 适合在节点内展示的文本，截断时附加省略号
 */
function compact(value: string = ''): string {
  let result: string = ''
  let units: number = 0
  for (const c of value) {
    units += c.charCodeAt(0) > 255 ? 2 : 1
    if (units > 17) return result + '…'
    result += c
  }
  return result
}
/**
 * 组合调用来源、服务、方法、耗时和状态，标记上游缺失的节点。
 *
 * @param node - 拓扑节点
 * @returns 完整的节点说明文本
 */
function nodeLabel(node: Vertex): string {
  const item: SysOperLog | undefined = node.log
  if (!item) return '上游日志缺失 ' + node.id
  return [source(item), item.serviceName, item.title, item.method, duration(item),
    item.status === 0 ? '正常' : '异常', node.id].join(' ')
}
/**
 * 选中含日志的拓扑节点并切换到该节点的概览页签。
 *
 * @param node - 点击的拓扑节点
 */
function choose(node: Vertex): void {
  if (!node.log) return
  selectedId.value = node.id
  tab.value = 'overview'
}
</script>

<style scoped lang="scss">
.trace-header, .trace-tools, .node-detail, .payload-tools {
  display: flex;
  align-items: center;
  gap: .65rem;
  flex-wrap: wrap;
  color: var(--admin-fg);
  overflow-wrap: anywhere;
}

.trace-header {
  padding-block-end: .4rem;
  code { color: var(--mac-blue); }
}
.trace-key, .trace-tools, .overview dt { color: var(--admin-muted); }
.trace-tools, .payload-tools { justify-content: space-between; margin-block-end: .75rem; }
.node-detail {
  padding-block: .75rem;
  span:first-of-type:not(.el-tag), span:nth-child(2) { flex: 1; min-width: 0; }
}
.log-detail, .topology { min-block-size: 9rem; }
.overview, .payload, .graph {
  border: 1px solid var(--admin-border);
  border-radius: 1rem;
  background: var(--glass-inset);
}
.overview {
  margin: .25rem 0 0;
  padding-inline: 1rem;
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(100%, 21rem), 1fr));
  column-gap: 1.25rem;
  > div {
    display: grid;
    align-items: baseline;
    grid-template-columns: 8em minmax(0, 1fr);
    gap: .5rem;
    padding-block: .72rem;
    overflow-wrap: anywhere;
    border-bottom: 1px solid var(--admin-border);
    &:last-child { border: none; }
  }
  .wide { grid-column: 1 / -1; }
  dd { margin: 0; color: var(--admin-fg); }
}
.payload pre {
  margin: 0;
  padding: 1rem;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
  font-size: .85rem;
  line-height: 1.72;
  color: var(--admin-fg);
}
.graph {
  background-image: radial-gradient(var(--admin-border) .8px, transparent 1px);
  background-size: 1rem 1rem;
  svg { display: block; max-width: 100%; height: auto; margin-inline: auto; }
  .edge { fill: none; stroke: var(--mac-blue); stroke-width: 1.7; }
  .arrow { fill: var(--mac-blue); }
  .node {
    --tone: var(--mac-blue);
    outline: none;
    cursor: pointer;
    rect { fill: var(--glass-dense); stroke: var(--admin-control-edge); stroke-width: 1.4; }
    circle { fill: var(--admin-success); }
    text { fill: var(--admin-muted); font-size: 12px; }
    .source { fill: var(--tone); font-weight: 600; }
    .node-name { fill: var(--admin-fg); font-size: 14px; font-weight: 600; }
    &.feign { --tone: var(--mac-violet); }
    &.job { --tone: var(--mac-teal); }
    &.failed {
      --tone: var(--admin-danger);
      .duration { fill: var(--tone); }
      .error-mark { stroke: var(--tone); stroke-width: 2.4; stroke-linecap: round; }
    }
    &.missing {
      cursor: default;
      rect { stroke-dasharray: 4 3; }
    }
    &.selected rect, &:focus-visible rect, &:not(.missing):hover rect {
      stroke: var(--tone);
      stroke-width: 2;
      fill: color-mix(in srgb, var(--tone) 8%, var(--glass-dense));
    }
    &:focus-visible rect { stroke-width: 4; }
  }
}
</style>
