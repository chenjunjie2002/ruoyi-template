package com.ruoyi.system.service.impl;

import cn.hutool.core.collection.ListUtil;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.exception.ExcelAnalysisException;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.common.annotation.ChangeAudit;
import com.ruoyi.common.annotation.DataScope;
import com.ruoyi.common.constant.FileConstants;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.converter.SysPostConverter;
import com.ruoyi.common.core.domain.converter.SysRoleConverter;
import com.ruoyi.common.core.domain.converter.SysUserConverter;
import com.ruoyi.common.core.domain.dto.SysUserImportDto;
import com.ruoyi.common.core.domain.dto.TestUserCreateDto;
import com.ruoyi.common.core.domain.dto.TestUserUpdateDto;
import com.ruoyi.common.core.domain.dto.UpdateAvatarDto;
import com.ruoyi.common.core.domain.dto.UpdatePasswordDto;
import com.ruoyi.common.core.domain.dto.UpdateUserProfileDto;
import com.ruoyi.common.core.domain.entity.SysDept;
import com.ruoyi.common.core.domain.entity.SysPost;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.entity.SysUserPost;
import com.ruoyi.common.core.domain.entity.SysUserRole;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.domain.pojo.SysDeptQueryPojo;
import com.ruoyi.common.core.domain.pojo.SysUserImportPojo;
import com.ruoyi.common.core.domain.pojo.SysUserQueryPojo;
import com.ruoyi.common.core.domain.vo.SysProfileVo;
import com.ruoyi.common.core.domain.vo.SysUserAuthRoleVo;
import com.ruoyi.common.core.domain.vo.SysUserDetailVo;
import com.ruoyi.common.core.domain.vo.TestUserDetailVo;
import com.ruoyi.common.core.domain.vo.TestUserListVo;
import com.ruoyi.common.core.domain.vo.UpdateAvatarVo;
import com.ruoyi.common.enums.ErrorCodeEnums;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.interf.IFileStorage;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.spring.SpringUtils;
import com.ruoyi.system.mapper.*;
import com.ruoyi.system.service.ISysConfigService;
import com.ruoyi.system.service.ISysDeptService;
import com.ruoyi.system.service.ISysFileReferenceService;
import com.ruoyi.system.service.ISysPostService;
import com.ruoyi.system.service.ISysRoleService;
import com.ruoyi.system.service.ISysUserOnlineService;
import com.ruoyi.system.service.ISysUserService;
import com.ruoyi.system.service.impl.facility.SysUserServiceImplFacility;
import jakarta.validation.Validator;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.stream.Collectors;

import static com.ruoyi.common.constant.ChangeLogConstants.*;

/**
 * 用户 业务层处理
 *
 * @author ruoyi
 */
@Service
@Log4j2
public class SysUserServiceImpl extends ServiceImpl<SysUserMapper, SysUser> implements ISysUserService {
    // Swagger 演示接口只操作独立的内存数据，禁止读写系统账号。
    private final ConcurrentMap<Integer, SysUser> testUsers = new ConcurrentSkipListMap<Integer, SysUser>();

    {
        testUsers.put(1, SysUserConverter.testUserCreateDtoToSysUser(new TestUserCreateDto(1, "admin", "15888888888")));
        testUsers.put(2, SysUserConverter.testUserCreateDtoToSysUser(new TestUserCreateDto(2, "ry", "15666666666")));
    }

    @Autowired
    private SysUserMapper userMapper;

    @Autowired
    private SysDeptMapper deptMapper;

    @Autowired
    private ISysFileReferenceService fileReferences;

    @Autowired
    private IFileStorage storage;

    @Autowired
    private SysRoleMapper roleMapper;

    @Autowired
    private SysPostMapper postMapper;

    @Autowired
    private SysUserRoleMapper userRoleMapper;

    @Autowired
    private SysUserPostMapper userPostMapper;

    @Autowired
    private ISysConfigService configService;

    @Autowired
    private ISysDeptService deptService;

    @Autowired
    private ISysPostService postService;

    @Autowired
    private ISysRoleService roleService;

    @Autowired
    private ISysUserOnlineService onlineService;

    @Autowired
    protected Validator validator;

    /**
     * 根据条件分页查询用户列表
     *
     * @param user 用户信息
     * @return 用户信息集合信息
     */
    @Override
    @DataScope
    public List<SysUser> selectUserList(SysUserQueryPojo user) {
        return userMapper.selectUserList(user, null);
    }

