<template>
  <svg :class="svgClass" :data-icon="iconClass" aria-hidden="true">
    <use :xlink:href="iconName" :fill="color"/>
  </svg>
</template>

<script lang="ts">
export default defineComponent({
  props: {
    iconClass: {
      type: String,
      required: true
    },
    className: {
      type: String,
      default: ''
    },
    color: {
      type: String,
      default: ''
    },
  },
  setup(props: any) {
    return {
      iconName: computed(() => `#icon-${props.iconClass}`),
      svgClass: computed(() => {
        if (props.className) {
          return `svg-icon ${props.className}`
        }
        return 'svg-icon'
      })
    }
  }
})
</script>

<style lang="scss">
.sub-el-icon,
.nav-icon {
  display: inline-block;
  font-size: 15px;
  margin-right: 12px;
  position: relative;
}

.svg-icon {
  width: 1em;
  height: 1em;
  position: relative;
  fill: currentColor;
  vertical-align: -2px;
  --icon-tint: #1478ed;
  --icon-color: var(--mac-blue);

  &:is([data-icon="tree"], [data-icon="online"], [data-icon="system"], [data-icon="redis-list"], [data-icon="fullscreen"], [data-icon="validCode"]) {
    --icon-tint: #00a890;
    --icon-color: var(--mac-teal);
  }
  &:is([data-icon="peoples"], [data-icon="dict"], [data-icon="tool"], [data-icon="moon"], [data-icon="password"], [data-icon="form"]) {
    --icon-tint: #8452e7;
    --icon-color: var(--mac-violet);
  }
  &:is([data-icon="post"], [data-icon="edit"], [data-icon="bell"], [data-icon="sunny"], [data-icon="job"]) {
    --icon-tint: #ef8121;
    --icon-color: var(--mac-orange);
  }
  &:is([data-icon="tree-table"], [data-icon="log"], [data-icon="question"], [data-icon="logininfor"]) {
    --icon-tint: #089abf;
    --icon-color: var(--mac-cyan);
  }
  &:is([data-icon="monitor"], [data-icon="message"], [data-icon="size"]) {
    --icon-tint: #ef538d;
    --icon-color: var(--mac-pink);
  }
}

.navbar .svg-icon:not([data-icon="github"]),
.tags-view-container .tags-view-item .svg-icon,
.el-menu--popup .svg-icon, .virtual-table .svg-icon, .el-menu--horizontal .svg-icon {
  color: var(--icon-color);
}
</style>
