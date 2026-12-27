import {App} from 'vue'
import hasRole from './permission/hasRole'
import hasPermi from './permission/hasPermi'
import copyText from './common/copyText'

/**
 * 注册权限、角色及复制等 PC 端指令。
 *
 * @param app - 当前 Vue 应用
 */
export default function directive(app: App): void {
    app.directive('hasRole', hasRole)
    app.directive('hasPermi', hasPermi)
    app.directive('copyText', copyText)
}
