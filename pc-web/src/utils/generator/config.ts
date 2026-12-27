/** 设计器生成表单时共用的布局、数据绑定和校验配置。 */
export interface FormSettings {
    /** 表单组件的模板引用变量名 */
    formRef: string
    /** 绑定表单数据的变量名 */
    formModel: string
    /**
     * 控件尺寸，default 默认，small 小型，large 大型
     *
     * @see {@link formConf}
     */
    size: 'default' | 'small' | 'large'
    /**
     * 标签位置，left 靠左，right 靠右，top 顶部
     *
     * @see {@link formConf}
     */
    labelPosition: 'left' | 'right' | 'top'
    /** 默认标签宽度，单位为像素 */
    labelWidth: number
    /** 表单校验规则的变量名 */
    formRules: string
    /** 栅格列间距，单位为像素 */
    gutter: number
    /** 是否禁用整个表单 */
    disabled: boolean
    /** 新字段默认占据的栅格列数 */
    span: number
    /** 是否生成表单操作按钮 */
    formBtns: boolean
    /** 是否显示未选中组件的边框 */
    unFocusedComponentBorder?: boolean
}

/** 表单设计器默认布局、标签与交互配置。 */
export const formConf: FormSettings = {
    formRef: 'formRef',
    formModel: 'formData',
    size: 'default',
    labelPosition: 'right',
    labelWidth: 100,
    formRules: 'rules',
    gutter: 15,
    disabled: false,
    span: 24,
    formBtns: true,
}

/** 下拉框、单复选组和级联选择等控件共用的选项。 */
export interface FieldOption {
    /** 设计器中的选项编号 */
    id?: number
    /** 选项显示名称 */
    label: string
    /** 选中后绑定的值 */
    value: string | number
    /** 是否禁止选择 */
    disabled?: boolean
    /** 级联选项的下一层选项 */
    children?: FieldOption[]
}

