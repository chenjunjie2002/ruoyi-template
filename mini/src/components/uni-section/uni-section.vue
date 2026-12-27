<template>
  <view class="uni-section">
    <view class="uni-section-header" @click="emit('click')">
      <view class="uni-section-header__decoration" v-if="type" :class="type"/>
      <slot v-else name="decoration"></slot>

      <view class="uni-section-header__content">
        <text :style="{'font-size':titleFontSize,'color':titleColor}" class="uni-section__content-title"
              :class="{'distraction':!subTitle}">{{ title }}
        </text>
        <text v-if="subTitle" :style="{'font-size':subTitleFontSize,'color':subTitleColor}"
              class="uni-section-header__content-sub">{{ subTitle }}
        </text>
      </view>

      <view class="uni-section-header__slot-right">
        <slot name="right"></slot>
      </view>
    </view>

    <view class="uni-section-content" :style="{padding: contentPadding}">
      <slot/>
    </view>
  </view>
</template>

<script setup lang="ts">
import {computed, watch, type ComputedRef} from 'vue'

const emit: (evt: 'click') => void = defineEmits<{
  /** 点击区块触发的通知。 */
  click: []
}>()
/** 区块标题、副标题与内容边距配置。 */
interface SectionProps {
  /** 区块主标题。 */
  title: string
  /** 主标题前的标记形状。 */
  type?: 'line' | 'circle' | 'square'
  /** 主标题字号。 */
  titleFontSize?: string
  /** 主标题颜色。 */
  titleColor?: string
  /** 副标题文字。 */
  subTitle?: string
  /** 副标题字号。 */
  subTitleFontSize?: string
  /** 副标题颜色。 */
  subTitleColor?: string
  /** 内容区内边距。 */
  padding?: boolean | string
}
const props: Readonly<SectionProps> = withDefaults(defineProps<SectionProps>(), {
  titleFontSize: '14px', titleColor: '#333', subTitleFontSize: '12px', subTitleColor: '#999'
})

const contentPadding: ComputedRef<string> = computed<string>((): string => typeof props.padding === 'string' ? props.padding : props.padding ? '10px' : '')
watch((): string => props.title, (title: string): void => {
  if (title) uni.report?.('title', title)
})
</script>
<style lang="scss">

.uni-section {
  background-color: var(--glass-panel);

  .uni-section-header {
    position: relative;
    /* #ifndef APP-NVUE */
    display: flex;
    /* #endif */
    flex-direction: row;
    align-items: center;
    padding: 12px 10px;
    font-weight: normal;

    &__decoration {
      margin-right: 6px;
      background-color: var(--admin-primary);

      &.line {
        width: 4px;
        height: 12px;
        border-radius: 10px;
      }

      &.circle {
        width: 8px;
        height: 8px;
        border-top-right-radius: 50px;
        border-top-left-radius: 50px;
        border-bottom-left-radius: 50px;
        border-bottom-right-radius: 50px;
      }

      &.square {
        width: 8px;
        height: 8px;
      }
    }

    &__content {
      /* #ifndef APP-NVUE */
      display: flex;
      /* #endif */
      flex-direction: column;
      flex: 1;
      color: var(--admin-fg);

      .distraction {
        flex-direction: row;
        align-items: center;
      }

      &-sub {
        margin-top: 2px;
      }
    }

    &__slot-right {
      font-size: 14px;
    }
  }

  .uni-section-content {
    font-size: 14px;
  }
}
</style>
