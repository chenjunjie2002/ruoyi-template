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
import {computed, ref, shallowRef, onMounted} from 'vue'
import {regionOptions} from '@/api/common'
import {loadFailure} from '@/utils/common'
import {forbiddenMessage} from '@shared/error-code'
import {type RegionOption, regionIndex, rootRegion} from '@shared/ui-fields'

const props = defineProps({
  modelValue: {type: String, default: ''},
  disabled: Boolean,
  placeholder: {type: String, default: '请选择地区'}
})
const emit = defineEmits(['update:modelValue', 'change'])
const rows = shallowRef<RegionOption[]>([])
const open = ref(false)
const loading = ref(false)
const failure = ref('')
const keyword = ref('')
const parent = ref(rootRegion)
const index = computed(() => regionIndex(rows.value))
const path = computed(() => index.value.path(parent.value))
const options = computed(() => {
  const data = index.value
  if (!keyword.value) return data.branches(parent.value)
  return data.leaves.filter(row => data.matches(row.regionCode, keyword.value))
})

async function load() {
  if (loading.value) return
  open.value = false
  loading.value = true
  try {
    rows.value = (await regionOptions()).data || []
    failure.value = ''
  } catch (error) {
    failure.value = loadFailure(error)
  } finally {
    loading.value = false
  }
}

async function toggle() {
  if (open.value) {
    open.value = false
    return
  }
  if (failure.value) await load()
  if (failure.value) return
  const selected = index.value.leaves.find(item => item.regionCode === props.modelValue)
  browse(selected?.parentCode || rootRegion)
  open.value = true
}

function browse(code: string) {
  parent.value = code
  keyword.value = ''
}
function select(item: RegionOption) {
  if (index.value.children.has(item.regionCode)) browse(item.regionCode)
  else choose(item.regionCode)
}
function choose(code: string) {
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
