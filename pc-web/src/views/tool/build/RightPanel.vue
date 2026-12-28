<template>
  <div class="right-board">
    <el-tabs v-model="currentTab" stretch class="center-tabs">
      <el-tab-pane label="组件属性" name="field"/>
      <el-tab-pane label="表单属性" name="form"/>
    </el-tabs>
    <div class="field-box">
      <a class="document-link" target="_blank" :href="documentLink" title="查看组件文档">
        <el-icon>
          <Link/>
        </el-icon>
      </a>
      <el-scrollbar class="right-scrollbar">
        <!-- 组件属性 -->
        <el-form v-show="currentTab === 'field' && showField" size="default" label-width="90px" label-position="top"
                 style="">
          <el-form-item v-if="activeData.changeTag" label="组件类型">
            <el-select v-model="activeData.tagIcon" placeholder="请选择组件类型" :style="{ width: '100%' }"
                       @change="tagChange">
              <el-option-group v-for="group in tagList" :key="group.label" :label="group.label">
                <el-option v-for="item in group.options" :key="item.label" :label="item.label" :value="item.tagIcon">
                  <svg-icon class="node-icon" :icon-class="item.tagIcon" style="margin-right: 10px;"/>
                  <span> {{ item.label }}</span>
                </el-option>
              </el-option-group>
            </el-select>
          </el-form-item>
          <el-form-item v-if="activeData.vModel !== undefined" label="字段名">
            <el-input v-model="activeData.vModel" placeholder="请输入字段名（v-model）"/>
          </el-form-item>
          <el-form-item v-if="activeData.componentName !== undefined" label="组件名">
            {{ activeData.componentName }}
          </el-form-item>
          <el-form-item v-if="activeData.label !== undefined" label="标题">
            <el-input v-model="activeData.label" placeholder="请输入标题"/>
          </el-form-item>
          <el-form-item v-if="activeData.placeholder !== undefined" label="占位提示">
            <el-input v-model="activeData.placeholder" placeholder="请输入占位提示"/>
          </el-form-item>
          <el-form-item v-if="activeData['start-placeholder'] !== undefined" label="开始占位">
            <el-input v-model="activeData['start-placeholder']" placeholder="请输入占位提示"/>
          </el-form-item>
          <el-form-item v-if="activeData['end-placeholder'] !== undefined" label="结束占位">
            <el-input v-model="activeData['end-placeholder']" placeholder="请输入占位提示"/>
          </el-form-item>
          <el-form-item v-if="activeData.span !== undefined" label="表单栅格">
            <el-slider v-model="activeData.span" :max="24" :min="1" :marks="{ 12: '' }" @change="spanChange"/>
          </el-form-item>
          <el-form-item v-if="activeData.layout === 'rowFormItem'" label="栅格间隔">
            <el-input-number v-model="activeData.gutter" :min="0" placeholder="栅格间隔"/>
          </el-form-item>

          <el-form-item v-if="activeData.justify !== undefined" label="水平排列">
            <el-select v-model="activeData.justify" placeholder="请选择水平排列" :style="{ width: '100%' }">
              <el-option v-for="(item, index) in justifyOptions" :key="index" :label="item.label" :value="item.value"/>
            </el-select>
          </el-form-item>
          <el-form-item v-if="activeData.align !== undefined" label="垂直排列">
            <el-radio-group v-model="activeData.align">
              <el-radio-button value="top">top</el-radio-button>
              <el-radio-button value="middle">middle</el-radio-button>
              <el-radio-button value="bottom">bottom</el-radio-button>
            </el-radio-group>
          </el-form-item>
          <el-form-item v-if="activeData.labelWidth !== undefined" label="标签宽度">
            <el-input v-model.number="activeData.labelWidth" type="number" placeholder="请输入标签宽度"/>
          </el-form-item>
          <el-form-item v-if="activeData.style && activeData.style.width !== undefined" label="组件宽度">
            <el-input v-model="activeData.style.width" placeholder="请输入组件宽度" clearable/>
          </el-form-item>
          <el-form-item v-if="activeData.vModel !== undefined" label="默认值">
            <el-input :model-value="setDefaultValue(activeData.defaultValue)" placeholder="请输入默认值"
                      @update:model-value="onDefaultValueInput"/>
          </el-form-item>
          <el-form-item v-if="activeData.tag === 'el-checkbox-group'" label="至少应选">
            <el-input-number :model-value="activeData.min" :min="0" placeholder="至少应选"
                             @update:model-value="activeData.min = $event ?? undefined"/>
          </el-form-item>
          <el-form-item v-if="activeData.tag === 'el-checkbox-group'" label="最多可选">
            <el-input-number :model-value="activeData.max" :min="0" placeholder="最多可选"
                             @update:model-value="activeData.max = $event ?? undefined"/>
          </el-form-item>
          <el-form-item v-if="activeData.prepend !== undefined" label="前缀">
            <el-input v-model="activeData.prepend" placeholder="请输入前缀"/>
          </el-form-item>
          <el-form-item v-if="activeData.append !== undefined" label="后缀">
            <el-input v-model="activeData.append" placeholder="请输入后缀"/>
          </el-form-item>
          <el-form-item v-if="activeData['prefix-icon'] !== undefined" label="前图标">
            <el-input v-model="activeData['prefix-icon']" placeholder="请输入前图标名称">
              <template #append>
                <el-button icon="Pointer" @click="openIconsDialog('prefix-icon')">
                  选择
                </el-button>
              </template>
            </el-input>
          </el-form-item>
          <el-form-item v-if="activeData['suffix-icon'] !== undefined" label="后图标">
            <el-input v-model="activeData['suffix-icon']" placeholder="请输入后图标名称">
              <template #append>
                <el-button icon="Pointer" @click="openIconsDialog('suffix-icon')">
                  选择
                </el-button>
              </template>
            </el-input>
          </el-form-item>
          <el-form-item v-if="activeData.tag === 'el-cascader'" label="选项分隔符">
            <el-input v-model="activeData.separator" placeholder="请输入选项分隔符"/>
          </el-form-item>
          <el-form-item v-if="activeData.autosize !== undefined" label="最小行数">
            <el-input-number v-model="activeData.autosize.minRows" :min="1" placeholder="最小行数"/>
          </el-form-item>
          <el-form-item v-if="activeData.autosize !== undefined" label="最大行数">
            <el-input-number v-model="activeData.autosize.maxRows" :min="1" placeholder="最大行数"/>
          </el-form-item>
          <el-form-item v-if="activeData.min !== undefined" label="最小值">
            <el-input-number v-model="activeData.min" placeholder="最小值"/>
          </el-form-item>
          <el-form-item v-if="activeData.max !== undefined" label="最大值">
            <el-input-number v-model="activeData.max" placeholder="最大值"/>
          </el-form-item>
          <el-form-item v-if="activeData.step !== undefined" label="步长">
            <el-input-number v-model="activeData.step" placeholder="步数"/>
          </el-form-item>
          <el-form-item v-if="activeData.tag === 'el-input-number'" label="精度">
            <el-input-number v-model="activeData.precision" :min="0" placeholder="精度"/>
          </el-form-item>
          <el-form-item v-if="activeData.tag === 'el-input-number'" label="按钮位置">
            <el-radio-group v-model="activeData['controls-position']">
              <el-radio-button value="">
                默认
              </el-radio-button>
              <el-radio-button value="right">
                右侧
              </el-radio-button>
            </el-radio-group>
          </el-form-item>
          <el-form-item v-if="activeData.maxlength !== undefined" label="最多输入">
            <el-input v-model="activeData.maxlength" placeholder="请输入字符长度">
              <template #append>
                <span>个字符</span>
              </template>
            </el-input>
          </el-form-item>
          <el-form-item v-if="activeData['active-text'] !== undefined" label="开启提示">
            <el-input v-model="activeData['active-text']" placeholder="请输入开启提示"/>
          </el-form-item>
          <el-form-item v-if="activeData['inactive-text'] !== undefined" label="关闭提示">
            <el-input v-model="activeData['inactive-text']" placeholder="请输入关闭提示"/>
          </el-form-item>
          <el-form-item v-if="activeData['active-value'] !== undefined" label="开启值">
            <el-input :model-value="setDefaultValue(activeData['active-value'])" placeholder="请输入开启值"
                      @update:model-value="onSwitchValueInput($event, 'active-value')"/>
          </el-form-item>
          <el-form-item v-if="activeData['inactive-value'] !== undefined" label="关闭值">
            <el-input :model-value="setDefaultValue(activeData['inactive-value'])" placeholder="请输入关闭值"
                      @update:model-value="onSwitchValueInput($event, 'inactive-value')"/>
          </el-form-item>
          <el-form-item v-if="activeData.type !== undefined && 'el-date-picker' === activeData.tag" label="时间类型">
            <el-select v-model="activeData.type" placeholder="请选择时间类型" :style="{ width: '100%' }"
                       @change="dateTypeChange">
              <el-option v-for="(item, index) in dateOptions" :key="index" :label="item.label" :value="item.value"/>
            </el-select>
          </el-form-item>
          <el-form-item v-if="activeData.name !== undefined" label="文件字段名">
            <el-input v-model="activeData.name" placeholder="请输入上传文件字段名"/>
          </el-form-item>
          <el-form-item v-if="activeData.accept !== undefined" label="文件类型">
            <el-select v-model="activeData.accept" placeholder="请选择文件类型" :style="{ width: '100%' }" clearable>
              <el-option label="图片" value="image/*"/>
              <el-option label="视频" value="video/*"/>
              <el-option label="音频" value="audio/*"/>
              <el-option label="excel" value=".xls,.xlsx"/>
              <el-option label="word" value=".doc,.docx"/>
              <el-option label="pdf" value=".pdf"/>
              <el-option label="txt" value=".txt"/>
            </el-select>
          </el-form-item>
          <el-form-item v-if="activeData.fileSize !== undefined" label="文件大小">
            <el-input v-model.number="activeData.fileSize" placeholder="请输入文件大小">
              <template #append>
                <el-select v-model="activeData.sizeUnit" :style="{ width: '66px' }">
                  <el-option label="KB" value="KB"/>
                  <el-option label="MB" value="MB"/>
                  <el-option label="GB" value="GB"/>
                </el-select>
              </template>
            </el-input>
          </el-form-item>
          <el-form-item v-if="activeData.action !== undefined" label="上传地址">
            <el-input v-model="activeData.action" placeholder="请输入上传地址" clearable/>
          </el-form-item>
          <el-form-item v-if="activeData['list-type'] !== undefined" label="列表类型">
            <el-radio-group v-model="activeData['list-type']" size="small">
              <el-radio-button value="text">
                text
              </el-radio-button>
              <el-radio-button value="picture">
                picture
              </el-radio-button>
              <el-radio-button value="picture-card">
                picture-card
              </el-radio-button>
            </el-radio-group>
          </el-form-item>
          <el-form-item v-if="activeData.buttonText !== undefined" v-show="'picture-card' !== activeData['list-type']"
                        label="按钮文字">
            <el-input v-model="activeData.buttonText" placeholder="请输入按钮文字"/>
          </el-form-item>
          <el-form-item v-if="activeData['range-separator'] !== undefined" label="分隔符">
            <el-input v-model="activeData['range-separator']" placeholder="请输入分隔符"/>
          </el-form-item>
          <el-form-item v-if="activeData['picker-options'] !== undefined" label="时间段">
            <el-input v-model="activeData['picker-options'].selectableRange" placeholder="请输入时间段"/>
          </el-form-item>
          <el-form-item v-if="activeData.format !== undefined" label="时间格式">
            <el-input :model-value="activeData.format" placeholder="请输入时间格式" @update:model-value="setTimeValue($event)"/>
          </el-form-item>
          <template v-if="['el-checkbox-group', 'el-radio-group', 'el-select'].indexOf(activeData.tag ?? '') > -1">
            <el-divider>选项</el-divider>
            <draggable :list="activeData.options" :animation="340" group="selectItem" handle=".option-drag"
                       item-key="label">
              <template #item="{ element, index }">
                <div :key="index" class="select-item">
                  <div class="select-line-icon option-drag">
                    <i class="el-icon-s-operation"/>
                  </div>
                  <el-input v-model="element.label" placeholder="选项名" size="small"/>
                  <el-input placeholder="选项值" size="small" :model-value="element.value"
                            @update:model-value="setOptionValue(element, $event)"/>
                  <button type="button" class="close-btn select-line-icon" aria-label="删除选项" @click="activeData.options?.splice(index, 1)">
                    <el-icon>
                      <Remove/>
                    </el-icon>
                  </button>
                </div>
              </template>
            </draggable>
            <div>
              <el-button icon="CirclePlus" style="margin-left: 8px; margin-top: 10px;" text bg type="primary"
                         @click="addSelectItem">
                添加选项
              </el-button>
            </div>
            <el-divider/>
          </template>

          <template v-if="['el-cascader'].indexOf(activeData.tag ?? '') > -1">
            <el-divider>选项</el-divider>
            <el-form-item label="数据类型">
              <el-radio-group v-model="activeData.dataType" size="small">
                <el-radio-button value="dynamic">
                  动态数据
                </el-radio-button>
                <el-radio-button value="static">
                  静态数据
                </el-radio-button>
              </el-radio-group>
            </el-form-item>

            <template v-if="activeData.dataType === 'dynamic'">
              <el-form-item label="标签键名">
                <el-input v-model="activeData.labelKey" placeholder="请输入标签键名"/>
              </el-form-item>
              <el-form-item label="值键名">
                <el-input v-model="activeData.valueKey" placeholder="请输入值键名"/>
              </el-form-item>
              <el-form-item label="子级键名">
                <el-input v-model="activeData.childrenKey" placeholder="请输入子级键名"/>
              </el-form-item>
            </template>

            <el-tree v-if="activeData.dataType === 'static'" draggable :data="activeData.options" node-key="id"
                     :expand-on-click-node="false" :render-content="renderContent"/>
            <div v-if="activeData.dataType === 'static'">
              <el-button icon="CirclePlus" style="margin-left: 0; margin-top: 10px;" type="primary" text bg
                         @click="addTreeItem">
                添加父级
              </el-button>
            </div>
            <el-divider/>
          </template>

          <el-form-item v-if="activeData.optionType !== undefined" label="选项样式">
            <el-radio-group v-model="activeData.optionType">
              <el-radio-button value="default">
                默认
              </el-radio-button>
              <el-radio-button value="button">
                按钮
              </el-radio-button>
            </el-radio-group>
          </el-form-item>
          <el-form-item v-if="activeData['active-color'] !== undefined" label="开启颜色">
            <el-color-picker v-model="activeData['active-color']"/>
          </el-form-item>
          <el-form-item v-if="activeData['inactive-color'] !== undefined" label="关闭颜色">
            <el-color-picker v-model="activeData['inactive-color']"/>
          </el-form-item>

          <el-form-item v-if="activeData['allow-half'] !== undefined" label="允许半选">
            <el-radio-group v-model="activeData['allow-half']">
              <el-radio :value="true" class="tone-green">是</el-radio>
              <el-radio :value="false" class="tone-red">否</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item v-if="activeData['show-text'] !== undefined" label="辅助文字">
            <el-radio-group v-model="activeData['show-text']" @change="rateTextChange">
              <el-radio :value="true" class="tone-green">是</el-radio>
              <el-radio :value="false" class="tone-red">否</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item v-if="activeData['show-score'] !== undefined" label="显示分数">
            <el-radio-group v-model="activeData['show-score']" @change="rateScoreChange">
              <el-radio :value="true" class="tone-green">是</el-radio>
              <el-radio :value="false" class="tone-red">否</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item v-if="activeData['show-stops'] !== undefined" label="显示间断点">
            <el-radio-group v-model="activeData['show-stops']">
              <el-radio :value="true" class="tone-green">是</el-radio>
              <el-radio :value="false" class="tone-red">否</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item v-if="activeData.range !== undefined" label="范围选择">
            <el-radio-group v-model="activeData.range" @change="rangeChange">
              <el-radio :value="true" class="tone-green">是</el-radio>
              <el-radio :value="false" class="tone-red">否</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item v-if="activeData.border !== undefined && activeData.optionType === 'default'"
                        label="是否带边框">
            <el-radio-group v-model="activeData.border">
              <el-radio :value="true" class="tone-green">是</el-radio>
              <el-radio :value="false" class="tone-red">否</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item v-if="activeData.tag === 'el-color-picker'" label="颜色格式">
            <el-select v-model="activeData['color-format']" placeholder="请选择颜色格式" :style="{ width: '100%' }"
                       @change="colorFormatChange">
              <el-option v-for="(item, index) in colorFormatOptions" :key="index" :label="item.label"
                         :value="item.value"/>
            </el-select>
          </el-form-item>
          <el-form-item v-if="activeData.size !== undefined &&
            (activeData.optionType === 'button' ||
              activeData.border ||
              activeData.tag === 'el-color-picker')" label="选项尺寸">
            <el-radio-group v-model="activeData.size">
              <el-radio-button value="large">
                较大
              </el-radio-button>
              <el-radio-button value="default">
                默认
              </el-radio-button>
              <el-radio-button value="small">
                较小
              </el-radio-button>
            </el-radio-group>
          </el-form-item>
          <el-form-item v-if="activeData['show-word-limit'] !== undefined" label="输入统计">
            <el-radio-group v-model="activeData['show-word-limit']">
              <el-radio :value="true" class="tone-green">是</el-radio>
              <el-radio :value="false" class="tone-red">否</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item v-if="activeData.tag === 'el-input-number'" label="严格步数">
            <el-radio-group v-model="activeData['step-strictly']">
              <el-radio :value="true" class="tone-green">是</el-radio>
              <el-radio :value="false" class="tone-red">否</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item v-if="activeData.tag === 'el-cascader' && activeData.props" label="是否多选">
            <el-radio-group v-model="activeData.props.props.multiple">
              <el-radio :value="true" class="tone-green">是</el-radio>
              <el-radio :value="false" class="tone-red">否</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item v-if="activeData.tag === 'el-cascader'" label="展示全路径">
            <el-radio-group v-model="activeData['show-all-levels']">
              <el-radio :value="true" class="tone-green">是</el-radio>
              <el-radio :value="false" class="tone-red">否</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item v-if="activeData.tag === 'el-cascader'" label="可否筛选">
            <el-radio-group v-model="activeData.filterable">
              <el-radio :value="true" class="tone-green">是</el-radio>
              <el-radio :value="false" class="tone-red">否</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item v-if="activeData.clearable !== undefined" label="能否清空">
            <el-radio-group v-model="activeData.clearable">
              <el-radio :value="true" class="tone-green">是</el-radio>
              <el-radio :value="false" class="tone-red">否</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item v-if="activeData.showTip !== undefined" label="显示提示">
            <el-radio-group v-model="activeData.showTip">
              <el-radio :value="true" class="tone-green">是</el-radio>
              <el-radio :value="false" class="tone-red">否</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item v-if="activeData.multiple !== undefined" label="多选文件">
            <el-radio-group v-model="activeData.multiple">
              <el-radio :value="true" class="tone-green">是</el-radio>
              <el-radio :value="false" class="tone-red">否</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item v-if="activeData['auto-upload'] !== undefined" label="自动上传">
            <el-radio-group v-model="activeData['auto-upload']">
              <el-radio :value="true" class="tone-green">是</el-radio>
              <el-radio :value="false" class="tone-red">否</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item v-if="activeData.readonly !== undefined" label="是否只读">
            <el-radio-group v-model="activeData.readonly">
              <el-radio :value="true" class="tone-green">是</el-radio>
              <el-radio :value="false" class="tone-red">否</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item v-if="activeData.disabled !== undefined" label="是否禁用">
            <el-radio-group v-model="activeData.disabled">
              <el-radio :value="true" class="tone-green">是</el-radio>
              <el-radio :value="false" class="tone-red">否</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item v-if="activeData.tag === 'el-select'" label="是否可搜索">
            <el-radio-group v-model="activeData.filterable">
              <el-radio :value="true" class="tone-green">是</el-radio>
              <el-radio :value="false" class="tone-red">否</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item v-if="activeData.tag === 'el-select'" label="是否多选">
            <el-radio-group v-model="activeData.multiple" @change="multipleChange">
              <el-radio :value="true" class="tone-green">是</el-radio>
              <el-radio :value="false" class="tone-red">否</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item v-if="activeData.required !== undefined" label="是否必填">
            <el-radio-group v-model="activeData.required">
              <el-radio :value="true" class="tone-green">是</el-radio>
              <el-radio :value="false" class="tone-red">否</el-radio>
            </el-radio-group>
          </el-form-item>

          <template v-if="activeData.layoutTree">
            <el-divider>布局结构树</el-divider>
            <el-tree :data="[activeData]" :props="layoutTreeProps" node-key="renderKey" default-expand-all draggable>
              <template #default="{ node, data }">
                <span class="node-label">
                  <svg-icon class="node-icon" :icon-class="data.tagIcon" style="margin-right: 5px;"/>
                  {{ node.label }}
                </span>
              </template>
            </el-tree>
          </template>

          <template v-if="activeData.layout === 'colFormItem'">
            <el-divider>正则校验</el-divider>
            <div v-for="(item, index) in activeData.regList" :key="index" class="reg-item">
              <button type="button" class="close-btn" aria-label="删除校验规则" @click="activeData.regList?.splice(index, 1)">
                <el-icon>
                  <Close/>
                </el-icon>
              </button>
              <el-form-item label="表达式">
                <el-input v-model="item.pattern" placeholder="请输入正则"/>
              </el-form-item>
              <el-form-item label="错误提示" style="margin-bottom:0">
                <el-input v-model="item.message" placeholder="请输入错误提示"/>
              </el-form-item>
            </div>
            <div>
              <el-button icon="CirclePlus" style="margin-left: 0; margin-top: 10px;" type="primary" text bg
                         @click="addReg">
                添加规则
              </el-button>
            </div>
          </template>
        </el-form>
        <!-- 表单属性 -->
        <el-form v-show="currentTab === 'form'" label-width="90px" label-position="top">
          <el-form-item label="表单名">
            <el-input v-model="formConf.formRef" placeholder="请输入表单名（ref）"/>
          </el-form-item>
          <el-form-item label="表单模型">
            <el-input v-model="formConf.formModel" placeholder="请输入数据模型"/>
          </el-form-item>
          <el-form-item label="校验模型">
            <el-input v-model="formConf.formRules" placeholder="请输入校验模型"/>
          </el-form-item>
          <el-form-item label="表单尺寸">
            <el-radio-group v-model="formConf.size">
              <el-radio-button value="large">较大</el-radio-button>
              <el-radio-button value="default">默认</el-radio-button>
              <el-radio-button value="small">较小</el-radio-button>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="标签对齐">
            <el-radio-group v-model="formConf.labelPosition">
              <el-radio-button value="left">左对齐</el-radio-button>
              <el-radio-button value="right">右对齐</el-radio-button>
              <el-radio-button value="top">顶部对齐</el-radio-button>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="标签宽度">
            <el-input-number v-model="formConf.labelWidth" placeholder="标签宽度"/>
          </el-form-item>
          <el-form-item label="栅格间隔">
            <el-input-number v-model="formConf.gutter" :min="0" placeholder="栅格间隔"/>
          </el-form-item>
          <el-form-item label="禁用表单">
            <el-radio-group v-model="formConf.disabled">
              <el-radio :value="true" class="tone-green">是</el-radio>
              <el-radio :value="false" class="tone-red">否</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="表单按钮">
            <el-radio-group v-model="formConf.formBtns">
              <el-radio :value="true" class="tone-green">是</el-radio>
              <el-radio :value="false" class="tone-red">否</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="显示未选中组件边框">
            <el-radio-group v-model="formConf.unFocusedComponentBorder">
              <el-radio :value="true" class="tone-green">是</el-radio>
              <el-radio :value="false" class="tone-red">否</el-radio>
            </el-radio-group>
          </el-form-item>
        </el-form>
      </el-scrollbar>
    </div>
    <icons-dialog v-model="iconsVisible" :current="currentIconModel ? activeData[currentIconModel] : undefined" @select="setIcon"/>
    <tree-node-dialog v-model="dialogVisible" @commit="addNode"/>

  </div>
