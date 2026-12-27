<template>
  <div class="app-container form-builder">
    <el-tabs v-model="workspaceTab">
      <el-tab-pane label="Form Generator" name="canvas"/>
      <el-tab-pane label="组件属性" name="properties"/>
    </el-tabs>
    <div v-show="workspaceTab === 'canvas'" class="builder-workspace">
      <div class="left-board">
        <el-scrollbar class="left-scrollbar">
          <el-tabs class="components-list">
            <el-tab-pane label="输入型组件">
              <draggable class="components-draggable" :list="inputComponents"
                         :group="{ name: 'componentsGroup', pull: 'clone', put: false }" :clone="cloneComponent"
                         draggable=".components-item" :sort="false" @end="onEnd" item-key="label">
                <template #item="{ element, index }">
                  <div :key="index" class="components-item" @click="addComponent(element)">
                    <div class="components-body">
                      <svg-icon :icon-class="element.tagIcon"/>
                      {{ element.label }}
                    </div>
                  </div>
                </template>
              </draggable>
            </el-tab-pane>
            <el-tab-pane label="选择型组件">
              <draggable class="components-draggable" :list="selectComponents"
                         :group="{ name: 'componentsGroup', pull: 'clone', put: false }" :clone="cloneComponent"
                         draggable=".components-item" :sort="false" @end="onEnd" item-key="label">
                <template #item="{ element, index }">
                  <div :key="index" class="components-item" @click="addComponent(element)">
                    <div class="components-body">
                      <svg-icon :icon-class="element.tagIcon"/>
                      {{ element.label }}
                    </div>
                  </div>
                </template>
              </draggable>
            </el-tab-pane>
            <el-tab-pane label="布局型组件">
              <draggable class="components-draggable" :list="layoutComponents"
                         :group="{ name: 'componentsGroup', pull: 'clone', put: false }" :clone="cloneComponent"
                         draggable=".components-item" :sort="false" @end="onEnd" item-key="label">
                <template #item="{ element, index }">
                  <div :key="index" class="components-item" @click="addComponent(element)">
                    <div class="components-body">
                      <svg-icon :icon-class="element.tagIcon"/>
                      {{ element.label }}
                    </div>
                  </div>
                </template>
              </draggable>
            </el-tab-pane>
          </el-tabs>
        </el-scrollbar>
      </div>
      <div class="center-board">
        <div class="action-bar">
          <async-button kind="export" @click="download">导出vue文件</async-button>
          <async-button kind="copy" @click="copy">复制代码</async-button>
          <async-button kind="clear" :action="empty"/>
        </div>
        <el-scrollbar class="center-scrollbar">
          <el-row class="center-board-row" :gutter="formConf.gutter">
            <el-form :size="formConf.size" :label-position="formConf.labelPosition" :disabled="formConf.disabled"
                     :label-width="formConf.labelWidth + 'px'">
              <draggable class="drawing-board" :list="drawingList" :animation="340" group="componentsGroup"
                         item-key="label">
                <template #item="{ element, index }">
                  <draggable-item :key="element.renderKey" :drawing-list="drawingList" :element="element" :index="index"
                                  :active-id="activeId" :form-conf="formConf" @activeItem="activeFormItem"
                                  @copyItem="drawingItemCopy"
                                  @deleteItem="drawingItemDelete"/>
                </template>
              </draggable>
              <div v-show="!drawingList.length" class="empty-info">
                从左侧拖入或点选组件进行表单设计
              </div>
            </el-form>
          </el-row>
        </el-scrollbar>
      </div>
    </div>
    <right-panel v-show="workspaceTab === 'properties'" :active-data="activeData" :form-conf="formConf"
                 :show-field="!!drawingList.length"
                 @tag-change="tagChange"/>

    <code-type-dialog v-model="dialogVisible" title="选择生成类型" :showFileName="showFileName" @confirm="generate"/>
    <input id="copyNode" type="hidden">
  </div>
</template>

