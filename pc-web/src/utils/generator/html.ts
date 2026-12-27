/* eslint-disable max-len */
import {trigger, type FormConfig, type FormField, type OutputType} from './config'

interface FieldAttributes {
    vModel: string
    clearable: string
    placeholder: string
    width: string
    disabled: string
}

let confGlobal: FormConfig
let someSpanIsNot24: boolean

export function dialogWrapper(str: string): string {
    return `<el-dialog v-model="dialogVisible" @close="onClose" title="表单">
    ${str}
    <template #footer>
      <el-button @click="close">取消</el-button>
	  <el-button type="primary" @click="handleConfirm">确定</el-button>
    </template>
  </el-dialog>`
}

export function vueTemplate(str: string): string {
    return `<template>
    <div class="app-container">
      ${str}
    </div>
  </template>`
}

export function vueScript(str: string): string {
    return `<script setup lang="ts">
${str}
</script>`
}

export function cssStyle(cssStr: string): string {
    return `<style>
    ${cssStr}
  </style>`
}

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
function colWrapper(element: FormField, str: string): string {
    if (someSpanIsNot24 || element.span !== 24) {
        return `<el-col :span="${element.span}">
      ${str}
    </el-col>`
    }
    return str
}

const layouts: Record<FormField['layout'], (element: FormField) => string> = {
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

const tags: Record<string, (element: FormField) => string> = {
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
    'el-radio-group': (el: FormField): string => {
        const {disabled, vModel}: FieldAttributes = attrBuilder(el)
        const size: string = `size="${el.size}"`
        let child: string = buildElRadioGroupChild(el)

        if (child) child = `\n${child}\n` // 换行
        return `<${el.tag} ${vModel} ${size} ${disabled}>${child}</${el.tag}>`
    },
    'el-checkbox-group': (el: FormField): string => {
        const {disabled, vModel}: FieldAttributes = attrBuilder(el)
        const size: string = `size="${el.size}"`
        const min: string = el.min ? `:min="${el.min}"` : ''
        const max: string = el.max ? `:max="${el.max}"` : ''
        let child: string = buildElCheckboxGroupChild(el)

        if (child) child = `\n${child}\n` // 换行
        return `<${el.tag} ${vModel} ${min} ${max} ${size} ${disabled}>${child}</${el.tag}>`
    },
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
    'el-slider': (el: FormField): string => {
        const {disabled, vModel}: FieldAttributes = attrBuilder(el)
        const min: string = el.min ? `:min='${el.min}'` : ''
        const max: string = el.max ? `:max='${el.max}'` : ''
        const step: string = el.step ? `:step='${el.step}'` : ''
        const range: string = el.range ? 'range' : ''
        const showStops: string = el['show-stops'] ? `:show-stops="${el['show-stops']}"` : ''

        return `<${el.tag} ${min} ${max} ${step} ${vModel} ${range} ${showStops} ${disabled}></${el.tag}>`
    },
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
    'el-rate': (el: FormField): string => {
        const {disabled, vModel}: FieldAttributes = attrBuilder(el)
        const max: string = el.max ? `:max='${el.max}'` : ''
        const allowHalf: string = el['allow-half'] ? 'allow-half' : ''
        const showText: string = el['show-text'] ? 'show-text' : ''
        const showScore: string = el['show-score'] ? 'show-score' : ''

        return `<${el.tag} ${vModel} ${max} ${allowHalf} ${showText} ${showScore} ${disabled}></${el.tag}>`
    },
    'el-color-picker': (el: FormField): string => {
        const {disabled, vModel}: FieldAttributes = attrBuilder(el)
        const size: string = `size="${el.size}"`
        const showAlpha: string = el['show-alpha'] ? 'show-alpha' : ''
        const colorFormat: string = el['color-format'] ? `color-format="${el['color-format']}"` : ''

        return `<${el.tag} ${vModel} ${size} ${showAlpha} ${colorFormat} ${disabled}></${el.tag}>`
    },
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
function buildElButtonChild(conf: FormField): string {
    const children: string[] = []
    if (conf.default) {
        children.push(conf.default)
    }
    return children.join('\n')
}

// el-input innerHTML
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

function buildElSelectChild(conf: FormField): string {
    const children: string[] = []
    if (conf.options && conf.options.length) {
        children.push(`<el-option v-for="(item, index) in ${conf.vModel}Options" :key="index" :label="item.label" :value="item.value" :disabled="item.disabled"></el-option>`)
    }
    return children.join('\n')
}

function buildElRadioGroupChild(conf: FormField): string {
    const children: string[] = []
    if (conf.options && conf.options.length) {
        const tag: string = conf.optionType === 'button' ? 'el-radio-button' : 'el-radio'
        const border: string = conf.border ? 'border' : ''
        children.push(`<${tag} v-for="(item, index) in ${conf.vModel}Options" :key="index" :value="item.value" :disabled="item.disabled" ${border}>{{item.label}}</${tag}>`)
    }
    return children.join('\n')
}

function buildElCheckboxGroupChild(conf: FormField): string {
    const children: string[] = []
    if (conf.options && conf.options.length) {
        const tag: string = conf.optionType === 'button' ? 'el-checkbox-button' : 'el-checkbox'
        const border: string = conf.border ? 'border' : ''
        children.push(`<${tag} v-for="(item, index) in ${conf.vModel}Options" :key="index" :value="item.value" :disabled="item.disabled" ${border}>{{item.label}}</${tag}>`)
    }
    return children.join('\n')
}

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
