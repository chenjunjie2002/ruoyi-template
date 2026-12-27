<template>
  <div class="icon-body">
    <el-input
        v-model="iconName"
        class="icon-search"
        prefix-icon="Search"
        clearable
        placeholder="请输入图标名称"
        @clear="filterIcons"
        @input="filterIcons"
    />
    <el-scrollbar max-height="min(38dvh, 17rem)">
      <div class="icon-list">
        <button v-for="item in iconList" :key="item" type="button" class="icon-item"
                :title="item" :aria-pressed="activeIcon === item" @click="selectedIcon(item)">
          <svg-icon :icon-class="item"/>
          <span>{{ item }}</span>
        </button>
      </div>
    </el-scrollbar>
  </div>
</template>

<script setup lang="ts">
import type {Ref} from 'vue'
import icons from './requireIcons'

interface IconProps {activeIcon?: string}
const props: Readonly<IconProps> = defineProps<IconProps>()

const iconName: Ref<string> = ref<string>('')
const iconList: Ref<string[]> = ref<string[]>(icons)
const emit: (event: 'selected', icon: string) => void = defineEmits<{selected: [icon: string]}>()

function filterIcons(): void {
  iconList.value = icons
  if (iconName.value) {
    iconList.value = icons.filter((item: string): boolean => item.indexOf(iconName.value) !== -1)
  }
}

function selectedIcon(name: string): void {
  emit('selected', name)
  document.body.click()
}

function reset(): void {
  iconName.value = ''
  iconList.value = icons
}

defineExpose({
  reset
})
</script>

<style lang="scss" scoped>
@use '../../../../shared/platinum';

.icon-search {
  margin-bottom: .625rem;
}

.icon-list {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(100%, 7rem), 1fr));
  gap: .375rem;
  padding: .25rem;
}

.icon-item {
  display: flex;
  align-items: center;
  gap: .5rem;
  min-width: 0;
  min-height: max(2.375rem, var(--admin-control-height));
  padding: .5rem;
  border: 1px solid transparent;
  border-radius: var(--admin-radius);
  background: var(--glass-inset);
  font-size: .8125rem;
  color: var(--admin-body);
  cursor: pointer;

  .svg-icon {
    flex: none;
    color: var(--icon-color);
    font-size: 1.125rem;
  }

  span {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  &:hover:not([aria-pressed=true]) { @include platinum.liquid-hover(var(--admin-radius)); }
  &[aria-pressed=true] { @include platinum.liquid-selection; }

  &:focus-visible {
    outline: 2px solid var(--mac-blue);
  }
}
</style>
