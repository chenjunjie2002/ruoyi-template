<template>
  <div class="app-container">
    <el-result v-if="failure" icon="warning" :title="failure === 'forbidden' ? '暂无权限' : '加载失败'">
      <template #extra><async-button kind="refresh" :action="getList">重新加载</async-button></template>
    </el-result>
    <el-tabs v-show="!failure" @tab-change="resizeCharts">
      <el-tab-pane label="基本信息">
        <virtual-table table-id="monitor-cache" :data="infoRows" :columns="infoColumns" row-key="name"/>
      </el-tab-pane>

      <el-tab-pane label="命令统计">
        <div ref="commandstats" style="height: clamp(16rem, 48dvh, 26rem)"/>
      </el-tab-pane>

      <el-tab-pane label="内存信息">
        <div ref="usedmemory" style="height: clamp(16rem, 48dvh, 26rem)"/>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup lang="ts" name="Cache">
import type {R} from '@/types'
import type {Ref, ComputedRef} from 'vue'
import modal from '@/plugins/modal'
import {queryFailure} from '@/utils/ruoyi'
import {getCache} from '@/api/monitor/cache'
import type {CacheInfo} from '@/types/api/monitor/cache'
import * as echarts from 'echarts'
import useSettingsStore from '@/store/modules/settings'

const settings: ReturnType<typeof useSettingsStore> = useSettingsStore()
const cache: Ref<CacheInfo | undefined> = ref<CacheInfo>()
/** 缓存运行信息的指标与数值列配置。 */
const infoColumns: ({ key: string; title: string; align: string; weight?: undefined } | { key: string; title: string; align: string; weight: number })[] = [
  {key: 'name', title: '属性', align: 'left'},
  {key: 'value', title: '值', align: 'left', weight: 2}
]
/** 缓存运行信息表的一项指标。 */
type CacheMetric = {
  /** 指标显示名称 */
  name: string,
  /** 格式化后的指标值 */
  value: string | number
}
const infoRows: ComputedRef<CacheMetric[]> = computed<CacheMetric[]>((): CacheMetric[] => {
  if (!cache.value) return []
  const {info, dbSize}: typeof cache.value = cache.value
  return [
    {name: 'Redis版本', value: info.redis_version},
    {name: '运行模式', value: info.redis_mode === 'standalone' ? '单机' : '集群'},
    {name: '端口', value: info.tcp_port},
    {name: '客户端数', value: info.connected_clients},
    {name: '运行时间(天)', value: info.uptime_in_days},
    {name: '使用内存', value: info.used_memory_human},
    {name: '使用CPU', value: parseFloat(info.used_cpu_user_children).toFixed(2)},
    {name: '内存配置', value: info.maxmemory_human},
    {name: 'AOF是否开启', value: info.aof_enabled == '0' ? '否' : '是'},
    {name: 'RDB是否成功', value: info.rdb_last_bgsave_status},
    {name: 'Key数量', value: dbSize},
    {name: '网络入口/出口', value: info.instantaneous_input_kbps + 'kps/' + info.instantaneous_output_kbps + 'kps'}
  ]
})
const commandstats: Ref<HTMLElement | null> = ref<HTMLElement | null>(null)
const usedmemory: Ref<HTMLElement | null> = ref<HTMLElement | null>(null)

