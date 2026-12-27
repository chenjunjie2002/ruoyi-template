package com.ruoyi.system.service.impl.facility;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.StrUtil;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.dto.UpdatePasswordDto;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.pojo.SysUserImportPojo;
import com.ruoyi.common.enums.ErrorCodeEnums;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.experimental.UtilityClass;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** 校验用户权限、账号资料、密码及导入数据。 */
@UtilityClass
public class SysUserServiceImplFacility {
    /**
     * 检查请求中的全部用户编号是否在可见范围内。
     *
     * @param userIds 待检查的用户编号集合
     * @param visible 应用数据范围后的用户查询结果
     * @throws ServiceException 至少一个编号不存在或不可见
     */
    public void checkDataScope(List<String> userIds, List<SysUser> visible) {
        Set<String> allowed = visible.stream().map(SysUser::getId).collect(Collectors.toSet());
        if (!allowed.containsAll(userIds)) {
            throw new ServiceException("没有权限访问用户数据！");
        }
    }

    /**
     * 判断当前用户是否可以使用已查询的账号、手机号或邮箱。
     *
     * @param user 待保存的用户
     * @param existing 匹配相同字段值的已有用户
     * @return 没有匹配记录或匹配到本人时返回 true
     */
    public boolean unique(SysUser user, SysUser existing) {
        return existing == null || existing.getId().equals(user.getId());
    }

    /**
     * 将用户字段唯一性检查结果转换为业务提示。
     *
     * @param user 待保存的用户
     * @param unique 字段值是否唯一
     * @param create 是否为新增操作
     * @param field 用于提示的字段名称
     * @throws ServiceException 该字段值已被占用
     */
    public void checkUnique(SysUser user, boolean unique, boolean create, String field) {
        if (!unique) {
            String action = create ? "新增" : "修改";
            throw new ServiceException(action + "用户'" + user.getUserName() + "'失败，" + field + "已存在");
        }
    }

    /**
     * 校验用户编号非空，并禁止操作内置超级管理员用户。
     *
     * @param userIds 本次操作的用户编号
     * @throws ServiceException 缺少编号或操作目标包含超级管理员
     */
    public void checkAllowed(String... userIds) {
        if (ArrayUtil.isEmpty(userIds) || Arrays.stream(userIds).anyMatch(StrUtil::isBlank)) {
            throw new ServiceException(ErrorCodeEnums.INVALID_ARGUMENT);
        }
        if (ArrayUtil.contains(userIds, UserConstants.ADMIN_USER_ID)) {
            throw new ServiceException("不允许操作超级管理员用户");
        }
    }

    /**
     * 校验待删除用户列表，排除当前用户和内置管理员。
     *
     * @param userId 当前登录用户编号
     * @param userIds 待删除的用户编号
     * @throws ServiceException 用户编号无效或包含受保护账号
     */
    public void checkRemovable(String userId, String... userIds) {
        if (ArrayUtil.contains(userIds, userId)) {
            throw new ServiceException("当前用户不能删除");
        }
        checkAllowed(userIds);
    }

    /**
     * 检查导入工作表包含可处理的用户行。
     *
     * @param rows 解析后的用户数据行
     * @throws ServiceException 导入数据为空
     */
    public void checkImportRows(List<SysUserImportPojo> rows) {
        if (CollUtil.isEmpty(rows)) {
            throw new ServiceException("导入用户数据不能为空！");
        }
    }

    /**
     * 确认账号存在并返回用户记录。
     *
     * @param user 按编号查询到的用户
     * @return 已确认存在的用户
     * @throws ServiceException 账号不存在
     */
    public SysUser requireUser(SysUser user) {
        if (user == null) {
            throw new ServiceException("用户不存在");
        }
        return user;
    }

    /**
     * 用已存密码摘要核对原密码，并拒绝与原密码相同的新密码。
     *
     * @param updatePasswordDto 原密码和新密码
     * @param password 已存储的密码摘要
     * @throws ServiceException 原密码不匹配或新旧密码相同
     */
    public void checkPassword(UpdatePasswordDto updatePasswordDto, String password) {
        if (!SecurityUtils.matchesPassword(updatePasswordDto.getOldPassword(), password)) {
            throw new ServiceException("修改密码失败，旧密码错误");
        }
        if (SecurityUtils.matchesPassword(updatePasswordDto.getNewPassword(), password)) {
            throw new ServiceException("新密码不能与旧密码相同");
        }
    }

    /**
     * 校验头像对象键属于当前用户的头像目录。
     *
     * @param key 上传后取得的存储对象键
     * @param userId 当前用户编号
     * @throws ServiceException 对象键未使用当前用户的头像目录前缀
     */
    public void checkAvatar(String key, String userId) {
        if (!StrUtil.startWith(key, Constants.FILE_AVATAR_PREFIX + userId + "/")) {
            throw new ServiceException("头像地址不正确");
        }
    }

    /**
     * 校验单行导入资料、账号重复情况以及用户和部门的数据范围。
     *
     * @param validator 实体约束校验器
     * @param user 从导入行转换的用户
     * @param existing 同账号用户，新增时为 null
     * @param duplicate 是否存在不允许覆盖的重复账号
     * @param admin 操作人是否为内置管理员
     * @param allowedUsers 操作人可访问的用户编号
     * @param allowedDepts 操作人可访问的部门编号
     * @throws ServiceException 资料不合法、账号受保护或超出允许的数据范围
     */
    public void checkImportUser(Validator validator, SysUser user, SysUser existing, boolean duplicate,
                                boolean admin, Set<String> allowedUsers, Set<String> allowedDepts) {
        Set<ConstraintViolation<SysUser>> errors = validator.validate(user);
        if (!errors.isEmpty()) {
            throw new ServiceException(errors.stream()
                    .map((ConstraintViolation<SysUser> error) -> error.getPropertyPath() + ": " + error.getMessage())
                    .collect(Collectors.joining(", ")));
        }
        if (duplicate) {
            throw new ServiceException("用户账号已存在");
        }
        if (existing != null) {
            checkAllowed(existing.getId());
            if (!admin && !allowedUsers.contains(existing.getId())) {
                throw new ServiceException("没有权限访问用户数据！");
            }
        }
        String deptId = user.getSysDeptId();
        if (!admin && deptId != null && !UserConstants.KEEP_DEPT_ID.equals(deptId) && !allowedDepts.contains(deptId)) {
            throw new ServiceException("没有权限访问部门数据！");
        }
    }

    /**
     * 确认本次导入行只写入一条用户记录。
     *
     * @param rows 受影响的用户行数
     * @param insert true 表示新增，false 表示更新
     * @throws ServiceException 新增时部门无效，或更新时用户已删除或版本冲突
     */
    public void requireImportResult(int rows, boolean insert) {
        if (rows != 1) {
            throw new ServiceException(insert ? "所属部门不存在或已删除" : ErrorCodeEnums.VERSION_CONFLICT.getLabel());
        }
    }
}
