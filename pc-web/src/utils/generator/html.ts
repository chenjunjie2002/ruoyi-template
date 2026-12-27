/* eslint-disable max-len */
import {trigger, type FormConfig, type FormField, type OutputType} from './config'

/** 可直接拼入模板标签的控件属性片段。 */
interface FieldAttributes {
    /** 双向绑定属性片段 */
    vModel: string
    /** 清空按钮属性片段 */
    clearable: string
    /** 占位提示属性片段 */
    placeholder: string
    /** 控件宽度样式片段 */
    width: string
    /** 禁用状态属性片段 */
    disabled: string
}

let confGlobal: FormConfig
let someSpanIsNot24: boolean

/**
 * 为生成的表单添加弹窗容器和确认、取消按钮。
 *
 * @param str - 表单模板
 * @returns 弹窗模板片段
 */
export function dialogWrapper(str: string): string {
    return `<el-dialog v-model="dialogVisible" @close="onClose" title="表单">
    ${str}
    <template #footer>
      <el-button @click="close">取消</el-button>
	  <el-button type="primary" @click="handleConfirm">确定</el-button>
    </template>
  </el-dialog>`
}

/**
 * 将组件主体包装为 Vue 模板块。
 *
 * @param str - 组件内部的模板文本
 * @returns 完整模板块
 */
export function vueTemplate(str: string): string {
    return `<template>
    <div class="app-container">
      ${str}
    </div>
  </template>`
}

/**
 * 将生成的脚本包装为 TypeScript 脚本块。
 *
 * @param str - 生成的脚本主体
 * @returns 可写入 Vue 组件的脚本块
 */
export function vueScript(str: string): string {
    return `<script setup lang="ts">
${str}
</script>`
}

/**
 * 将 CSS 片段包装成组件样式块。
 *
 * @param cssStr - 组件依赖的样式文本
 * @returns 完整样式块
 */
export function cssStyle(cssStr: string): string {
    return `<style>
    ${cssStr}
  </style>`
}

/**
 * 组装表单绑定、标签布局与内部字段模板。
 *
 * @param conf - 表单配置
 * @param child - 按布局生成的字段模板
 * @param type - 输出形式
 * @returns 带表单容器的模板片段
 */
function buildFormTemplate(conf: FormConfig, child: string, type: OutputType): string {
    let labelPosition: string = ''
    if (conf.labelPosition !== 'right') {
        labelPosition = `label-position="${conf.labelPosition}"`
    }
    const disabled: string = conf.disabled ? `:disabled="${conf.disabled}"` : ''
    let str: string = `<el-form ref="${conf.formRef}" :model="${conf.formModel}" :rules="${conf.formRules}" size="${conf.size}" ${disabled} label-width="${conf.labelWidth}px" ${labelPosition}>
      ${child}
      ${buildFromBtns(conf, type)}
    </el-form>`
    if (someSpanIsNot24) {
        str = `<el-row :gutter="${conf.gutter}">
        ${str}
      </el-row>`
    }
    return str
}

/**
 * 根据表单设置及弹窗模式决定是否生成行内操作按钮。
 *
 * @param conf - 表单配置
 * @param type - 输出形式
 * @returns 操作按钮模板，不适用时为空字符串
 */
function buildFromBtns(conf: FormConfig, type: OutputType): string {
    let str: string = ''
    if (conf.formBtns && type === 'file') {
        str = `<el-form-item>
          <el-button type="primary" @click="submitForm">提交</el-button>
          <el-button @click="resetForm">重置</el-button>
        </el-form-item>`
        if (someSpanIsNot24) {
            str = `<el-col :span="24">
          ${str}
        </el-col>`
        }
    }
    return str
}

// span不为24的用el-col包裹
/**
 * 按栅格布局需要为控件添加列容器。
 *
 * @param element - 字段的栅格配置
 * @param str - 待包装的控件模板
 * @returns 包装后的列模板或原始模板
 */
function colWrapper(element: FormField, str: string): string {
    if (someSpanIsNot24 || element.span !== 24) {
        return `<el-col :span="${element.span}">
      ${str}
    </el-col>`
    }
    return str
}

