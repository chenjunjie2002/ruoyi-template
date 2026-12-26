package com.ruoyi.common.constant;

import java.util.regex.Pattern;

/** 文件资源的来源、可见范围和存储对象约束。 */
public final class FileConstants {
    private FileConstants() {
    }

    public static final String RESOURCE = "resource";
    public static final String ATTACHMENT = "attachment";
    public static final String AVATAR = "avatar";
    public static final String NOTICE = "notice";
    public static final String SOURCE_PATTERN = RESOURCE + "|" + ATTACHMENT + "|" + AVATAR + "|" + NOTICE;
    public static final int UPLOAD_ID_LENGTH = 32;
    public static final String UPLOAD_ID_PATTERN = "[a-f0-9]{" + UPLOAD_ID_LENGTH + "}";
    public static final String RESOURCE_PREFIX = "resources/";
    public static final String FILE_NAME_PATTERN = "[^/\\\\:*?\"<>|\\p{Cntrl}]{1,255}";
    public static final Pattern RESOURCE_OBJECT = Pattern.compile(RESOURCE_PREFIX + "([1-9][0-9]{0,18})/(" + UPLOAD_ID_PATTERN + ")/(" + FILE_NAME_PATTERN + ")");
    public static final Pattern BUSINESS_OBJECT = Pattern.compile("(" + Constants.FILE_AVATAR_PREFIX + "|" + Constants.FILE_UPLOAD_PREFIX
            + ")([1-9][0-9]{0,18})/[a-f0-9]{32}(?:\\.([a-z0-9]{1,16})|/(" + FILE_NAME_PATTERN + "))");
    public static final Pattern IMAGE_URL = Pattern.compile("(?i)<img\\b[^>]*?\\s+src\\s*=\\s*[\"']([^\"']+)[\"']");
    public static final String MINE = "mine";
    public static final String REFERENCED = "business";
    public static final String UNUSED = "unused";
    public static final String TRASH = "trash";
    public static final String SCOPE_PATTERN = "all|" + MINE + "|" + REFERENCED + "|" + UNUSED + "|" + TRASH;
    public static final String LIST = "system:file:list";
    public static final String MANAGE = "system:file:manage";
    public static final String UPLOAD = "system:file:upload";
    public static final String DOWNLOAD = "system:file:download";
    public static final String RENAME = "system:file:rename";
    public static final String REMOVE = "system:file:remove";
    public static final String RESTORE = "system:file:restore";
    public static final String PURGE = "system:file:purge";
    public static final String USER_QUERY = "system:user:query";
    public static final String NOTICE_QUERY = "system:notice:query";
    public static final String NOTICE_ADD = "system:notice:add";
    public static final String NOTICE_EDIT = "system:notice:edit";
    public static final String AVATAR_NAME = "avatar.png";
    public static final int MAX_SELECTION = 100;
    public static final int LIST_BATCH = 500;
    public static final int SIGNED_SECONDS = 120;
    public static final String LOCAL_API = "/common/storage";
    public static final String LOCAL_UPLOAD = "file:upload:";
    public static final String LOCAL_READ = "file:read:";
    public static final String LOCAL_PROBE = "file:probe:";

    /** Base64 每三个字节编码为四字符，另为票据、开关和 JSON 结构预留空间。 */
    public static final int MAX_FILE_BODY_BYTES = (Constants.FILE_MAX_BYTES + 2) / 3 * 4 + 1024;

    public static boolean isFileBody(String servletPath) {
        return (LOCAL_API + "/upload").equals(servletPath) || "/system/user/importData".equals(servletPath);
    }
}
