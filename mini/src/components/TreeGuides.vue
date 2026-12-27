<template>
  <view class="tree-guides" aria-hidden="true" :class="{open: branch.open, active, dot}">
    <view v-for="(line, depth) in branch.lines" :key="depth" class="tree-segment" :class="line"/>
  </view>
</template>

<script setup lang="ts">
import type {PropType} from 'vue'
import type {TreeRow} from '@shared/tree-branches'

defineOptions({options: {virtualHost: true}})
defineProps({
  /** 当前树节点的层级连线和展开状态。 */
  branch: {type: Object as PropType<Pick<TreeRow<unknown>, 'lines' | 'open'>>, required: true},
  /** 是否突出当前分支。 */
  active: Boolean,
  /** 是否显示节点圆点。 */
  dot: Boolean
})
</script>

<style scoped lang="scss">
@use '../../../shared/platinum';

.tree-guides {
  left: var(--tree-start);
  top: var(--tree-top, 0);
  bottom: var(--tree-bottom, 0);
  @include platinum.tree-guides;
  &.dot {
    --tree-tip: 0px;
    --tree-icon-gap: 2px;
    &::before {
      content: '';
      position: absolute;
      left: calc(100% - 2px);
      top: calc(var(--tree-join, 50%) - 3px);
      width: 5px;
      height: 5px;
      border-radius: 50%;
      background: var(--btn-slate);
    }
    &.open::before, &.active::before { background: var(--tree-active); }
  }
}
</style>
