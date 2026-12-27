<template>
  <div>
    <el-dropdown trigger="click" @command="handleSetSize">
      <div class="size-icon--style">
        <svg-icon class-name="size-icon" icon-class="size"/>
      </div>
      <template #dropdown>
        <el-dropdown-menu>
          <el-dropdown-item v-for="item of sizeOptions" :key="item.value" :disabled="size === item.value"
                            :command="item.value">
            {{ item.label }}
          </el-dropdown-item>
        </el-dropdown-menu>
      </template>
    </el-dropdown>
  </div>
</template>

<script setup lang="ts">
import type {Ref, ComputedRef} from 'vue'
import modal from '@/plugins/modal'
import useAppStore, {type LayoutSize} from "@/store/modules/app"

/** 布局尺寸选择项。 */
interface SizeOption {
  /** 布局尺寸名称。 */
  label: string
  /** 对应的尺寸标识。 */
  value: LayoutSize
}

const appStore: ReturnType<typeof useAppStore> = useAppStore()
const size: ComputedRef<LayoutSize> = computed<LayoutSize>((): LayoutSize => appStore.size)
const sizeOptions: Ref<SizeOption[]> = ref<SizeOption[]>([
  {label: "较大", value: 'large'},
  {label: "默认", value: 'default'},
  {label: "稍小", value: 'small'},
])

/**
 * 保存布局尺寸偏好并刷新页面以应用设置。
 *
 * @param size - 目标布局尺寸
 */
function handleSetSize(size: LayoutSize): void {
  modal.loading("正在设置布局大小，请稍候...")
  appStore.setSize(size)
  setTimeout((): void => {
    window.location.reload()
  }, 1000)
}
</script>

<style lang='scss' scoped>
.size-icon--style {
  font-size: 18px;
  line-height: 50px;
  padding-right: 7px;
}
</style>