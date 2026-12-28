import assert from 'node:assert/strict'
import {test} from 'node:test'
import {computed, ref, type Ref} from 'vue'
import {capture, noop, unit, type Invoke, type Scope} from './page.mts'
import {treeRows} from '../../shared/tree-branches.ts'
import {
  disabledStatus, normalStatus, regionIndex, regionLevels, rootRegion, sortOrderConstraint, validSortOrder
} from '../../shared/ui-fields.ts'
import type {Region} from '../../shared/api/system/region.ts'

const file: string = 'pages/work/region.vue'
const province: Region = {regionCode: '130000', regionName: '河北省', parentCode: rootRegion, regionLevel: 1,
  orderNum: 0, version: 9, status: normalStatus, regionAbbr: 'HEB'}
const city: Region = {...province, regionLevel: 2, regionCode: '130100', parentCode: '130000', regionName: '石家庄市'}
const county: Region = {...city, regionLevel: 3, regionCode: '130102', parentCode: '130100', regionName: '长安区'}
const rows: Region[] = [province, city, county, {...province, regionCode: '140000', regionName: '山西省', status: disabledStatus},
  {...city, regionCode: '140100', parentCode: '140000', regionName: '太原市'}]
const area: Scope = {regionIndex, rows: {value: rows}, rootRegion, treeRows, computed, normalStatus, disabledStatus, regionLevels}

type Draft = Omit<Region, 'orderNum' | 'centerLatitude' | 'centerLongitude'> & {
  orderNum: string
  centerLatitude: string
  centerLongitude: string
}

test('地区筛选使用真实地区字段，匹配零坐标、简称、闭区间时间及祖先链', (): void => {
  const filters: Invoke = unit('../../shared/table-filters.ts', 'schema filterValue filterFields')
  const applied: Ref<Record<string, string>> = ref<Record<string, string>>({})
  const expanded: Ref<Set<string>> = ref<Set<string>>(new Set<string>())
  const run: Invoke = unit(file, 'filtered index visible matches search branches toggleAll', {
    ...area, expanded, applied, current: {value: 4}, revealed: {value: '1'}, FIRST_PAGE: 1,
    fields: filters('filterFields', 'region'), filterValue: (...args: unknown[]): unknown => filters('filterValue', ...args)
  })
  const date: string = '2026-12-28 08:30:00'
  assert.equal(run('matches', {...province, createTime: date, centerLatitude: 0}, {regionAbbr: 'heb', status: normalStatus,
    centerLatitude: '0.00', beginCreateTime: date, endCreateTime: date}), true)
  assert.equal(run('matches', province, {centerLatitude: '0'}), false)
  assert.equal(run('matches', {...province, createTime: date}, {endCreateTime: '2026-12-28 08:29:59'}), false)
  run('search', {regionName: '长安区'})
  assert.deepEqual([...expanded.value], [province.regionCode, city.regionCode])
  run('toggleAll')
  assert.equal(expanded.value.size, 0)
  run('search', {})
  run('toggleAll')
  assert.deepEqual([...expanded.value], [province.regionCode, city.regionCode, '140000'])
})

test('上级地区按层级、停用祖先和当前节点排除不可选项，县级允许省直辖', (): void => {
  const form: Ref<Region> = ref<Region>({...county})
  const choosing: Ref<boolean> = ref<boolean>(true)
  const run: Invoke = unit(file, 'province index parents disabledPath selectParent changeLevel', {
    ...area, choosing, form, word: {value: ''}, errors: {value: {}}, validateField: noop
  })
  run('selectParent', '140100')
  assert.equal(form.value.parentCode, city.regionCode)
  assert.equal(choosing.value, true)
  run('selectParent', province.regionCode)
  assert.equal(form.value.parentCode, province.regionCode)
  assert.equal(choosing.value, false)
  form.value = {...province}
  run('changeLevel', county.regionLevel)
  choosing.value = true
  run('selectParent', city.regionCode)
  assert.equal(form.value.parentCode, '')
  run('selectParent', province.regionCode)
  assert.equal(form.value.parentCode, '')
  run('changeLevel', province.regionLevel)
  assert.equal(form.value.parentCode, rootRegion)
})

test('地区新增下级只允许正常省、市，按层级回填默认值', (): void => {
  const form: {value?: Region} = {}
  const openings: unknown[][] = []
  const run: Invoke = unit(file, 'province county index blank disabledPath add', {
    ...area, form, canAdd: {value: true}, locked: {value: false}, chosen: {}, show: capture(openings)
  })
  run('add', rows[4])
  run('add', county)
  assert.deepEqual(openings, [])
  run('add', city)
  assert.equal(form.value?.regionLevel, county.regionLevel)
  assert.equal(form.value?.parentCode, city.regionCode)
  assert.equal(form.value?.status, normalStatus)
  assert.deepEqual(openings, [['create']])
})

test('地区校验保护六位代码、带零邮编、排序上限及名称非空', (): void => {
  const form: Ref<Region> = ref<Region>({...city, postalCode: '010001'})
  const mode: Ref<string> = ref<string>('edit')
  const run: Invoke = unit(file, 'province levels updateField finishField validateField', {
    ...area, form, mode, errors: {value: {}}, busy: {value: false}, sortOrderConstraint, validSortOrder
  })
  run('updateField', 'regionCode', '000001')
  assert.equal(form.value.regionCode, city.regionCode)
  assert.equal(run('validateField', 'postalCode'), true)
  assert.equal(run('validateField', 'regionLevel'), true)
  mode.value = 'create'
  for (const [key, value] of Object.entries({regionName: '  ', regionCode: '012345', postalCode: '01001', orderNum: '2147483648'})) {
    run('updateField', key, value)
    assert.equal(run('validateField', key), false)
  }
  run('finishField', 'orderNum', '2147483647')
  run('finishField', 'postalCode', '010002')
  assert.equal(form.value.postalCode, '010002')
  assert.equal(run('validateField', 'orderNum'), true)
})

