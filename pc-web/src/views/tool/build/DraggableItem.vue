<template>
  <el-col :span="element.span" :class="className" @click.stop="activeItem(element)">
    <el-form-item :label="element.label" :label-width="element.labelWidth ? element.labelWidth + 'px' : undefined"
                  :required="element.required" v-if="element.layout === 'colFormItem'">
      <render :key="element.tag" :conf="element" v-model="element.defaultValue"/>
    </el-form-item>
    <el-row :gutter="element.gutter" :class="element.class" @click.stop="activeItem(element)" v-else>
      <span class="component-name"> {{ element.componentName }} </span>
      <draggable group="componentsGroup" :animation="340" :list="element.children" class="drag-wrapper" item-key="label"
                 ref="draggableItemRef" :component-data="getComponentData()">
        <template #item="scoped">
          <draggable-item :key="scoped.element.renderKey" :drawing-list="element.children!" :element="scoped.element"
                          :index="scoped.index" :active-id="activeId" :form-conf="formConf"
                          @activeItem="activeItem(scoped.element)"
                          @copyItem="copyItem(scoped.element, element.children)"
                          @deleteItem="deleteItem(scoped.index, element.children)"/>
        </template>
      </draggable>
    </el-row>
    <button type="button" class="drawing-item-copy" aria-label="复制" title="复制" @click.stop="copyItem(element)">
      <el-icon>
        <CopyDocument/>
      </el-icon>
    </button>
    <button type="button" class="drawing-item-delete" aria-label="删除" title="删除" @click.stop="deleteItem(index)">
      <el-icon>
        <Delete/>
      </el-icon>
    </button>
  </el-col>
</template>
<script setup lang="ts" name="DraggableItem">
import draggable from "vuedraggable/dist/vuedraggable.common"
import render from '@/utils/generator/render'

import type {ComputedRef} from 'vue'
import type {FormField} from '@/utils/generator/config'

interface ItemProps {
  element: FormField
  index: number
  drawingList: FormField[]
  activeId: number
  formConf: {span: number, unFocusedComponentBorder?: boolean}
}

interface ItemEvents {
  (event: 'activeItem', item: FormField): void
  (event: 'copyItem', item: FormField, parent: FormField[]): void
  (event: 'deleteItem', index: number, parent: FormField[]): void
}

const props: Readonly<ItemProps> = defineProps<ItemProps>()
const emits: ItemEvents = defineEmits<ItemEvents>()

function activeItem(item: FormField): void {
  emits('activeItem', item)
}

function copyItem(item: FormField, parent?: FormField[]): void {
  emits('copyItem', item, parent ?? props.drawingList)
}

function deleteItem(item: number, parent?: FormField[]): void {
  emits('deleteItem', item, parent ?? props.drawingList)
}

function getComponentData(): Pick<FormField, 'gutter' | 'align' | 'justify'> {
  return {
    gutter: props.element.gutter,
    justify: props.element.justify,
    align: props.element.align
  }
}

type ItemClass = [string, {'active-from-item': boolean, 'unfocus-bordered'?: boolean}]
const className: ComputedRef<ItemClass> = computed<ItemClass>((): ItemClass => [
  props.element.layout === 'rowFormItem' ? 'drawing-row-item' : 'drawing-item',
  {'active-from-item': props.activeId === props.element.formId, 'unfocus-bordered': props.formConf.unFocusedComponentBorder}
])
</script>
