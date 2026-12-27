<template>
  <view class="region-picker">
    <view class="region-line" :class="{'is-focused': open, 'is-disabled': disabled || loading}">
      <button class="chosen" :disabled="disabled || loading" :aria-expanded="open" @click="toggle">
        <text v-if="loading">加载中</text>
        <text v-else-if="failure === 'forbidden'">{{ forbiddenMessage }}</text>
        <text v-else-if="failure">重新加载</text>
        <text v-else :class="{hint: !modelValue}">{{ index.label(modelValue) || modelValue || placeholder }}</text>
        <uni-icons :type="open ? 'up' : 'down'" size="16" color="var(--admin-muted)"/>
      </button>
      <button v-if="modelValue && !disabled" class="clear-region" aria-label="清空地区" @click="choose('')">
        <uni-icons type="clear" color="var(--admin-muted)" size="20"/>
      </button>
    </view>
    <view v-if="open && !disabled" class="region-options">
      <uni-easyinput v-model="keyword" placeholder="名称、代码、简称或邮编" prefix-icon="search"/>
      <view v-if="!keyword" class="region-path">
        <button :class="{selected: !path.length}" @click="browse(rootRegion)">省级</button>
        <button v-for="part in path" :key="part.regionCode" :class="{selected: parent === part.regionCode}"
                @click="browse(part.regionCode)">{{ part.regionName }}</button>
      </view>
      <scroll-view v-if="options.length" :key="parent + keyword" class="region-list" :class="{long: options.length > 4}" scroll-y>
        <button v-for="item in options" :key="item.regionCode" :class="{selected: modelValue === item.regionCode}"
                @click="select(item)">
          <text>{{ keyword ? index.label(item.regionCode) : item.regionName }}</text>
          <text class="hint">{{ item.regionCode }}</text>
        </button>
      </scroll-view>
      <view v-else class="page-state">暂无数据</view>
    </view>
  </view>
</template>

<script setup lang="ts">
import {computed, ref, shallowRef, onMounted, type Ref, type ComputedRef, type ShallowRef} from 'vue'
import {regionOptions} from '@/api/common'
import {loadFailure} from '@/utils/common'
import {forbiddenMessage} from '@shared/error-code'
import {type RegionOption, regionIndex, rootRegion} from '@shared/ui-fields'

const props: {
  /** 绑定的区划代码。 */
  readonly modelValue: string;
  /** 是否禁用选择。 */
  readonly disabled: boolean;
  /** 未选地区时的提示。 */
  readonly placeholder: string
} = defineProps({
  modelValue: {type: String, default: ''},
  disabled: Boolean,
  placeholder: {type: String, default: '请选择地区'}
})
const emit: {
  /** 同步绑定值。 */
  (event: 'update:modelValue', value: string): void
  /** 通知选中的地区，清空时返回 null。 */
  (event: 'change', option: RegionOption | null): void
} = defineEmits(['update:modelValue', 'change'])
const rows: ShallowRef<RegionOption[]> = shallowRef<RegionOption[]>([])
const open: Ref<boolean> = ref<boolean>(false)
const loading: Ref<boolean> = ref<boolean>(false)
const failure: Ref<string> = ref<string>('')
const keyword: Ref<string> = ref<string>('')
const parent: Ref<string> = ref<string>(rootRegion)
const index: ComputedRef<ReturnType<typeof regionIndex>> = computed<ReturnType<typeof regionIndex>>((): ReturnType<typeof regionIndex> => regionIndex(rows.value))
const path: ComputedRef<RegionOption[]> = computed<RegionOption[]>((): RegionOption[] => index.value.path(parent.value))
const options: ComputedRef<RegionOption[]> = computed<RegionOption[]>((): RegionOption[] => {
  const data: typeof index.value = index.value
  if (!keyword.value) return data.branches(parent.value)
  return data.leaves.filter((row: RegionOption): boolean => data.matches(row.regionCode, keyword.value))
})

/**
 * 加载地区选项并记录失败状态以便重试。
 *
 * @returns 地区数据拉取任务
 */
async function load(): Promise<void> {
  if (loading.value) return
  open.value = false
  loading.value = true
  try {
    rows.value = (await regionOptions()).data || []
    failure.value = ''
  } catch (error: unknown) {
    failure.value = loadFailure(error)
  } finally {
    loading.value = false
  }
}

/**
 * 切换选择面板，打开前按需重试并定位已选地区。
 *
 * @returns 加载和定位地区选项的任务
 */
async function toggle(): Promise<void> {
  if (open.value) {
    open.value = false
    return
  }
  if (failure.value) await load()
  if (failure.value) return
  const selected: RegionOption | undefined = index.value.leaves.find((item: RegionOption): boolean => item.regionCode === props.modelValue)
  browse(selected?.parentCode || rootRegion)
  open.value = true
}

/**
 * 切换当前浏览的上级地区并清除搜索词。
 *
 * @param code - 作为当前层级根节点的地区代码
 */
function browse(code: string): void {
  parent.value = code
  keyword.value = ''
}
/**
 * 有下级时进入地区分支，到达叶节点时提交选择。
 *
 * @param item - 用户点选的地区
 */
function select(item: RegionOption): void {
  if (index.value.children.has(item.regionCode)) browse(item.regionCode)
  else choose(item.regionCode)
}
/**
 * 同步地区代码和对应记录并关闭面板。
 *
 * @param code - 选中的地区代码
 */
function choose(code: string): void {
  emit('update:modelValue', code)
  emit('change', index.value.byCode.get(code) ?? null)
  open.value = false
}

onMounted(load)
defineExpose({refresh: load})
</script>

<style scoped lang="scss">
@use '../../../shared/platinum';

.region-picker { width: 100%; min-width: 0; }
.region-line, .region-path, .chosen, .region-list button {
  display: flex;
  align-items: center;
  gap: 8px;
}
.region-picker button {
  margin: 0;
  padding: 8px 10px;
  min-height: 44px;
  line-height: 1.5;
  font-size: 14px;
  color: var(--admin-fg);
  background-color: transparent;
  box-shadow: none;
  text-align: left;
  overflow-wrap: anywhere;
}
.region-picker button::after { border: none; }
.region-line { border: 1px solid transparent; border-radius: 12px; }
.clear-region { min-width: 44px; }
.region-options {
  padding: 10px;
  margin-top: 8px;
  border: 1px solid var(--admin-border);
  border-radius: 12px;
  background-color: var(--glass-dense);
  @include platinum.dew-panel;
}
.chosen { flex: 1; min-width: 0; justify-content: space-between; }
.region-path { flex-wrap: wrap; padding: 8px 0; }
.region-list.long { height: min(36vh, 22rem); }
.region-list button { width: 100%; justify-content: space-between; border-top: 1px solid var(--glass-line); }
.hint { color: var(--admin-muted); }
</style>