    @Override
    @DataScope
    public IPage<SysUser> selectUserList(SysUserQueryPojo user, IPage<SysUser> page) {
        return page.setRecords(userMapper.selectUserList(user, page));
    }

    /**
     * 根据条件分页查询已分配用户角色列表
     *
     * @param user 用户信息
     * @return 用户信息集合信息
     */
    @Override
    @DataScope
    public IPage<SysUser> selectAllocatedList(SysUserQueryPojo user, IPage<SysUser> page) {
        return page.setRecords(userMapper.selectAllocatedList(user, page));
    }

    /**
     * 根据条件分页查询未分配用户角色列表
     *
     * @param user 用户信息
     * @return 用户信息集合信息
     */
    @Override
    @DataScope
    public IPage<SysUser> selectUnallocatedList(SysUserQueryPojo user, IPage<SysUser> page) {
        return page.setRecords(userMapper.selectUnallocatedList(user, page));
    }

    /**
     * 通过用户名查询用户
     *
     * @param userName 用户名
     * @return 用户对象信息
     */
    @Override
    public SysUser selectUserByUserName(String userName) {
        SysUser user = userMapper.selectUserByUserName(userName);
        if (user != null) {
            user.setRoles(userMapper.selectDetailRoles(user.getId()));
        }
        return user;
    }

    /**
     * 通过用户ID查询用户
     *
     * @param userId 用户ID
     * @return 用户对象信息
     */
    @Override
    public SysUser selectUserById(String userId) {
        SysUser user = userMapper.selectUserById(userId);
        if (user != null) {
            user.setRoles(userMapper.selectDetailRoles(user.getId()));
        }
        return user;
    }

    /**
     * 查询用户所属角色组
     *
     * @param userName 用户名
     * @return 结果
     */
    @Override
    public String selectUserRoleGroup(String userName) {
        List<SysRole> list = roleMapper.selectRolesByUserName(userName);
        if (CollectionUtils.isEmpty(list)) {
            return StringUtils.EMPTY;
        }
        return list.stream().map(SysRole::getRoleName).collect(Collectors.joining(","));
    }

    /**
     * 查询用户所属岗位组
     *
     * @param userName 用户名
     * @return 结果
     */
    @Override
    public String selectUserPostGroup(String userName) {
        List<SysPost> list = postMapper.selectPostsByUserName(userName);
        if (CollectionUtils.isEmpty(list)) {
            return StringUtils.EMPTY;
        }
        return list.stream().map(SysPost::getPostName).collect(Collectors.joining(","));
    }

    /**
     * 校验用户名称是否唯一
     *
     * @param user 用户信息
     * @return 结果
     */
    @Override
    public boolean checkUserNameUnique(SysUser user) {
        return SysUserServiceImplFacility.unique(user, userMapper.checkUserNameUnique(user.getUserName()));
    }

    /**
     * 校验手机号码是否唯一
     *
     * @param user 用户信息
     * @return
     */
    @Override
    public boolean checkPhoneUnique(SysUser user) {
        return SysUserServiceImplFacility.unique(user, userMapper.checkPhoneUnique(user.getPhonenumber()));
    }

    /**
     * 校验email是否唯一
     *
     * @param user 用户信息
     * @return
     */
    @Override
    public boolean checkEmailUnique(SysUser user) {
        return SysUserServiceImplFacility.unique(user, userMapper.checkEmailUnique(user.getEmail()));
    }

    /**
     * 校验用户是否有数据权限
     *
     * @param userId 用户id
     */
    @Override
    public void checkUserDataScope(String userId) {
        checkUsers(userId);
    }

    private void checkUsers(String... userIds) {
        if (SecurityUtils.isAdmin() || ArrayUtil.isEmpty(userIds)) {
            return;
        }
        List<String> ids = Arrays.stream(userIds).distinct().toList();
        if (ids.isEmpty()) {
            return;
        }
        SysUserQueryPojo query = new SysUserQueryPojo().setScopeIds(ids);
        List<SysUser> visible = SpringUtils.getAopProxy(this).selectUserList(query);
        SysUserServiceImplFacility.checkDataScope(ids, visible);
    }

