import {type FormConfig, type FormField, type OutputType, trigger} from './config'

const units = {KB: 1024, MB: 1024 ** 2, GB: 1024 ** 3}

// 生成脚本中的字符串和对象由 JSON 引用，避免引号、换行或结束标签破坏组件。
function literal(value: unknown) {
    return JSON.stringify(value)?.replace(/</g, '\\u003c') ?? 'undefined'
}

function rules(field: FormField) {
    const event = trigger[field.tag]
    if (!event) return []
    const result: string[] = []
    if (field.required) {
        const multiple = Array.isArray(field.defaultValue)
        const message = multiple ? `请至少选择一个${field.label}` : field.placeholder || `${field.label}不能为空`
        result.push(`{required: true, ${multiple ? "type: 'array', " : ''}message: ${literal(message)}, trigger: '${event}'}`)
    }
    for (const {pattern, message} of field.regList ?? []) {
        if (!pattern) continue
        const parts = pattern.match(/^\/(.*)\/([a-z]*)$/)
        result.push(`{pattern: new RegExp(${literal(parts?.[1] ?? pattern)}, ${literal(parts?.[2] ?? '')}), message: ${literal(message)}, trigger: '${event}'}`)
    }
    return result
}

function uploadScript(field: FormField) {
    const name = field.vModel
    const lines: string[] = []
    if (field.action) lines.push(`const ${name}Action = ${literal(field.action)}`)
    if (!field['auto-upload']) lines.push(`const ${name}Upload = ref<UploadInstance>()`)
    if (field.fileSize || field.accept) {
        lines.push(`function ${name}BeforeUpload(file: File) {`)
        if (field.fileSize) {
            const unit = field.sizeUnit ?? 'MB'
            lines.push(`  if (file.size > ${Number(field.fileSize) * units[unit]}) {
    ElMessage.error(${literal(`文件大小超过 ${field.fileSize}${unit}`)})
    return false
  }`)
        }
        if (field.accept) {
            lines.push(`  const allowed = ${literal(field.accept)}.split(',').map((item: string) => item.trim().toLowerCase())
  if (!allowed.some((item: string) => item.startsWith('.') ? file.name.toLowerCase().endsWith(item)
    : item.endsWith('/*') ? file.type.startsWith(item.slice(0, -1)) : file.type === item)) {
    ElMessage.error(${literal(`应该选择${field.accept}类型的文件`)})
    return false
  }`)
        }
        lines.push('  return true', '}')
    }
    return lines.join('\n')
}

// 从当前设计数据生成 Vue 3 组合式 API 组件，生成过程不改动表单选项。
export function makeUpScript(config: FormConfig, type: OutputType) {
    const {formRef, formModel, formRules} = config
    const data: string[] = []
    const validators: string[] = []
    const controls: string[] = []
    const imports = new Set(['FormInstance', 'FormRules'])
    let uploadFile = false

    function visit(field: FormField) {
        field.children?.forEach(visit)
        const key = field.vModel
        if (!key || field.tag === 'el-button') return
        const initial = field.tag === 'el-upload' ? '[] as UploadUserFile[]' : literal(field.defaultValue)
        data.push(`  ${key}: ${initial}`)
        const checks = rules(field)
        if (checks.length) validators.push(`  ${key}: [${checks.join(', ')}]`)
        if (field.options) {
            const options = field.dataType === 'dynamic' ? [] : field.options
            const optionType = field.tag === 'el-cascader'
                ? 'CascaderOption' : '{label: string, value: string | number, disabled?: boolean}'
            if (field.tag === 'el-cascader') imports.add('CascaderOption')
            controls.push(`const ${key}Options = ref<${optionType}[]>(${literal(options)})`)
            if (field.dataType === 'dynamic') controls.push(`// 在此处请求并填充 ${key}Options.value`)
        }
        if (field.props) {
            const props = {...field.props.props}
            if (field.dataType === 'dynamic') {
                for (const name of ['value', 'label', 'children']) {
                    const source = field[name + 'Key']
                    if (source && source !== name) props[name] = source
                }
            }
            controls.push(`const ${key}Props = ${literal(props)}`)
        }
        if (field.tag === 'el-upload') {
            if (!field.action) uploadFile = true
            imports.add('UploadUserFile')
            if (!field['auto-upload']) imports.add('UploadInstance')
            controls.push(uploadScript(field))
        }
    }

    config.fields.forEach(visit)
    const dialog = type === 'dialog'
    return `import {reactive, ref} from 'vue'
import type {${[...imports].join(', ')}} from 'element-plus'
${imports.has('UploadUserFile') ? "import {ElMessage} from 'element-plus'\n" : ''}${uploadFile ? "import {uploadFile} from '@/api/common'\n" : ''}
const ${formRef} = ref<FormInstance>()
const ${formModel} = reactive({
${data.join(',\n')}
})
const ${formRules}: FormRules = {
${validators.join(',\n')}
}
${controls.join('\n\n')}

${dialog ? `const dialogVisible = defineModel<boolean>()
const emit = defineEmits<{confirm: []}>()

function close() {
  dialogVisible.value = false
}
` : ''}
function ${dialog ? 'handleConfirm' : 'submitForm'}() {
  ${formRef}.value?.validate((valid: boolean) => {
    if (!valid) return
    ${dialog ? "emit('confirm')\n    close()" : '// 在此处提交表单'}
  })
}

function ${dialog ? 'onClose' : 'resetForm'}() {
  ${formRef}.value?.resetFields()
}`
}
