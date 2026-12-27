package com.ruoyi.common.constant;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.regex.Pattern;

/** 文件资源的来源、可见范围和存储对象约束。 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class FileConstants {
    /** 文件资源中心的私有上传来源 */
    public static final String RESOURCE = "resource";
    /** 通用附件的上传来源 */
    public static final String ATTACHMENT = "attachment";
    /** 用户头像的上传来源和引用类型 */
    public static final String AVATAR = "avatar";
    /** 公告图片的上传来源和引用类型 */
    public static final String NOTICE = "notice";
    /** 上传接口接受的文件来源标识规则 */
    public static final String SOURCE_PATTERN = RESOURCE + "|" + ATTACHMENT + "|" + AVATAR + "|" + NOTICE;
    /** 上传任务编号的十六进制字符数 */
    public static final int UPLOAD_ID_LENGTH = 32;
    /** 客户端上传任务编号的校验规则 */
    public static final String UPLOAD_ID_PATTERN = "[a-f0-9]{" + UPLOAD_ID_LENGTH + "}";
    /** 私有文件资源的对象键前缀 */
    public static final String RESOURCE_PREFIX = "resources/";
    /** 单个文件名的校验规则，排除路径分隔符、控制字符和非法符号 */
    public static final String FILE_NAME_PATTERN = "[^/\\\\:*?\"<>|\\p{Cntrl}]{1,255}";
    /** 解析私有资源对象键中的上传人、任务目录和文件名 */
    public static final Pattern RESOURCE_OBJECT = Pattern.compile(RESOURCE_PREFIX + "([1-9][0-9]{0,18})/(" + UPLOAD_ID_PATTERN + ")/(" + FILE_NAME_PATTERN + ")");
    /** 识别头像和业务附件对象键的路径规则 */
    public static final Pattern BUSINESS_OBJECT = Pattern.compile("(" + Constants.FILE_AVATAR_PREFIX + "|" + Constants.FILE_UPLOAD_PREFIX
            + ")([1-9][0-9]{0,18})/[a-f0-9]{32}(?:\\.([a-z0-9]{1,16})|/(" + FILE_NAME_PATTERN + "))");
    /** 从富文本图片标签提取 src 属性值的正则表达式 */
    public static final Pattern IMAGE_URL = Pattern.compile("(?i)<img\\b[^>]*?\\s+src\\s*=\\s*[\"']([^\"']+)[\"']");
    /** 仅查询本人上传的正常文件 */
    public static final String MINE = "mine";
    /** 仅查询已被业务引用的正常文件 */
    public static final String REFERENCED = "business";
    /** 仅查询尚未被业务引用的正常文件 */
    public static final String UNUSED = "unused";
    /** 仅查询已移入回收站的文件 */
    public static final String TRASH = "trash";
    /** 文件列表允许提交的查询范围 */
    public static final String SCOPE_PATTERN = "all|" + MINE + "|" + REFERENCED + "|" + UNUSED + "|" + TRASH;
    /** 查看文件资源列表的权限 */
    public static final String LIST = "system:file:list";
    /** 跨用户管理文件资源的权限 */
    public static final String MANAGE = "system:file:manage";
    /** 向文件资源中心上传文件的权限 */
    public static final String UPLOAD = "system:file:upload";
    /** 申请文件预览和下载链接的权限 */
    public static final String DOWNLOAD = "system:file:download";
    /** 修改文件显示名称的权限 */
    public static final String RENAME = "system:file:rename";
    /** 将文件移入回收站的权限 */
    public static final String REMOVE = "system:file:remove";
    /** 恢复回收站文件的权限 */
    public static final String RESTORE = "system:file:restore";
    /** 彻底删除回收站文件和存储对象的权限 */
    public static final String PURGE = "system:file:purge";
    /** 查看头像引用所需的用户查询权限 */
    public static final String USER_QUERY = "system:user:query";
    /** 查看公告引用所需的公告查询权限 */
    public static final String NOTICE_QUERY = "system:notice:query";
    /** 发布公告时上传正文图片的权限 */
    public static final String NOTICE_ADD = "system:notice:add";
    /** 编辑公告时上传正文图片的权限 */
    public static final String NOTICE_EDIT = "system:notice:edit";
    /** 个人头像使用的 PNG 文件名 */
    public static final String AVATAR_NAME = "avatar.png";
    /** 文件列表每页条数及批量操作文件数的上限 */
    public static final int MAX_SELECTION = 100;
    /** 每次从存储服务列举的对象数上限 */
    public static final int LIST_BATCH = 500;
    /** 预览和下载凭据有效期（秒） */
    public static final int SIGNED_SECONDS = 120;
    /** 本地文件上传、探测和读取接口的公共路径 */
    public static final String LOCAL_API = "/common/storage";
    /** 本地上传票据的 Redis 键前缀 */
    public static final String LOCAL_UPLOAD = "file:upload:";
    /** 本地读取票据的 Redis 键前缀 */
    public static final String LOCAL_READ = "file:read:";
    /** 本地文件大小探测票据的 Redis 键前缀 */
    public static final String LOCAL_PROBE = "file:probe:";

    /** Base64 每三个字节编码为四字符，另为票据、开关和 JSON 结构预留空间。 */
    public static final int MAX_FILE_BODY_BYTES = (Constants.FILE_MAX_BYTES + 2) / 3 * 4 + 1024;

    /**
     * 判断请求体中是否包含 Base64 编码的文件。
     *
     * @param servletPath 不含应用上下文的请求路径
     * @return 本地上传和用户导入路径返回 true
     */
    public static boolean isFileBody(String servletPath) {
        return (LOCAL_API + "/upload").equals(servletPath) || "/system/user/importData".equals(servletPath);
    }
}
