# 阿里云 OSS 业务计划和实施

<!-- 实施日期 2026-12-16 -->

## 上传流程

按用户提出的 SDK 方案，使用阿里云 Java SDK aliyun-sdk-oss 3.18.5 生成 POST 策略、计算 V4 签名和读取头像元数据。按用户明确要求，OSS
SDK 内部 HTTP 调用不受项目通用客户端限制。单例客户端按需初始化，随 Spring 容器关闭。签名在本机完成。凭证是限时 PostObject
表单，前端无需持有 AccessKey Secret。

1. 登录后向 `POST /common/uploadToken` 提交 JSON，例如 `{"fileName":"avatar.png","sourceKey":"avatar"}`。
   来源包括头像 `avatar`、公告 `notice`、通用附件 `attachment` 和资源中心 `resource`。每个文件单独签名。
   PC 同时提交 `uploadId`、`fileSize`，重试时使用返回的 `probeUrl` 检查对象。业务图片和附件返回展示地址，资源中心通过鉴权接口获取短时访问地址。
2. 后端按当前用户生成随机对象键。策略限定 Bucket、对象键、类型、1 字节至 10 MiB 及 300 秒有效期。头像只接受裁剪后的
   PNG。通用上传沿用原扩展名白名单，非图片统一按二进制下载。各组件可有更小的文件大小上限。
3. Web 逐项写入签名表单，最后附加 file。小程序使用 uni.uploadFile。直传不携带若依登录令牌。OSS 返回 200 后文件、图片、富文本保存完整
   URL。
4. 头像上传成功后向 `POST /system/user/profile/avatar` 提交 `{"key":"表单返回的对象键"}`。服务端校验当前用户目录和键格式，通过
   SDK 的 `getObjectMetadata(bucket, key)` 发起一次签名 HEAD 请求，同时确认对象存在且类型为
   image/png，再更新头像和登录缓存。对象缺失、无权访问、类型错误、大小为零或超过 10 MiB 均阻止保存。响应的 `data.url` 是完整
   URL。

原 `/common/upload`、`/common/uploads` 和 multipart 头像接口已替换，前后端应一并发布。文件与头像使用 OSS 完整
URL，两端不再拼接本地上传前缀。Excel 导入仍由后端解析。

## 代码审查与修正

<!-- 实施日期 2026-12-16 -->

- 将现有 CommonController 放到 business 包根目录，接口路径保持不变。上传凭证与头像保存各自使用独立 DTO 和 VO。头像保存返回
  `R<UpdateAvatarVo>`，Web 和小程序按 `data.url` 回显，需同步发布。
- 头像对象键格式由参数注解校验，登录用户目录由服务端核对。仅头像接口可以写入头像地址，用户新增和编辑时忽略传入的头像。个人资料保存仅接收昵称、手机、邮箱与性别，避免其他会话把旧头像写回。
- Web 和小程序按签名中指定的成功状态处理响应。小程序裁剪使用 Vue 3 响应式状态，提交时防止重复上传，失败后恢复操作。

## 签名表单

| 接口属性            | Web 与小程序提交的表单参数 |
|---------------------|----------------------------|
| key                 | key                        |
| signatureVersion    | x-oss-signature-version    |
| credential          | x-oss-credential           |
| ossDate             | x-oss-date                 |
| successActionStatus | success_action_status      |
| contentType         | x-oss-content-type         |
| forbidOverwrite     | x-oss-forbid-overwrite     |
| objectAcl（仅资源中心） | x-oss-object-acl           |
| policy              | policy                     |
| signature           | x-oss-signature            |

## 部署

<!-- 实施日期 2026-12-17 -->

`OssProperties` 在 `server/ruoyi-framework/src/main/java/com/ruoyi/framework/config/properties` 使用
`@ConfigurationProperties(prefix = "oss")` 绑定以下六项。所有上传共用同一桶及直传域名，SDK 从地域生成端点。
文件中心的目录、授权、下载和清理规则见[文件资源中心与前端上传](文件资源中心与前端上传业务计划和实施.md)。


先执行 [头像字段增量 SQL](../sql/change/阿里云OSS业务变更.sql)，将 sys_user.avatar 扩至 512 字符。

| 后端环境变量                             | 配置要求                                                                                                                                                                                                  |
|------------------------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| OSS_REGION                               | 地域 ID，例如 cn-hangzhou                                                                                                                                                                                 |
| OSS_BUCKET                               | 目标 Bucket 名称                                                                                                                                                                                          |
| OSS_ACCESS_KEY_ID、OSS_ACCESS_KEY_SECRET | 仅在服务端注入。按实际目录授权上传、[读取元数据](https://help.aliyun.com/zh/oss/developer-reference/head-object)、下载与清理，仅 `resources/` 需要列举权限 |
| OSS_UPLOAD_DOMAIN                        | 上传用 HTTPS 域名，只填主机名。留空时使用 Bucket 地域域名。需使用自定义域名时绑定直连 OSS 的 CNAME 和证书                                                                                                 |
| OSS_DOMAIN                               | 资源 HTTPS 域名，只填主机名。留空时使用上传域名                                                                                                                                                           |

- 上传端按实际 Web 来源配置 CORS POST、GET 和 HEAD，资源端允许图片读取及跨域裁剪。小程序分别配置 uploadFile、downloadFile
  合法域名。保持服务器时钟同步。
- 资源 URL 必须支持客户端读取，服务端直接向 OSS 地域端点查询元数据，不经过资源域名。资源中心上传策略要求私有对象权限，预览、下载和重试检查使用短时签名。
- 表单附带禁止覆盖字段。凭证有效期内不保证只能使用一次。扩展名与 Content-Type 校验不检查文件实际字节。旧头像和未完成业务保存的对象不会自动删除，清理前需核实引用。
- 参考阿里云 [POST V4 签名](https://help.aliyun.com/zh/oss/developer-reference/signature-version-4-recommend)
  与 [PostObject 表单](https://help.aliyun.com/zh/oss/developer-reference/postobject)。

## 验证

Maven 七模块构建通过，未发现现成后端测试。使用临时测试程序分别独立复算 PNG、PDF 的 SDK 签名，检查配置缺失、扩展名、越权目录及路径穿越拒绝行为，使用本地
HTTP 服务验证 SDK 签名 HEAD 的路径、404、403、非 PNG、零字节、超限和 PNG 成功分支。用后端实际序列化的测试凭证核对 Web
与小程序的九个表单字段、头像保存对象键和应用令牌隔离。未接入真实 OSS、未实际更新头像记录、未做小程序真机验证。

## H5 头像与公告图片

<!-- 实施日期 2026-12-16 -->

头像和公告图片共用 mini/src/api/common.js，每个文件单独申请签名并使用已有上传表单。头像传入 avatar 为
true，上传后只用对象键确认。公告图片传入 avatar 为 false，成功后在正文中使用返回的资源地址。图文混合粘贴含内嵌图片时，保存前逐张直传，失败则保留当前编辑内容并阻止提交。

浏览器拦截测试覆盖裁剪 PNG、选取公告图片和粘贴含内嵌图片的图文。直传请求没有携带应用登录令牌。未向真实 OSS 写入。
