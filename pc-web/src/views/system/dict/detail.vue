<template>
  <el-dialog :model-value="visible" :title="row.dictName" append-to-body
             @update:model-value="$emit('update:visible', $event)">
    <!-- 自定义标题 -->
    <template #header>
      <div class="detail-heading">
        <el-icon class="detail-symbol">
          <List/>
        </el-icon>
        <span class="detail-heading-name">{{ row.dictName }}</span>
        <span class="detail-heading-type">{{ row.dictType }}</span>
      </div>
    </template>

    <div class="dict-detail">
      <!-- 加载中 -->
      <div v-if="loading" class="detail-loading">
        <el-icon class="is-loading">
          <Loading/>
        </el-icon>
        <span>加载中...</span>
      </div>

      <div v-else-if="failure" class="detail-failure" role="status">
        <span>{{ failure === 'forbidden' ? '无权限访问' : '加载失败' }}</span>
        <async-button v-if="failure === 'failed'" kind="retry" :action="loadData"/>
      </div>

      <!-- 空数据 -->
      <div v-else-if="!dataList.length" class="detail-empty">
        <el-icon style="font-size:36px;">
          <Document/>
        </el-icon>
        <div>暂无字典数据</div>
      </div>

      <el-tabs v-else v-model="activeTab">
        <el-tab-pane name="summary" label="共计条目">
          <template #label><el-icon><DataAnalysis/></el-icon>共计条目</template>
          <el-row :gutter="12" class="stat-row">
            <el-col :span="disabledCount > 0 ? 8 : 12">
              <div class="stat-card">
                <div class="stat-num">{{ dataList.length }}</div>
                <div class="stat-label">共计条目</div>
              </div>
            </el-col>
            <el-col :span="disabledCount > 0 ? 8 : 12">
              <div class="stat-card">
                <div class="stat-num success">{{ normalCount }}</div>
                <div class="stat-label">正常</div>
              </div>
            </el-col>
            <el-col v-if="disabledCount > 0" :span="8">
              <div class="stat-card">
                <div class="stat-num danger">{{ disabledCount }}</div>
                <div class="stat-label">停用</div>
              </div>
            </el-col>
          </el-row>

        </el-tab-pane>
        <el-tab-pane name="data" label="字典数据">
          <template #label><el-icon><List/></el-icon>字典数据</template>
          <div v-for="item in dataList" :key="item.dictCode" class="dict-item">
            <div class="dict-cell">
              <div class="dict-cell-key"><field-label label="标签"/></div>
              <div class="dict-cell-val">
                <el-tag v-if="(item.listClass && item.listClass !== defaultListClass) || statusTone(item.dictLabel)" :class="statusTone(item.dictLabel)"
                        :type="item.listClass === defaultListClass ? undefined : item.listClass || undefined" size="small">{{
                    item.dictLabel
                  }}
                </el-tag>
                <span v-else>{{ item.dictLabel }}</span>
              </div>
            </div>
            <div class="dict-cell">
              <div class="dict-cell-key"><field-label label="键值"/></div>
              <div class="dict-cell-val">{{ item.dictValue }}</div>
            </div>
            <div class="dict-cell">
              <div class="dict-cell-key"><field-label label="状态"/></div>
              <div class="dict-cell-val">
                <el-tag class="status-tag" :type="item.status === '0' ? 'success' : 'danger'" size="small">
                  {{ item.status === '0' ? '正常' : '停用' }}
                </el-tag>
              </div>
            </div>
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>
    <template #footer><async-button kind="close" @click="emit('update:visible', false)"/></template>
  </el-dialog>
</template>

<script setup lang="ts">
import {defaultListClass} from '@shared/table-filters'
import type {SysDictType, PageRes} from '@/types'
import type {PropType, Ref, ComputedRef} from 'vue'
import {statusTone} from '@shared/button-actions'
import {listData} from '@/api/system/dict/data'
import type {SysDictData} from '@/types/api/system/dict'
import {useTableQuery} from '@/utils/ruoyi'

const props: Readonly<{visible: boolean, row: SysDictType}> = defineProps({
  visible: {type: Boolean, default: false},
  row: {
    type: Object as PropType<SysDictType>,
    /**
     * 在缺少字典行输入时创建独立的空对象。
     *
     * @returns 空字典类型记录
     */
    default: (): SysDictType => ({})
  }
})

const emit: (event: 'update:visible', value: boolean) => void = defineEmits(['update:visible'])

const activeTab: Ref<string> = ref<string>("data")
const {loading, failure, loadTable, cancelQuery}: ReturnType<typeof useTableQuery> = useTableQuery()
/** 拼接字典预览数据时每次读取的最大条数。 */
const previewPageSize: number = 100
const dataList: Ref<SysDictData[]> = ref<SysDictData[]>([])

