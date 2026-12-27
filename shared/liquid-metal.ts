// PC 与 H5 使用同一幅液银，按需传入各端自己的着色器依赖，微信端不打包 WebGL。
interface Shader {
    setSpeed(speed: number): void
    dispose(): void
    canvasElement: HTMLCanvasElement
}

interface ShaderLibrary {
    ShaderMount: new (element: HTMLElement, source: string, uniforms: Record<string, number | boolean | number[]>,
                      options: WebGLContextAttributes, speed: number, frame: number, ratio: number, limit: number) => Shader
    liquidMetalFragmentShader: string
    LiquidMetalShapes: {metaballs: number}
}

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