    private void checkUserFields(SysUser user, boolean create) {
        String deptId = user.getSysDeptId();
        deptService.checkDeptDataScope(deptId);
        if (!create && deptId != null && !UserConstants.KEEP_DEPT_ID.equals(deptId)
                && deptMapper.lockReferences(List.of(deptId)).isEmpty()) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        roleService.checkRoleAssignment(user.getRoleIds());
        String[] posts = user.getPostIds();
        if (ArrayUtil.isNotEmpty(posts) && postMapper.lockReferences(Arrays.asList(posts)).size() != posts.length) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        SysUserServiceImplFacility.checkUnique(user, checkUserNameUnique(user), create, "登录账号");
        if (StrUtil.isNotEmpty(user.getPhonenumber())) {
            SysUserServiceImplFacility.checkUnique(user, checkPhoneUnique(user), create, "手机号码");
        }
        if (StrUtil.isNotEmpty(user.getEmail())) {
            SysUserServiceImplFacility.checkUnique(user, checkEmailUnique(user), create, "邮箱账号");
        }
    }

    /**
     * 新增保存用户信息
     *
     * @param user 用户信息
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = USER, action = CREATE, idField = SysUser.Fields.id,
            relations = {SysUser.Fields.roleIds, SysUser.Fields.postIds})
    public int insertUser(SysUser user) {
        checkUserFields(user, true);
        user.setAvatar(null);
        // 新增用户信息
        user.setId(IdWorker.getIdStr());
        int rows = userMapper.insertUser(user);
        if (rows != 1) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        // 新增用户岗位关联
        insertUserPost(user);
        // 新增用户与角色管理
        insertUserRole(user);
        return rows;
    }

    /**
     * 注册用户信息
     *
     * @param user 用户信息
     * @return 结果
     */
    @Override
    public boolean registerUser(SysUser user) {
        user.setId(IdWorker.getIdStr());
        return userMapper.insertUser(user) > 0;
    }

    /**
     * 修改保存用户信息
     *
     * @param user 用户信息
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = USER, action = UPDATE, idField = SysUser.Fields.id,
            relations = {SysUser.Fields.roleIds, SysUser.Fields.postIds}, profile = true)
    public int updateUser(SysUser user) {
        SysUserServiceImplFacility.checkAllowed(user.getId());
        checkUserDataScope(user.getId());
        checkUserFields(user, false);
        user.setAvatar(null);
        user.setPassword(null);
        String userId = user.getId();
        // 先校验并锁定用户行，再替换角色和岗位，和授权、删除保持相同的加锁顺序。
        if (userMapper.updateUser(user) != 1) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        // 删除用户与角色关联
        userRoleMapper.deleteUserRoleByUserId(userId);
        // 新增用户与角色管理
        insertUserRole(user);
        // 删除用户与岗位关联
        userPostMapper.deleteUserPostByUserId(userId);
        // 新增用户与岗位管理
        insertUserPost(user);
        onlineService.invalidatePermissionsAfterCommit();
        return 1;
    }

    /**
     * 用户授权角色
     *
     * @param userId  用户ID
     * @param roleIds 角色组
     * @param version 打开授权页时读取的用户版本
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = USER, action = GRANT, relations = SysUser.Fields.roleIds)
    public void insertUserAuth(String userId, String[] roleIds, Integer version) {
        checkUserDataScope(userId);
        roleService.checkRoleAssignment(roleIds);
        if (userMapper.update(new SysUser(), Wrappers.<SysUser>lambdaUpdate()
                .eq(SysUser::getId, userId)
                .eq(SysUser::getVersion, version)
                .setIncrBy(SysUser::getVersion, 1)) != 1) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        userRoleMapper.deleteUserRoleByUserId(userId);
        insertUserRole(userId, roleIds);
        onlineService.invalidatePermissionsAfterCommit();
    }

    /**
     * 修改用户状态
     *
     * @param user 用户信息
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = USER, action = CHANGE_STATUS, idField = SysUser.Fields.id)
    public int updateUserStatus(SysUser user) {
        SysUserServiceImplFacility.checkAllowed(user.getId());
        checkUserDataScope(user.getId());
        if (userMapper.updateUserStatus(user) != 1) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        onlineService.invalidatePermissionsAfterCommit();
        return 1;
    }

    /**
     * 修改用户基本信息
     *
     * @param user 用户信息
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int updateUserProfile(SysUser user) {
        if (userMapper.updateUser(user) != 1) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        return 1;
    }

    /**
     * 修改用户头像
     *
     * @param userId 用户ID
     * @param avatar 头像地址
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateUserAvatar(String userId, String avatar) {
        SysUser user = new SysUser(userId);
        user.setVersion(SysUserServiceImplFacility.requireUser(getById(userId)).getVersion());
        user.setAvatar(avatar);
        if (userMapper.updateUserAvatar(user) == 0) {
            return false;
        }
        fileReferences.replace(FileConstants.AVATAR, userId, avatar);
        return true;
    }

    /**
     * 更新用户登录信息（IP和登录时间）
     *
     * @param userId    用户ID
     * @param loginIp   登录IP地址
     * @param loginDate 登录时间
     * @return 结果
     */
    public void updateLoginInfo(String userId, String loginIp, Date loginDate) {
        SysUser user = new SysUser(userId);
        user.setLoginIp(loginIp);
        user.setLoginDate(loginDate);
        if (userMapper.updateLoginInfo(user) != 1) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
    }