</template>

<script setup lang="ts">
import draggable from "vuedraggable/dist/vuedraggable.common"
import {isNumberStr} from '@/utils/index'
import IconsDialog from './IconsDialog.vue'
import TreeNodeDialog from './TreeNodeDialog.vue'
import {inputComponents, selectComponents, type FormField, type FormSettings, type FieldOption, type FieldTemplate, type FieldValue} from '@/utils/generator/config'
import type {ComputedRef, Ref, ToRefs, VNode} from 'vue'
import type {RenderContentContext, TreeOptionProps, hType} from 'element-plus/es/components/tree/src/tree.type'

/** 当前编辑的前缀或后缀图标属性。 */
type IconModel = 'prefix-icon' | 'suffix-icon'
/** 属性面板中的下拉选项。 */
type PanelOption = {
  /** 选项显示文本 */
  label: string,
  /** 写入组件属性的值 */
  value: string
}
/** 可以相互切换的组件模板分组。 */
type TagGroup = {
  /** 分组名称 */
  label: string,
  /** 分组中的组件模板 */
  options: FieldTemplate[]
}
/** 右侧属性面板的编辑状态和可选配置。 */
interface PanelState {
  /** 当前页签 */
  currentTab: string
  /** 即将添加树节点的目标列表 */
  currentNode: FieldOption[] | null
  /** 是否显示树节点弹窗 */
  dialogVisible: boolean
  /** 是否显示图标选择弹窗 */
  iconsVisible: boolean
  /**
   * 当前要写入的图标属性。
   *
   * @see {@link IconModel}
   */
  currentIconModel: IconModel | ''
  /** 单日期选择器类型选项 */
  dateTypeOptions: PanelOption[]
  /** 日期区间选择器类型选项 */
  dateRangeTypeOptions: PanelOption[]
  /** 颜色格式选项 */
  colorFormatOptions: PanelOption[]
  /** 容器的水平对齐方式 */
  justifyOptions: PanelOption[]
  /** 布局树使用的节点字段与标签配置 */
  layoutTreeProps: TreeOptionProps
}

