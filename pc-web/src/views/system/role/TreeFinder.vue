<template>
  <div class="tree-finder" :class="{'has-result': matches.length}" @keydown.capture="onKey">
    <el-input v-model="query" inputmode="search" :placeholder="placeholder" :aria-label="placeholder"
              prefix-icon="Search" clearable/>
    <template v-if="term">
      <span role="status">{{ matches.length ? (index + 1) + ' / ' + matches.length : '未找到' }}</span>
      <button type="button" aria-label="上一个匹配项" title="上一个（Shift + Enter）"
              :disabled="matches.length < 2" @click="advance(-1)">
        <el-icon>
          <ArrowUp/>
        </el-icon>
      </button>
      <button type="button" aria-label="下一个匹配项" title="下一个（Enter）"
              :disabled="matches.length < 2" @click="advance(1)">
        <el-icon>
          <ArrowDown/>
        </el-icon>
      </button>
    </template>
  </div>
</template>

<script setup lang="ts">
import type {TreeInstance} from 'element-plus'
import type {TreeSelect} from '@/types/api/common'

const props = defineProps<{ tree?: TreeInstance | null, nodes: TreeSelect[], placeholder: string }>()
const query = ref('')
const term = computed(() => query.value.trim().toLowerCase())
const index = ref(0)
const matches = computed(() => {
  const ids: string[] = []

  function visit(nodes: TreeSelect[]) {
    for (const node of nodes) {
      if (node.id && node.label?.toLowerCase().includes(term.value)) ids.push(node.id)
      if (node.children?.length) visit(node.children)
    }
  }

  if (term.value) visit(props.nodes)
  return ids
})
watch(matches, () => {
  index.value = 0
})

function advance(step: number) {
  if (matches.value.length) index.value = (index.value + step + matches.value.length) % matches.value.length
}

function onKey(event: KeyboardEvent) {
  if (!(event.target instanceof HTMLInputElement) || event.isComposing || event.keyCode === 229) return
  if (event.key === 'Escape' && query.value) query.value = ''
  else if (event.key === 'Enter') advance(event.shiftKey ? -1 : 1)
  else if (event.key === 'ArrowUp' || event.key === 'ArrowDown') advance(event.key === 'ArrowUp' ? -1 : 1)
  else return
  event.preventDefault()
  event.stopPropagation()
}

// 只定位当前项，保留完整的父子联动范围，不通过过滤或勾选来突出结果。
watch([matches, index], async () => {
  const tree = props.tree
  if (!tree) return
  const key = matches.value[index.value]
  tree.setCurrentKey(key ?? null)
  if (!key) return
  await nextTick()
  const container = tree.$el as HTMLElement
  // 等待新展开的子树挂载，再按完整的滚动高度定位。
  await new Promise<void>(resolve => requestAnimationFrame(() => resolve()))
  if (key !== matches.value[index.value] || !container.isConnected) return
  const row = container.querySelector<HTMLElement>('.is-current > .el-tree-node__content')
  if (!row) return
  const frame = container.getBoundingClientRect()
  const rect = row.getBoundingClientRect()
  if (rect.top < frame.top || rect.bottom > frame.bottom) {
    container.scrollTop += rect.top - frame.top - (frame.height - rect.height) / 2
  }
  row.scrollIntoView({block: 'nearest', inline: 'nearest'})
}, {flush: 'post'})
</script>

<style scoped lang="scss">
.tree-finder {
  display: flex;
  align-items: center;
  gap: .25rem;
  width: 100%;
  margin-top: .375rem;
  color: var(--admin-muted);

  .el-input {
    flex: 1;
    min-width: 0;
  }

  span {
    font-size: .75rem;
    font-variant-numeric: tabular-nums;
    white-space: nowrap;
  }

  button {
    display: grid;
    place-items: center;
    min-width: var(--admin-control-height);
    min-height: var(--admin-control-height);
    border-radius: .55rem;
    background: var(--glass-inset);
    border: 1px solid var(--glass-line);
    color: var(--btn-blue);
    cursor: pointer;

    &:enabled:hover {
      background: var(--accent-wash);
    }

    &:disabled {
      opacity: .5;
      cursor: default;
    }
  }
}
</style>
