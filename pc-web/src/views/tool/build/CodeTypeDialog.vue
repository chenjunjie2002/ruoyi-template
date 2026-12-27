<template>
  <el-dialog v-model="open" title="选择生成类型" @open="onOpen" @close="onClose">
    <el-form ref="codeTypeForm" :model="formData" :rules="rules" label-width="100px">
      <field-item label="生成类型" prop="type">
        <el-radio-group v-model="formData.type">
          <el-radio v-for="(item, index) in typeOptions" :key="index" :value="item.value">
            {{ item.label }}
          </el-radio>
        </el-radio-group>
      </field-item>
      <field-item v-if="showFileName" label="文件名" prop="fileName">
        <el-input v-model="formData.fileName" placeholder="请输入文件名" clearable/>
      </field-item>
    </el-form>

    <template #footer>
      <el-button @click="onClose">取消</el-button>
      <el-button type="primary" @click="handelConfirm">确定</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import type {FormInstance, FormRules} from 'element-plus'
import type {Ref} from 'vue'
import type {CodeOptions, OutputType} from '@/utils/generator/config'

const open: Ref<boolean> = defineModel<boolean>({required: true})
const props: Readonly<{showFileName: boolean}> = defineProps({
  showFileName: Boolean
})
const emit: (event: 'confirm', data: CodeOptions) => void = defineEmits<{
  /** 返回表单代码的生成方式及文件名 */
  confirm: [data: CodeOptions]
}>()
const formData: Ref<CodeOptions> = ref<CodeOptions>({
  fileName: '',
  type: 'file'
})
const codeTypeForm: Ref<FormInstance | undefined> = ref<FormInstance>()
/** 生成选项与文件名的校验规则。 */
const rules: FormRules<CodeOptions> = {
  fileName: [{
    required: true,
    message: '请输入文件名',
    trigger: 'blur'
  }],
  type: [{
    required: true,
    message: '生成类型不能为空',
    trigger: 'change'
  }]
}
/** 生成表单代码时可用的输出形式。 */
const typeOptions: Ref<{label: string, value: OutputType}[]> = ref<{label: string, value: OutputType}[]>([
  {
    label: '页面',
    value: 'file'
  },
  {
    label: '弹窗',
    value: 'dialog'
  }
])

/** 下载代码时用时间戳生成默认的 Vue 文件名。 */
function onOpen(): void {
  if (props.showFileName) {
    formData.value.fileName = `${+new Date()}.vue`
  }
}

/** 关闭代码生成选项弹窗。 */
function onClose(): void {
  open.value = false
}

/** 校验生成选项，向父组件提交表单副本后关闭弹窗。 */
function handelConfirm(): void {
  codeTypeForm.value?.validate((valid: boolean): void => {
    if (!valid) return
    emit('confirm', {...formData.value})
    onClose()
  })
}
</script>