/** 表单设计器不同布局的模板生成器。 */
const layouts: Record<FormField['layout'], (element: FormField) => string> = {
    /**
     * 按列布局生成表单项，处理标签宽度和必填标识。
     *
     * @param element - 表单字段及布局配置
     * @returns 列布局的表单项模板
     */
    colFormItem(element: FormField): string {
        let labelWidth: string = ''
        if (element.labelWidth && element.labelWidth !== confGlobal.labelWidth) {
            labelWidth = `label-width="${element.labelWidth}px"`
        }
        const required: string = (!element.tag || !trigger[element.tag]) && element.required ? 'required' : ''
        const tagDom: string | null = element.tag ? tags[element.tag]?.(element) ?? null : null
        let str: string = `<el-form-item ${labelWidth} label="${element.label}" prop="${element.vModel}" ${required}>
        ${tagDom}
      </el-form-item>`
        str = colWrapper(element, str)
        return str
    },
    /**
     * 按行布局递归生成子字段，保留间距与对齐规则。
     *
     * @param element - 行布局及子字段配置
     * @returns 含子控件的行布局模板
     */
    rowFormItem(element: FormField): string {
        const type: string = element.type === 'default' ? '' : `type="${element.type}"`
        const justify: string = element.type === 'default' ? '' : `justify="${element.justify}"`
        const align: string = element.type === 'default' ? '' : `align="${element.align}"`
        const gutter: string = element.gutter ? `:gutter="${element.gutter}"` : ''
        const children: string[] = (element.children ?? []).map((el: FormField): string => layouts[el.layout](el))
        let str: string = `<el-row ${type} ${justify} ${align} ${gutter}>
      ${children.join('\n')}
    </el-row>`
        str = colWrapper(element, str)
        return str
    }
}

