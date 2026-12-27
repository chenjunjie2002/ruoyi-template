package com.ruoyi.framework.web.service;

import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.enums.UserStatus;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.MessageUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.system.service.ISysUserService;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * 用户验证处理
 *
 * @author ruoyi
 */
@Service
@Log4j2
public class UserDetailsServiceImpl implements UserDetailsService {
    /** 标识账号已逻辑删除的配置值。 */
    @Value("${mybatis-plus.global-config.db-config.logic-delete-value}")
    private String deletedFlag;

    /** 按登录名查询账号的服务。 */
    @Autowired
    private ISysUserService userService;

    /** 校验账号密码和重试次数的服务。 */
    @Autowired
    private SysPasswordService passwordService;

    /** 查询登录用户权限的服务。 */
    @Autowired
    private SysPermissionService permissionService;

    /**
     * 查询账号、校验账号状态及密码并构建认证主体。
     *
     * @param username 登录账号
     * @return 安全框架使用的用户详情
     * @throws UsernameNotFoundException 认证接口约定的账号不存在异常
     * @throws ServiceException 账号不存在、已删除、已停用或密码校验失败时
     */
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        SysUser user = userService.selectUserByUserName(username);
        if (StringUtils.isNull(user)) {
            log.info("登录用户：{} 不存在.", username);
            throw new ServiceException(MessageUtils.message("user.not.exists"));
        } else if (deletedFlag.equals(user.getDelFlag())) {
            log.info("登录用户：{} 已被删除.", username);
            throw new ServiceException(MessageUtils.message("user.password.delete"));
        } else if (UserStatus.DISABLE.getValue().equals(user.getStatus())) {
            log.info("登录用户：{} 已被停用.", username);
            throw new ServiceException(MessageUtils.message("user.blocked"));
        }

        passwordService.validate(user);

        return createLoginUser(user);
    }

    /**
     * 为用户加载菜单权限并组装登录主体。
     *
     * @param user 已通过认证的用户
     * @return 包含权限信息的登录主体
     */
    public UserDetails createLoginUser(SysUser user) {
        return new LoginUser(user.getId(), user.getSysDeptId(), user, permissionService.getMenuPermission(user));
    }
}