test('地区经纬度成对填写，允许边界值、负数和八位小数，清空后发送 null', (): void => {
  const form: {value: Draft} = {value: {...city, orderNum: '0', centerLongitude: '-180', centerLatitude: '90'}}
  const run: Invoke = unit(file, 'coordinate precision longitudeLimit latitudeLimit validateField payload', {form, errors: {value: {}}})
  assert.equal(run('coordinate', 0.00000001), '0.00000001')
  assert.equal(run('coordinate', 0), '0')
  assert.equal(run('validateField', 'centerLongitude'), true)
  assert.equal(run('validateField', 'centerLatitude'), true)
  form.value.centerLongitude = '179.123456789'
  form.value.centerLatitude = '-90.00000001'
  assert.equal(run('validateField', 'centerLongitude'), false)
  assert.equal(run('validateField', 'centerLatitude'), false)
  form.value.centerLatitude = ''
  assert.equal(run('validateField', 'centerLatitude'), false)
  form.value.centerLongitude = ''
  assert.equal(run('validateField', 'centerLatitude'), true)
  assert.deepEqual(run('payload', form.value), {...city, centerLongitude: null, centerLatitude: null})
})

test('地区只有修改权限时复用列表，不调用详情接口', async (): Promise<void> => {
  const form: {value?: {regionCode: string; centerLongitude: string}} = {}
  const opened: unknown[][] = []
  const run: Invoke = unit(file, 'precision coordinate openRow', {
    busy: {value: false}, locked: {value: false}, canQuery: {value: false}, canEdit: {value: true}, form,
    chosen: {}, show: capture(opened)
  })
  await run('openRow', city, 'detail')
  await run('openRow', {...city, centerLongitude: 0.1}, 'edit')
  assert.deepEqual(opened, [['edit']])
  assert.equal(form.value?.regionCode, city.regionCode)
  assert.equal(form.value?.centerLongitude, '0.1')
})

test('地区编辑校验定位、提交失败保留原值和版本，成功后只刷新一次', async (): Promise<void> => {
  const mode: Ref<string> = ref<string>('edit')
  const busy: Ref<boolean> = ref<boolean>(false)
  const form: {value: Draft} = {value: {...city, regionName: '', orderNum: '0', centerLongitude: '', centerLatitude: ''}}
  const focus: unknown[][] = []
  const writes: unknown[][] = []
  const done: unknown[][] = []
  const reads: unknown[][] = []
  const api: {saveRegion: ReturnType<typeof capture>} = {saveRegion: async (): Promise<void> => { throw new Error('失败') }}
  const run: Invoke = unit(file, 'payload validateField save', {
    api, busy, mode, form, locked: busy, errors: {value: {}}, canEdit: {value: true},
    editFields: {value: [{key: 'regionName'}]}, locateField: capture(focus), guard: {finish: capture(done)},
    isNotified: (): boolean => true, modal: {msgSuccess: noop}, reload: capture(reads)
  })
  await run('save')
  assert.deepEqual(focus, [['edit-regionName']])
  form.value.regionName = ' 石家庄市 '
  await run('save')
  assert.equal(mode.value, 'edit')
  assert.equal(form.value.regionName, ' 石家庄市 ')
  assert.equal(done.length, 0)
  api.saveRegion = capture(writes)
  await Promise.all([run('save'), run('save')])
  assert.deepEqual(writes, [[{...city, centerLongitude: null, centerLatitude: null}, true]])
  assert.equal(done.length, 1)
  assert.equal(reads.length, 1)
  assert.equal(mode.value, 'list')
})

test('地区启停受权限及二次确认保护，版本冲突重新读取，重复点击只提交一次', async (): Promise<void> => {
  const canChange: Ref<boolean> = ref<boolean>(false)
  const busy: Ref<boolean> = ref<boolean>(false)
  const writes: unknown[][] = []
  const reads: unknown[][] = []
  let confirmed: boolean = true
  const conflict: Error = new Error('版本冲突')
  const api: {toggleRegion: ReturnType<typeof capture>} = {toggleRegion: capture(writes)}
  const run: Invoke = unit(file, 'changeStatus', {
    ...area, busy, canChange, api, locked: busy, reload: capture(reads),
    modal: {confirm: async (): Promise<boolean> => confirmed, msgSuccess: noop},
    isVersionConflict: (err: unknown): boolean => err === conflict, isNotified: (): boolean => true
  })
  await run('changeStatus', city)
  canChange.value = true
  confirmed = false
  await run('changeStatus', city)
  assert.deepEqual(writes, [])
  confirmed = true
  await Promise.all([run('changeStatus', city), run('changeStatus', city)])
  assert.deepEqual(writes, [[city, disabledStatus]])
  assert.equal(city.status, normalStatus)
  api.toggleRegion = async (): Promise<void> => { throw conflict }
  await run('changeStatus', rows[3])
  assert.equal(reads.length, 2)
  assert.equal(busy.value, false)
})