/** 表单生成器支持的初始字段值，可为单值、空值或多选数组。 */
export type FieldValue = string | number | boolean | null | (string | number | undefined)[]
/** 设计器组件面板提供的初始配置，各控件仅使用适用的字段。 */
export interface FieldTemplate {
    /**
     * 渲染和生成代码所用的组件标签名
     *
     * @see [tags](html.ts)
     */
    tag?: string
    /** 设计器组件列表中的图标标识 */
    tagIcon: string
    /**
     * 布局类型，rowFormItem 为行容器，colFormItem 为列内表单项
     *
     * @see [layouts](html.ts)
     */
    layout?: 'rowFormItem' | 'colFormItem'
    /** 是否使用布局树管理子组件 */
    layoutTree?: boolean
    /** 在设计器中识别容器的名称 */
    componentName?: string
    /** 占据的栅格列数 */
    span?: number
    /** 当前字段单独指定的标签宽度 */
    labelWidth?: number | string | null
    /** 是否生成必填校验 */
    required?: boolean
    /** 行内子元素的列间距 */
    gutter?: number
    /** 行内子项沿主轴的排列方式 */
    justify?: string
    /** 行内子项沿交叉轴的对齐方式 */
    align?: string
    /** 组件附加的样式类名 */
    class?: string
    /** 表单项显示名称 */
    label?: string
    /** 绑定到表单数据模型的字段名 */
    vModel?: string
    /** 当前组件的类型属性，如输入框类型或日期选择方式 */
    type?: string
    /** 默认插槽显示文本 */
    default?: string
    /** 初次渲染和表单重置时使用的字段值 */
    defaultValue?: FieldValue
    /** 控件的内联样式 */
    style?: {
        /** 控件宽度，包含 CSS 单位 */
        width?: string
    }
    /** 未输入或选择时展示的提示 */
    placeholder?: string
    /** 多行输入框自动伸缩的行数范围 */
    autosize?: {
        /** 最少展示的文本行数 */
        minRows: number,
        /** 最多展示的文本行数 */
        maxRows: number
    }
    /** 行容器中按顺序排列的子字段 */
    children?: FormField[]
    /** 额外的正则校验规则 */
    regList?: {
        /** 生成校验规则所需的正则表达式文本 */
        pattern: string,
        /** 正则校验失败的提示 */
        message: string
    }[]
    /** 控件可选项或级联选项树 */
    options?: FieldOption[]
    /** 级联选择器的选项配置 */
    props?: {
        /** 级联选择器的选项配置 */
        props: {
            /** 是否允许多选或选择多个文件 */
            multiple: boolean
        }
    }
    /** 上传控件的提交地址 */
    action?: string
    /**
     * 文件大小限制的单位，支持 KB、MB 或 GB
     *
     * @see [units](script.ts)
     */
    sizeUnit?: 'KB' | 'MB' | 'GB'
    /** 是否允许在设计器中切换组件类型 */
    changeTag?: boolean
    /** 组件使用文档地址 */
    document?: string
    /** 是否显示清空按钮 */
    clearable?: boolean
    /** 是否禁用当前控件 */
    disabled?: boolean
    /** 是否仅允许读取字段内容 */
    readonly?: boolean
    /** 输入框前置插槽的内容 */
    prepend?: string
    /** 输入框后置插槽的内容 */
    append?: string
    /** 输入框内部的前缀图标 */
    'prefix-icon'?: string
    /** 输入框内部的后缀图标 */
    'suffix-icon'?: string
    /** 是否允许切换密码明文显示 */
    'show-password'?: boolean
    /** 是否显示已输入字符数 */
    'show-word-limit'?: boolean
    /** 可输入的最大字符数 */
    maxlength?: number | string | null
    /** 数值下限或选择数量下限 */
    min?: number
    /** 数值上限、选择数量上限或评分满分 */
    max?: number
    /** 数字输入或滑动选择的步长 */
    step?: number
    /** 数字输入保留的小数位数 */
    precision?: number
    /** 是否只允许输入步长的整数倍 */
    'step-strictly'?: boolean
    /**
     * 数字增减按钮位置，right 表示右侧，空字符串表示两侧
     *
     * @see {@link inputComponents}
     */
    'controls-position'?: '' | 'right'
    /** 是否允许按关键字筛选选项 */
    filterable?: boolean
    /** 是否允许多选或选择多个文件 */
    multiple?: boolean
    /** 级联选中值是否展示全部上级名称 */
    'show-all-levels'?: boolean
    /**
     * 选项来源，static 固定配置，dynamic 动态读取
     *
     * @see {@link selectComponents}
     */
    dataType?: 'dynamic' | 'static'
    /** 动态选项的显示名称字段 */
    labelKey?: string
    /** 动态选项的提交值字段 */
    valueKey?: string
    /** 动态选项的下级节点字段 */
    childrenKey?: string
    /** 级联路径各级之间使用的分隔符 */
    separator?: string
    /**
     * 单复选组外观，default 普通选项，button 按钮选项
     *
     * @see {@link selectComponents}
     */
    optionType?: 'default' | 'button'
    /** 普通选项是否展示边框 */
    border?: boolean
    /**
     * 控件尺寸，可覆盖表单的默认尺寸
     *
     * @see {@link FormSettings.size}
     */
    size?: FormSettings['size']
    /** 开关开启时的文字 */
    'active-text'?: string
    /** 开关关闭时的文字 */
    'inactive-text'?: string
    /** 开关开启时的颜色 */
    'active-color'?: string | null
    /** 开关关闭时的颜色 */
    'inactive-color'?: string | null
    /** 开关开启时写入的值 */
    'active-value'?: string | number | boolean
    /** 开关关闭时写入的值 */
    'inactive-value'?: string | number | boolean
    /** 滑动选择器是否展示步长分隔点 */
    'show-stops'?: boolean
    /** 是否允许选择滑动区间 */
    range?: boolean
    /** 日期或时间的展示格式 */
    format?: string
    /** 日期或时间绑定值的格式 */
    'value-format'?: string
    /** 时间控件是否同时选择起点和终点 */
    'is-range'?: boolean
    /** 起止时间之间的分隔文本 */
    'range-separator'?: string
    /** 起始值为空时的提示 */
    'start-placeholder'?: string
    /** 结束值为空时的提示 */
    'end-placeholder'?: string
    /** 时间选择器的可选范围配置 */
    'picker-options'?: {
        /** 允许用户选择的时间区间 */
        selectableRange: string
    }
    /** 评分是否允许半分 */
    'allow-half'?: boolean
    /** 是否显示评分对应的文字 */
    'show-text'?: boolean
    /** 是否显示当前分数 */
    'show-score'?: boolean
    /** 颜色选择器是否支持透明度 */
    'show-alpha'?: boolean
    /** 颜色选择器的输出格式 */
    'color-format'?: string
    /** 上传控件允许选择的文件类型 */
    accept?: string
    /** 上传表单中的文件字段名 */
    name?: string
    /** 选中文件后是否自动开始上传 */
    'auto-upload'?: boolean
    /** 是否展示大小和文件类型限制 */
    showTip?: boolean
    /** 选择上传文件时显示的按钮文字 */
    buttonText?: string
    /** 单文件大小上限，计量单位由 sizeUnit 指定 */
    fileSize?: number
    /**
     * 文件列表样式，text 文本，picture 缩略图，picture-card 图片卡片
     *
     * @see {@link selectComponents}
     */
    'list-type'?: 'text' | 'picture' | 'picture-card'
    /** 控件的辅助提示文字 */
    tip?: string
    /** 按钮等控件的图标名 */
    icon?: string
}