<script setup lang="ts">
import modal from '@/plugins/modal'
import draggable from "vuedraggable/dist/vuedraggable.common"
import ClipboardJS from 'clipboard'
import beautifier from 'js-beautify'
import {type FormConfig, type FormField, type FieldTemplate, type FormSettings, type CodeOptions, formConf as formConfData, inputComponents, layoutComponents, selectComponents} from '@/utils/generator/config'
import {beautifierConf} from '@/utils/index'
import {cleanDrawingDefaultValue, drawingDefaultValue, initDrawingDefaultValue} from '@/utils/generator/drawingDefault'
import {cssStyle, makeUpHtml, vueScript, vueTemplate} from '@/utils/generator/html'
import {makeUpScript} from '@/utils/generator/script'
import {makeUpCss} from '@/utils/generator/css'
import Download from '@/plugins/download'
import type {Ref} from 'vue'
import {ElNotification} from 'element-plus'
import DraggableItem from './DraggableItem.vue'
import RightPanel from './RightPanel.vue'
import CodeTypeDialog from './CodeTypeDialog.vue'

initDrawingDefaultValue()

const workspaceTab: Ref<'canvas' | 'properties'> = ref<'canvas' | 'properties'>('canvas')
const drawingList: Ref<FormField[]> = ref<FormField[]>(drawingDefaultValue)
const dialogVisible: Ref<boolean> = ref<boolean>(false)
const showFileName: Ref<boolean> = ref<boolean>(false)
/** 待执行的代码输出操作，空值表示尚未选择。 */
type Operation = '' | 'copy' | 'download'
const operationType: Ref<Operation> = ref<Operation>('')
const idGlobal: Ref<number> = ref<number>(100)
const activeData: Ref<FormField> = ref<FormField>(drawingDefaultValue[0])
const activeId: Ref<number> = ref<number>(drawingDefaultValue[0].formId)
const generateConf: Ref<CodeOptions | undefined> = ref<CodeOptions>()
const formConf: Ref<FormSettings> = ref<FormSettings>(formConfData)
let oldActiveId: number
let tempActiveData: FormField

/**
 * 设为当前选中项并记录对应的表单项编号。
 *
 * @param element - 画布上的表单项
 */
function activeFormItem(element: FormField): void {
  activeData.value = element
  activeId.value = element.formId
}

/** 以复制模式打开生成选项，隐藏文件名输入框。 */
function copy(): void {
  dialogVisible.value = true
  showFileName.value = false
  operationType.value = 'copy'
}

/** 以下载模式打开生成选项，允许编辑文件名。 */
function download(): void {
  dialogVisible.value = true
  showFileName.value = true
  operationType.value = 'download'
}

/**
 * 确认后清空画布并重置组件编号及初始默认值。
 *
 * @returns 清空确认和状态重置任务
 */
async function empty(): Promise<void> {
  await modal.confirm('确定要清空所有组件吗？', '清空')
  idGlobal.value = 100
  drawingList.value = []
  cleanDrawingDefaultValue()
}

/**
 * 跨列表拖入组件后将新建项设为选中状态。
 *
 * @param obj - 拖动结束事件，包含来源与目标容器
 */
function onEnd(obj: {from: HTMLElement, to: HTMLElement}): void {
  if (obj.from !== obj.to) {
    activeData.value = tempActiveData
    activeId.value = idGlobal.value
  }
}

/**
 * 复制模板，将新表单项追加到画布并选中。
 *
 * @param item - 组件面板中的模板
 */
function addComponent(item: FieldTemplate): void {
  const clone: FormField = cloneComponent(item)
  drawingList.value.push(clone)
  activeFormItem(clone)
}

/**
 * 复制组件模板并分配编号、渲染标识和初始属性。
 *
 * @param origin - 原始组件模板
 * @returns 可直接放入画布的新表单项
 */