/** 按组件标签选择对应的表单 HTML 生成器。 */
const tags: Record<string, (element: FormField) => string> = {
    /**
     * 生成带类型、尺寸和图标的按钮的模板。
     *
     * @param el - 设计器中的控件配置
     * @returns 对应的组件模板文本
     */
    'el-button': (el: FormField): string => {
        const {
            disabled
        }: FieldAttributes = attrBuilder(el)
        const type: string = el.type ? `type="${el.type}"` : ''
        const icon: string = el.icon ? `icon="${el.icon}"` : ''
        const size: string = el.size ? `size="${el.size}"` : ''
        let child: string = buildElButtonChild(el)

        if (child) child = `\n${child}\n` // 换行
        return `<${el.tag} ${type} ${icon} ${size} ${disabled}>${child}</${el.tag}>`
    },
    /**
     * 生成文本输入框及其前后缀的模板。
     *
     * @param el - 设计器中的控件配置
     * @returns 对应的组件模板文本
     */
    'el-input': (el: FormField): string => {
        const {
            disabled, vModel, clearable, placeholder, width
        }: FieldAttributes = attrBuilder(el)
        const maxlength: string = el.maxlength ? `:maxlength="${el.maxlength}"` : ''
        const showWordLimit: string = el['show-word-limit'] ? 'show-word-limit' : ''
        const readonly: string = el.readonly ? 'readonly' : ''
        const prefixIcon: string = el['prefix-icon'] ? `prefix-icon='${el['prefix-icon']}'` : ''
        const suffixIcon: string = el['suffix-icon'] ? `suffix-icon='${el['suffix-icon']}'` : ''
        const showPassword: string = el['show-password'] ? 'show-password' : ''
        const type: string = el.type ? `type="${el.type}"` : ''
        const autosize: string = el.autosize && el.autosize.minRows
            ? `:autosize="{minRows: ${el.autosize.minRows}, maxRows: ${el.autosize.maxRows}}"`
            : ''
        let child: string = buildElInputChild(el)

        if (child) child = `\n${child}\n` // 换行
        return `<${el.tag} ${vModel} ${type} ${placeholder} ${maxlength} ${showWordLimit} ${readonly} ${disabled} ${clearable} ${prefixIcon} ${suffixIcon} ${showPassword} ${autosize} ${width}>${child}</${el.tag}>`
    },
    /**
     * 生成带步长和数值范围的数字输入框的模板。
     *
     * @param el - 设计器中的控件配置
     * @returns 对应的组件模板文本
     */
    'el-input-number': (el: FormField): string => {
        const {disabled, vModel, placeholder}: FieldAttributes = attrBuilder(el)
        const controlsPosition: string = el['controls-position'] ? `controls-position=${el['controls-position']}` : ''
        const min: string = el.min ? `:min='${el.min}'` : ''
        const max: string = el.max ? `:max='${el.max}'` : ''
        const step: string = el.step ? `:step='${el.step}'` : ''
        const stepStrictly: string = el['step-strictly'] ? 'step-strictly' : ''
        const precision: string = el.precision ? `:precision='${el.precision}'` : ''

        return `<${el.tag} ${vModel} ${placeholder} ${step} ${stepStrictly} ${precision} ${controlsPosition} ${min} ${max} ${disabled}></${el.tag}>`
    },
    /**
     * 生成下拉列表及其选项的模板。
     *
     * @param el - 设计器中的控件配置
     * @returns 对应的组件模板文本
     */
    'el-select': (el: FormField): string => {
        const {
            disabled, vModel, clearable, placeholder, width
        }: FieldAttributes = attrBuilder(el)
        const filterable: string = el.filterable ? 'filterable' : ''
        const multiple: string = el.multiple ? 'multiple' : ''
        let child: string = buildElSelectChild(el)

        if (child) child = `\n${child}\n` // 换行
        return `<${el.tag} ${vModel} ${placeholder} ${disabled} ${multiple} ${filterable} ${clearable} ${width}>${child}</${el.tag}>`
    },
    /**
     * 生成单选组及其选项的模板。
     *
     * @param el - 设计器中的控件配置
     * @returns 对应的组件模板文本
     */
    'el-radio-group': (el: FormField): string => {
        const {disabled, vModel}: FieldAttributes = attrBuilder(el)
        const size: string = `size="${el.size}"`
        let child: string = buildElRadioGroupChild(el)

        if (child) child = `\n${child}\n` // 换行
        return `<${el.tag} ${vModel} ${size} ${disabled}>${child}</${el.tag}>`
    },
    /**
     * 生成多选组及其选项的模板。
     *
     * @param el - 设计器中的控件配置
     * @returns 对应的组件模板文本
     */
    'el-checkbox-group': (el: FormField): string => {
        const {disabled, vModel}: FieldAttributes = attrBuilder(el)
        const size: string = `size="${el.size}"`
        const min: string = el.min ? `:min="${el.min}"` : ''
        const max: string = el.max ? `:max="${el.max}"` : ''
        let child: string = buildElCheckboxGroupChild(el)

        if (child) child = `\n${child}\n` // 换行
        return `<${el.tag} ${vModel} ${min} ${max} ${size} ${disabled}>${child}</${el.tag}>`
    },
    /**
     * 生成带开关状态值的切换控件的模板。
     *
     * @param el - 设计器中的控件配置
     * @returns 对应的组件模板文本
     */
    'el-switch': (el: FormField): string => {
        const {disabled, vModel}: FieldAttributes = attrBuilder(el)
        const activeText: string = el['active-text'] ? `active-text="${el['active-text']}"` : ''
        const inactiveText: string = el['inactive-text'] ? `inactive-text="${el['inactive-text']}"` : ''
        const activeColor: string = el['active-color'] ? `active-color="${el['active-color']}"` : ''
        const inactiveColor: string = el['inactive-color'] ? `inactive-color="${el['inactive-color']}"` : ''
        const activeValue: string = el['active-value'] !== true ? `:active-value='${JSON.stringify(el['active-value'])}'` : ''
        const inactiveValue: string = el['inactive-value'] !== false ? `:inactive-value='${JSON.stringify(el['inactive-value'])}'` : ''

        return `<${el.tag} ${vModel} ${activeText} ${inactiveText} ${activeColor} ${inactiveColor} ${activeValue} ${inactiveValue} ${disabled}></${el.tag}>`
    },
    /**
     * 生成级联选择器及其选项绑定的模板。
     *
     * @param el - 设计器中的控件配置
     * @returns 对应的组件模板文本
     */
    'el-cascader': (el: FormField): string => {
        const {
            disabled, vModel, clearable, placeholder, width
        }: FieldAttributes = attrBuilder(el)
        const options: string = el.options ? `:options="${el.vModel}Options"` : ''
        const props: string = el.props ? `:props="${el.vModel}Props"` : ''
        const showAllLevels: string = el['show-all-levels'] ? '' : ':show-all-levels="false"'
        const filterable: string = el.filterable ? 'filterable' : ''
        const separator: string = el.separator === '/' ? '' : `separator="${el.separator}"`

        return `<${el.tag} ${vModel} ${options} ${props} ${width} ${showAllLevels} ${placeholder} ${separator} ${filterable} ${clearable} ${disabled}></${el.tag}>`
    },
    /**
     * 生成滑块及其取值范围的模板。
     *
     * @param el - 设计器中的控件配置
     * @returns 对应的组件模板文本
     */
    'el-slider': (el: FormField): string => {
        const {disabled, vModel}: FieldAttributes = attrBuilder(el)
        const min: string = el.min ? `:min='${el.min}'` : ''
        const max: string = el.max ? `:max='${el.max}'` : ''
        const step: string = el.step ? `:step='${el.step}'` : ''
        const range: string = el.range ? 'range' : ''
        const showStops: string = el['show-stops'] ? `:show-stops="${el['show-stops']}"` : ''

        return `<${el.tag} ${min} ${max} ${step} ${vModel} ${range} ${showStops} ${disabled}></${el.tag}>`
    },
    /**
     * 生成时间选择器的模板。
     *
     * @param el - 设计器中的控件配置
     * @returns 对应的组件模板文本
     */
    'el-time-picker': (el: FormField): string => {
        const {
            disabled, vModel, clearable, placeholder, width
        }: FieldAttributes = attrBuilder(el)
        const startPlaceholder: string = el['start-placeholder'] ? `start-placeholder="${el['start-placeholder']}"` : ''
        const endPlaceholder: string = el['end-placeholder'] ? `end-placeholder="${el['end-placeholder']}"` : ''
        const rangeSeparator: string = el['range-separator'] ? `range-separator="${el['range-separator']}"` : ''
        const isRange: string = el['is-range'] ? 'is-range' : ''
        const format: string = el.format ? `format="${el.format}"` : ''
        const valueFormat: string = el['value-format'] ? `value-format="${el['value-format']}"` : ''
        const pickerOptions: string = el['picker-options'] ? `:picker-options='${JSON.stringify(el['picker-options'])}'` : ''

        return `<${el.tag} ${vModel} ${isRange} ${format} ${valueFormat} ${pickerOptions} ${width} ${placeholder} ${startPlaceholder} ${endPlaceholder} ${rangeSeparator} ${clearable} ${disabled}></${el.tag}>`
    },
    /**
     * 生成日期或区间选择器的模板。
     *
     * @param el - 设计器中的控件配置
     * @returns 对应的组件模板文本
     */
    'el-date-picker': (el: FormField): string => {
        const {
            disabled, vModel, clearable, placeholder, width
        }: FieldAttributes = attrBuilder(el)
        const startPlaceholder: string = el['start-placeholder'] ? `start-placeholder="${el['start-placeholder']}"` : ''
        const endPlaceholder: string = el['end-placeholder'] ? `end-placeholder="${el['end-placeholder']}"` : ''
        const rangeSeparator: string = el['range-separator'] ? `range-separator="${el['range-separator']}"` : ''
        const format: string = el.format ? `format="${el.format}"` : ''
        const valueFormat: string = el['value-format'] ? `value-format="${el['value-format']}"` : ''
        const type: string = el.type === 'date' ? '' : `type="${el.type}"`
        const readonly: string = el.readonly ? 'readonly' : ''

        return `<${el.tag} ${type} ${vModel} ${format} ${valueFormat} ${width} ${placeholder} ${startPlaceholder} ${endPlaceholder} ${rangeSeparator} ${clearable} ${readonly} ${disabled}></${el.tag}>`
    },
    /**
     * 生成评分控件的模板。
     *
     * @param el - 设计器中的控件配置
     * @returns 对应的组件模板文本
     */
    'el-rate': (el: FormField): string => {
        const {disabled, vModel}: FieldAttributes = attrBuilder(el)
        const max: string = el.max ? `:max='${el.max}'` : ''
        const allowHalf: string = el['allow-half'] ? 'allow-half' : ''
        const showText: string = el['show-text'] ? 'show-text' : ''
        const showScore: string = el['show-score'] ? 'show-score' : ''

        return `<${el.tag} ${vModel} ${max} ${allowHalf} ${showText} ${showScore} ${disabled}></${el.tag}>`
    },
    /**
     * 生成颜色选择器的模板。
     *
     * @param el - 设计器中的控件配置
     * @returns 对应的组件模板文本
     */
    'el-color-picker': (el: FormField): string => {
        const {disabled, vModel}: FieldAttributes = attrBuilder(el)
        const size: string = `size="${el.size}"`
        const showAlpha: string = el['show-alpha'] ? 'show-alpha' : ''
        const colorFormat: string = el['color-format'] ? `color-format="${el['color-format']}"` : ''

        return `<${el.tag} ${vModel} ${size} ${showAlpha} ${colorFormat} ${disabled}></${el.tag}>`
    },
    /**
     * 生成文件上传控件和提示信息的模板。
     *
     * @param el - 设计器中的控件配置
     * @returns 对应的组件模板文本
     */
    'el-upload': (el: FormField): string => {
        const disabled: string = el.disabled ? ':disabled=\'true\'' : ''
        const action: string = el.action ? `:action="${el.vModel}Action"` : ':http-request="uploadFile"'
        const multiple: string = el.multiple ? 'multiple' : ''
        const listType: string = el['list-type'] !== 'text' ? `list-type="${el['list-type']}"` : ''
        const accept: string = el.accept ? `accept="${el.accept}"` : ''
        const name: string = el.name !== 'file' ? `name="${el.name}"` : ''
        const autoUpload: string = el['auto-upload'] === false ? ':auto-upload="false"' : ''
        const beforeUpload: string = el.fileSize || el.accept ? `:before-upload="${el.vModel}BeforeUpload"` : ''
        const fileList: string = `v-model:file-list="${confGlobal.formModel}.${el.vModel}"`
        const ref: string = el['auto-upload'] === false ? `ref="${el.vModel}Upload"` : ''
        let child: string = buildElUploadChild(el)

        if (child) child = `\n${child}\n` // 换行
        return `<${el.tag} ${ref} ${fileList} ${action} ${autoUpload} ${multiple} ${beforeUpload} ${listType} ${accept} ${name} ${disabled}>${child}</${el.tag}>`
    }
}

