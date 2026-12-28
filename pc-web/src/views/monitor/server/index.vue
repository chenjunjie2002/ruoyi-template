<template>
  <div class="app-container">
    <el-result v-if="failure" icon="warning" :title="failure === 'forbidden' ? '暂无权限' : '加载失败'">
      <template #extra><async-button kind="refresh" :action="getList">重新加载</async-button></template>
    </el-result>
    <el-tabs v-show="!failure">
      <el-tab-pane label="CPU">
        <virtual-table table-id="monitor-server-cpuRows" :data="cpuRows" row-key="name" :columns="propertyColumns"/>
      </el-tab-pane>
      <el-tab-pane label="内存">
        <virtual-table table-id="monitor-server-memoryRows" :data="memoryRows" row-key="name" :columns="memoryColumns">
          <template #mem="{ row }">
            <span :class="{'text-danger': row.memWarning}">{{ row.mem }}</span>
          </template>
          <template #jvm="{ row }">
            <span :class="{'text-danger': row.jvmWarning}">{{ row.jvm }}</span>
          </template>
        </virtual-table>
      </el-tab-pane>
      <el-tab-pane label="服务器信息">
        <virtual-table table-id="monitor-server-serverRows" :data="serverRows" row-key="name" :columns="propertyColumns"/>
      </el-tab-pane>
      <el-tab-pane label="Java虚拟机信息">
        <virtual-table table-id="monitor-server-javaRows" :data="javaRows" row-key="name" :columns="propertyColumns"/>
      </el-tab-pane>
      <el-tab-pane label="磁盘状态">
        <virtual-table table-id="monitor-server-server-sysFiles" :data="server.sysFiles || []" row-key="dirName" :columns="diskColumns">
          <template #usage="{ row }">
            <span :class="{'text-danger': row.usage > 80}">{{ row.usage }}%</span>
          </template>
        </virtual-table>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup lang="ts">
import type {R} from '@/types'
import type {Ref, ComputedRef} from 'vue'
import modal from '@/plugins/modal'
import {queryFailure} from '@/utils/ruoyi'
import {getServer, type ServerInfo} from '@/api/monitor/server'

const server: Ref<Partial<ServerInfo>> = ref<Partial<ServerInfo>>({})
/** 服务与运行环境参数表的列定义。 */
const propertyColumns: ({ key: string; title: string; align: string; weight?: undefined } | { key: string; title: string; weight: number; align: string })[] = [
  {key: 'name', title: '属性', align: 'left'},
  {key: 'value', title: '值', weight: 3, align: 'left'}
]
/** 服务器和 JVM 内存指标的对照列。 */
const memoryColumns: ({ key: string; title: string; align: string } | { key: string; title: string; align?: undefined })[] = [
  {key: 'name', title: '属性', align: 'left'},
  {key: 'mem', title: '内存'},
  {key: 'jvm', title: 'JVM'}
]
/** 磁盘分区容量和使用率的显示列。 */
const diskColumns: ({ key: string; title: string; align: string; weight: number } | { key: string; title: string; align?: undefined; weight?: undefined })[] = [
  {key: 'dirName', title: '盘符路径', align: 'left', weight: 1.4},
  {key: 'sysTypeName', title: '文件系统'},
  {key: 'typeName', title: '盘符类型'},
  {key: 'total', title: '总大小'},
  {key: 'free', title: '可用大小'},
  {key: 'used', title: '已用大小'},
  {key: 'usage', title: '已用百分比'}
]
/** 服务器监控的单项指标。 */
type Metric = {
  /** 指标显示名称 */
  name: string,
  /** 指标值，未采集时可为空 */
  value?: string | number
}
const cpuRows: ComputedRef<Metric[]> = computed<Metric[]>((): Metric[] => {
  const {cpu}: typeof server.value = server.value
  if (!cpu) return []
  return [
    {name: '核心数', value: cpu.cpuNum},
    {name: '用户使用率', value: cpu.used + '%'},
    {name: '系统使用率', value: cpu.sys + '%'},
    {name: '当前空闲率', value: cpu.free + '%'}
  ]
})
/** 同一指标下的主机和 JVM 内存数据。 */
type MemoryRow = {
  /** 内存指标名称 */
  name: string,
  /** 主机内存显示值 */
  mem?: string,
  /** JVM 内存显示值 */
  jvm?: string,
  /** 主机内存是否触发告警 */
  memWarning?: boolean,
  /** JVM 内存是否触发告警 */
  jvmWarning?: boolean
}
const memoryRows: ComputedRef<MemoryRow[]> = computed<MemoryRow[]>((): MemoryRow[] => {
  const {mem, jvm}: typeof server.value = server.value
  if (!mem && !jvm) return []
  return [
    {name: '总内存', mem: mem && mem.total + 'G', jvm: jvm && jvm.total + 'M'},
    {name: '已用内存', mem: mem && mem.used + 'G', jvm: jvm && jvm.used + 'M'},
    {name: '剩余内存', mem: mem && mem.free + 'G', jvm: jvm && jvm.free + 'M'},
    {
      name: '使用率', mem: mem && mem.usage + '%', jvm: jvm && jvm.usage + '%',
      memWarning: (mem?.usage ?? 0) > 80, jvmWarning: (jvm?.usage ?? 0) > 80
    }
  ]
})
const serverRows: ComputedRef<Metric[]> = computed<Metric[]>((): Metric[] => {
  const {sys}: typeof server.value = server.value
  if (!sys) return []
  return [
    {name: '服务器名称', value: sys.computerName},
    {name: '操作系统', value: sys.osName},
    {name: '服务器IP', value: sys.computerIp},
    {name: '系统架构', value: sys.osArch}
  ]
})
const javaRows: ComputedRef<Metric[]> = computed<Metric[]>((): Metric[] => {
  const {jvm, sys}: typeof server.value = server.value
  if (!jvm && !sys) return []
  return [
    {name: 'Java名称', value: jvm?.name},
    {name: 'Java版本', value: jvm?.version},
    {name: '启动时间', value: jvm?.startTime},
    {name: '运行时长', value: jvm?.runTime},
    {name: '安装路径', value: jvm?.home},
    {name: '项目路径', value: sys?.userDir},
    {name: '运行参数', value: jvm?.inputArgs}
  ]
})


const failure: Ref<'forbidden' | 'failed' | undefined> = ref<'forbidden' | 'failed'>()
/**
 * 请求服务监控快照并记录加载失败状态，供页面重试。
 *
 * @returns 监控数据读取及加载提示关闭任务
 */
function getList(): Promise<void> {
  failure.value = undefined
  modal.loading("正在加载服务监控数据，请稍候！")
  return getServer().then((response: R<ServerInfo>): void => {
    server.value = response.data
  }).catch((error: unknown): void => {
    failure.value = queryFailure(error)
  }).finally((): void => {
    modal.closeLoading()
  })
}

getList()
</script>