function cloneComponent(origin: FieldTemplate): FormField {
  const template: FieldTemplate = JSON.parse(JSON.stringify(origin))
  const clone: FormField = {
    ...template,
    formId: ++idGlobal.value,
    span: formConf.value.span,
    renderKey: +new Date(), // 改变renderKey后可以实现强制更新组件
    layout: template.layout ?? 'colFormItem'
  }
  if (clone.layout === 'colFormItem') {
    clone.vModel = `field${idGlobal.value}`
    if (clone.placeholder !== undefined) {
      clone.placeholder += clone.label
    }
  } else if (clone.layout === 'rowFormItem') {
    delete clone.label
    clone.componentName = `row${idGlobal.value}`
    clone.gutter = formConf.value.gutter
  }
  tempActiveData = clone
  return clone
}

/**
 * 深拷贝当前组件，重新编号后追加到同层列表。
 *
 * @param item - 待复制的表单项
 * @param parent - 当前层级的组件列表
 */
function drawingItemCopy(item: FormField, parent: FormField[]): void {
  let clone: FormField = JSON.parse(JSON.stringify(item))
  clone = createIdAndKey(clone)
  parent.push(clone)
  activeFormItem(clone)
}

/**
 * 为复制的表单项及其下级分配新的编号和渲染标识。
 *
 * @param item - 复制得到的表单项
 * @returns 更新标识后的表单项
 */
function createIdAndKey(item: FormField): FormField {
  item.formId = ++idGlobal.value
  item.renderKey = +new Date()
  if (item.layout === 'colFormItem') {
    item.vModel = `field${idGlobal.value}`
  } else if (item.layout === 'rowFormItem') {
    item.componentName = `row${idGlobal.value}`
  }
  if (Array.isArray(item.children)) {
    item.children = item.children.map((childItem: FormField): FormField => createIdAndKey(childItem))
  }
  return item
}

/**
 * 从同级列表中移除表单项并更新画布选中状态。
 *
 * @param index - 待移除项的索引
 * @param parent - 当前层级的组件列表
 */
function drawingItemDelete(index: number, parent: FormField[]): void {
  parent.splice(index, 1)
  nextTick((): void => {
    const len: number = drawingList.value.length
    if (len) {
      activeFormItem(drawingList.value[len - 1])
    }
  })
}

/**
 * 切换组件类型，保留原字段绑定和可复用属性。
 *
 * @param newTag - 用于替换当前表单项的模板
 */
function tagChange(newTag: FieldTemplate): void {
  const clonedTag: FormField = cloneComponent(newTag)
  clonedTag.vModel = activeData.value.vModel
  clonedTag.formId = activeId.value
  clonedTag.span = activeData.value.span
  // 只沿用新控件支持的属性，标签、图标和文档来自新控件。
  function copyProperty<K extends keyof FormField>(key: K): void {
    if (key === 'tag' || key === 'tagIcon' || key === 'document') return
    const value: FormField[K] = activeData.value[key]
    if (value !== undefined && typeof value === typeof clonedTag[key]) clonedTag[key] = value
  }
  Object.keys(clonedTag).filter((key: string): key is keyof FormField => Object.hasOwn(clonedTag, key)).forEach(copyProperty)
  activeData.value = clonedTag
  updateDrawingList(clonedTag, drawingList.value)
}

/**
 * 按选中编号在画布及其下级列表中查找并替换组件。
 *
 * @param newTag - 替换后的表单项
 * @param list - 本次搜索的组件列表
 */
function updateDrawingList(newTag: FormField, list: FormField[]): void {
  const index: number = list.findIndex((item: FormField): boolean => item.formId === activeId.value)
  if (index > -1) {
    list.splice(index, 1, newTag)
  } else {
    list.forEach((item: FormField): void => {
      if (Array.isArray(item.children)) updateDrawingList(newTag, item.children)
    })
  }
}

/**
 * 保存输出配置并在界面更新后执行复制或下载。
 *
 * @param data - 已确认的代码生成配置
 */
