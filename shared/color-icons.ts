// Microsoft Fluent UI System Icons（MIT）。只打包实际使用的图标，未映射项仍使用项目原图。
import home from '@fluentui/svg-icons/icons/home_24_color.svg?inline'
import person from '@fluentui/svg-icons/icons/person_24_color.svg?inline'
import peopleTeam from '@fluentui/svg-icons/icons/people_team_24_color.svg?inline'
import appsList from '@fluentui/svg-icons/icons/apps_list_24_color.svg?inline'
import org from '@fluentui/svg-icons/icons/org_24_color.svg?inline'
import briefcase from '@fluentui/svg-icons/icons/briefcase_24_color.svg?inline'
import bookDatabase from '@fluentui/svg-icons/icons/book_database_24_color.svg?inline'
import bookOpen from '@fluentui/svg-icons/icons/book_open_24_color.svg?inline'
import settings from '@fluentui/svg-icons/icons/settings_24_color.svg?inline'
import options from '@fluentui/svg-icons/icons/options_24_color.svg?inline'
import toolbox from '@fluentui/svg-icons/icons/toolbox_24_color.svg?inline'
import wrenchScrewdriver from '@fluentui/svg-icons/icons/wrench_screwdriver_24_color.svg?inline'
import gauge from '@fluentui/svg-icons/icons/gauge_24_color.svg?inline'
import laptop from '@fluentui/svg-icons/icons/laptop_24_color.svg?inline'
import megaphoneLoud from '@fluentui/svg-icons/icons/megaphone_loud_24_color.svg?inline'
import alert from '@fluentui/svg-icons/icons/alert_24_color.svg?inline'
import mail from '@fluentui/svg-icons/icons/mail_24_color.svg?inline'
import clipboardTask from '@fluentui/svg-icons/icons/clipboard_task_24_color.svg?inline'
import history from '@fluentui/svg-icons/icons/history_24_color.svg?inline'
import personAvailable from '@fluentui/svg-icons/icons/person_available_24_color.svg?inline'
import textBulletListSquare from '@fluentui/svg-icons/icons/text_bullet_list_square_24_color.svg?inline'
import documentText from '@fluentui/svg-icons/icons/document_text_24_color.svg?inline'
import database from '@fluentui/svg-icons/icons/database_24_color.svg?inline'
import documentFolder from '@fluentui/svg-icons/icons/document_folder_24_color.svg?inline'
import cloud from '@fluentui/svg-icons/icons/cloud_24_color.svg?inline'
import calendar from '@fluentui/svg-icons/icons/calendar_24_color.svg?inline'
import clock from '@fluentui/svg-icons/icons/clock_24_color.svg?inline'
import locationRipple from '@fluentui/svg-icons/icons/location_ripple_24_color.svg?inline'
import globe from '@fluentui/svg-icons/icons/globe_24_color.svg?inline'
import phone from '@fluentui/svg-icons/icons/phone_24_color.svg?inline'
import lockClosed from '@fluentui/svg-icons/icons/lock_closed_24_color.svg?inline'
import shieldCheckmark from '@fluentui/svg-icons/icons/shield_checkmark_24_color.svg?inline'
import personKey from '@fluentui/svg-icons/icons/person_key_24_color.svg?inline'
import contactCard from '@fluentui/svg-icons/icons/contact_card_24_color.svg?inline'
import apps from '@fluentui/svg-icons/icons/apps_24_color.svg?inline'
import image from '@fluentui/svg-icons/icons/image_24_color.svg?inline'
import edit from '@fluentui/svg-icons/icons/edit_24_color.svg?inline'
import paintBrush from '@fluentui/svg-icons/icons/paint_brush_24_color.svg?inline'
import link from '@fluentui/svg-icons/icons/link_24_color.svg?inline'
import flag from '@fluentui/svg-icons/icons/flag_24_color.svg?inline'
import camera from '@fluentui/svg-icons/icons/camera_24_color.svg?inline'
import questionCircle from '@fluentui/svg-icons/icons/question_circle_24_color.svg?inline'
import numberSymbolSquare from '@fluentui/svg-icons/icons/number_symbol_square_24_color.svg?inline'
import sortBars from '@fluentui/svg-icons/icons/data_bar_vertical_ascending_24_color.svg?inline'
import dataPie from '@fluentui/svg-icons/icons/data_pie_24_color.svg?inline'
import dataLine from '@fluentui/svg-icons/icons/data_line_24_color.svg?inline'
import chartMultiple from '@fluentui/svg-icons/icons/chart_multiple_24_color.svg?inline'
import code from '@fluentui/svg-icons/icons/code_24_color.svg?inline'
import table from '@fluentui/svg-icons/icons/table_24_color.svg?inline'
import weatherSunnyLow from '@fluentui/svg-icons/icons/weather_sunny_low_24_color.svg?inline'
import errorCircle from '@fluentui/svg-icons/icons/error_circle_24_color.svg?inline'
import buildingPeople from '@fluentui/svg-icons/icons/building_people_24_color.svg?inline'
import addCircle from '@fluentui/svg-icons/icons/add_circle_24_color.svg?inline'
import searchVisual from '@fluentui/svg-icons/icons/search_visual_24_color.svg?inline'
import arrowSync from '@fluentui/svg-icons/icons/arrow_sync_24_color.svg?inline'
import checkbox from '@fluentui/svg-icons/icons/checkbox_24_color.svg?inline'
import lightbulb from '@fluentui/svg-icons/icons/lightbulb_24_color.svg?inline'
import pin from '@fluentui/svg-icons/icons/pin_24_color.svg?inline'
import star from '@fluentui/svg-icons/icons/star_24_color.svg?inline'
import coinMultiple from '@fluentui/svg-icons/icons/coin_multiple_24_color.svg?inline'
import certificate from '@fluentui/svg-icons/icons/certificate_24_color.svg?inline'
import board from '@fluentui/svg-icons/icons/board_24_color.svg?inline'
import checkmarkCircle from '@fluentui/svg-icons/icons/checkmark_circle_24_color.svg?inline'