/** 各日期与时间选择类型对应的格式。 */
const dateTimeFormat: Record<string, string> = {
  date: 'YYYY-MM-DD',
  week: 'YYYY 第 ww 周',
  month: 'YYYY-MM',
  year: 'YYYY',
  datetime: 'YYYY-MM-DD HH:mm:ss',
  daterange: 'YYYY-MM-DD',
  monthrange: 'YYYY-MM',
  datetimerange: 'YYYY-MM-DD HH:mm:ss'
}
/** 属性面板接收的当前项与表单设置。 */
interface PanelProps {
  /** 是否显示表单项配置 */
  showField: boolean
  /** 画布中选中的表单项 */
  activeData: FormField
  /** 表单全局配置 */
  formConf: FormSettings
}
const props: Readonly<PanelProps> = defineProps<PanelProps>()

const data: PanelState = reactive<PanelState>({
  currentTab: 'field',
  currentNode: null,
  dialogVisible: false,
  iconsVisible: false,
  currentIconModel: '',
  dateTypeOptions: [
    {
      label: '日(date)',
      value: 'date'
    },
    {
      label: '周(week)',
      value: 'week'
    },
    {
      label: '月(month)',
      value: 'month'
    },
    {
      label: '年(year)',
      value: 'year'
    },
    {
      label: '日期时间(datetime)',
      value: 'datetime'
    }
  ],
  dateRangeTypeOptions: [
    {
      label: '日期范围(daterange)',
      value: 'daterange'
    },
    {
      label: '月范围(monthrange)',
      value: 'monthrange'
    },
    {
      label: '日期时间范围(datetimerange)',
      value: 'datetimerange'
    }
  ],
  colorFormatOptions: [
    {
      label: 'hex',
      value: 'hex'
    },
    {
      label: 'rgb',
      value: 'rgb'
    },
    {
      label: 'rgba',
      value: 'rgba'
    },
    {
      label: 'hsv',
      value: 'hsv'
    },
    {
      label: 'hsl',
      value: 'hsl'
    }
  ],
  justifyOptions: [
    {
      label: 'start',
      value: 'start'
    },
    {
      label: 'end',
      value: 'end'
    },
    {
      label: 'center',
      value: 'center'
    },
    {
      label: 'space-around',
      value: 'space-around'
    },
    {
      label: 'space-between',
      value: 'space-between'
    }
  ],
  layoutTreeProps: {
    /**
     * 优先用组件名显示布局树节点，没有组件名时组合标签和绑定字段名。
     *
     * @param data - 布局树对应的表单项
     * @returns 布局树节点标题
     */
    label(data: Pick<FormField, 'componentName' | 'label' | 'vModel'>): string {
      return data.componentName || `${data.label}: ${data.vModel}`
    }
  }
})