    /**
     * 重置用户密码
     *
     * @param user 用户信息
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = USER, action = RESET_PASSWORD, idField = SysUser.Fields.id)
    public int resetPwd(SysUser user) {
        SysUserServiceImplFacility.checkAllowed(user.getId());
        checkUserDataScope(user.getId());
        user.setVersion(SysUserServiceImplFacility.requireUser(getById(user.getId())).getVersion());
        if (userMapper.resetUserPwd(user) != 1) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        return 1;
    }

    /**
     * 重置用户密码
     *
     * @param userId   用户ID
     * @param password 密码
     * @return 结果
     */
    @Override
    public int resetUserPwd(String userId, String password, Integer version) {
        SysUser user = new SysUser(userId);
        user.setPassword(password);
        user.setVersion(version);
        if (userMapper.resetUserPwd(user) != 1) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        return 1;
    }

    /**
     * 新增用户角色信息
     *
     * @param user 用户对象
     */
    public void insertUserRole(SysUser user) {
        this.insertUserRole(user.getId(), user.getRoleIds());
    }

    /**
     * 新增用户岗位信息
     *
     * @param user 用户对象
     */
    public void insertUserPost(SysUser user) {
        String[] posts = user.getPostIds();
        if (StringUtils.isNotEmpty(posts)) {
            // 新增用户与岗位管理
            List<SysUserPost> list = new ArrayList<SysUserPost>(posts.length);
            for (String postId : posts) {
                SysUserPost up = new SysUserPost();
                up.setSysUserId(user.getId());
                up.setSysPostId(postId);
                list.add(up);
            }
            userPostMapper.batchUserPost(list);
        }
    }

    /**
     * 新增用户角色信息
     *
     * @param userId  用户ID
     * @param roleIds 角色组
     */
    public void insertUserRole(String userId, String[] roleIds) {
        if (StringUtils.isNotEmpty(roleIds)) {
            // 新增用户与角色管理
            List<SysUserRole> list = new ArrayList<SysUserRole>(roleIds.length);
            for (String roleId : roleIds) {
                SysUserRole ur = new SysUserRole();
                ur.setSysUserId(userId);
                ur.setSysRoleId(roleId);
                list.add(ur);
            }
            userRoleMapper.batchUserRole(list);
        }
    }

