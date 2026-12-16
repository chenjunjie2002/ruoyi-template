<template>
  <div class="cron-editor">
    <el-tabs>
      <el-tab-pane label="秒" v-if="shouldHide('second')">
        <CrontabSecond
            @update="updateCrontabValue"
            :check="checkNumber"
            :cron="crontabValueObj"
            ref="cronsecond"
        />
      </el-tab-pane>

      <el-tab-pane label="分钟" v-if="shouldHide('min')">
        <CrontabMin
            @update="updateCrontabValue"
            :check="checkNumber"
            :cron="crontabValueObj"
            ref="cronmin"
        />
      </el-tab-pane>

      <el-tab-pane label="小时" v-if="shouldHide('hour')">
        <CrontabHour
            @update="updateCrontabValue"
            :check="checkNumber"
            :cron="crontabValueObj"
            ref="cronhour"
        />
      </el-tab-pane>

      <el-tab-pane label="日" v-if="shouldHide('day')">
        <CrontabDay
            @update="updateCrontabValue"
            :check="checkNumber"
            :cron="crontabValueObj"
            ref="cronday"
        />
      </el-tab-pane>

      <el-tab-pane label="月" v-if="shouldHide('month')">
        <CrontabMonth
            @update="updateCrontabValue"
            :check="checkNumber"
            :cron="crontabValueObj"
            ref="cronmonth"
        />
      </el-tab-pane>

      <el-tab-pane label="周" v-if="shouldHide('week')">
        <CrontabWeek
            @update="updateCrontabValue"
            :check="checkNumber"
            :cron="crontabValueObj"
            ref="cronweek"
        />
      </el-tab-pane>

      <el-tab-pane label="年" v-if="shouldHide('year')">
        <CrontabYear
            @update="updateCrontabValue"
            :check="checkNumber"
            :cron="crontabValueObj"
            ref="cronyear"
        />
      </el-tab-pane>
    </el-tabs>

    <div class="popup-main">
      <div class="popup-result">
        <p class="title">时间表达式</p>
        <virtual-table table-id="Crontab" :data="expressionRows" row-key="cron" :columns="expressionColumns"/>
      </div>
      <CrontabResult :ex="crontabValueString"></CrontabResult>

      <div class="pop_btn">
        <el-button type="primary" @click="submitFill">确定</el-button>
        <el-button icon="Refresh" @click="clearCron">重置</el-button>
        <el-button @click="hidePopup">取消</el-button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
// @ts-nocheck
import CrontabSecond from "./second.vue"
import CrontabMin from "./min.vue"
import CrontabHour from "./hour.vue"
import CrontabDay from "./day.vue"
import CrontabMonth from "./month.vue"
import CrontabWeek from "./week.vue"
import CrontabYear from "./year.vue"
import CrontabResult from "./result.vue"

const {proxy} = getCurrentInstance()
const emit = defineEmits(['hide', 'fill'])
const props = defineProps({
  hideComponent: {
    type: Array,
    default: () => [],
  },
  expression: {
    type: String,
    default: ""
  }
})
const expressionColumns = [
  {key: 'second', title: '秒'},
  {key: 'min', title: '分钟'},
  {key: 'hour', title: '小时'},
  {key: 'day', title: '日'},
  {key: 'month', title: '月'},
  {key: 'week', title: '周'},
  {key: 'year', title: '年'},
  {key: 'cron', title: 'Cron 表达式', weight: 3}
]
const tabActive = ref<number>(0)
const hideComponent = ref<string[]>([])
const expression = ref<string>('')
const crontabValueObj = ref<any>({
  second: "*",
  min: "*",
  hour: "*",
  day: "*",
  month: "*",
  week: "?",
  year: "",
})
const crontabValueString = computed(() => {
  const obj = crontabValueObj.value
  return obj.second
      + " "
      + obj.min
      + " "
      + obj.hour
      + " "
      + obj.day
      + " "
      + obj.month
      + " "
      + obj.week
      + (obj.year === "" ? "" : " " + obj.year)
})
const expressionRows = computed(() => [{...crontabValueObj.value, cron: crontabValueString.value}])
watch(expression, () => resolveExp())

function shouldHide(key: string): boolean {
  return !(hideComponent.value && hideComponent.value.includes(key))
}

function resolveExp(): void {
  // 反解析 表达式
  if (expression.value) {
    const arr = expression.value.split(/\s+/)
    if (arr.length >= 6) {
      //6 位以上是合法表达式
      const obj: any = {
        second: arr[0],
        min: arr[1],
        hour: arr[2],
        day: arr[3],
        month: arr[4],
        week: arr[5],
        year: arr[6] ? arr[6] : ""
      }
      crontabValueObj.value = {
        ...obj,
      }
    }
  } else {
    // 没有传入的表达式 则还原
    clearCron()
  }
}

// tab切换值
function tabCheck(index: number): void {
  tabActive.value = index
}

// 由子组件触发，更改表达式组成的字段值
function updateCrontabValue(name: keyof any, value: string, from: string): void {
  crontabValueObj.value[name] = value
}

// 表单选项的子组件校验数字格式（通过-props传递）
function checkNumber(value: number, minLimit: number, maxLimit: number): number {
  // 检查必须为整数
  value = Math.floor(value)
  if (value < minLimit) {
    value = minLimit
  } else if (value > maxLimit) {
    value = maxLimit
  }
  return value
}

// 隐藏弹窗
function hidePopup(): void {
  emit("hide")
}

// 填充表达式
function submitFill(): void {
  emit("fill", crontabValueString.value)
  hidePopup()
}

function clearCron(): void {
  // 还原选择项
  crontabValueObj.value = {
    second: "*",
    min: "*",
    hour: "*",
    day: "*",
    month: "*",
    week: "?",
    year: "",
  }
}

onMounted(() => {
  expression.value = props.expression
  hideComponent.value = props.hideComponent
})
</script>

<style lang="scss" scoped>
.cron-editor {
  :deep(.el-radio) {
    max-width: 100%;
    height: auto;
    white-space: normal;
    line-height: 1.5;
    margin-right: 0;
  }

  :deep(.el-radio__label) {
    min-width: 0;
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: .5rem;
  }

  :deep(.el-form-item) {
    margin-bottom: .625rem;
  }

  :deep(.el-input-number) { width: min(100%, 8rem); }
  :deep(.el-select) { max-width: 100%; }
}

.popup-main {
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  gap: 1rem;
}

.popup-result {
  border-top: 1px solid var(--admin-border);
  padding-top: .75rem;
  min-width: 0;

  :deep(.title) {
    margin: 0 0 .5rem;
    font-size: var(--admin-font-sm);
    font-weight: 600;
    color: var(--admin-fg);
  }

  :deep(.popup-result-scroll) {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(min(100%, 10rem), 1fr));
    gap: .375rem;
    margin: 0;
    padding: 0;
    list-style: none;

    li {
      border-radius: .55rem;
      padding: .375rem .25rem;
      text-align: center;
      background: var(--glass-inset);
      color: var(--mac-teal);
      font-size: .8125rem;
    }
  }
}

.pop_btn {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: .5rem;
  .el-button { margin: 0; }
}
</style>
