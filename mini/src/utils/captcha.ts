import {ref, type Ref} from 'vue'
import {getCodeImg, type Credentials, type Captcha} from '@/api/login'
import type {R} from '@/utils/request'

/** 登录或注册页各自独立的图形验证码状态。 */
interface CaptchaState {
  /** 验证码图片地址，未启用或加载失败时为空。 */
  codeUrl: Ref<string>
  /** 是否展示验证码输入项。 */
  captchaEnabled: Ref<boolean>
  /** 正在获取图片及标识。 */
  codeLoading: Ref<boolean>
  /** 配置获取失败，重试成功前不允许提交。 */
  codeFailed: Ref<boolean>
  /**
   * 刷新验证码，同一页面同时仅允许一次加载。
   *
   * @returns 配置加载完成
   */
  getCode(): Promise<void>
}

/**
 * 为单个认证表单管理验证码生命周期，刷新、失败或关闭时作废旧答案及标识。
 *
 * @param form - 当前页面维护的账号和认证信息
 * @returns 页面验证码状态及刷新方法
 */
export function useCaptcha(form: Ref<Credentials>): CaptchaState {
  const codeUrl: Ref<string> = ref<string>('')
  const captchaEnabled: Ref<boolean> = ref<boolean>(false)
  const codeLoading: Ref<boolean> = ref<boolean>(false)
  const codeFailed: Ref<boolean> = ref<boolean>(false)

  async function getCode(): Promise<void> {
    if (codeLoading.value) return
    codeLoading.value = true
    codeFailed.value = false
    form.value.code = ''
    form.value.uuid = ''
    codeUrl.value = ''
    try {
      const {data}: R<Captcha> = await getCodeImg()
      captchaEnabled.value = data.captchaEnabled
      if (data.captchaEnabled) {
        codeUrl.value = 'data:image/gif;base64,' + data.img
        form.value.uuid = data.uuid
      }
    } catch {
      captchaEnabled.value = false
      codeFailed.value = true
    } finally {
      codeLoading.value = false
    }
  }

  return {codeUrl, captchaEnabled, codeLoading, codeFailed, getCode}
}
