<script setup>
  import config from './config'
  import { useConfigStore } from '@/store'
  import { checkLogin } from './permission'
  import { onLaunch } from '@dcloudio/uni-app'

  onLaunch(({ path }) => {
    useConfigStore().setConfig(config)
    // #ifdef H5
    if (path && path !== 'pages/login') checkLogin('/' + path)
    // #endif
  })
</script>

<style lang="scss">
  @import '@/static/scss/index.scss'
</style>
