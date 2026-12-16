<template>
  <div class="app-container">
    <el-tabs @tab-change="resizeCharts">
      <el-tab-pane label="基本信息">
        <div class="el-table el-table--enable-row-hover el-table--medium">
          <table cellspacing="0" style="width: 100%">
            <tbody>
            <tr>
              <td class="el-table__cell is-leaf">
                <div class="cell">Redis版本</div>
              </td>
              <td class="el-table__cell is-leaf">
                <div class="cell" v-if="cache.info">{{ cache.info.redis_version }}</div>
              </td>
              <td class="el-table__cell is-leaf">
                <div class="cell">运行模式</div>
              </td>
              <td class="el-table__cell is-leaf">
                <div class="cell" v-if="cache.info">{{ cache.info.redis_mode == "standalone" ? "单机" : "集群" }}</div>
              </td>
              <td class="el-table__cell is-leaf">
                <div class="cell">端口</div>
              </td>
              <td class="el-table__cell is-leaf">
                <div class="cell" v-if="cache.info">{{ cache.info.tcp_port }}</div>
              </td>
              <td class="el-table__cell is-leaf">
                <div class="cell">客户端数</div>
              </td>
              <td class="el-table__cell is-leaf">
                <div class="cell" v-if="cache.info">{{ cache.info.connected_clients }}</div>
              </td>
            </tr>
            <tr>
              <td class="el-table__cell is-leaf">
                <div class="cell">运行时间(天)</div>
              </td>
              <td class="el-table__cell is-leaf">
                <div class="cell" v-if="cache.info">{{ cache.info.uptime_in_days }}</div>
              </td>
              <td class="el-table__cell is-leaf">
                <div class="cell">使用内存</div>
              </td>
              <td class="el-table__cell is-leaf">
                <div class="cell" v-if="cache.info">{{ cache.info.used_memory_human }}</div>
              </td>
              <td class="el-table__cell is-leaf">
                <div class="cell">使用CPU</div>
              </td>
              <td class="el-table__cell is-leaf">
                <div class="cell" v-if="cache.info">{{ parseFloat(cache.info.used_cpu_user_children).toFixed(2) }}</div>
              </td>
              <td class="el-table__cell is-leaf">
                <div class="cell">内存配置</div>
              </td>
              <td class="el-table__cell is-leaf">
                <div class="cell" v-if="cache.info">{{ cache.info.maxmemory_human }}</div>
              </td>
            </tr>
            <tr>
              <td class="el-table__cell is-leaf">
                <div class="cell">AOF是否开启</div>
              </td>
              <td class="el-table__cell is-leaf">
                <div class="cell" v-if="cache.info">{{ cache.info.aof_enabled == "0" ? "否" : "是" }}</div>
              </td>
              <td class="el-table__cell is-leaf">
                <div class="cell">RDB是否成功</div>
              </td>
              <td class="el-table__cell is-leaf">
                <div class="cell" v-if="cache.info">{{ cache.info.rdb_last_bgsave_status }}</div>
              </td>
              <td class="el-table__cell is-leaf">
                <div class="cell">Key数量</div>
              </td>
              <td class="el-table__cell is-leaf">
                <div class="cell" v-if="cache.dbSize">{{ cache.dbSize }}</div>
              </td>
              <td class="el-table__cell is-leaf">
                <div class="cell">网络入口/出口</div>
              </td>
              <td class="el-table__cell is-leaf">
                <div class="cell" v-if="cache.info">{{
                    cache.info.instantaneous_input_kbps
                  }}kps/{{ cache.info.instantaneous_output_kbps }}kps
                </div>
              </td>
            </tr>
            </tbody>
          </table>
        </div>
      </el-tab-pane>

      <el-tab-pane label="命令统计">
        <div class="el-table el-table--enable-row-hover el-table--medium">
          <div ref="commandstats" style="height: clamp(16rem, 48dvh, 26rem)"/>
        </div>
      </el-tab-pane>

      <el-tab-pane label="内存信息">
        <div class="el-table el-table--enable-row-hover el-table--medium">
          <div ref="usedmemory" style="height: clamp(16rem, 48dvh, 26rem)"/>
        </div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup lang="ts" name="Cache">
import {getCache} from '@/api/monitor/cache'
import * as echarts from 'echarts'

const cache = ref([])
const commandstats = ref<HTMLElement | null>(null)
const usedmemory = ref<HTMLElement | null>(null)
const {proxy} = getCurrentInstance()

function resizeCharts() {
  nextTick(() => {
    for (const element of [commandstats.value, usedmemory.value]) {
      if (element?.clientWidth) echarts.getInstanceByDom(element)?.resize()
    }
  })
}

let chartObserver: ResizeObserver | undefined
onMounted(() => {
  chartObserver = new ResizeObserver(resizeCharts)
  if (commandstats.value) chartObserver.observe(commandstats.value)
  if (usedmemory.value) chartObserver.observe(usedmemory.value)
})
onBeforeUnmount(() => {
  chartObserver?.disconnect()
  if (commandstats.value) echarts.getInstanceByDom(commandstats.value)?.dispose()
  if (usedmemory.value) echarts.getInstanceByDom(usedmemory.value)?.dispose()
})

function getList(): void {
  proxy.$modal.loading("正在加载缓存监控数据，请稍候！")
  getCache().then(response => {
    cache.value = response.data!

    if (!commandstats.value || !usedmemory.value) return
    const chartWidth = commandstats.value.closest(".app-container")?.clientWidth || undefined
    const commandstatsInstance = echarts.init(commandstats.value, "macarons", {width: chartWidth})
    commandstatsInstance.setOption({
      tooltip: {
        trigger: "item",
        formatter: "{a} <br/>{b} : {c} ({d}%)"
      },
      series: [
        {
          name: "命令",
          type: "pie",
          roseType: "radius",
          radius: [15, 95],
          center: ["50%", "38%"],
          data: response.data!.commandStats,
          animationEasing: "cubicInOut",
          animationDuration: 1000
        }
      ]
    })
    const usedmemoryInstance = echarts.init(usedmemory.value, "macarons", {width: chartWidth})
    usedmemoryInstance.setOption({
      tooltip: {
        formatter: "{b} <br/>{a} : " + cache.value!.info.used_memory_human
      },
      series: [
        {
          name: "峰值",
          type: "gauge",
          min: 0,
          max: 1000,
          detail: {
            formatter: cache.value!.info.used_memory_human
          },
          data: [
            {
              value: parseFloat(cache.value!.info.used_memory_human),
              name: "内存消耗"
            }
          ]
        }
      ]
    })
  }).finally(() => {
    proxy.$modal.closeLoading()
  })
}

getList()
</script>