const {
  currentTab,
  currentNode,
  dialogVisible,
  iconsVisible,
  currentIconModel,
  dateTypeOptions,
  dateRangeTypeOptions,
  colorFormatOptions,
  justifyOptions,
  layoutTreeProps
}: ToRefs<PanelState> = toRefs<PanelState>(data)

const documentLink: ComputedRef<string> = computed<string>((): string => props.activeData.document || 'https://element-plus.org/zh-CN/guide/installation')

const dateOptions: ComputedRef<PanelOption[]> = computed<PanelOption[]>((): PanelOption[] => {
  if (props.activeData.type !== undefined && props.activeData.tag === 'el-date-picker') {
    if (props.activeData['start-placeholder'] === undefined) {
      return dateTypeOptions.value
    }
    return dateRangeTypeOptions.value
  }
  return []
})

const tagList: Ref<TagGroup[]> = ref<TagGroup[]>([
  {
    label: '输入型组件',
    options: inputComponents
  },
  {
    label: '选择型组件',
    options: selectComponents
  }
])

const emit: (event: 'tag-change', item: FieldTemplate) => void = defineEmits<{
  /** 向画布发送替换当前组件的目标模板 */
  'tag-change': [item: FieldTemplate]
}>()

/** 在当前表单项中追加空的正则校验规则。 */
function addReg(): void {
  if (!props.activeData.regList) {
    props.activeData.regList = []
  }
  props.activeData.regList.push({
    pattern: '',
    message: ''
  })
}

