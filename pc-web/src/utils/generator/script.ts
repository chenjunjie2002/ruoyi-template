import {trigger, type FormConfig, type FormField, type FieldOption, type OutputType} from './config'

const units: Record<'KB' | 'MB' | 'GB', number> = {KB: 1024, MB: 1024 ** 2, GB: 1024 ** 3}

// 生成脚本中的字符串和对象由 JSON 引用，避免引号、换行或结束标签破坏组件。
function literal(value: unknown): string {
    return JSON.stringify(value)?.replace(/</g, '\\u003c') ?? 'undefined'
}

function rules(field: FormField): string[] {
    const event: 'blur' | 'change' | undefined = field.tag ? trigger[field.tag] : undefined
    if (!event) return []
    const result: string[] = []
    if (field.required) {
        const multiple: boolean = Array.isArray(field.defaultValue)
        const message: string = multiple ? `请至少选择一个${field.label}` : field.placeholder || `${field.label}不能为空`
        result.push(`{required: true, ${multiple ? "type: 'array', " : ''}message: ${literal(message)}, trigger: '${event}'}`)
    }
    for (const {pattern, message} of field.regList ?? []) {
        if (!pattern) continue
        const parts: RegExpMatchArray | null = pattern.match(/^\/(.*)\/([a-z]*)$/)
        result.push(`{pattern: new RegExp(${literal(parts?.[1] ?? pattern)}, ${literal(parts?.[2] ?? '')}), message: ${literal(message)}, trigger: '${event}'}`)
    }
    return result
}

function uploadScript(field: FormField): string {
    const name: string | undefined = field.vModel
    const lines: string[] = []
    if (field.action) lines.push(`const ${name}Action: string = ${literal(field.action)}`)
    if (!field['auto-upload']) lines.push(`const ${name}Upload: Ref<UploadInstance | undefined> = ref<UploadInstance>()`)
    if (field.fileSize || field.accept) {
        lines.push(`function ${name}BeforeUpload(file: File): boolean {`)
        if (field.fileSize) {
            const unit: keyof typeof units = field.sizeUnit ?? 'MB'
            lines.push(`  if (file.size > ${Number(field.fileSize) * units[unit]}) {
    ElMessage.error(${literal(`文件大小超过 ${field.fileSize}${unit}`)})
    return false
  }`)
        }
        if (field.accept) {
            lines.push(`  const allowed: string[] = ${literal(field.accept)}.split(',').map((item: string): string => item.trim().toLowerCase())
  if (!allowed.some((item: string): boolean => item.startsWith('.') ? file.name.toLowerCase().endsWith(item)
    : item.endsWith('/*') ? file.type.startsWith(item.slice(0, -1)) : file.type === item)) {
    ElMessage.error(${literal(`应该选择${field.accept}类型的文件`)})
    return false
  }`)
        }
        lines.push('  return true', '}')
    }
    return lines.join('\n')
}

function modelType(field: FormField): string {
    switch (field.tag) {
        case 'el-upload': return 'UploadUserFile[]'
        case 'el-checkbox-group': return '(string | number)[]'
        case 'el-cascader': return '(string | number)[] | (string | number)[][]'
        case 'el-switch': return 'boolean | string | number'
        case 'el-input-number':
        case 'el-rate': return 'number | undefined'
        case 'el-slider': return field.range ? 'number[]' : 'number'
        case 'el-select': return field.multiple ? '(string | number)[]' : 'string | number | undefined'
        case 'el-date-picker':
        case 'el-time-picker': return 'string | string[] | null'
        case 'el-color-picker': return 'string | null'
        default: return 'string | number | undefined'
    }
}

// 从当前设计数据生成 Vue 3 组合式 API 组件，生成过程不改动表单选项。
export function makeUpScript(config: FormConfig, type: OutputType): string {
    const {formRef, formModel, formRules}: FormConfig = config
    const data: string[] = []
    const fields: string[] = []
    const validators: string[] = []
    const controls: string[] = []
    const imports: Set<string> = new Set<string>(['FormInstance', 'FormRules'])
    let uploadFile: boolean = false

    function visit(field: FormField): void {
        field.children?.forEach(visit)
        const key: string | undefined = field.vModel
        if (!key || field.tag === 'el-button') return
        const initial: string = field.tag === 'el-upload' ? '[]' : literal(field.defaultValue)
        fields.push(`  ${key}: ${modelType(field)}`)
        data.push(`  ${key}: ${initial}`)
        const checks: string[] = rules(field)
        if (checks.length) validators.push(`  ${key}: [${checks.join(', ')}]`)
        if (field.options) {
            const options: FieldOption[] = field.dataType === 'dynamic' ? [] : field.options
            const optionType: string = field.tag === 'el-cascader'
                ? 'CascaderOption' : '{label: string, value: string | number, disabled?: boolean}'
            if (field.tag === 'el-cascader') imports.add('CascaderOption')
            controls.push(`const ${key}Options: Ref<${optionType}[]> = ref<${optionType}[]>(${literal(options)})`)
            if (field.dataType === 'dynamic') controls.push(`// 在此处请求并填充 ${key}Options.value`)
        }
        if (field.props) {
            imports.add('CascaderProps')
            const props: {multiple: boolean, value?: string, label?: string, children?: string} = {...field.props.props}
            if (field.dataType === 'dynamic') {
                const keys: ('value' | 'label' | 'children')[] = ['value', 'label', 'children']
                for (const name of keys) {
                    const source: string | undefined = field[`${name}Key`]
                    if (source && source !== name) props[name] = source
                }
            }
            controls.push(`const ${key}Props: CascaderProps = ${literal(props)}`)
        }
        if (field.tag === 'el-upload') {
            if (!field.action) uploadFile = true
            imports.add('UploadUserFile')
            if (!field['auto-upload']) imports.add('UploadInstance')
            controls.push(uploadScript(field))
        }
    }
    config.fields.forEach(visit)
    const dialog: boolean = type === 'dialog'
    return `import {reactive, ref, type Ref} from 'vue'
import type {${[...imports].join(', ')}} from 'element-plus'
${imports.has('UploadUserFile') ? "import {ElMessage} from 'element-plus'\n" : ''}${uploadFile ? "import {uploadFile} from '@/api/common'\n" : ''}
interface FormValues {
${fields.join('\n')}
}
const ${formRef}: Ref<FormInstance | undefined> = ref<FormInstance>()
const ${formModel}: FormValues = reactive<FormValues>({
${data.join(',\n')}
})
const ${formRules}: FormRules = {
${validators.join(',\n')}
}
${controls.join('\n\n')}

${dialog ? `const dialogVisible: Ref<boolean | undefined> = defineModel<boolean>()
const emit: (event: 'confirm') => void = defineEmits<{confirm: []}>()

function close(): void {
  dialogVisible.value = false
}
` : ''}
function ${dialog ? 'handleConfirm' : 'submitForm'}(): void {
  ${formRef}.value?.validate((valid: boolean): void => {
    if (!valid) return
    ${dialog ? "emit('confirm')\n    close()" : '// 在此处提交表单'}
  })
}

function ${dialog ? 'onClose' : 'resetForm'}(): void {
  ${formRef}.value?.resetFields()
}`
}