const normalCount: ComputedRef<number> = computed<number>((): number => dataList.value.filter((r: SysDictData): boolean => r.status === '0').length)
const disabledCount: ComputedRef<number> = computed<number>((): number => dataList.value.filter((r: SysDictData): boolean => r.status !== '0').length)

watch((): boolean => props.visible, (val: boolean): void => {
  if (val) {
    activeTab.value = "data"
    loadData()
  } else {
    cancelQuery()
    dataList.value = []
  }
})

/**
 * 按页读完当前类型的字典项后统一更新预览与统计。
 *
 * @returns 完整预览的加载任务，未指定类型时返回 undefined
 */
function loadData(): Promise<void> | undefined {
  const dictType: string | undefined = props.row.dictType
  if (!dictType) return
  // 统计和预览使用同一批完整数据，中途失败不展示部分统计。
  return loadTable<SysDictData[]>({dictType}, async (): Promise<SysDictData[]> => {
    // 按预览页大小读取指定页的字典项。
    const read: (pageNum: number) => Promise<PageRes<SysDictData>> = (pageNum: number): Promise<PageRes<SysDictData>> => listData({dictType, pageSize: previewPageSize, pageNum})
    const {data, pages}: PageRes<SysDictData> = await read(1)
    for (let page: number = 2; page <= pages; page++) {
      if (!props.visible || props.row.dictType !== dictType) return []
      data.push(...(await read(page)).data)
    }
    return data
  }, (rows: SysDictData[]): void => { dataList.value = rows }, (): void => { dataList.value = [] })
}
</script>

<style scoped>
.detail-heading {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: .375rem .5rem;
  overflow-wrap: anywhere;
}

.detail-symbol {
  color: var(--mac-violet);
  font-size: var(--admin-font-lg);
}

.detail-heading-name {
  font-size: 16px;
  font-weight: 600;
  color: var(--dict-detail-title-color, #2c3e50);
}

.detail-heading-type {
  padding: .125rem .5rem;
  border-radius: var(--admin-radius);
  background: var(--dict-detail-card-bg);
  font-size: var(--admin-font-sm);
  color: var(--dict-detail-subtext-color);
}

.dict-detail :deep(.el-tabs__item .el-icon) {
  margin-inline-end: .375rem;
}

.detail-loading,
.detail-failure {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 120px;
  color: var(--dict-detail-subtext-color, #aaa);
  font-size: 13px;
  gap: 8px;
}

.detail-empty {
  text-align: center;
  color: var(--dict-detail-subtext-color, #bbb);
  padding: 60px 0;
  font-size: 13px;
}

.detail-empty .el-icon {
  display: block;
  margin: 0 auto 8px;
}

.stat-row {
  margin-bottom: .25rem;
}

.stat-card {
  background: var(--glass-sheen), var(--dict-detail-card-bg);
  border: 1px solid var(--dict-detail-border-color);
  border-radius: .875rem;
  box-shadow: var(--admin-shadow-lighter);
  padding: 1rem .25rem;
  text-align: center;
}

.stat-num {
  font-size: 1.5rem;
  font-weight: 600;
  color: var(--mac-blue);
}

.stat-num.success {
  color: var(--mac-teal);
}

.stat-num.danger {
  color: var(--admin-danger);
}

.stat-label {
  font-size: var(--admin-font-sm);
  color: var(--dict-detail-subtext-color, #95a5a6);
  margin-top: 4px;
}

.dict-item {
  display: grid;
  grid-template-columns: minmax(0, 1.35fr) minmax(0, 1fr) minmax(0, 1fr);
  padding: .75rem 0;
  border-radius: .875rem;
  border: 1px solid var(--dict-detail-border-color);
  background: var(--glass-sheen), var(--dict-detail-card-bg);
}

.dict-item + .dict-item {
  margin-top: .5rem;
}

.dict-cell {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: .375rem;
  padding: 0 clamp(.5rem, 2.5vw, 1rem);
}

.dict-cell + .dict-cell {
  border-inline-start: 1px solid var(--dict-detail-cell-divider);
}

.dict-cell-key {
  color: var(--dict-detail-subtext-color);
  font-size: var(--admin-font-sm);
}

.dict-cell-val {
  max-width: 100%;
  font-size: var(--admin-font-md);
  color: var(--dict-detail-title-color);
  overflow-wrap: anywhere;
}

.dict-cell-val :deep(.el-tag) {
  max-width: 100%;
  height: auto;
  min-height: 1.375rem;
  padding-block: .125rem;
  line-height: 1.3;
  white-space: normal;
}
</style>