/** 在当前表单项中追加空的下拉选项。 */
function addSelectItem(): void {
  if (!props.activeData.options) {
    props.activeData.options = []
  }
  props.activeData.options.push({
    label: '',
    value: ''
  })
}

/** 打开树节点编辑弹窗，新增节点放入根选项列表。 */
function addTreeItem(): void {
  dialogVisible.value = true
  currentNode.value = props.activeData.options ?? null
}

/**
 * 判断未知树节点的数据是否符合选项结构。
 *
 * @param value - 待检查的节点数据
 * @returns 包含有效标签和值的选项时为 true
 */
function isOption(value: unknown): value is FieldOption {
  return typeof value === 'object' && value !== null
      && 'label' in value && typeof value.label === 'string'
      && 'value' in value && (typeof value.value === 'string' || typeof value.value === 'number')
}

/**
 * 渲染树节点的标签及追加、移除操作。
 *
 * @param h - Vue 虚拟节点创建函数
 * @param context - 包含节点实例和原始选项的渲染参数
 * @returns 当前选项节点的渲染结果
 */
function renderContent(h: hType, {node, data}: RenderContentContext): VNode {
  if (!isOption(data)) return h('span', node.label)
  return h('div', {
    class: "custom-tree-node"
  }, [
    h('span', node.label),
    h('span', {
      class: "node-operation"
    }, [
      h(resolveComponent('el-link'), {
        type: "primary",
        icon: "Plus",
        underline: false,
        // 在所选节点下添加子选项。
        onClick: (): void => {
          append(data)
        }
      }),
      h(resolveComponent('el-link'), {
        type: "danger",
        icon: "Delete",
        underline: false,
        style: "margin-left: 5px;",
        // 从当前层级删除该选项。
        onClick: (): void => {
          remove(node, data)
        }
      })
    ])
  ])
}