function generate(data: CodeOptions): void {
  generateConf.value = data
  nextTick((): void => {
    switch (operationType.value) {
      case 'copy':
        execCopy()
        break
      case 'download':
        execDownload(data)
        break
      default:
        break
    }
  })
}

/**
 * 生成表单源代码并使用指定文件名下载。
 *
 * @param data - 包含文件名的生成配置
 */
function execDownload(data: CodeOptions): void {
  const codeStr: string = generateCode()
  const blob: Blob = new Blob([codeStr], {type: 'text/plain;charset=utf-8'})
  Download.saveAs(blob, data.fileName)
}

/** 触发剪贴板绑定元素的复制操作。 */
function execCopy(): void {
  const copyNode: HTMLElement | null = document.getElementById('copyNode')
  if (copyNode) {
    copyNode.click()
  }
}

/**
 * 根据当前表单和布局生成格式化源代码。
 *
 * @returns 生成的组件代码，未确认输出配置时为空字符串
 */
function generateCode(): string {
  if (!generateConf.value) return ''
  const {type}: CodeOptions = generateConf.value
  const config: FormConfig = {...formConf.value, fields: drawingList.value}
  const script: string = vueScript(makeUpScript(config, type))
  const html: string = vueTemplate(makeUpHtml(config, type))
  const css: string = cssStyle(makeUpCss(config))
  return [beautifier.html(html, beautifierConf.html), script, css].join('\n\n')
}

watch((): string | undefined => activeData.value.label, (val: string | undefined, oldVal: string | undefined): void => {
  if (
      activeData.value.placeholder === undefined
      || !activeData.value.tag
      || oldActiveId !== activeId.value
  ) {
    return
  }
  activeData.value.placeholder = activeData.value.placeholder.replace(String(oldVal), '') + val
})
watch(activeId, (val: number): void => {
  oldActiveId = val
}, {immediate: true})

let clipboard: ClipboardJS | null = null
onMounted((): void => {
  clipboard = new ClipboardJS('#copyNode', {
    // 为剪贴板生成完整代码并提示复制成功。
    text: (_trigger: Element): string => {
      const codeStr: string = generateCode()
      ElNotification({title: '成功', message: '代码已复制到剪切板，可粘贴。', type: 'success'})
      return codeStr
    }
  })
  clipboard.on('error', (): void => {
    modal.msgError('代码复制失败')
  })
})
onUnmounted((): void => {
  clipboard?.destroy()
})
</script>

<style lang='scss'>
@use '../../../../../shared/platinum';

$selected-edge: var(--el-color-primary);