    /**
     * 通过用户ID删除用户
     *
     * @param userId 用户ID
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = USER, action = DELETE, relations = {SysUser.Fields.roleIds, SysUser.Fields.postIds})
    public int deleteUserById(String userId) {
        SysUserServiceImplFacility.checkRemovable(SecurityUtils.getUserId(), userId);
        checkUserDataScope(userId);
        int rows = userMapper.deleteUserById(userId);
        if (rows != 1) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        userRoleMapper.deleteUserRoleByUserId(userId);
        userPostMapper.deleteUserPostByUserId(userId);
        fileReferences.release(FileConstants.AVATAR, List.of(userId));
        onlineService.invalidatePermissionsAfterCommit();
        return rows;
    }

    /**
     * 批量删除用户信息
     *
     * @param userIds 需要删除的用户ID
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = USER, action = DELETE, relations = {SysUser.Fields.roleIds, SysUser.Fields.postIds})
    public int deleteUserByIds(String[] userIds) {
        SysUserServiceImplFacility.checkRemovable(SecurityUtils.getUserId(), userIds);
        checkUsers(userIds);
        int rows = userMapper.deleteUserByIds(userIds);
        if (rows != userIds.length) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        userRoleMapper.deleteUserRole(userIds);
        userPostMapper.deleteUserPost(userIds);
        fileReferences.release(FileConstants.AVATAR, List.of(userIds));
        onlineService.invalidatePermissionsAfterCommit();
        return rows;
    }

    /**
     * 导入用户数据
     *
     * @param rows            待校验的用户导入行
     * @param isUpdateSupport 是否更新支持，如果已存在，则进行更新数据
     * @return 结果
     */
    @Override
    public String importUser(List<SysUserImportPojo> rows, Boolean isUpdateSupport) {
        SysUserServiceImplFacility.checkImportRows(rows);
        String eventId = IdWorker.getIdStr();
        boolean admin = SecurityUtils.isAdmin();
        boolean update = Boolean.TRUE.equals(isUpdateSupport);
        String initPassword = null;
        int successNum = 0;
        int failureNum = 0;
        StringBuilder successMsg = new StringBuilder();
        StringBuilder failureMsg = new StringBuilder();
        ISysUserService proxy = SpringUtils.getAopProxy(this);
        for (List<SysUserImportPojo> batch : ListUtil.partition(rows, UserConstants.IMPORT_BATCH_SIZE)) {
            // 成功的行单独提交并记审计。每批只读取一次帐号和当前操作人的数据范围。
            List<String> names = batch.stream().map(SysUserImportPojo::getUserName).filter(StrUtil::isNotBlank).distinct().toList();
            Map<String, SysUser> accounts = new TreeMap<String, SysUser>(String.CASE_INSENSITIVE_ORDER);
            Set<String> duplicates = new TreeSet<String>(String.CASE_INSENSITIVE_ORDER);
            if (!names.isEmpty()) {
                List<SysUser> current = lambdaQuery().select(SysUser::getId, SysUser::getUserName, SysUser::getSysDeptId, SysUser::getVersion)
                        .in(SysUser::getUserName, names).list();
                for (SysUser account : current) {
                    if (accounts.putIfAbsent(account.getUserName(), account) != null) {
                        duplicates.add(account.getUserName());
                    }
                }
            }
            Set<String> allowedUsers = new HashSet<String>();
            Set<String> allowedDepts = new HashSet<String>();
            if (!admin) {
                if (update && !accounts.isEmpty()) {
                    List<String> ids = accounts.values().stream().map(SysUser::getId).distinct().toList();
                    proxy.selectUserList(new SysUserQueryPojo().setScopeIds(ids)).forEach((SysUser item) -> allowedUsers.add(item.getId()));
                }
                List<String> deptIds = batch.stream().map(SysUserImportPojo::getDeptId).map(StrUtil::trim).filter(StrUtil::isNotBlank)
                        .filter((String id) -> !UserConstants.KEEP_DEPT_ID.equals(id)).distinct().toList();
                if (!deptIds.isEmpty()) {
                    deptService.selectDeptList(new SysDeptQueryPojo().setScopeIds(deptIds))
                            .forEach((SysDept item) -> allowedDepts.add(item.getId()));
                }
            }
            for (SysUserImportPojo row : batch) {
                String account = StrUtil.nullToEmpty(row.getUserName());
                try {
                    SysUser user = SysUserConverter.sysUserImportPojoToSysUser(row);
                    SysUser existing = accounts.get(account);
                    if (existing != null && !update) {
                        failureMsg.append("<br/>").append(++failureNum).append("、账号 ").append(account).append(" 已存在");
                        continue;
                    }
                    SysUserServiceImplFacility.checkImportUser(validator, user, existing, duplicates.contains(account),
                            admin, allowedUsers, allowedDepts);
                    boolean insert = existing == null;
                    if (insert) {
                        if (initPassword == null) {
                            initPassword = configService.selectConfigByKey(UserConstants.INIT_PASSWORD);
                        }
                        user.setPassword(SecurityUtils.encryptPassword(initPassword));
                    } else {
                        user.setId(existing.getId());
                        user.setVersion(existing.getVersion());
                        user.setSysDeptId(existing.getSysDeptId());
                    }
                    proxy.saveImportedUser(user, insert, eventId);
                    accounts.put(account, user);
                    if (insert) {
                        // 只有通过部门权限的新增用户，才可被同批中的同名行再次编辑。
                        if (allowedDepts.contains(user.getSysDeptId())) {
                            allowedUsers.add(user.getId());
                        }
                    }
                    successMsg.append("<br/>").append(++successNum).append("、账号 ").append(account)
                            .append(insert ? " 导入成功" : " 更新成功");
                } catch (Exception ex) {
                    String msg = "<br/>" + (++failureNum) + "、账号 " + account + " 导入失败：";
                    failureMsg.append(msg).append(ex.getMessage());
                    log.error(msg, ex);
                }
            }
        }
        if (failureNum > 0) {
            failureMsg.insert(0, "成功 " + successNum + " 条，失败 " + failureNum + " 条。请修正后仅重试以下失败记录。");
            throw new ServiceException(failureMsg.toString());
        }
        successMsg.insert(0, "恭喜您，数据已全部导入成功！共 " + successNum + " 条，数据如下：");
        return successMsg.toString();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = USER, action = IMPORT, idField = SysUser.Fields.id, insertArgument = 1, batchArgument = 2)
    public int saveImportedUser(SysUser user, boolean insert, String eventId) {
        if (insert) {
            user.setId(IdWorker.getIdStr());
        }
        int rows = insert ? userMapper.insertUser(user) : userMapper.updateUser(user);
        SysUserServiceImplFacility.requireImportResult(rows, insert);
        if (!insert) {
            user.setVersion(user.getVersion() + 1);
            onlineService.invalidatePermissionsAfterCommit();
        }
        return rows;
    }

