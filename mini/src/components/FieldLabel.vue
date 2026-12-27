<template>
  <view class="field-caption" :class="{'form-caption': form}">
    <image v-if="icon.artwork" class="field-icon" :src="icon.artwork" mode="aspectFit" aria-hidden="true"/>
    <uni-icons v-else :type="icon.mobile" size="17" :color="icon.color" aria-hidden="true"/>
    <text>{{ label }}</text>
    <text v-if="required" class="field-required" aria-hidden="true">*</text>
  </view>
</template>

<script setup lang="ts">
import {computed, type ComputedRef} from 'vue'
import {fieldIcon} from '@shared/field-icons'

const props: Readonly<{
  /** 是否用于表单标签。 */
  form: boolean;
  /** 是否标记为必填项。 */
  required: boolean;
  /** 字段显示名称。 */
  label?: string
}> = defineProps({label: String, required: Boolean, form: Boolean})
const icon: ComputedRef<ReturnType<typeof fieldIcon>> = computed<ReturnType<typeof fieldIcon>>((): ReturnType<typeof fieldIcon> => fieldIcon(props.label))
</script>

<style scoped>
.field-caption {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 14px;
  line-height: 1.5;
  overflow-wrap: anywhere;
}
.field-icon { flex: none; width: 18px; height: 18px; }
.form-caption {
  color: var(--admin-fg);
  font-weight: 550;
  padding-bottom: 8px;
}
.field-required { color: var(--btn-red); margin-left: -3px; }
</style>
