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
import com.ruoyi.common.enums.ChangeAction;
import com.ruoyi.common.enums.ChangeObjectType;
import com.ruoyi.common.enums.ChangeSource;
import com.ruoyi.common.enums.ErrorCodeEnums;
import com.ruoyi.common.enums.FileBusinessType;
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

/**
 * 管理账号、个人资料、授权关系和用户导入。
 *
 * @author ruoyi
 */
@Service
@Log4j2
public class SysUserServiceImpl extends ServiceImpl<SysUserMapper, SysUser> implements ISysUserService {
    /** Swagger 演示接口按编号存放的独立内存用户，禁止读写系统账号。 */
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
     * 按条件查询当前数据范围内的全部用户，用于导出等不分页的场景。
     *
     * @param user 用户筛选条件
     * @return 匹配的用户列表
     */
    @Override
    @DataScope
    public List<SysUser> selectUserList(SysUserQueryPojo user) {
        return userMapper.selectUserList(user, null);
    }

    /**
     * 分页查询当前数据范围内的用户。
     *
     * @param user 用户筛选条件
     * @param page 请求页码和每页条数
     * @return 填入用户列表和总数的分页对象
     */
    @Override
    @DataScope
    public IPage<SysUser> selectUserList(SysUserQueryPojo user, IPage<SysUser> page) {
        return page.setRecords(userMapper.selectUserList(user, page));
    }

    /**
     * 分页查询当前数据范围内的已获指定角色的用户。
     *
     * @param user 已获指定角色的用户筛选条件
     * @param page 请求页码和每页条数
     * @return 填入已获指定角色的用户列表和总数的分页对象
     */
    @Override
    @DataScope
    public IPage<SysUser> selectAllocatedList(SysUserQueryPojo user, IPage<SysUser> page) {
        return page.setRecords(userMapper.selectAllocatedList(user, page));
    }

    /**
     * 分页查询当前数据范围内的尚未获指定角色的用户。
     *
     * @param user 尚未获指定角色的用户筛选条件
     * @param page 请求页码和每页条数
     * @return 填入尚未获指定角色的用户列表和总数的分页对象
     */
    @Override
    @DataScope
    public IPage<SysUser> selectUnallocatedList(SysUserQueryPojo user, IPage<SysUser> page) {
        return page.setRecords(userMapper.selectUnallocatedList(user, page));
    }

    /**
     * 按登录用户名读取用户资料及部门信息，并补充其登录角色。
     *
     * @param userName 登录用户名
     * @return 包含角色列表的用户资料，未匹配时返回 null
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
     * 按编号读取用户资料及部门信息，并补充其登录角色。
     *
     * @param userId 用户编号
     * @return 包含角色列表的用户资料，未匹配时返回 null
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
     * 汇总用户关联的角色名称。
     *
     * @param userName 登录用户名
     * @return 以逗号分隔的角色名称，未分配角色时为空字符串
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
     * 汇总用户关联的岗位名称。
     *
     * @param userName 登录用户名
     * @return 以逗号分隔的岗位名称，未分配岗位时为空字符串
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
     * 校验登录账号是否已被其他用户占用。
     *
     * @param user 包含待校验登录名的用户，编辑时需提供用户编号
     * @return 账号未占用或属于当前记录时为 true
     */
    @Override
    public boolean checkUserNameUnique(SysUser user) {
        return SysUserServiceImplFacility.unique(user, userMapper.checkUserNameUnique(user.getUserName()));
    }

    /**
     * 校验手机号是否已被其他用户占用。
     *
     * @param user 包含待校验手机号的用户，编辑时需提供用户编号
     * @return 手机号未占用或属于当前记录时为 true
     */
    @Override
    public boolean checkPhoneUnique(SysUser user) {
        return SysUserServiceImplFacility.unique(user, userMapper.checkPhoneUnique(user.getPhonenumber()));
    }

    /**
     * 校验邮箱是否已被其他用户占用。
     *
     * @param user 包含待校验邮箱的用户，编辑时需提供用户编号
     * @return 邮箱未占用或属于当前记录时为 true
     */
    @Override
    public boolean checkEmailUnique(SysUser user) {
        return SysUserServiceImplFacility.unique(user, userMapper.checkEmailUnique(user.getEmail()));
    }