// 拖入画布时分配主键、栅格和布局，行容器没有控件标签。
/** 已放入画布且分配了唯一编号和布局的表单项或行容器。 */
export interface FormField extends FieldTemplate {
    /** 画布内区分各表单项的编号 */
    formId: number
    /** 当前项占据的栅格列数 */
    span: number
    /**
     * 布局类型，rowFormItem 行容器，colFormItem 列内表单项
     *
     * @see [layouts](html.ts)
     */
    layout: 'rowFormItem' | 'colFormItem'
    /** 强制重新渲染组件时使用的标识 */
    renderKey?: number
}

/** 生成完整表单所需的布局配置与字段树。 */
export interface FormConfig extends FormSettings {
    /** 按页面顺序排列的顶层表单项及布局容器 */
    fields: FormField[]
}
/** 表单代码的输出形式，file 独立表单文件，dialog 弹窗表单。 */
export type OutputType = 'file' | 'dialog'
/** 导出表单代码时选择的输出形式和文件名。 */
export interface CodeOptions {
    /**
     * 输出为独立文件或弹窗表单
     *
     * @see {@link OutputType}
     */
    type: OutputType
    /** 生成的组件文件名 */
    fileName: string
}

/** 输入类表单控件的默认字段配置。 */
export const inputComponents: FieldTemplate[] = [
    {
        label: '单行文本',
        tag: 'el-input',
        tagIcon: 'input',
        type: 'text',
        placeholder: '请输入',
        defaultValue: undefined,
        span: 24,
        labelWidth: null,
        style: {width: '100%'},
        clearable: true,
        prepend: '',
        append: '',
        'prefix-icon': '',
        'suffix-icon': '',
        maxlength: null,
        'show-word-limit': false,
        readonly: false,
        disabled: false,
        required: true,
        regList: [],
        changeTag: true,
        document: 'https://element-plus.org/zh-CN/component/input',
    },
    {
        label: '多行文本',
        tag: 'el-input',
        tagIcon: 'textarea',
        type: 'textarea',
        placeholder: '请输入',
        defaultValue: undefined,
        span: 24,
        labelWidth: null,
        autosize: {
            minRows: 4,
            maxRows: 4,
        },
        style: {width: '100%'},
        maxlength: null,
        'show-word-limit': false,
        readonly: false,
        disabled: false,
        required: true,
        regList: [],
        changeTag: true,
        document: 'https://element-plus.org/zh-CN/component/input',
    },
    {
        label: '密码',
        tag: 'el-input',
        tagIcon: 'password',
        type: 'password',
        placeholder: '请输入',
        defaultValue: undefined,
        span: 24,
        'show-password': true,
        labelWidth: null,
        style: {width: '100%'},
        clearable: true,
        prepend: '',
        append: '',
        'prefix-icon': '',
        'suffix-icon': '',
        maxlength: null,
        'show-word-limit': false,
        readonly: false,
        disabled: false,
        required: true,
        regList: [],
        changeTag: true,
        document: 'https://element-plus.org/zh-CN/component/input',
    },
    {
        label: '计数器',
        tag: 'el-input-number',
        tagIcon: 'number',
        placeholder: '',
        defaultValue: undefined,
        span: 24,
        labelWidth: null,
        min: undefined,
        max: undefined,
        step: undefined,
        'step-strictly': false,
        precision: undefined,
        'controls-position': '',
        disabled: false,
        required: true,
        regList: [],
        changeTag: true,
        document: 'https://element-plus.org/zh-CN/component/input-number',
    },
]