.form-builder {
  .left-board, .center-board, .right-board {
    background: var(--glass-sheen), var(--glass-panel);
    border: 1px solid var(--glass-edge);
    border-radius: var(--admin-panel-radius);
    box-shadow: var(--glass-shadow);
  }

  .builder-workspace {
    display: grid;
    grid-template-columns: minmax(15rem, 28%) minmax(0, 1fr);
    gap: 1rem;
  }

  .left-board {
    min-inline-size: 0;

    .left-scrollbar {
      .el-scrollbar__wrap {
        box-sizing: border-box;
        overflow-x: hidden !important;
        margin-bottom: 0 !important;

        .components-list {
          padding: 8px;
          box-sizing: border-box;
          height: 100%;


          .components-draggable {
            display: grid;
            grid-template-columns: repeat(auto-fit, minmax(min(100%, 7.25rem), 1fr));
            gap: .5rem;
            padding-bottom: var(--admin-space-4);

            .components-item {
              min-inline-size: 0;

              .components-body {
                display: flex;
                align-items: center;
                min-height: 44px;
                height: 100%;
                padding: .5rem .625rem;
                background: var(--admin-control-fill);
                font-size: var(--admin-font-sm);
                cursor: grab;
                border: 1px solid var(--admin-control-edge);
                border-radius: var(--admin-radius);
                box-shadow: var(--admin-control-shadow);

                .svg-icon {
                  color: var(--icon-color);
                  flex: none;
                  font-size: 1rem;
                  margin-right: .375rem;
                }

                &:hover { @include platinum.liquid-hover(var(--admin-radius)); }
              }
            }
          }


        }
      }
    }
  }

  .center-board {
    min-inline-size: 0;
    box-sizing: border-box;

    .action-bar {
      padding: .75rem;
      border-bottom: 1px solid var(--glass-line);
      border-radius: var(--admin-panel-radius) var(--admin-panel-radius) 0 0;
      background: var(--admin-toolbar);
      display: flex;
      align-items: center;
      justify-content: flex-end;
      flex-wrap: wrap;
      gap: .5rem;

      .el-button { margin: 0; }
    }

    .center-scrollbar {
      max-height: 70dvh;
      overflow: hidden;
      box-sizing: border-box;

      .el-scrollbar__view {
        overflow-x: hidden;
      }

      .center-board-row {
        padding: 12px 12px 15px 12px;
        box-sizing: border-box;

        & > .el-form {
          min-height: min(55dvh, 30rem);
          flex: 1;

          .drawing-board {
            min-height: 10rem;

            .components-body {
              padding: 0;
              margin: 0;
              font-size: 0;
            }

            .sortable-ghost {
              position: relative;
              display: block;
              overflow: hidden;

              border-block-start: 3px solid var(--el-color-primary);
            }

            .components-item.sortable-ghost {
              width: 100%;
              height: 60px;
              background: var(--admin-hover-row);
            }

            .active-from-item {
              & > .el-form-item {
                @include platinum.liquid-row;
                @include platinum.liquid-card;
                border-radius: 6px;
              }

              & > .component-name {
                color: $selected-edge;
              }
            }

            .el-form-item {
              margin-bottom: 15px;
            }
          }

          .drawing-item {
            position: relative;
            cursor: move;

            &.unfocus-bordered:not(.active-from-item) > div:first-child {
              border: 1px dashed var(--admin-input);
            }

            .el-form-item {
              padding: 12px 10px;
            }
          }

          .drawing-row-item {
            position: relative;
            cursor: move;
            box-sizing: border-box;
            border: 1px dashed var(--admin-input);
            border-radius: 3px;
            padding: 0 2px;
            margin-bottom: 15px;

            .drawing-row-item {
              margin-bottom: 2px;
            }

            .el-col {
              margin-top: 22px;
            }

            .el-form-item {
              margin-bottom: 0;
            }

            .drag-wrapper {
              min-height: 80px;
              flex: 1;
              display: flex;
              flex-wrap: wrap;
            }

            &.active-from-item {
              border: 1px dashed $selected-edge;
            }

            .component-name {
              flex-basis: 100%;
              font-size: 12px;
              color: var(--admin-muted);
              display: inline-block;
              padding: 0 6px;
            }
          }

          .drawing-item,
          .drawing-row-item {
            &:hover:not(.active-from-item) > .el-form-item {
              @include platinum.liquid-hover(6px) { @include platinum.liquid-card; }
            }

            & > .drawing-item-copy,
            & > .drawing-item-delete {
              display: inline-grid;
              place-items: center;
              margin-inline-end: .375rem;
              width: var(--admin-control-height);
              height: var(--admin-control-height);
              text-align: center;
              border-radius: 50%;
              font-size: 12px;
              border: none;
              background: transparent;
              cursor: pointer;
              z-index: 1;
              &:hover { @include platinum.liquid-hover; }
            }

            & > .drawing-item-copy { color: var(--btn-blue); }
            & > .drawing-item-delete { color: var(--btn-red); }
          }

          .empty-info {
            margin: 2rem auto;
            text-align: center;
            font-size: var(--admin-font-md);
            color: var(--admin-muted);
          }

        }
      }
    }
  }
}

@media (max-width: 768px) {
  .form-builder .builder-workspace {
    grid-template-columns: minmax(0, 1fr);
  }

  .form-builder .left-scrollbar {
    max-height: 28dvh;
  }
}
</style>