/**
 * 选中当前节点的子选项列表并打开新增弹窗。
 *
 * @param data - 准备添加子节点的选项
 */
function append(data: FieldOption): void {
  if (!data.children) {
    data.children = []
  }
  dialogVisible.value = true
  currentNode.value = data.children
}

/**
 * 从父节点的选项列表中删除当前节点。
 *
 * @param node - 树组件中的节点实例
 * @param data - 待删除的选项数据
 */
function remove(node: RenderContentContext['node'], data: FieldOption): void {
  const parent: unknown = node.parent?.data
  const children: FieldOption[] | undefined = Array.isArray(parent) ? parent : isOption(parent) ? parent.children : undefined
  if (!children) return
  const index: number = children.findIndex((child: FieldOption): boolean => child.id === data.id)
  if (index >= 0) children.splice(index, 1)
}

/**
 * 将已确认的新节点写入目标列表。
 *
 * @param data - 新增的树选项
 */
function addNode(data: FieldOption): void {
  if (currentNode.value) {
    currentNode.value.push(data)
  }
}

/**
 * 更新选项值，超长编号和前导零保留原文。
 *
 * @param item - 待编辑的选项
 * @param val - 输入框中的原始值
 */
function setOptionValue(item: FieldOption, val: string): void {
  item.value = isNumberStr(val) ? +val : val
}

