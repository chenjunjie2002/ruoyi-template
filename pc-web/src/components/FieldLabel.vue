<template>
  <span class="field-caption">
    <el-icon :color="icon.color" aria-hidden="true">
      <img v-if="icon.artwork" :src="icon.artwork" alt=""/>
      <component v-else :is="icon.pc"/>
    </el-icon>
    <span>{{ label }}</span>
  </span>
</template>

<script setup lang="ts">
import type {FieldIcon} from '@shared/field-icons'
import type {ComputedRef} from 'vue'
import {fieldIcon} from '@shared/field-icons'

interface Props {label: string}
const props: Readonly<Props> = defineProps<Props>()
const icon: ComputedRef<FieldIcon> = computed<FieldIcon>((): FieldIcon => fieldIcon(props.label))
</script>

<style scoped lang="scss">
.field-caption {
  display: inline-flex;
  align-items: center;
  gap: .375rem;
  max-width: 100%;
  vertical-align: middle;
  line-height: 1.45;
  overflow-wrap: anywhere;

  .el-icon { flex: none; font-size: 1.125rem; }
  img { width: 1em; height: 1em; }
}
</style>
