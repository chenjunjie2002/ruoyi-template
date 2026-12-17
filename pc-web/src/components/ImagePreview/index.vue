<template>
  <el-image
      :src="`${realSrc}`"
      fit="cover" lazy
      :initial-index="initialIndex"
      :alt="alt"
      :style="`width:${realWidth};height:${realHeight};`"
      :preview-src-list="realSrcList"
      preview-teleported
  >
    <template #error>
      <div class="image-slot">
        <el-icon>
          <picture-filled/>
        </el-icon>
      </div>
    </template>
  </el-image>
</template>

<script setup lang="ts">

const props = defineProps({
  initialIndex: {type: Number, default: 0},
  alt: {type: String, default: ''},
  src: {
    type: String,
    default: ""
  },
  width: {
    type: [Number, String],
    default: ""
  },
  height: {
    type: [Number, String],
    default: ""
  }
})

const realSrcList = computed(() => props.src.startsWith('data:') ? [props.src] : props.src.split(',').filter(Boolean))
const realSrc = computed(() => realSrcList.value[props.initialIndex] || '')

const realWidth = computed(() =>
    typeof props.width == "string" ? props.width : `${props.width}px`
)

const realHeight = computed(() =>
    typeof props.height == "string" ? props.height : `${props.height}px`
)
</script>

<style lang="scss" scoped>
.el-image {
  border-radius: 5px;
  background-color: var(--admin-border);
  box-shadow: 0 0 5px 1px var(--admin-border);

  :deep(.el-image__inner) {
    transition: all 0.3s;
    cursor: pointer;

    &:hover {
      transform: scale(1.2);
    }
  }

  :deep(.image-slot) {
    display: flex;
    justify-content: center;
    align-items: center;
    width: 100%;
    height: 100%;
    color: var(--admin-muted);
    font-size: 30px;
  }
}
</style>