/**
 * 将默认值转为输入框文本，数组使用逗号连接。
 *
 * @param val - 组件当前默认值
 * @returns 可供编辑的文本，不支持的类型返回空字符串
 */
function setDefaultValue(val: FieldValue | undefined): string {
  if (Array.isArray(val)) {
    return val.join(',')
  }
  return val == null ? '' : String(val)
}

/**
 * 按当前默认值类型还原输入内容，数组按逗号分割。
 *
 * @param str - 默认值输入框文本
 */
function onDefaultValueInput(str: string): void {
  if (Array.isArray(props.activeData.defaultValue)) {
    // 数组
    props.activeData.defaultValue = str ? str.split(',').map((val: string): number | string => (isNumberStr(val) ? +val : val)) : []
  } else if (['true', 'false'].indexOf(str) > -1) {
    // 布尔
    props.activeData.defaultValue = str === 'true'
  } else {
    // 字符串和数字
    props.activeData.defaultValue = isNumberStr(str) ? +str : str
  }
}

/**
 * 解析开关值中的布尔值和数值并更新对应属性。
 *
 * @param val - 开关取值文本
 * @param name - 目标属性名
 */
function onSwitchValueInput(val: string, name: 'active-value' | 'inactive-value'): void {
  if (['true', 'false'].indexOf(val) > -1) {
    props.activeData[name] = val === 'true'
  } else {
    props.activeData[name] = isNumberStr(val) ? +val : val
  }
}

/**
 * 切换时间格式并清空旧默认值，按周选择时保留日期值格式。
 *
 * @param val - 新的显示格式
 * @param type - 当前日期或时间类型
 */
function setTimeValue(val: string, type?: string): void {
  const valueFormat: string = type === 'week' ? dateTimeFormat.date : val
  props.activeData.defaultValue = null
  props.activeData['value-format'] = valueFormat
  props.activeData.format = val
}

