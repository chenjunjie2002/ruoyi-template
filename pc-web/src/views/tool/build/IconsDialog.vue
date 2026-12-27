<template>
  <div class="icon-dialog">
    <el-dialog v-model="value" :close-on-click-modal="false" append-to-body @open="onOpen"
               @close="onClose">
      <template #header="{ titleId, titleClass }">
        <span :id="titleId" :class="titleClass">选择图标</span>
        <el-input v-model="key" class="icon-search" placeholder="请输入图标名称"
                  prefix-icon="Search"
                  clearable/>
      </template>
      <ul class="icon-ul">
        <li v-for="icon in iconList" :key="icon">
          <button type="button" :aria-pressed="active === icon" :title="icon" @click="onSelect(icon)">
            <el-icon :size="30">
              <component :is="icon"/>
            </el-icon>
            <span>{{ icon }}</span>
          </button>
        </li>
      </ul>
    </el-dialog>
  </div>
</template>
<script setup lang="ts">
import * as ElementPlusIconsVue from '@element-plus/icons-vue'

const iconList = ref<string[]>([])
const originList: string[] = []
const key = ref<string>('')
const active = ref<string>('')
const emit = defineEmits(['select'])
const value = defineModel<boolean>({required: true})
for (const [key] of Object.entries(ElementPlusIconsVue)) {
  iconList.value.push(key)
  originList.push(key)
}

function onOpen(): void {
}

function onClose(): void {
}

function onSelect(icon: string): void {
  active.value = icon
  emit('select', icon)
  if (value.value !== undefined) {
    value.value = false
  }
}

watch(key, (val: string) => {
  if (val) {
    iconList.value = originList.filter(name => name.indexOf(val) > -1)
  } else {
    iconList.value = originList
  }
})
</script>
<style lang="scss" scoped>
@use '../../../../../shared/platinum';

.icon-search {
  flex: 1;
  min-width: 0;
  max-width: 22rem;
}

.icon-ul {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(min(100%, 7rem), 1fr));
  gap: .5rem;
  padding: 0;
  margin: 0;
  list-style: none;

  button {
    width: 100%;
    display: grid;
    justify-items: center;
    gap: .5rem;
    padding: .75rem .25rem;
    background: var(--glass-inset);
    border-radius: var(--admin-radius);
    border: 1px solid var(--admin-border);
    font-size: .8125rem;
    color: var(--admin-body);
    cursor: pointer;

    .el-icon {
      color: var(--mac-blue);
    }

    span {
      max-width: 100%;
      white-space: nowrap;
      text-overflow: ellipsis;
      overflow: hidden;
    }

    &:hover:not([aria-pressed=true]) {
      @include platinum.liquid-hover(var(--admin-radius)) { @include platinum.liquid-card; }
    }
    &[aria-pressed=true] {
      @include platinum.liquid-selection;
      @include platinum.liquid-card;
    }
  }
}
</style>
