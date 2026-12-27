<template>
  <div class="tree-finder" :class="{'has-result': matches.length}" @keydown.capture="onKey">
    <el-input v-model="query" inputmode="search" :placeholder="placeholder" :aria-label="placeholder"
              prefix-icon="Search" clearable/>
    <template v-if="term">
      <span role="status">{{ matches.length ? (index + 1) + ' / ' + matches.length : '未找到' }}</span>
      <button type="button" aria-label="上一个匹配项" title="上一个（Shift + Enter）"
              :disabled="matches.length < 2" @click="advance(-1)"><el-icon><ArrowUp/></el-icon></button>
      <button type="button" aria-label="下一个匹配项" title="下一个（Enter）"
              :disabled="matches.length < 2" @click="advance(1)"><el-icon><ArrowDown/></el-icon></button>
    </template>
  </div>
</template>

<script setup lang="ts">
import type {Ref, ComputedRef} from 'vue'
import type {TreeInstance} from 'element-plus'
import type {TreeSelect} from '@/types/api/common'

/** 授权树查找器接收的节点和定位参数。 */
interface Props {
  /** 待定位的树组件实例 */
  tree?: TreeInstance | null,
  /** 用于遍历搜索的完整节点树 */
  nodes: TreeSelect[],
  /** 查找框的占位提示 */
  placeholder: string
}
const props: Readonly<Props> = defineProps<Props>()
const query: Ref<string> = ref<string>('')
const term: ComputedRef<string> = computed<string>((): string => query.value.trim().toLowerCase())
const index: Ref<number> = ref<number>(0)
const matches: ComputedRef<string[]> = computed<string[]>((): string[] => {
  const ids: string[] = []
  // 深度优先遍历完整权限树并收集名称命中的节点编号。
  function visit(nodes: TreeSelect[]): void {
    for (const node of nodes) {
      if (node.id && node.label?.toLowerCase().includes(term.value)) ids.push(node.id)
      if (node.children?.length) visit(node.children)
    }
  }
  if (term.value) visit(props.nodes)
  return ids
})
watch(matches, (): void => { index.value = 0 })

/**
 * 在命中节点之间循环移动定位位置。
 *
 * @param step - 移动步数，正数向后，负数向前
 */
function advance(step: number): void {
  if (matches.value.length) index.value = (index.value + step + matches.value.length) % matches.value.length
}
/**
 * 处理回车、方向键和 Esc，输入法组字时不移动查找位置。
 *
 * @param event - 查找输入框键盘事件
 */
function onKey(event: KeyboardEvent): void {
  if (!(event.target instanceof HTMLInputElement) || event.isComposing || event.keyCode === 229) return
  if (event.key === 'Escape' && query.value) query.value = ''
  else if (event.key === 'Enter') advance(event.shiftKey ? -1 : 1)
  else if (event.key === 'ArrowUp' || event.key === 'ArrowDown') advance(event.key === 'ArrowUp' ? -1 : 1)
  else return
  event.preventDefault()
  event.stopPropagation()
}

// 只定位当前项，保留完整的父子联动范围，不通过过滤或勾选来突出结果。
watch([matches, index], async (): Promise<void> => {
  const tree: TreeInstance | null | undefined = props.tree
  if (!tree) return
  const key: string = matches.value[index.value]
  tree.setCurrentKey(key ?? null)
  if (!key) return
  await nextTick()
  const container: HTMLElement = tree.$el as HTMLElement
  // 等待新展开的子树挂载，再按完整的滚动高度定位。
  await new Promise<void>((resolve: (value: void | PromiseLike<void>) => void): number => requestAnimationFrame((): void => resolve()))
  if (key !== matches.value[index.value] || !container.isConnected) return
  const row: HTMLElement | null = container.querySelector<HTMLElement>('.is-current > .el-tree-node__content')
  if (!row) return
  const frame: DOMRect = container.getBoundingClientRect()
  const rect: DOMRect = row.getBoundingClientRect()
  if (rect.top < frame.top || rect.bottom > frame.bottom) {
    container.scrollTop += rect.top - frame.top - (frame.height - rect.height) / 2
  }
  row.scrollIntoView({block: 'nearest', inline: 'nearest'})
}, {flush: 'post'})
</script>

<style scoped lang="scss">
@use '../../../../../shared/platinum';

.tree-finder {
  display: flex;
  align-items: center;
  gap: .25rem;
  width: 100%;
  margin-top: .375rem;
  color: var(--admin-muted);
  .el-input { flex: 1; min-width: 0; }
  span { font-size: .75rem; font-variant-numeric: tabular-nums; white-space: nowrap; }
  button {
    display: grid;
    place-items: center;
    min-width: var(--admin-control-height);
    min-height: var(--admin-control-height);
    border-radius: .55rem;
    background: transparent;
    border: 0;
    color: var(--btn-blue);
    cursor: pointer;
    &:enabled:hover { @include platinum.liquid-hover; }
    &:disabled { opacity: .5; cursor: default; }
  }
}
</style>
