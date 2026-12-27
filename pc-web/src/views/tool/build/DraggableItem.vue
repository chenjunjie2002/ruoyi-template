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

/** 画布上的可拖动表单项参数。 */
interface ItemProps {
  /** 当前表单项 */
  element: FormField
  /** 当前项在同级列表中的索引 */
  index: number
  /** 所在层级的组件列表 */
  drawingList: FormField[]
  /** 当前选中的表单项编号 */
  activeId: number
  /** 画布全局布局设置 */
  formConf: {
    /** 默认栅格跨度 */
    span: number,
    /** 未选中的组件是否显示边框 */
    unFocusedComponentBorder?: boolean
  }
}

/** 画布表单项传递给上级的选择、复制和删除事件。 */
interface ItemEvents {
  /**
   * 通知上级选中表单项。
   *
   * @param event - 选中事件名
   * @param item - 待选中的表单项
   */
  (event: 'activeItem', item: FormField): void
  /**
   * 通知上级在同层复制表单项。
   *
   * @param event - 复制事件名
   * @param item - 待复制的表单项
   * @param parent - 目标层级的组件列表
   */
  (event: 'copyItem', item: FormField, parent: FormField[]): void
  /**
   * 通知上级删除指定位置的表单项。
   *
   * @param event - 删除事件名
   * @param index - 待删除项在同级列表中的索引
   * @param parent - 所在层级的组件列表
   */
  (event: 'deleteItem', index: number, parent: FormField[]): void
}

const props: Readonly<ItemProps> = defineProps<ItemProps>()
const emits: ItemEvents = defineEmits<ItemEvents>()

/**
 * 向画布转发当前选中的表单项。
 *
 * @param item - 选中的表单项
 */
function activeItem(item: FormField): void {
  emits('activeItem', item)
}

/**
 * 请求在指定列表中复制表单项。
 *
 * @param item - 待复制的表单项
 * @param parent - 目标列表，省略时使用当前绘制列表
 */
function copyItem(item: FormField, parent?: FormField[]): void {
  emits('copyItem', item, parent ?? props.drawingList)
}

/**
 * 请求从指定列表中删除表单项。
 *
 * @param item - 待删除项的索引
 * @param parent - 来源列表，省略时使用当前绘制列表
 */
function deleteItem(item: number, parent?: FormField[]): void {
  emits('deleteItem', item, parent ?? props.drawingList)
}

/**
 * 提取容器组件的栅格间距与对齐方式。
 *
 * @returns 渲染当前容器所需的布局参数
 */
function getComponentData(): Pick<FormField, 'gutter' | 'align' | 'justify'> {
  return {
    gutter: props.element.gutter,
    justify: props.element.justify,
    align: props.element.align
  }
}

/** 拖动项样式与当前选中状态。 */
type ItemClass = [string, {
  /** 当前项是否高亮 */
  'active-from-item': boolean,
  /** 未选中时是否显示边框 */
  'unfocus-bordered'?: boolean
}]
const className: ComputedRef<ItemClass> = computed<ItemClass>((): ItemClass => [
  props.element.layout === 'rowFormItem' ? 'drawing-row-item' : 'drawing-item',
  {'active-from-item': props.activeId === props.element.formId, 'unfocus-bordered': props.formConf.unFocusedComponentBorder}
])
</script>