    /**
     * 将目标用户去重后批量校验数据权限，管理员免检。
     *
     * @param userIds 待操作的用户编号
     * @throws ServiceException 任一目标用户不可见
     */
    @Override
    public void checkUserDataScope(String... userIds) {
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

    /**
     * 校验部门、角色和岗位引用及账号、手机号和邮箱的唯一性。
     *
     * @param user 准备保存的用户资料
     * @param create 是否为新增操作
     */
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
     * 校验用户资料后生成编号并新增用户，同步建立岗位和角色关联。
     *
     * @param user 包含账号资料及所选岗位和角色的用户
     * @return 新增用户成功时返回 1
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ChangeSource.USER, objectType = ChangeObjectType.USER, action = ChangeAction.CREATE,
            idField = SysUser.Fields.id,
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
     * 为注册账号生成编号并保存用户基础资料。
     *
     * @param user 待注册的账号资料
     * @return 是否成功写入用户记录
     */
    @Override
    public boolean registerUser(SysUser user) {
        user.setId(IdWorker.getIdStr());
        return userMapper.insertUser(user) > 0;
    }

    /**
     * 按版本更新用户资料并整体替换角色和岗位，保留原密码和头像。
     *
     * @param user 携带原版本号、完整岗位及角色编号的用户资料
     * @return 更新成功时返回 1
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ChangeSource.USER, objectType = ChangeObjectType.USER, action = ChangeAction.UPDATE,
            idField = SysUser.Fields.id,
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
     * 校验用户和角色权限后按用户版本整体替换角色授权，提交后使权限缓存失效。
     *
     * @param userId 待授权的用户编号
     * @param roleIds 完整角色编号数组，空数组表示撤销全部角色
     * @param version 用户原版本号
     * @throws ServiceException 操作内置管理员、越权授权或用户版本冲突
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ChangeSource.USER, objectType = ChangeObjectType.USER, action = ChangeAction.GRANT,
            relations = SysUser.Fields.roleIds)
    public void insertUserAuth(String userId, String[] roleIds, Integer version) {
        SysUserServiceImplFacility.checkAllowed(userId);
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
     * 校验可操作性和数据权限后按版本修改账号状态，提交后使权限缓存失效。
     *
     * @param user 用户编号、原版本号和目标状态
     * @return 更新成功时返回 1
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ChangeSource.USER, objectType = ChangeObjectType.USER, action = ChangeAction.CHANGE_STATUS,
            idField = SysUser.Fields.id)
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
     * 按用户编号和版本号保存个人资料。
     *
     * @param user 带原版本号的个人资料变更信息
     * @return 更新成功时返回 1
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
     * 读取用户当前版本并更新头像，成功后替换头像对应的文件引用。
     *
     * @param userId 用户编号
     * @param avatar 新头像的资源地址
     * @return 是否更新成功，版本冲突时返回 false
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
        fileReferences.replace(FileBusinessType.AVATAR.getValue(), userId, avatar);
        return true;
    }

    /**
     * 按用户编号保存最近一次登录的 IP 和时间。
     *
     * @param userId 用户编号
     * @param loginIp 登录 IP 地址
     * @param loginDate 本次登录时间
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
     * 校验目标用户和数据权限后按最新版本重置密码。
     *
     * @param user 用户编号和已加密的新密码
     * @return 重置成功时返回 1
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ChangeSource.USER, objectType = ChangeObjectType.USER, action = ChangeAction.RESET_PASSWORD,
            idField = SysUser.Fields.id)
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
     * 按指定用户版本保存新密码并更新密码修改时间。
     *
     * @param userId 用户编号
     * @param password 已加密的新密码
     * @param version 用户原版本号
     * @return 修改成功时返回 1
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
     * 提取用户已选角色并批量建立授权关联。
     *
     * @param user 携带用户编号和角色编号数组的用户
     */
    public void insertUserRole(SysUser user) {
        this.insertUserRole(user.getId(), user.getRoleIds());
    }

    /**
     * 批量建立用户与岗位的关联，未选择岗位时跳过。
     *
     * @param user 携带用户编号和岗位编号数组的用户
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
     * 批量建立用户与角色的关联，未选择角色时跳过。
     *
     * @param userId 用户编号
     * @param roleIds 所选角色编号数组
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
     * 校验删除限制和数据权限后删除用户，移除角色、岗位和头像引用。
     *
     * @param userId 用户编号
     * @return 删除成功时返回 1
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ChangeSource.USER, objectType = ChangeObjectType.USER, action = ChangeAction.DELETE,
            relations = {SysUser.Fields.roleIds, SysUser.Fields.postIds})
    public int deleteUserById(String userId) {
        SysUserServiceImplFacility.checkRemovable(SecurityUtils.getUserId(), userId);
        checkUserDataScope(userId);
        int rows = userMapper.deleteUserById(userId);
        if (rows != 1) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        userRoleMapper.deleteUserRoleByUserId(userId);
        userPostMapper.deleteUserPostByUserId(userId);
        fileReferences.release(FileBusinessType.AVATAR.getValue(), List.of(userId));
        onlineService.invalidatePermissionsAfterCommit();
        return rows;
    }

    /**
     * 校验全部用户的删除权限后批量删除，同步清理授权、岗位和头像引用。
     *
     * @param userIds 待删除的用户编号数组
     * @return 实际删除的用户数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ChangeSource.USER, objectType = ChangeObjectType.USER, action = ChangeAction.DELETE,
            relations = {SysUser.Fields.roleIds, SysUser.Fields.postIds})
    public int deleteUserByIds(String[] userIds) {
        SysUserServiceImplFacility.checkRemovable(SecurityUtils.getUserId(), userIds);
        checkUserDataScope(userIds);
        int rows = userMapper.deleteUserByIds(userIds);
        if (rows != userIds.length) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        userRoleMapper.deleteUserRole(userIds);
        userPostMapper.deleteUserPost(userIds);
        fileReferences.release(FileBusinessType.AVATAR.getValue(), List.of(userIds));
        onlineService.invalidatePermissionsAfterCommit();
        return rows;
    }

    /**
     * 分批校验并逐行提交导入数据，存在失败行时抛出汇总错误，成功行保留。
     *
     * @param rows 从导入模板解析的用户记录
     * @param isUpdateSupport 为 true 时允许更新同名账号
     * @return 全部成功时的导入条数和逐行处理结果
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

    /**
     * 在独立事务中保存一条已校验的导入记录，更新用户时同步维护版本和权限缓存。
     *
     * @param user 待保存的用户资料
     * @param insert 为 true 时新增账号，为 false 时更新已有账号
     * @param eventId 关联同一次导入审计记录的事件编号
     * @return 成功写入的用户数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ChangeSource.USER, objectType = ChangeObjectType.USER, action = ChangeAction.IMPORT,
            idField = SysUser.Fields.id, insertArgument = 1, batchArgument = 2)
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

    /**
     * 批量插入用户，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的用户列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    @Override
    public int batchInsertOrUpdate(List<SysUser> list) {
        return baseMapper.batchInsertOrUpdate(list);
    }

    /**
     * 按主键批量物理删除用户，调用前须确认允许移除原始记录。
     *
     * @param list 待删除的用户主键列表，不能为空
     * @return 实际删除的记录数
     */
    @Override
    public int deleteByPrimaryKeyIn(List<String> list) {
        return baseMapper.deleteByPrimaryKeyIn(list);
    }

    /**
     * 按主键批量更新用户，映射列的空值也会参与写入。
     *
     * @param list 包含主键和目标字段值的非空列表
     * @return 数据库返回的受影响行数
     */
    @Override
    public int updateBatch(List<SysUser> list) {
        return baseMapper.updateBatch(list);
    }

    /**
     * 批量新增用户，空值字段使用数据库列的默认值。
     *
     * @param list 非空的用户列表
     * @return 数据库返回的受影响行数
     */
    @Override
    public int batchInsertSelectiveUseDefaultForNull(List<SysUser> list) {
        return baseMapper.batchInsertSelectiveUseDefaultForNull(list);
    }

    /**
     * 插入用户，遇到重复键时更新已存在的记录。
     *
     * @param record 待写入的用户
     * @return 数据库返回的受影响行数
     */
    @Override
    public int insertOnDuplicateUpdate(SysUser record) {
        return baseMapper.insertOnDuplicateUpdate(record);
    }

    /**
     * 仅使用有值的字段插入用户，遇到重复键时更新相应字段。
     *
     * @param record 待写入的用户，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    @Override
    public int insertOnDuplicateUpdateSelective(SysUser record) {
        return baseMapper.insertOnDuplicateUpdateSelective(record);
    }

    /**
     * 为用户新增或编辑页组装角色和岗位选项，编辑时附带现有资料及已选项。
     *
     * @param userId 待编辑的用户编号，新增时传 null
     * @return 表单所需的可选项和用户详情
     */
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

    /**
     * 校验数据权限后组装用户资料及带选中标记的角色选项。
     *
     * @param userId 待授权的用户编号
     * @return 角色授权页所需的用户和角色数据
     */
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

    /**
     * 从数据库读取当前用户资料和对应版本，并附带角色及岗位名称。
     *
     * @param loginUser 当前登录会话
     * @return 当前用户的个人资料及所属角色和岗位
     */
    @Override
    public SysProfileVo currentProfile(LoginUser loginUser) {
        // 多个会话可同时编辑，展示内容和提交版本必须来自同一次读取。
        SysUser current = SysUserServiceImplFacility.requireUser(userMapper.selectUserById(loginUser.getUserId()));
        return new SysProfileVo()
                .setUser(SysUserConverter.sysUserToSysProfileVoUserVo(current))
                .setRoleGroup(selectUserRoleGroup(loginUser.getUsername()))
                .setPostGroup(selectUserPostGroup(loginUser.getUsername()));
    }

    /**
     * 校验手机号和邮箱唯一性后按版本保存个人资料，并同步当前会话中的用户信息。
     *
     * @param loginUser 当前登录会话
     * @param updateUserProfileDto 个人资料和原版本号
     */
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

    /**
     * 核对原密码并校验新密码，保存加密密码后同步当前会话的密码及更新时间。
     *
     * @param loginUser 当前登录会话
     * @param updatePasswordDto 原密码和新密码
     */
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

    /**
     * 核验头像对象键归属后更新头像及文件引用，并同步当前会话。
     *
     * @param loginUser 当前登录会话
     * @param updateAvatarDto 新头像的存储对象键
     * @return 更新后的头像访问地址
     */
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

    /**
     * 读取内存中的演示用户列表。
     *
     * @return 当前进程保存的演示用户
     */
    @Override
    public List<TestUserListVo> listTestUsers() {
        return testUsers.values().stream().map(SysUserConverter::sysUserToTestUserListVo).toList();
    }

    /**
     * 按编号查询内存中的演示用户并校验其存在。
     *
     * @param userId 演示用户编号
     * @return 演示用户详情
     */
    @Override
    public TestUserDetailVo getTestUser(Integer userId) {
        return SysUserConverter.sysUserToTestUserDetailVo(SysUserServiceImplFacility.requireUser(testUsers.get(userId)));
    }

    /**
     * 按编号写入内存中的演示用户，相同编号会覆盖原记录。
     *
     * @param testUserCreateDto 演示用户新增请求
     */
    @Override
    public void saveTestUser(TestUserCreateDto testUserCreateDto) {
        testUsers.put(testUserCreateDto.getUserId(), SysUserConverter.testUserCreateDtoToSysUser(testUserCreateDto));
    }

    /**
     * 按编号替换内存中已有的演示用户资料。
     *
     * @param testUserUpdateDto 包含演示用户编号的更新请求
     */
    @Override
    public void updateTestUser(TestUserUpdateDto testUserUpdateDto) {
        SysUser user = SysUserConverter.testUserUpdateDtoToSysUser(testUserUpdateDto);
        SysUserServiceImplFacility.requireUser(testUsers.replace(testUserUpdateDto.getUserId(), user));
    }

    /**
     * 按编号移除内存中的演示用户并校验删除结果。
     *
     * @param userId 演示用户编号
     */
    @Override
    public void deleteTestUser(Integer userId) {
        SysUserServiceImplFacility.requireUser(testUsers.remove(userId));
    }

    /**
     * 按用户导入模板读取 Excel 首个工作表并逐行导入。
     *
     * @param sysUserImportDto 包含文件字节和同名账号更新标记的导入请求
     * @return 全部成功时的导入条数和逐行处理结果
     * @throws IOException 关闭导入文件输入流失败
     */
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
