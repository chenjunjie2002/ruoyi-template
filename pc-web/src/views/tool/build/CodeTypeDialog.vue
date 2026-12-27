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
const emit: (event: 'confirm', data: CodeOptions) => void = defineEmits<{confirm: [data: CodeOptions]}>()
const formData: Ref<CodeOptions> = ref<CodeOptions>({
  fileName: '',
  type: 'file'
})
const codeTypeForm: Ref<FormInstance | undefined> = ref<FormInstance>()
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

function onOpen(): void {
  if (props.showFileName) {
    formData.value.fileName = `${+new Date()}.vue`
  }
}

function onClose(): void {
  open.value = false
}

function handelConfirm(): void {
  codeTypeForm.value?.validate((valid: boolean): void => {
    if (!valid) return
    emit('confirm', {...formData.value})
    onClose()
  })
}
</script>