<template>
  <el-date-picker ref="picker" v-bind="$attrs" :type="type" :model-value="modelValue" :value-format="valueFormat"
                  popper-class="filter-range-panel" :popper-options="rangePopper" :single-panel="range && singleMonth"
                  :default-time="type === 'datetimerange' ? dayBounds : undefined"
                  @update:model-value="commit"
                  @visible-change="open" @panel-change="panelChange($event)" @calendar-change="select">
    <template v-if="range" #sidebar>
      <section class="holiday-tools" aria-label="假期与休班">
        <div v-if="info.periods.length" class="holiday-presets">
          <span>{{ info.year }} 年假期</span>
          <button v-for="period in info.periods" :key="period.date" type="button"
                  :aria-pressed="period.active" :title="period.title" :aria-label="period.title"
                  @mousedown.prevent @click="choose(period.date, period.end)">
            {{ period.name }}
          </button>
        </div>
        <div class="holiday-info" aria-live="polite">
          <span v-if="!info.summary && !info.detail && !info.status" class="calendar-key">
            <b>休</b> 放假　<b>班</b> 补班
          </span>
          <span v-if="info.summary" class="holiday-summary">{{ info.summary }}</span>
          <span v-if="info.detail" class="holiday-detail">{{ info.detail }}</span>
          <span v-if="info.status">{{ info.status }}</span>
          <button v-if="info.failed.length" type="button" @mousedown.prevent @click="retry">重试</button>
        </div>
      </section>
    </template>
    <template #default="cell">
      <div v-if="cell.renderText != null || Number(cell.text) > 31" class="el-date-table-cell">
        <span class="el-date-table-cell__text">{{ cell.renderText ?? cell.text }}</span>
      </div>
      <div v-else v-for="day in [mark(cell)]" :key="cell.text" class="el-date-table-cell holiday-cell"
           :class="day.kind"
           :title="day.description" @pointerenter="inspect(cell)" @pointerleave="hover = ''">
        <span class="el-date-table-cell__text">{{ cell.renderText ?? cell.text }}</span>
        <span v-if="day.kind === 'rest' || day.kind === 'work'" class="day-mark" :class="day.kind"
              :aria-label="day.description">{{ day.mark }}</span>
        <span v-if="day.caption" class="festival-label" :aria-label="day.festival">{{ day.caption }}</span>
      </div>
    </template>
  </el-date-picker>
</template>

<script setup lang="ts">
import {dayjs} from 'element-plus'
import {useMediaQuery} from '@vueuse/core'
import {dateKey} from '@shared/holiday.js'
import {calendarDay, loadHolidays, loadPanelDates, loadRange, pickerInfo} from '@/utils/holiday'

defineOptions({inheritAttrs: false})
const props = defineProps<{
  modelValue?: string | string[] | null
  valueFormat?: string
  type: 'date' | 'datetime' | 'daterange' | 'datetimerange'
}>()
const singleMonth = useMediaQuery('(max-width: 768px)')
const rangePopper = {modifiers: [{name: 'preventOverflow', options: {altAxis: true, padding: 8, tether: false}}]}
const dayBounds: [Date, Date] = [new Date(2000, 0, 1), new Date(2000, 0, 1, 23, 59, 59)]
const range = computed(() => props.type === 'daterange' || props.type === 'datetimerange')
const emit = defineEmits(['update:modelValue'])
const picker = ref<{handleClose(): void}>()
const year = ref(new Date().getFullYear())
const start = ref('')
const end = ref('')
const hover = ref('')
const info = computed(() => pickerInfo(year.value, start.value, end.value, hover.value || end.value || start.value))

function panelChange(dates: Date[] | Date) {
  year.value = (Array.isArray(dates) ? dates[0] : dates).getFullYear()
  hover.value = ''
  void loadPanelDates(dates)
}

function parseValue(value: string | string[] | null | undefined) {
  return [value || []].flat().map(item => dayjs(item, props.valueFormat).toDate())
    .filter(date => Number.isFinite(date.getTime()))
}