/**
 * 提取各控件共用的绑定、占位和禁用属性。
 *
 * @param el - 当前表单字段
 * @returns 可直接拼入组件标签的属性片段
 */
function attrBuilder(el: FormField): FieldAttributes {
    return {
        vModel: `v-model="${confGlobal.formModel}.${el.vModel}"`,
        clearable: el.clearable ? 'clearable' : '',
        placeholder: el.placeholder ? `placeholder="${el.placeholder}"` : '',
        width: el.style && el.style.width ? ':style="{width: \'100%\'}"' : '',
        disabled: el.disabled ? ':disabled=\'true\'' : ''
    }
}

// el-buttin 子级
/**
 * 生成按钮的默认插槽内容。
 *
 * @param conf - 按钮配置
 * @returns 按钮内部文本
 */
function buildElButtonChild(conf: FormField): string {
    const children: string[] = []
    if (conf.default) {
        children.push(conf.default)
    }
    return children.join('\n')
}

// el-input innerHTML
/**
 * 生成输入框前置和后置插槽。
 *
 * @param conf - 输入框配置
 * @returns 输入框子模板，无附加内容时为空
 */
function buildElInputChild(conf: FormField): string {
    const children: string[] = []
    if (conf.prepend) {
        children.push(`<template #prepend>${conf.prepend}</template>`)
    }
    if (conf.append) {
        children.push(`<template #append>${conf.append}</template>`)
    }
    return children.join('\n')
}