    @Override
    public int batchInsertOrUpdate(List<SysUser> list) {
        return baseMapper.batchInsertOrUpdate(list);
    }

    @Override
    public int deleteByPrimaryKeyIn(List<String> list) {
        return baseMapper.deleteByPrimaryKeyIn(list);
    }

    @Override
    public int updateBatch(List<SysUser> list) {
        return baseMapper.updateBatch(list);
    }

    @Override
    public int batchInsertSelectiveUseDefaultForNull(List<SysUser> list) {
        return baseMapper.batchInsertSelectiveUseDefaultForNull(list);
    }

    @Override
    public int insertOnDuplicateUpdate(SysUser record) {
        return baseMapper.insertOnDuplicateUpdate(record);
    }

    @Override
    public int insertOnDuplicateUpdateSelective(SysUser record) {
        return baseMapper.insertOnDuplicateUpdateSelective(record);
    }

    @Override
    public SysUserDetailVo detail(String userId) {
        SysUserDetailVo result = new SysUserDetailVo();
        if (userId != null) {
            checkUserDataScope(userId);
            SysUser user = SysUserServiceImplFacility.requireUser(selectUserById(userId));
            result.setUser(SysUserConverter.sysUserToSysUserDetailVoUserVo(user));
            result.setPostIds(postService.selectPostListByUserId(userId));
            result.setRoleIds(user.getRoles().stream().map(SysRole::getId).toList());
        }
        result.setRoles(roleService.selectRoleAll().stream()
                .filter((SysRole role) -> SecurityUtils.isAdmin(userId) || !role.isAdmin())
                .map(SysRoleConverter::sysRoleToSysUserDetailVoRoleVo).toList());
        result.setPosts(postService.selectPostAll().stream()
                .map(SysPostConverter::sysPostToSysUserDetailVoPostVo).toList());
        return result;
    }

    @Override
    public SysUserAuthRoleVo roleOptions(String userId) {
        checkUserDataScope(userId);
        SysUser user = SysUserServiceImplFacility.requireUser(selectUserById(userId));
        return new SysUserAuthRoleVo()
                .setUser(SysUserConverter.sysUserToSysUserAuthRoleVoUserVo(user))
                .setRoles(roleService.selectRolesByUserId(userId).stream()
                        .filter((SysRole role) -> SecurityUtils.isAdmin(userId) || !role.isAdmin())
                        .map(SysRoleConverter::sysRoleToSysUserAuthRoleVoRoleVo).toList());
    }

    @Override
    public SysProfileVo currentProfile(LoginUser loginUser) {
        // 多个会话可同时编辑，展示内容和提交版本必须来自同一次读取。
        SysUser current = SysUserServiceImplFacility.requireUser(userMapper.selectUserById(loginUser.getUserId()));
        return new SysProfileVo()
                .setUser(SysUserConverter.sysUserToSysProfileVoUserVo(current))
                .setRoleGroup(selectUserRoleGroup(loginUser.getUsername()))
                .setPostGroup(selectUserPostGroup(loginUser.getUsername()));
    }

