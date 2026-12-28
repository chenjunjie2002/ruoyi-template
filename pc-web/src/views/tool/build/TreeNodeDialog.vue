<template>
  <div>
    <el-dialog title="添加选项" v-model="open" :close-on-click-modal="false" :modal-append-to-body="false"
               @open="onOpen" @close="onClose">
      <el-form ref="treeNodeForm" :model="formData" :rules="rules" label-width="100px">
        <el-col :span="24">
          <field-item label="选项名" prop="label">
            <el-input v-model="formData.label" placeholder="请输入选项名" clearable/>
          </field-item>
        </el-col>
        <el-col :span="24">
          <field-item label="选项值" prop="value">
            <el-input v-model="formData.value" placeholder="请输入选项值" clearable>
              <template #append>
                <el-radio-group v-model="dataType">
                  <el-radio v-for="item in dataTypeOptions" :key="item.value" :value="item.value">{{
                      item.label
                    }}
                  </el-radio>
                </el-radio-group>
              </template>

            </el-input>
          </field-item>
        </el-col>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <async-button kind="cancel" @click="onClose"/>
          <async-button kind="confirm" @click="handelConfirm"/>
        </div>
      </template>
    </el-dialog>
  </div>
</template>
<script setup lang="ts">
import type {FormInstance, FormRules} from 'element-plus'
import type {Ref} from 'vue'
import type {FieldOption} from '@/utils/generator/config'
import {isNumberStr} from '@/utils/index'
import {requiredInput} from '@/utils/validate'

/** 新增树选项时的表单输入。 */
type OptionInput = {
  /** 节点显示名称 */
  label: string,
  /** 未经类型转换的输入值 */
  value: string
}
/** 树选项值允许使用的类型。 */
type OptionType = 'string' | 'number'
/** 节点取值类型的选择项。 */
type TypeOption = {
  /** 类型显示名称 */
  label: string,
  /**
   * 节点值采用的类型。
   *
   * @see {@link OptionType}
   */
  value: OptionType
}

const open: Ref<boolean> = defineModel<boolean>({required: true})
const emit: (event: 'commit', data: FieldOption) => void = defineEmits<{
  /** 返回校验并转换类型后的新选项 */
  commit: [data: FieldOption]
}>()
const formData: Ref<OptionInput> = ref<OptionInput>({
  label: '',
  value: ''
})
/** 新增树节点的字段校验规则。 */
const rules: FormRules<OptionInput> = {
  label: [requiredInput('选项名')],
  value: [
    requiredInput('选项值'),
    {
      validator: (_rule: unknown, value: string): boolean => dataType.value !== 'number' || isNumberStr(value),
      message: '请输入有效数字，长编号或前导零请使用字符串',
      trigger: 'blur'
    }
  ]
}
const dataType: Ref<OptionType> = ref<OptionType>('string')
/** 可将树节点值保存为字符串或数字的选项。 */
const dataTypeOptions: Ref<TypeOption[]> = ref<TypeOption[]>([
  {
    label: '字符串',
    value: 'string'
  },
  {
    label: '数字',
    value: 'number'
  }
])
const id: Ref<number> = ref<number>(100)
const treeNodeForm: Ref<FormInstance | undefined> = ref<FormInstance>()

/** 打开新增弹窗时清空上次的节点标签和值。 */
function onOpen(): void {
  dataType.value = 'string'
  treeNodeForm.value?.clearValidate()
  formData.value = {
    label: '',
    value: ''
  }
}

/** 关闭新增树节点的弹窗。 */
function onClose(): void {
  if (open.value !== undefined) {
    open.value = false
  }
}

/** 校验输入，按选中类型转换节点值并将新选项传给属性面板。 */
function handelConfirm(): void {
  treeNodeForm.value?.validate((valid: boolean): void => {
    if (!valid) return
    const {label, value}: OptionInput = formData.value
    emit('commit', {id: id.value++, label, value: dataType.value === 'number' ? Number(value) : value})
    onClose()
  })
}
</script>