/**
 * 根据字段的选项数据生成下拉项。
 *
 * @param conf - 下拉框配置
 * @returns 下拉选择器的选项模板
 */
function buildElSelectChild(conf: FormField): string {
    const children: string[] = []
    if (conf.options && conf.options.length) {
        children.push(`<el-option v-for="(item, index) in ${conf.vModel}Options" :key="index" :label="item.label" :value="item.value" :disabled="item.disabled"></el-option>`)
    }
    return children.join('\n')
}

/**
 * 按选项样式生成普通或按钮式单选项。
 *
 * @param conf - 单选组配置
 * @returns 单选子组件模板
 */
function buildElRadioGroupChild(conf: FormField): string {
    const children: string[] = []
    if (conf.options && conf.options.length) {
        const tag: string = conf.optionType === 'button' ? 'el-radio-button' : 'el-radio'
        const border: string = conf.border ? 'border' : ''
        children.push(`<${tag} v-for="(item, index) in ${conf.vModel}Options" :key="index" :value="item.value" :disabled="item.disabled" ${border}>{{item.label}}</${tag}>`)
    }
    return children.join('\n')
}

/**
 * 按选项样式生成普通或按钮式多选项。
 *
 * @param conf - 多选组配置
 * @returns 多选子组件模板
 */
