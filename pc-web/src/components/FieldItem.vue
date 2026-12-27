<template>
  <el-form-item class="field-item" :label="label">
    <template #label>
      <field-label :label="label"/>
      <el-tooltip v-if="hint" :content="hint" :trigger="['hover', 'focus']" placement="top">
        <el-icon class="field-help" tabindex="0" :aria-label="label + '说明'"><QuestionFilled/></el-icon>
      </el-tooltip>
    </template>
    <slot/>
  </el-form-item>
</template>

<script setup lang="ts">
defineProps<{
  /** 表单字段名称。 */
  label: string,
  /** 输入项的补充说明。 */
  hint?: string
}>()
</script>
