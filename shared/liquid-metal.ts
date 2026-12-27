// PC 与 H5 使用同一幅液银，按需传入各端自己的着色器依赖，微信端不打包 WebGL。
/** 登录页背景使用的着色器实例。 */
interface Shader {
    /**
     * 调整背景着色器的播放速度。
     *
     * @param speed - 动画速率，0 暂停
     */
    setSpeed(speed: number): void
    /**
     * 释放画布及着色器占用的资源。
     */
    dispose(): void
    /** 着色器绘制背景所用的画布 */
    canvasElement: HTMLCanvasElement
}

/** 当前端按需传入的 WebGL 背景渲染依赖。 */
interface ShaderLibrary {
    /** 将片元着色器挂载到给定容器的构造函数 */
    ShaderMount: new (element: HTMLElement, source: string, uniforms: Record<string, number | boolean | number[]>,
                      options: WebGLContextAttributes, speed: number, frame: number, ratio: number, limit: number) => Shader
    /** 液态金属效果的片元着色器源码 */
    liquidMetalFragmentShader: string
    /** 着色器支持的形状编号 */
    LiquidMetalShapes: {
    /** 登录背景使用的融合球体形状编号 */
    metaballs: number
  }
}

/**
 * 创建登录页使用的透明背景着色器。
 *
 * @param element - 承载背景画布的元素
 * @param options - 按需加载的着色器依赖
 * @param speed - 初始动画速率
 * @param pixelLimit - 画布允许渲染的像素数上限
 * @returns 已关联当前容器的着色器实例
 */
function createLiquidMetal(element: HTMLElement, {ShaderMount, liquidMetalFragmentShader, LiquidMetalShapes}: ShaderLibrary,
                           speed: number, pixelLimit: number): Shader {
    return new ShaderMount(element, liquidMetalFragmentShader, {
        u_fit: 1, u_scale: .82, u_rotation: -20, u_originX: .5, u_originY: .5,
        u_offsetX: 0, u_offsetY: 0, u_worldWidth: 0, u_worldHeight: 0,
        u_colorBack: [0, 0, 0, 0], u_colorTint: [1, 1, 1, 0],
        u_repetition: 4.2, u_shiftRed: .035, u_shiftBlue: .11, u_contour: .5,
        u_softness: .24, u_distortion: .55, u_angle: 35,
        u_shape: LiquidMetalShapes.metaballs, u_isImage: false
    }, {alpha: true, powerPreference: 'low-power'}, speed, 4200, 1, pixelLimit)
}

// 仅在登录和注册挂载，隐藏时由 ShaderMount 暂停。加载失败或设备不支持 WebGL2 时显示同一帧静态图。
/**
 * 在登录或注册页挂载动态背景并跟随减少动态效果偏好，加载失败时保留静态背景。
 *
 * @param element - 承载背景的容器
 * @param lib - 当前端提供的着色器库
 * @param pixelLimit - 画布像素数上限
 * @returns 注销监听并释放着色器的清理函数
 */
export function attachLiquidMetal(element: HTMLElement, lib: ShaderLibrary, pixelLimit: number): () => void {
    const media: MediaQueryList = window.matchMedia('(prefers-reduced-motion: reduce)')
    let mount: Shader | undefined
    function speed(): 0 | 0.16 {
        return media.matches ? 0 : .16
    }
    function update(): void {
        mount?.setSpeed(speed())
    }
    function release(): void {
        media.removeEventListener('change', update)
        mount?.canvasElement.removeEventListener('webglcontextlost', release)
        mount?.dispose()
        mount = undefined
    }
    try {
        mount = createLiquidMetal(element, lib, speed(), pixelLimit)
        media.addEventListener('change', update)
        mount.canvasElement.addEventListener('webglcontextlost', release)
    } catch {
        release()
        element.replaceChildren()
    }
    return release
}

// 同心折射线在文字下方扩散。选中切换时从实时的 --liquid-image 读取曲面，避免按下前的底图盖住新状态。
/**
 * 从指针按下位置向元素边缘扩散波纹，缺少所需浏览器能力时跳过。
 *
 * @param item - 触发效果的按钮或菜单项
 * @param event - 用于确定起点的指针事件
 */
export function playGlassRipple(item: HTMLElement, event: PointerEvent): void {
    const rect: DOMRect = item.getBoundingClientRect()
    if (!rect.width || !rect.height || !window.CSS?.registerProperty || !item.animate) return
    item.getAnimations().find((a: Animation): boolean => a.id === 'mac-ripple')?.cancel()
    const x: number = event.clientX - rect.left
    const y: number = event.clientY - rect.top
    const radius: number = Math.hypot(Math.max(x, rect.width - x), Math.max(y, rect.height - y))
    const style: CSSStyleDeclaration = getComputedStyle(item)
    const base: string = style.getPropertyValue('--liquid-image') ? 'none' : style.backgroundImage
    const crest: string = 'color-mix(in srgb, var(--wave-crest) var(--wave-ink), transparent)'
    const trough: string = 'color-mix(in srgb, var(--wave-trough) var(--wave-ink), transparent)'
    const echo: string = 'color-mix(in srgb, var(--wave-crest) calc(var(--wave-ink) * .55), transparent)'
    const backgroundImage: string = `radial-gradient(circle at ${x}px ${y}px,
        transparent calc(var(--wave-size) * .67 - 3px), ${echo} calc(var(--wave-size) * .67),
        transparent calc(var(--wave-size) * .67 + 2px), transparent calc(var(--wave-size) - 8px),
        ${trough} calc(var(--wave-size) - 2px), ${crest} var(--wave-size),
        transparent calc(var(--wave-size) + 4px)), var(--liquid-image, ${base})`
    item.animate([
        {backgroundImage, '--wave-size': '0px', '--wave-ink': '72%'},
        {backgroundImage, '--wave-size': `${radius * .52}px`, '--wave-ink': '44%', offset: .45},
        {backgroundImage, '--wave-size': `${radius + 5}px`, '--wave-ink': '0%'}
    ], {id: 'mac-ripple', duration: 540, easing: 'cubic-bezier(.22,.44,.36,1)'})
}
