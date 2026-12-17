<template>
  <el-dialog title="操作日志详细" v-model="dialogVisible" append-to-body @close="$emit('update:visible', false)">
    <el-tabs class="detail-wrap">
      <el-tab-pane label="基本信息">
        <el-row class="detail-row">
          <el-col :xs="24" :sm="12">
            <div class="detail-item"><span class="detail-label">操作模块</span><span class="detail-value">{{
                form.title
              }}</span></div>
          </el-col>
          <el-col :xs="24" :sm="12">
            <div class="detail-item"><span class="detail-label">业务类型</span><span class="detail-value">{{
                typeLabel
              }}</span></div>
          </el-col>
        </el-row>
        <el-row class="detail-row">
          <el-col :xs="24" :sm="12">
            <div class="detail-item"><span class="detail-label">操作时间</span><span
                class="detail-value">{{ form.operTime }}</span></div>
          </el-col>
          <el-col :xs="24" :sm="12">
            <div class="detail-item">
              <span class="detail-label">执行状态</span>
              <el-tag v-if="form.status === 0" type="success" size="small">正常</el-tag>
              <el-tag v-else type="danger" size="small">异常</el-tag>
            </div>
          </el-col>
        </el-row>
        <div v-if="form.changeEventId" class="detail-item">
          <span class="detail-label">变更操作编号</span>
          <el-button v-if="canOpenChanges" type="primary" link icon="Clock" @click="openChanges">
            {{ form.changeEventId }}
          </el-button>
          <span v-else class="detail-value">{{ form.changeEventId }}</span>
        </div>
      </el-tab-pane>

      <el-tab-pane label="操作人员">
        <el-row class="detail-row">
          <el-col :xs="24" :sm="12">
            <div class="detail-item"><span class="detail-label">操作人员</span><span
                class="detail-value">{{ form.operName }}</span></div>
          </el-col>
          <el-col :xs="24" :sm="12" v-if="form.deptName">
            <div class="detail-item"><span class="detail-label">所属部门</span><span
                class="detail-value">{{ form.deptName }}</span></div>
          </el-col>
        </el-row>
        <el-row class="detail-row">
          <el-col :span="24">
            <div class="detail-item">
              <span class="detail-label">操作地址</span>
              <span class="detail-value">{{ form.operIp }}&nbsp;&nbsp;<span class="detail-location">{{
                  form.operLocation
                }}</span></span>
            </div>
          </el-col>
        </el-row>
      </el-tab-pane>

      <el-tab-pane label="请求信息">
        <el-row class="detail-row">
          <el-col :span="24">
            <div class="detail-item">
              <span class="detail-label">请求地址</span>
              <span class="detail-value">
                <span :class="'method-tag method-' + form.requestMethod">{{ form.requestMethod }}</span>
                {{ form.operUrl }}
              </span>
            </div>
          </el-col>
        </el-row>
        <el-row class="detail-row">
          <el-col :span="24">
            <div class="detail-item"><span class="detail-label">操作方法</span><span
                class="detail-value mono">{{ form.method }}</span></div>
          </el-col>
        </el-row>
        <el-row class="detail-row">
          <el-col :xs="24" :sm="12">
            <div class="detail-item"><span class="detail-label">消耗时间</span><span
                class="detail-value">{{ form.costTime }} 毫秒</span></div>
          </el-col>
        </el-row>
      </el-tab-pane>

      <el-tab-pane label="请求参数">
        <div class="code-body">
          <div class="code-wrap">
            <div class="code-action">
              <el-button size="small" icon="CopyDocument" @click="copyText(form.operParam)">复制</el-button>
            </div>
            <pre class="code-pre">{{ formatJson(form.operParam) }}</pre>
          </div>
        </div>
      </el-tab-pane>

      <el-tab-pane label="返回参数">
        <div class="code-body">
          <div class="code-wrap">
            <div class="code-action">
              <el-button size="small" icon="CopyDocument" @click="copyText(form.jsonResult)">复制</el-button>
            </div>
            <pre class="code-pre">{{ formatJson(form.jsonResult) }}</pre>
          </div>
        </div>
      </el-tab-pane>

      <el-tab-pane label="异常信息" v-if="form.status !== 0">
        <div class="error-body">
          <div class="error-msg">{{ form.errorMsg }}</div>
        </div>
      </el-tab-pane>

    </el-tabs>
  </el-dialog>
</template>

<script setup lang="ts">
import {changePermissions} from '@/router'
const {proxy} = getCurrentInstance()
import type {SysOperLog} from '@/types/api/monitor/operlog'
import {checkPermi} from '@/utils/permission'

const props = defineProps<{
  visible: boolean
  row: SysOperLog
}>()

const emit = defineEmits<{ (e: 'update:visible', val: boolean): void }>()

const dialogVisible = computed({
  get: () => props.visible,
  set: (val: boolean) => emit('update:visible', val)
})

const {sys_oper_type} = useDict('sys_oper_type')

const form = computed<SysOperLog>(() => props.row || {})
const typeLabel = computed<string>(() => selectDictLabel(sys_oper_type.value, form.value.businessType) || '-')

const router = useRouter()
const canOpenChanges = computed(() => router.hasRoute('ChangeLog') && checkPermi(changePermissions))

function openChanges() {
  dialogVisible.value = false
  router.push({name: 'ChangeLog', query: {operationId: form.value.changeEventId}})
}

function formatJson(str?: string): string {
  if (!str) return '（无数据）'
  try {
    return JSON.stringify(JSON.parse(str), null, 2)
  } catch {
    return str
  }
}

function copyText(str?: string): void {
  const text = formatJson(str)
  if (navigator.clipboard) {
    navigator.clipboard.writeText(text).then(() => proxy.$modal.msgSuccess({
      message: '已复制',
      type: 'success',
      duration: 1500
    }))
  } else {
    const ta = document.createElement('textarea')
    ta.value = text
    document.body.appendChild(ta)
    ta.select()
    document.execCommand('copy')
    document.body.removeChild(ta)
    proxy.$modal.msgSuccess({message: '已复制', type: 'success', duration: 1500})
  }
}
</script>
