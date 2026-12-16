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
          <el-button icon="Download" type="primary" plain @click="download">
            导出vue文件
          </el-button>
          <el-button class="copy-btn-main" icon="DocumentCopy" type="success" plain @click="copy">
            复制代码
          </el-button>
          <el-button class="delete-btn" icon="Delete" plain @click="empty" type="danger">
            清空
          </el-button>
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
import draggable from "vuedraggable/dist/vuedraggable.common"
import ClipboardJS from 'clipboard'
//@ts-ignore
import beautifier from 'js-beautify'
import {formConf as formConfData, inputComponents, layoutComponents, selectComponents} from '@/utils/generator/config'
import {beautifierConf} from '@/utils/index'
import {cleanDrawingDefaultValue, drawingDefaultValue, initDrawingDefaultValue} from '@/utils/generator/drawingDefault'
import {cssStyle, makeUpHtml, vueScript, vueTemplate} from '@/utils/generator/html'
import {makeUpJs} from '@/utils/generator/js'
import {makeUpCss} from '@/utils/generator/css'
import Download from '@/plugins/download'
import {ElNotification} from 'element-plus'
import DraggableItem from './DraggableItem.vue'
import RightPanel from './RightPanel.vue'
import CodeTypeDialog from './CodeTypeDialog.vue'

initDrawingDefaultValue()

const workspaceTab = ref("canvas")
const drawingList = ref<any[]>(drawingDefaultValue)
const {proxy} = getCurrentInstance()
const dialogVisible = ref<boolean>(false)
const showFileName = ref<boolean>(false)
const operationType = ref<string>('')
const idGlobal = ref<number>(100)
const activeData = ref<any>(drawingDefaultValue[0])
const activeId = ref<number>(drawingDefaultValue[0].formId)
const generateConf = ref<any | null>(null)
const formData = ref<FormData>({} as FormData)
const formConf = ref<any>(formConfData)
let oldActiveId: number
let tempActiveData: any

function activeFormItem(element: any): void {
  activeData.value = element
  activeId.value = element.formId
}

function copy(): void {
  dialogVisible.value = true
  showFileName.value = false
  operationType.value = 'copy'
}

function download(): void {
  dialogVisible.value = true
  showFileName.value = true
  operationType.value = 'download'
}

function empty(): void {
  proxy.$modal.confirm('确定要清空所有组件吗？', '提示', {type: 'warning'}).then(() => {
    idGlobal.value = 100
    drawingList.value = []
    cleanDrawingDefaultValue()
  })
}

function onEnd(obj: any): void {
  if (obj.from !== obj.to) {
    activeData.value = tempActiveData
    activeId.value = idGlobal.value
  }
}

function addComponent(item: any): void {
  const clone = cloneComponent(item)
  drawingList.value.push(clone)
  activeFormItem(clone)
}

function cloneComponent(origin: any): any {
  const clone = JSON.parse(JSON.stringify(origin)) as any
  clone.formId = ++idGlobal.value
  clone.span = formConf.value.span
  clone.renderKey = +new Date() // 改变renderKey后可以实现强制更新组件
  if (!clone.layout) clone.layout = 'colFormItem'
  if (clone.layout === 'colFormItem') {
    clone.vModel = `field${idGlobal.value}`
    if (clone.placeholder !== undefined) {
      clone.placeholder += clone.label
    }
    tempActiveData = clone
  } else if (clone.layout === 'rowFormItem') {
    delete clone.label
    clone.componentName = `row${idGlobal.value}`
    clone.gutter = formConf.value.gutter
    tempActiveData = clone
  }
  return tempActiveData
}

function drawingItemCopy(item: any, parent: any[]): void {
  let clone = JSON.parse(JSON.stringify(item))
  clone = createIdAndKey(clone)
  parent.push(clone)
  activeFormItem(clone)
}

function createIdAndKey(item: any): any {
  item.formId = ++idGlobal.value
  item.renderKey = +new Date()
  if (item.layout === 'colFormItem') {
    item.vModel = `field${idGlobal.value}`
  } else if (item.layout === 'rowFormItem') {
    item.componentName = `row${idGlobal.value}`
  }
  if (Array.isArray(item.children)) {
    item.children = item.children.map((childItem: any) => createIdAndKey(childItem))
  }
  return item
}

function drawingItemDelete(index: number, parent: any[]): void {
  parent.splice(index, 1)
  nextTick(() => {
    const len = drawingList.value.length
    if (len) {
      activeFormItem(drawingList.value[len - 1])
    }
  })
}

