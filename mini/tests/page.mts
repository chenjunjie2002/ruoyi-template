/** Node 24 单元测试。只运行页面内指定的函数，网络、存储和 UI 依赖由各用例在内存中注入。 */
import assert from 'node:assert/strict'
import {readFileSync} from 'node:fs'
import {compileFunction} from 'node:vm'
import ts from 'typescript'
import {parse} from 'vue/compiler-sfc'

/** 测试调用实际处理函数的入口。 */
export type Invoke = (name: string, ...args: unknown[]) => unknown
/** 页面模拟依赖容器。 */
export type Scope = Record<string, unknown>
const scripts: Map<string, ts.SourceFile> = new Map<string, ts.SourceFile>()

/**
 * 读取源码，不加载页面入口和依赖。
 *
 * @param file - 相对 src 的路径
 * @returns 文件文本
 */
export function source(file: string): string {
  return readFileSync(new URL('../src/' + file, import.meta.url), 'utf8')
}

/**
 * 用 TypeScript AST 提取指定顶层声明，保留原有闭包、异常和异步流程。
 * 不执行模块初始化、导入、挂载钩子或其他组件的代码。
 *
 * @param file - 页面或工具源码路径
 * @param names - 需要一起测试的声明（以空格分隔）
 * @param scope - 外部依赖与状态
 * @returns 仅允许调用指定函数的入口
 */
export function unit(file: string, names: string, scope: Scope = {}): Invoke {
  let ast: ts.SourceFile | undefined = scripts.get(file)
  if (!ast) {
    const raw: string = source(file)
    const body: string | undefined = file.endsWith('.vue') ? parse(raw).descriptor.scriptSetup?.content : raw
    assert.ok(body, file)
    ast = ts.createSourceFile(file + '.ts', body, ts.ScriptTarget.Latest, true, ts.ScriptKind.TS)
    scripts.set(file, ast)
  }
  const selected: string[] = names.split(' ')
  const statements: string[] = []
  for (const node of ast.statements) {
    const key: string | undefined = ts.isFunctionDeclaration(node) ? node.name?.text :
      ts.isVariableStatement(node) ? node.declarationList.declarations[0]?.name.getText(ast) : undefined
    if (key && selected.includes(key)) statements.push(node.getText(ast).replace(/^export /, ''))
  }
  assert.equal(statements.length, selected.length, file + ' 缺少待测声明 ' + names)
  const body: string = ts.transpileModule(statements.join('\n'), {
    compilerOptions: {target: ts.ScriptTarget.ESNext, module: ts.ModuleKind.None}
  }).outputText
  const api: unknown = compileFunction('"use strict";\n' + body + '\nreturn {' + selected.join(',') + '}', Object.keys(scope), {filename: file})(...Object.values(scope))
  assert.ok(api && typeof api === 'object')
  return (name: string, ...args: unknown[]): unknown => {
    assert.ok(selected.includes(name), file + ' 未选择 ' + name)
    const run: unknown = Reflect.get(api, name)
    if (typeof run !== 'function') {
      assert.equal(args.length, 0, name + ' 并非可调用的方法')
      return run
    }
    return run(...args)
  }
}

/**
 * 提供可观察的内存函数，依次记录各次调用的原始参数。
 *
 * @param calls - 实参记录
 * @returns 模拟异步方法
 */
export function capture(calls: unknown[][]): (...args: unknown[]) => Promise<void> {
  return async (...args: unknown[]): Promise<void> => { calls.push(args) }
}

/** 模拟不产生副作用的消息通知。 */
export function noop(): void {}

