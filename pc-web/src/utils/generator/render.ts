import {defineComponent, h, resolveComponent, type PropType, type Slots, type VNode, type SetupContext, type Component} from 'vue'
import HolidayDatePicker from '@/components/HolidayDatePicker.vue'
import type {FormField, FieldOption} from './config'

const internal: Set<string> = new Set<string>(['layout', 'prepend', 'append', 'regList', 'tag', 'document', 'changeTag',
    'defaultValue', 'default', 'tagIcon', 'vModel', 'formId', 'renderKey', 'labelWidth', 'span'])

function fieldSlots(field: FormField): Slots {
    const {tag, options = []}: FormField = field
    if (tag === 'el-button') return {default: (): VNode[] => [h('span', String(field.default ?? ''))]}
    if (tag === 'el-select') {
        return {default: (): VNode[] => options.map((option: FieldOption): VNode => h(resolveComponent('el-option'), option))}
    }
    if (tag === 'el-radio-group' || tag === 'el-checkbox-group') {
        const control: string = tag.replace('-group', field.optionType === 'button' ? '-button' : '')
        return {
            default: (): VNode[] => options.map((item: FieldOption): VNode => h(resolveComponent(control), {
                value: item.value, border: field.border, disabled: item.disabled
            }, (): string => item.label))
        }
    }
    if (tag === 'el-upload') {
        return {
            default: (): VNode[] => [field['list-type'] === 'picture-card'
                ? h(resolveComponent('el-icon'), {}, (): VNode => h(resolveComponent('Plus')))
                : h(resolveComponent('el-button'), {type: 'primary', icon: 'Upload'}, (): string | undefined => field.buttonText)],
            tip: (): VNode[] => field.showTip
                ? [h('div', {class: 'el-upload__tip'}, `只能上传不超过${field.fileSize}${field.sizeUnit}的${field.accept}文件`)]
                : []
        }
    }
    if (tag === 'el-input') {
        return {
            ...(field.prepend ? {prepend: (): VNode[] => [h('span', String(field.prepend))]} : {}),
            ...(field.append ? {append: (): VNode[] => [h('span', String(field.append))]} : {})
        }
    }
    return {}
}

export default defineComponent({
    props: {conf: {type: Object as PropType<FormField>, required: true}},
    inheritAttrs: false,
    setup(props: Readonly<{conf: FormField}>, {attrs}: SetupContext): () => VNode {
        return (): VNode => {
            const field: FormField = props.conf
            const bindings: Record<string, unknown> = Object.fromEntries<unknown>(
                Object.entries<unknown>({...field}).filter(([key]: [string, unknown]): boolean => !internal.has(key))
            )
            // 设计器仅预览上传控件，不向外部地址发送文件。
            if (field.tag === 'el-upload') bindings['auto-upload'] = false
            const datePicker: boolean = field.tag === 'el-date-picker'
                && ['date', 'datetime', 'daterange', 'datetimerange'].includes(field.type ?? '')
            if (!field.tag) return h('span')
            const component: Component | string = datePicker ? HolidayDatePicker : resolveComponent(field.tag)
            return h(component, {...bindings, ...attrs}, fieldSlots(field))
        }
    }
})
