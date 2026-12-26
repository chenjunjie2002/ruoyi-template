import {defineComponent, h, resolveComponent, type PropType, type Slots} from 'vue'
import HolidayDatePicker from '@/components/HolidayDatePicker.vue'
import type {FormField} from './config'

const internal = new Set(['layout', 'prepend', 'append', 'regList', 'tag', 'document', 'changeTag',
    'defaultValue', 'default', 'tagIcon', 'vModel', 'formId', 'renderKey', 'labelWidth', 'span'])

function fieldSlots(field: FormField): Slots {
    const {tag, options = []} = field
    if (tag === 'el-button') return {default: () => [h('span', String(field.default ?? ''))]}
    if (tag === 'el-select') {
        return {default: () => options.map(option => h(resolveComponent('el-option'), option))}
    }
    if (tag === 'el-radio-group' || tag === 'el-checkbox-group') {
        const control = tag.replace('-group', field.optionType === 'button' ? '-button' : '')
        return {
            default: () => options.map(item => h(resolveComponent(control), {
                value: item.value, border: field.border, disabled: item.disabled
            }, () => item.label))
        }
    }
    if (tag === 'el-upload') {
        return {
            default: () => [field['list-type'] === 'picture-card'
                ? h(resolveComponent('el-icon'), {}, () => h(resolveComponent('Plus')))
                : h(resolveComponent('el-button'), {type: 'primary', icon: 'Upload'}, () => field.buttonText)],
            tip: () => field.showTip
                ? [h('div', {class: 'el-upload__tip'}, `只能上传不超过${field.fileSize}${field.sizeUnit}的${field.accept}文件`)]
                : []
        }
    }
    if (tag === 'el-input') {
        return {
            ...(field.prepend ? {prepend: () => [h('span', String(field.prepend))]} : {}),
            ...(field.append ? {append: () => [h('span', String(field.append))]} : {})
        }
    }
    return {}
}

export default defineComponent({
    props: {conf: {type: Object as PropType<FormField>, required: true}},
    inheritAttrs: false,
    setup(props, {attrs}) {
        return () => {
            const field = props.conf
            const bindings = Object.fromEntries(Object.entries(field).filter(([key]) => !internal.has(key)))
            // 设计器仅预览上传控件，不向外部地址发送文件。
            if (field.tag === 'el-upload') bindings['auto-upload'] = false
            const datePicker = field.tag === 'el-date-picker'
                && ['date', 'datetime', 'daterange', 'datetimerange'].includes(field.type ?? '')
            const component = datePicker ? HolidayDatePicker : resolveComponent(field.tag)
            return h(component, {...bindings, ...attrs}, fieldSlots(field))
        }
    }
})