    @Override
    public void updateCurrentProfile(LoginUser loginUser, UpdateUserProfileDto updateUserProfileDto) {
        SysUser user = SysUserConverter.updateUserProfileDtoToSysUser(updateUserProfileDto);
        user.setId(loginUser.getUserId());
        user.setUserName(loginUser.getUsername());
        SysUserServiceImplFacility.checkUnique(user, checkPhoneUnique(user), false, "手机号码");
        SysUserServiceImplFacility.checkUnique(user, checkEmailUnique(user), false, "邮箱账号");
        if (SpringUtils.getAopProxy(this).updateUserProfile(user) <= 0) {
            throw new ServiceException("修改个人信息异常，请联系管理员");
        }
        SysUser cached = loginUser.getUser();
        cached.setVersion(user.getVersion() + 1);
        cached.setNickName(user.getNickName());
        cached.setEmail(user.getEmail());
        cached.setPhonenumber(user.getPhonenumber());
        if (StrUtil.isNotEmpty(user.getSex())) {
            cached.setSex(user.getSex());
        }
    }

    @Override
    public void updateCurrentPassword(LoginUser loginUser, UpdatePasswordDto updatePasswordDto) {
        String userId = loginUser.getUserId();
        SysUser user = SysUserServiceImplFacility.requireUser(selectUserById(userId));
        SysUserServiceImplFacility.checkPassword(updatePasswordDto, user.getPassword());
        String password = SecurityUtils.encryptPassword(updatePasswordDto.getNewPassword());
        if (SpringUtils.getAopProxy(this).resetUserPwd(userId, password, user.getVersion()) <= 0) {
            throw new ServiceException("修改密码异常，请联系管理员");
        }
        loginUser.getUser().setPwdUpdateDate(DateUtils.getNowDate());
        loginUser.getUser().setPassword(password);
    }

    @Override
    public UpdateAvatarVo updateCurrentAvatar(LoginUser loginUser, UpdateAvatarDto updateAvatarDto) {
        String key = updateAvatarDto.getKey();
        SysUserServiceImplFacility.checkAvatar(key, loginUser.getUserId());
        String avatar = storage.getResourceHost() + "/" + key;
        if (!SpringUtils.getAopProxy(this).updateUserAvatar(loginUser.getUserId(), avatar)) {
            throw new ServiceException("上传图片异常，请联系管理员");
        }
        loginUser.getUser().setAvatar(avatar);
        return new UpdateAvatarVo().setUrl(avatar);
    }

    @Override
    public List<TestUserListVo> listTestUsers() {
        return testUsers.values().stream().map(SysUserConverter::sysUserToTestUserListVo).toList();
    }

    @Override
    public TestUserDetailVo getTestUser(Integer userId) {
        return SysUserConverter.sysUserToTestUserDetailVo(SysUserServiceImplFacility.requireUser(testUsers.get(userId)));
    }

    @Override
    public void saveTestUser(TestUserCreateDto testUserCreateDto) {
        testUsers.put(testUserCreateDto.getUserId(), SysUserConverter.testUserCreateDtoToSysUser(testUserCreateDto));
    }

    @Override
    public void updateTestUser(TestUserUpdateDto testUserUpdateDto) {
        SysUser user = SysUserConverter.testUserUpdateDtoToSysUser(testUserUpdateDto);
        SysUserServiceImplFacility.requireUser(testUsers.replace(testUserUpdateDto.getUserId(), user));
    }

    @Override
    public void deleteTestUser(Integer userId) {
        SysUserServiceImplFacility.requireUser(testUsers.remove(userId));
    }

    @Override
    public String importData(SysUserImportDto sysUserImportDto) throws IOException {
        List<SysUserImportPojo> rows;
        try (ByteArrayInputStream input = new ByteArrayInputStream(sysUserImportDto.getFile())) {
            rows = EasyExcel.read(input).head(SysUserImportPojo.class).sheet().doReadSync();
        } catch (ExcelAnalysisException ex) {
            ServiceException error = new ServiceException("无法读取导入文件，请使用用户导入模板");
            error.initCause(ex);
            throw error;
        }
        return SpringUtils.getAopProxy(this).importUser(rows, sysUserImportDto.isUpdateSupport());
    }
}
