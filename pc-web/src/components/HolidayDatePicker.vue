<template>
  <el-date-picker v-bind="$attrs" @visible-change="open" @panel-change="loadPanelDates">
    <template #default="cell">
      <div v-for="day in [mark(cell)]" :key="cell.text" class="el-date-table-cell holiday-cell"
           :title="day?.description">
        <span class="el-date-table-cell__text">{{ cell.renderText ?? cell.text }}</span>
        <span v-if="day?.mark && day.kind !== 'festival'" class="day-mark" :class="day.kind"
              :aria-label="day.description">{{ day.mark }}</span>
        <span v-if="day?.festival" class="festival-label" :aria-hidden="day.kind !== 'festival'"
              :aria-label="day.festival">{{ day.festivalCount > 1 ? day.festivalCount + ' 项' : day.festival }}</span>
      </div>
    </template>
  </el-date-picker>
</template>

<script setup lang="ts">
import {useAttrs} from 'vue'
import {calendarDay, loadPanelDates} from '@/utils/holiday'

defineOptions({inheritAttrs: false})
const attrs = useAttrs()

function open(visible: boolean) {
  if (!visible) return
  const value = attrs.modelValue ?? attrs['model-value'] ?? attrs.defaultValue ?? attrs['default-value']
  const dates = [value].flat().filter(item => item != null).map(item => {
    if (typeof item === 'string' && /^\d{4}-\d{2}/.test(item)) {
      return new Date(Number(item.slice(0, 4)), Number(item.slice(5, 7)) - 1, 1)
    }
    return item instanceof Date || typeof item === 'number' ? new Date(item) : new Date(String(item))
  }).filter(date => !Number.isNaN(date.getTime()))
  loadPanelDates(dates.length ? dates : new Date())
}

function mark(cell: {dayjs?: {format(pattern: string): string}}) {
  const date = cell.dayjs?.format('YYYY-MM-DD')
  return date ? calendarDay(date) : undefined
}
</script>

<style scoped lang="scss">
.el-date-table-cell.holiday-cell {
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  grid-template-rows: 22px 12px;
  height: 34px;
  padding: 0;
  align-items: center;

  .el-date-table-cell__text {
    grid-area: 1 / 1;
    position: static;
    transform: none;
    height: 22px;
    width: 22px;
    line-height: 22px;
  }

  .day-mark {
    grid-area: 1 / 1;
    place-self: start end;
    font-size: .625rem;
    line-height: 1.1;
    font-weight: 650;
    color: var(--mac-teal);
    &.work { color: var(--mac-orange); }
    &.weekend { color: var(--mac-blue); }
  }
  .festival-label {
    color: var(--mac-violet);
    font-size: .625rem;
    line-height: 12px;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
}
</style>