/** 读取当前主题的文字和图表颜色，同步命令统计图和内存使用图。 */
function updateChartTheme(): void {
  const style: CSSStyleDeclaration = getComputedStyle(document.documentElement)
  const foreground: string = style.getPropertyValue('--admin-body').trim()
  const palette: string[] = ['--admin-primary', '--btn-cyan', '--btn-green', '--btn-violet', '--btn-yellow', '--btn-red']
      .map((key: string): string => style.getPropertyValue(key).trim())
  const theme: { color: string[]; textStyle: { color: string; fontFamily: string }; tooltip: { backgroundColor: string; borderColor: string; textStyle: { color: string } } } = {
    color: palette,
    textStyle: {color: foreground, fontFamily: style.fontFamily},
    tooltip: {
      backgroundColor: style.getPropertyValue('--admin-popover').trim(),
      borderColor: style.getPropertyValue('--admin-border').trim(),
      textStyle: {color: foreground}
    }
  }
  if (commandstats.value) echarts.getInstanceByDom(commandstats.value)?.setOption({
    ...theme, series: [{label: {color: foreground}}]
  })
  if (usedmemory.value) echarts.getInstanceByDom(usedmemory.value)?.setOption({
    ...theme, series: [{
      axisLabel: {color: foreground},
      title: {color: foreground},
      detail: {color: foreground, fontSize: 22},
      axisLine: {lineStyle: {color: [[1, style.getPropertyValue('--admin-border').trim()]]}},
      progress: {show: true, itemStyle: {color: palette[0]}}
    }]
  })
}

watch((): (string | boolean)[] => [settings.isDark, settings.theme], updateChartTheme, {flush: 'post'})

/** 在视图更新后调整可见缓存图表的尺寸。 */
function resizeCharts(): void {
  nextTick((): void => {
    for (const element of [commandstats.value, usedmemory.value]) {
      if (element?.clientWidth) echarts.getInstanceByDom(element)?.resize()
    }
  })
}

let chartObserver: ResizeObserver | undefined
onMounted((): void => {
  chartObserver = new ResizeObserver(resizeCharts)
  if (commandstats.value) chartObserver.observe(commandstats.value)
  if (usedmemory.value) chartObserver.observe(usedmemory.value)
})
onBeforeUnmount((): void => {
  chartObserver?.disconnect()
  if (commandstats.value) echarts.getInstanceByDom(commandstats.value)?.dispose()
  if (usedmemory.value) echarts.getInstanceByDom(usedmemory.value)?.dispose()
})

const failure: Ref<'forbidden' | 'failed' | undefined> = ref<'forbidden' | 'failed'>()
/**
 * 加载缓存监控数据，填充指标表并绘制命令统计和内存使用图。
 *
 * @returns 指标读取和图表初始化任务
 */
function getList(): Promise<void> {
  failure.value = undefined
  modal.loading("正在加载缓存监控数据，请稍候！")
  return getCache().then((response: R<CacheInfo>): void => {
    cache.value = response.data

    if (!commandstats.value || !usedmemory.value) return
    const chartWidth: number | undefined = commandstats.value.closest(".app-container")?.clientWidth || undefined
    const commandstatsInstance: echarts.ECharts = echarts.init(commandstats.value, undefined, {width: chartWidth})
    commandstatsInstance.setOption({
      animation: !window.matchMedia("(prefers-reduced-motion: reduce)").matches,
      tooltip: {
        trigger: 'item',
        formatter: "{a} <br/>{b} : {c} ({d}%)"
      },
      series: [
        {
          name: "命令",
          type: 'pie',
          roseType: 'radius',
          radius: ["12%", "56%"],
          center: ["50%", "50%"],
          data: response.data.commandStats,
          animationEasing: 'cubicInOut',
          animationDuration: 180
        }
      ]
    })
    const usedmemoryInstance: echarts.ECharts = echarts.init(usedmemory.value, undefined, {width: chartWidth})
    usedmemoryInstance.setOption({
      animation: !window.matchMedia("(prefers-reduced-motion: reduce)").matches,
      animationDuration: 180,
      tooltip: {
        formatter: "{b} <br/>{a} : " + response.data.info.used_memory_human
      },
      series: [
        {
          name: "峰值",
          type: 'gauge',
          min: 0,
          max: 1000,
          detail: {
            formatter: response.data.info.used_memory_human
          },
          data: [
            {
              value: parseFloat(response.data.info.used_memory_human),
              name: "内存消耗"
            }
          ]
        }
      ]
    })
    updateChartTheme()
  }).catch((error: unknown): void => {
    failure.value = queryFailure(error)
  }).finally((): void => {
    modal.closeLoading()
  })
}

getList()
</script>