function buildElCheckboxGroupChild(conf: FormField): string {
    const children: string[] = []
    if (conf.options && conf.options.length) {
        const tag: string = conf.optionType === 'button' ? 'el-checkbox-button' : 'el-checkbox'
        const border: string = conf.border ? 'border' : ''
        children.push(`<${tag} v-for="(item, index) in ${conf.vModel}Options" :key="index" :value="item.value" :disabled="item.disabled" ${border}>{{item.label}}</${tag}>`)
    }
    return children.join('\n')
}

/**
 * 生成上传按钮或图片入口以及可选的文件限制提示。
 *
 * @param conf - 上传控件配置
 * @returns 上传控件内部模板
 */
function buildElUploadChild(conf: FormField): string {
    const list: string[] = []
    if (conf['list-type'] === 'picture-card') list.push('<el-icon><Plus/></el-icon>')
    else list.push(`<el-button size="small" type="primary" icon="Upload">${conf.buttonText}</el-button>`)
    if (conf.showTip) list.push(`<template #tip><div class="el-upload__tip">只能上传不超过 ${conf.fileSize}${conf.sizeUnit} 的${conf.accept}文件</div></template>`)
    if (conf['auto-upload'] === false) {
        list[0] = `<template #trigger>${list[0]}</template>`
        list.push(`<el-button @click="${conf.vModel}Upload?.submit()">上传</el-button>`)
    }
    return list.join('\n')
}

/**
 * 根据字段树与输出形式生成 Vue 表单模板主体。
 *
 * @param conf - 完整表单配置
 * @param type - 目标输出形式
 * @returns 独立表单或弹窗表单的模板内容
 */
export function makeUpHtml(conf: FormConfig, type: OutputType): string {
    const htmlList: string[] = []
    confGlobal = conf
    someSpanIsNot24 = conf.fields.some((item: FormField): boolean => item.span !== 24)
    conf.fields.forEach((el: FormField): void => {
        htmlList.push(layouts[el.layout](el))
    })
    const htmlStr: string = htmlList.join('\n')

    let temp: string = buildFormTemplate(conf, htmlStr, type)
    if (type === 'dialog') {
        temp = dialogWrapper(temp)
    }
    return temp
}