function tagChange(newTag: any): void {
  let clonedTag = cloneComponent(newTag)
  clonedTag.vModel = activeData.value.vModel
  clonedTag.formId = activeId.value
  clonedTag.span = activeData.value.span
  delete activeData.value.tag
  delete activeData.value.tagIcon
  delete activeData.value.document
  Object.keys(clonedTag).forEach(key => {
    if (activeData.value[key] !== undefined
        && typeof activeData.value[key] === typeof clonedTag[key]) {
      clonedTag[key] = activeData.value[key]
    }
  })
  activeData.value = clonedTag
  updateDrawingList(clonedTag, drawingList.value)
}

function updateDrawingList(newTag: any, list: any[]): void {
  const index = list.findIndex(item => item.formId === activeId.value)
  if (index > -1) {
    list.splice(index, 1, newTag)
  } else {
    list.forEach(item => {
      if (Array.isArray(item.children)) updateDrawingList(newTag, item.children)
    })
  }
}

function generate(data: any): void {
  generateConf.value = data
  nextTick(() => {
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

function execDownload(data: any): void {
  const codeStr = generateCode()
  const blob = new Blob([codeStr], {type: 'text/plain;charset=utf-8'})
  Download.saveAs(blob, data.fileName!)
}

function execCopy(): void {
  const copyNode = document.getElementById('copyNode') as HTMLElement
  if (copyNode) {
    copyNode.click()
  }
}

function AssembleFormData(): void {
  formData.value = {fields: JSON.parse(JSON.stringify(drawingList.value)), ...formConf.value}
}

function generateCode(): string {
  if (!generateConf.value) return ''
  const {type} = generateConf.value
  AssembleFormData()
  const script = vueScript(makeUpJs(formData.value, type))
  const html = vueTemplate(makeUpHtml(formData.value, type))
  const css = cssStyle(makeUpCss(formData.value))
  return beautifier.html(html + script + css, beautifierConf.html)
}

watch(() => activeData.value.label, (val: string, oldVal: string) => {
  if (
      activeData.value.placeholder === undefined
      || !activeData.value.tag
      || oldActiveId !== activeId.value
  ) {
    return
  }
  activeData.value.placeholder = activeData.value.placeholder.replace(oldVal, '') + val
})
watch(activeId, (val: number) => {
  oldActiveId = val
}, {immediate: true})

let clipboard: ClipboardJS | null = null
onMounted(() => {
  clipboard = new ClipboardJS('#copyNode', {
    text: (trigger: Element) => {
      const codeStr = generateCode()
      ElNotification({title: '成功', message: '代码已复制到剪切板，可粘贴。', type: 'success'})
      return codeStr
    }
  })
  clipboard.on('error', () => {
    proxy.$modal.msgError('代码复制失败')
  })
})
onUnmounted(() => {
  clipboard?.destroy()
})
</script>

<style lang='scss'>
$lighterBlue: var(--el-color-primary);

.form-builder {
  .left-board, .center-board, .right-board {
    background: var(--glass-sheen), var(--glass-panel);
    border: 1px solid var(--glass-edge);
    border-radius: var(--admin-panel-radius);
    box-shadow: var(--glass-shadow);
    backdrop-filter: var(--glass-panel-filter);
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

                &:hover {
                  border-color: var(--mac-menu-edge);
                  background: var(--admin-control-hover);
                  color: var(--mac-blue);
                }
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
                background: var(--admin-selected-row);
                border-radius: 6px;
              }


              & > .component-name {
                color: $lighterBlue;
              }

              .el-input__wrapper {
                box-shadow: 0 0 0 1px var(--el-input-hover-border-color) inset;
              }
            }

            .el-form-item {
              margin-bottom: 15px;
            }
          }

          .drawing-item {
            position: relative;
            cursor: move;

            &.unfocus-bordered:not(.activeFromItem) > div:first-child {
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
              border: 1px dashed $lighterBlue;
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
            &:hover {
              & > .el-form-item {
                background: var(--admin-hover-row);
                border-radius: 6px;
              }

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
              border: 1px solid;
              cursor: pointer;
              z-index: 1;
            }

            & > .drawing-item-copy {
              border-color: $lighterBlue;
              color: $lighterBlue;
              background: var(--admin-control-fill);

              &:hover {
                background: var(--admin-primary);
                color: white;
              }
            }

            & > .drawing-item-delete {
              border-color: var(--el-color-danger);
              color: var(--el-color-danger);
              background: var(--admin-control-fill);

              &:hover {
                background: var(--el-color-danger);
                color: var(--admin-surface);
              }
            }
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