/** 选择类表单控件的默认字段配置。 */
export const selectComponents: FieldTemplate[] = [
    {
        label: '下拉选择',
        tag: 'el-select',
        tagIcon: 'select',
        placeholder: '请选择',
        defaultValue: undefined,
        span: 24,
        labelWidth: null,
        style: {width: '100%'},
        clearable: true,
        disabled: false,
        required: true,
        filterable: false,
        multiple: false,
        options: [
            {
                label: '选项一',
                value: 1,
            },
            {
                label: '选项二',
                value: 2,
            },
        ],
        regList: [],
        changeTag: true,
        document: 'https://element-plus.org/zh-CN/component/select',
    },
    {
        label: '级联选择',
        tag: 'el-cascader',
        tagIcon: 'cascader',
        placeholder: '请选择',
        defaultValue: [],
        span: 24,
        labelWidth: null,
        style: {width: '100%'},
        props: {
            props: {
                multiple: false,
            },
        },
        'show-all-levels': true,
        disabled: false,
        clearable: true,
        filterable: false,
        required: true,
        options: [
            {
                id: 1,
                value: 1,
                label: '选项1',
                children: [
                    {
                        id: 2,
                        value: 2,
                        label: '选项1-1',
                    },
                ],
            },
        ],
        dataType: 'dynamic',
        labelKey: 'label',
        valueKey: 'value',
        childrenKey: 'children',
        separator: '/',
        regList: [],
        changeTag: true,
        document: 'https://element-plus.org/zh-CN/component/cascader',
    },
    {
        label: '单选框组',
        tag: 'el-radio-group',
        tagIcon: 'radio',
        defaultValue: 0,
        span: 24,
        labelWidth: null,
        style: {},
        optionType: 'default',
        border: false,
        size: 'default',
        disabled: false,
        required: true,
        options: [
            {
                label: '选项一',
                value: 1,
            },
            {
                label: '选项二',
                value: 2,
            },
        ],
        regList: [],
        changeTag: true,
        document: 'https://element-plus.org/zh-CN/component/radio',
    },
    {
        label: '多选框组',
        tag: 'el-checkbox-group',
        tagIcon: 'checkbox',
        defaultValue: [],
        span: 24,
        labelWidth: null,
        style: {},
        optionType: 'default',
        border: false,
        size: 'default',
        disabled: false,
        required: true,
        options: [
            {
                label: '选项一',
                value: 1,
            },
            {
                label: '选项二',
                value: 2,
            },
        ],
        regList: [],
        changeTag: true,
        document: 'https://element-plus.org/zh-CN/component/checkbox',
    },
    {
        label: '开关',
        tag: 'el-switch',
        tagIcon: 'switch',
        defaultValue: false,
        span: 24,
        labelWidth: null,
        style: {},
        disabled: false,
        required: true,
        'active-text': '',
        'inactive-text': '',
        'active-color': null,
        'inactive-color': null,
        'active-value': true,
        'inactive-value': false,
        regList: [],
        changeTag: true,
        document: 'https://element-plus.org/zh-CN/component/switch',
    },
    {
        label: '滑块',
        tag: 'el-slider',
        tagIcon: 'slider',
        defaultValue: 0,
        span: 24,
        labelWidth: null,
        disabled: false,
        required: true,
        min: 0,
        max: 100,
        step: 1,
        'show-stops': false,
        range: false,
        regList: [],
        changeTag: true,
        document: 'https://element-plus.org/zh-CN/component/slider',
    },
    {
        label: '时间选择',
        tag: 'el-time-picker',
        tagIcon: 'time',
        placeholder: '请选择',
        defaultValue: '',
        span: 24,
        labelWidth: null,
        style: {width: '100%'},
        disabled: false,
        clearable: true,
        required: true,
        format: 'HH:mm:ss',
        'value-format': 'HH:mm:ss',
        regList: [],
        changeTag: true,
        document: 'https://element-plus.org/zh-CN/component/time-picker',
    },
    {
        label: '时间范围',
        tag: 'el-time-picker',
        tagIcon: 'time-range',
        defaultValue: null,
        span: 24,
        labelWidth: null,
        style: {width: '100%'},
        disabled: false,
        clearable: true,
        required: true,
        'is-range': true,
        'range-separator': '至',
        'start-placeholder': '开始时间',
        'end-placeholder': '结束时间',
        format: 'HH:mm:ss',
        'value-format': 'HH:mm:ss',
        regList: [],
        changeTag: true,
        document: 'https://element-plus.org/zh-CN/component/time-picker',
    },
    {
        label: '日期选择',
        tag: 'el-date-picker',
        tagIcon: 'date',
        placeholder: '请选择',
        defaultValue: null,
        type: 'date',
        span: 24,
        labelWidth: null,
        style: {width: '100%'},
        disabled: false,
        clearable: true,
        required: true,
        format: 'YYYY-MM-DD',
        'value-format': 'YYYY-MM-DD',
        readonly: false,
        regList: [],
        changeTag: true,
        document: 'https://element-plus.org/zh-CN/component/date-picker',
    },
    {
        label: '日期范围',
        tag: 'el-date-picker',
        tagIcon: 'date-range',
        defaultValue: null,
        span: 24,
        labelWidth: null,
        style: {width: '100%'},
        type: 'daterange',
        'range-separator': '至',
        'start-placeholder': '开始日期',
        'end-placeholder': '结束日期',
        disabled: false,
        clearable: true,
        required: true,
        format: 'YYYY-MM-DD',
        'value-format': 'YYYY-MM-DD',
        readonly: false,
        regList: [],
        changeTag: true,
        document: 'https://element-plus.org/zh-CN/component/date-picker',
    },
    {
        label: '评分',
        tag: 'el-rate',
        tagIcon: 'rate',
        defaultValue: 0,
        span: 24,
        labelWidth: null,
        style: {},
        max: 5,
        'allow-half': false,
        'show-text': false,
        'show-score': false,
        disabled: false,
        required: true,
        regList: [],
        changeTag: true,
        document: 'https://element-plus.org/zh-CN/component/rate',
    },
    {
        label: '颜色选择',
        tag: 'el-color-picker',
        tagIcon: 'color',
        defaultValue: null,
        labelWidth: null,
        'show-alpha': false,
        'color-format': '',
        disabled: false,
        required: true,
        size: 'default',
        regList: [],
        changeTag: true,
        document: 'https://element-plus.org/zh-CN/component/color-picker',
    },
    {
        label: '上传',
        tag: 'el-upload',
        tagIcon: 'upload',
        action: '',
        defaultValue: [],
        labelWidth: null,
        disabled: false,
        required: true,
        accept: '',
        name: 'file',
        'auto-upload': true,
        showTip: false,
        buttonText: '点击上传',
        fileSize: 2,
        sizeUnit: 'MB',
        'list-type': 'text',
        multiple: false,
        regList: [],
        changeTag: true,
        document: 'https://element-plus.org/zh-CN/component/upload',
        tip: '只能上传不超过 2MB 的文件',
        style: {width: '100%'},
    },
]

/** 表单布局组件的默认配置。 */
export const layoutComponents: FieldTemplate[] = [
    {
        layout: 'rowFormItem',
        tagIcon: 'row',
        type: 'default',
        justify: 'start',
        align: 'top',
        label: '行容器',
        layoutTree: true,
        children: [],
        document: 'https://element-plus.org/zh-CN/component/layout',
    },
    {
        layout: 'colFormItem',
        label: '按钮',
        changeTag: true,
        labelWidth: null,
        tag: 'el-button',
        tagIcon: 'button',
        span: 24,
        default: '主要按钮',
        type: 'primary',
        icon: 'Search',
        size: 'default',
        disabled: false,
        document: 'https://element-plus.org/zh-CN/component/button',
    },
]

// 组件rule的触发方式，无触发方式的组件不生成rule
/** 各表单控件触发验证的事件名称。 */
export const trigger: Record<string, 'blur' | 'change'> = {
    'el-input': 'blur',
    'el-input-number': 'blur',
    'el-select': 'change',
    'el-radio-group': 'change',
    'el-checkbox-group': 'change',
    'el-cascader': 'change',
    'el-time-picker': 'change',
    'el-date-picker': 'change',
    'el-rate': 'change',
}