/**
 * 用有效的栅格跨度更新全局表单布局。
 *
 * @param val - 输入的跨度
 */
function spanChange(val: number | number[]): void {
  if (typeof val === "number") props.formConf.span = val
}

/**
 * 根据选择模式将默认值重置为空数组或空字符串。
 *
 * @param val - 是否允许多选
 */
function multipleChange(val: boolean | string | number | undefined): void {
  props.activeData.defaultValue = val ? [] : ''
}

/**
 * 按照切换后的日期类型更新显示和取值格式。
 *
 * @param val - 新的日期选择器类型
 */
function dateTypeChange(val: string): void {
  setTimeValue(dateTimeFormat[val], val)
}

/**
 * 根据滑块模式重建默认值。
 *
 * @param val - 是否使用双端范围
 */
function rangeChange(val: boolean | string | number | undefined): void {
  props.activeData.defaultValue = val ? [props.activeData.min, props.activeData.max] : props.activeData.min
}

/**
 * 启用评分文字时关闭分数显示。
 *
 * @param val - 是否显示评分文字
 */
function rateTextChange(val: boolean | string | number | undefined): void {
  if (val) props.activeData['show-score'] = false
}

/**
 * 启用分数显示时关闭评分文字。
 *
 * @param val - 是否显示评分分数
 */
function rateScoreChange(val: boolean | string | number | undefined): void {
  if (val) props.activeData['show-text'] = false
}

/**
 * 按颜色格式启用透明度选项，清空默认值并重新渲染。
 *
 * @param val - 选中的颜色格式
 */
function colorFormatChange(val: string): void {
  props.activeData.defaultValue = null
  props.activeData['show-alpha'] = val.indexOf('a') > -1
  props.activeData.renderKey = +new Date() // 更新renderKey,重新渲染该组件
}

/**
 * 打开图标选择器并指定目标属性。
 *
 * @param model - 待设置的前缀或后缀图标属性
 */
function openIconsDialog(model: IconModel): void {
  iconsVisible.value = true
  currentIconModel.value = model
}

/**
 * 将所选图标写入当前编辑的属性。
 *
 * @param val - 图标名称
 */
function setIcon(val: string): void {
  if (currentIconModel.value) {
    props.activeData[currentIconModel.value] = val
  }
}

/**
 * 按图标标识查找新的组件模板并通知画布切换。
 *
 * @param tagIcon - 目标组件的模板图标标识
 */
function tagChange(tagIcon: string): void {
  let target: FieldTemplate | undefined
  target = inputComponents.find((item: FieldTemplate): boolean => item.tagIcon === tagIcon)
  if (!target) {
    target = selectComponents.find((item: FieldTemplate): boolean => item.tagIcon === tagIcon)
  }
  if (target) {
    emit('tag-change', target)
  }
}
</script>

<style lang="scss" scoped>
@use '../../../../../shared/platinum';

.right-board {
  width: min(100%, 48rem);
  margin-inline: auto;
  padding: var(--admin-space-3);

  &:deep() {
    .el-tabs__header {
      margin: 0;
    }

    .el-input-group__append .el-button {
      display: inline-flex;
    }
  }

  .field-box {
    position: relative;
    min-inline-size: 0;
    box-sizing: border-box;
    overflow: hidden;
  }

  .el-scrollbar {
    max-height: 68dvh;

    &:deep() {
      .el-scrollbar__view {
        padding: var(--admin-space-4) var(--admin-space-2);
      }

    }
  }
}

.reg-item {
  padding: var(--admin-space-3);
  background: var(--glass-inset);
  border: 1px solid var(--glass-line);
  border-radius: var(--admin-radius);

  .close-btn {
    margin-inline-start: auto;
    display: flex;
    align-items: center;
    justify-content: center;
    width: var(--admin-control-height);
    height: var(--admin-control-height);
    z-index: 1;
    font-size: 12px;
  }
}

.select-item {
  display: flex;
  border: 1px dashed transparent;
  box-sizing: border-box;

  & .el-input + .el-input {
    margin-left: 4px;
  }
}

.select-item + .select-item {
  margin-top: 4px;
}

.select-item.sortable-chosen {
  border: 1px dashed var(--mac-blue);
}

.select-line-icon {
  line-height: 32px;
  font-size: 22px;
  padding: 0 4px;
  color: var(--admin-muted);
}

.option-drag {
  cursor: move;
}

.time-range {
  .el-date-editor {
    width: min(100%, 15rem);
  }

  :deep() {
    .el-icon-time {
      display: none;
    }
  }
}

.close-btn, .document-link {
  cursor: pointer;
  background: transparent;
  border: 0;
  color: var(--admin-danger);

  &:hover { @include platinum.liquid-hover; }
}

.document-link {
  display: inline-flex;
  width: 44px;
  height: 44px;
  justify-content: center;
  align-items: center;
  color: var(--mac-blue);
  font-size: var(--admin-font-lg);
}

.node-label {
  font-size: 14px;
}

.node-icon {
  color: var(--mac-teal);
}

.custom-tree-node {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 14px;
  padding-right: 8px;
}
</style>
