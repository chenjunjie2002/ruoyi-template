import type {FormField} from './config'

/** 表单设计器初次打开时的默认字段。 */
export const drawingDefaultValue: FormField[] = []

/**
 * 当默认画布为空时放入带长度和格式校验的手机号码输入框。
 */
export function initDrawingDefaultValue(): void {
    if (drawingDefaultValue.length === 0) {
        drawingDefaultValue.push({
            layout: 'colFormItem',
            tagIcon: 'input',
            label: '手机号',
            vModel: 'mobile',
            formId: 6,
            tag: 'el-input',
            placeholder: '请输入手机号',
            defaultValue: '',
            span: 24,
            style: {width: '100%'},
            clearable: true,
            prepend: '',
            append: '',
            'prefix-icon': 'Cellphone',
            'suffix-icon': '',
            maxlength: 11,
            'show-word-limit': true,
            readonly: false,
            disabled: false,
            required: true,
            changeTag: true,
            regList: [{
                pattern: '/^1(3|4|5|7|8|9)\\d{9}$/',
                message: '手机号格式错误'
            }]
        })
    }
}

/**
 * 就地清空表单设计器的默认画布。
 */
export function cleanDrawingDefaultValue(): void {
    drawingDefaultValue.splice(0, drawingDefaultValue.length)
}