function open(visible: boolean) {
  if (!visible) return
  const dates = parseValue(props.modelValue)
  panelChange(dates.length ? dates : [new Date()])
  select(dates)
}

function select(dates: (Date | string | null)[]) {
  start.value = dateKey(dates[0])
  end.value = dateKey(dates[1])
  hover.value = ''
  if (start.value && end.value) void loadRange(start.value, end.value)
}

function commit(value: string | string[] | null) {
  select(parseValue(value))
  emit('update:modelValue', value)
}

function choose(from: string, to: string) {
  // 与手选区间写入同一个筛选草稿，仍由搜索按钮提交。
  const partial = start.value && !end.value
  const datesOnly = props.type === 'daterange'
  const format = props.valueFormat || (datesOnly ? 'YYYY-MM-DD' : 'YYYY-MM-DD HH:mm:ss')
  commit([dayjs(from).startOf('day').format(format), dayjs(to).endOf('day').format(format)])
  if (partial || datesOnly) picker.value?.handleClose()
}

function retry() {
  for (const value of info.value.failed) void loadHolidays(value, true)
  void loadPanelDates(new Date(year.value, 0, 1))
}

type Cell = {dayjs?: {format(pattern: string): string}}
function mark(cell: Cell) {
  return calendarDay(cell.dayjs?.format('YYYY-MM-DD') ?? '')
}
function inspect(cell: Cell) {
  hover.value = cell.dayjs?.format('YYYY-MM-DD') ?? ''
}
</script>

<style scoped lang="scss">
@use '../../../shared/platinum';

.holiday-tools {
  padding: 10px 14px;
  display: grid;
  gap: 6px;
  font-size: 13px;
  color: var(--admin-muted);
  border-bottom: 1px solid var(--glass-line);
  background: linear-gradient(112deg, var(--accent-wash), transparent 65%);
  border-radius: var(--admin-panel-radius) var(--admin-panel-radius) 0 0;

  button {
    padding: 0 9px;
    font: inherit;
    color: var(--btn-blue);
    background: var(--glass-panel);
    border: 1px solid var(--glass-line);
    min-height: 28px;
    border-radius: 9px;
    cursor: pointer;
    &:hover, &:focus-visible { border-color: currentColor; }
    &[aria-pressed=true] { @include platinum.liquid-selection; }
  }
}

.holiday-presets, .holiday-info {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 5px 6px;
  line-height: 1.45;
}
.holiday-info { min-height: 20px; font-size: 12px; }
.calendar-key b { color: var(--btn-green); font-weight: 600; }
.calendar-key b + b { color: var(--btn-yellow); }
.holiday-summary { color: var(--admin-fg); font-variant-numeric: tabular-nums; }
.holiday-detail { color: var(--btn-violet); }

.el-date-table-cell.holiday-cell {
  display: grid;
  grid-template-columns: minmax(0,1fr);
  grid-template-rows: 24px 14px;
  height: 38px;
  padding: 0;
  align-items: center;

  .el-date-table-cell__text {
    grid-area: 1 / 1;
    position: static;
    transform: none;
    width: 24px;
    height: 24px;
    line-height: 24px;
    justify-self: center;
    border-radius: 9px;
    font-size: 13px;
    font-weight: 550;
    font-variant-numeric: tabular-nums;
  }
  .day-mark {
    grid-area: 1 / 1;
    place-self: start end;
    font-size: 10px;
    line-height: 1.2;
    font-weight: 600;
    color: var(--btn-green);
    &.work { color: var(--btn-yellow); }
  }
  .festival-label {
    color: var(--btn-violet);
    font-size: 11px;
    line-height: 14px;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
}
@media (max-width: 768px) {
  .holiday-tools { padding: 8px; }
  .holiday-presets { flex-wrap: nowrap; overflow-x: auto; white-space: nowrap; }
  .holiday-tools button { min-height: 44px; flex: none; }
}
</style>