// 菜单图标名、移动端页面键和字段图标名复用同一份资源。
/** 彩色图标标识与资源地址的映射。 */
const icons: Record<string, string> = {
  home, dashboard: home,
  user: person, person, people: person, mine: person,
  peoples: peopleTeam, role: peopleTeam, avatar: peopleTeam,
  'tree-table': appsList, menu: appsList, appslist: appsList,
  tree: org, dept: org, nested: org,
  post: briefcase, suitcase: briefcase, work: briefcase,
  dict: bookDatabase, collection: bookDatabase,
  documentation: bookOpen, guide: bookOpen, example: bookOpen,
  settings, system: settings, setting: settings, gear: settings,
  config: options, options, switch: options,
  tool: toolbox, toolbox, operation: toolbox,
  build: wrenchScrewdriver,
  monitor: gauge,
  server: laptop, laptop,
  notice: megaphoneLoud, message: megaphoneLoud,
  bell: alert,
  email: mail,
  log: clipboardTask, operlog: clipboardTask, clipboard: clipboardTask,
  logininfor: history, history,
  online: personAvailable,
  list: textBulletListSquare, changes: textBulletListSquare,
  form: documentText, document: documentText, textarea: documentText,
  redis: database, 'redis-list': database, cachelist: database, druid: database,
  folder: documentFolder, files: documentFolder, folderopened: documentFolder,
  upload: cloud, uploads: cloud, cloud, download: cloud,
  date: calendar, calendar, 'date-range': calendar,
  timer: clock, 'time-range': clock, job: clock,
  region: locationRipple, location: locationRipple,
  international: globe, language: globe, compass: globe,
  phone,
  lock: lockClosed, locked: lockClosed, password: lockClosed,
  validcode: shieldCheckmark, shield: shieldCheckmark,
  key: personKey,
  postcard: contactCard,
  grid: apps, component: apps, tab: apps,
  picture: image, image,
  edit, editpen: edit, compose: edit,
  color: paintBrush, brush: paintBrush, theme: paintBrush,
  link, connection: link,
  pricetag: flag,
  camera,
  question: questionCircle, help: questionCircle, info: questionCircle,
  tickets: numberSymbolSquare, number: numberSymbolSquare,
  chart: chartMultiple, sort: sortBars, dataline: dataLine, piechart: dataPie,
  coin: database, cpu: laptop, histogram: sortBars, odometer: gauge,
  code,
  table,
  sunny: weatherSunnyLow,
  warning: errorCircle, error: errorCircle,
  officebuilding: buildingPeople,
  button: addCircle,
  search: searchVisual,
  refresh: arrowSync,
  checkbox,
  skill: lightbulb,
  pin,
  star,
  money: coinMultiple,
  education: certificate,
  board,
  radio: checkmarkCircle
}

/**
 * 按不区分大小写的资源标识查找彩色图标。
 *
 * @param name - 图标标识
 * @returns 匹配的图标地址，未注册时为空字符串
 */
export function colorIcon(name?: string): string {
  const key: string = name?.toLowerCase() ?? ''
  return Object.prototype.hasOwnProperty.call(icons, key) ? icons[key] : ''
}
