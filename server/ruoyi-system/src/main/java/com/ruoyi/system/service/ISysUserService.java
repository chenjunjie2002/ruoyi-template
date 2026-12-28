package com.ruoyi.system.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.common.core.domain.dto.SysUserImportDto;
import com.ruoyi.common.core.domain.dto.TestUserCreateDto;
import com.ruoyi.common.core.domain.dto.TestUserUpdateDto;
import com.ruoyi.common.core.domain.dto.UpdateAvatarDto;
import com.ruoyi.common.core.domain.dto.UpdatePasswordDto;
import com.ruoyi.common.core.domain.dto.UpdateUserProfileDto;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.domain.pojo.SysUserImportPojo;
import com.ruoyi.common.core.domain.pojo.SysUserQueryPojo;
import com.ruoyi.common.core.domain.vo.SysProfileVo;
import com.ruoyi.common.core.domain.vo.SysUserAuthRoleVo;
import com.ruoyi.common.core.domain.vo.SysUserDetailVo;
import com.ruoyi.common.core.domain.vo.TestUserDetailVo;
import com.ruoyi.common.core.domain.vo.TestUserListVo;
import com.ruoyi.common.core.domain.vo.UpdateAvatarVo;

import java.io.IOException;
import java.util.Date;
import java.util.List;

/**
 * 管理账号、个人资料、授权关系和用户导入。
 *
 * @author ruoyi
 */
public interface ISysUserService extends IService<SysUser> {
    /**
     * 按条件查询当前数据范围内的全部用户，用于导出等不分页的场景。
     *
     * @param user 用户筛选条件
     * @return 匹配的用户列表
     */
    public List<SysUser> selectUserList(SysUserQueryPojo user);

    /**
     * 分页查询当前数据范围内的用户。
     *
     * @param user 用户筛选条件
     * @param page 请求页码和每页条数
     * @return 填入用户列表和总数的分页对象
     */
    public IPage<SysUser> selectUserList(SysUserQueryPojo user, IPage<SysUser> page);

    /**
     * 分页查询当前数据范围内的已获指定角色的用户。
     *
     * @param user 已获指定角色的用户筛选条件
     * @param page 请求页码和每页条数
     * @return 填入已获指定角色的用户列表和总数的分页对象
     */
    public IPage<SysUser> selectAllocatedList(SysUserQueryPojo user, IPage<SysUser> page);

    /**
     * 分页查询当前数据范围内的尚未获指定角色的用户。
     *
     * @param user 尚未获指定角色的用户筛选条件
     * @param page 请求页码和每页条数
     * @return 填入尚未获指定角色的用户列表和总数的分页对象
     */
    public IPage<SysUser> selectUnallocatedList(SysUserQueryPojo user, IPage<SysUser> page);

    /**
     * 按登录用户名读取用户资料及部门信息，并补充其登录角色。
     *
     * @param userName 登录用户名
     * @return 包含角色列表的用户资料，未匹配时返回 null
     */
    public SysUser selectUserByUserName(String userName);

    /**
     * 按编号读取用户资料及部门信息，并补充其登录角色。
     *
     * @param userId 用户编号
     * @return 包含角色列表的用户资料，未匹配时返回 null
     */
    public SysUser selectUserById(String userId);

    /**
     * 汇总用户关联的角色名称。
     *
     * @param userName 登录用户名
     * @return 以逗号分隔的角色名称，未分配角色时为空字符串
     */
    public String selectUserRoleGroup(String userName);

    /**
     * 汇总用户关联的岗位名称。
     *
     * @param userName 登录用户名
     * @return 以逗号分隔的岗位名称，未分配岗位时为空字符串
     */
    public String selectUserPostGroup(String userName);

    /**
     * 校验登录账号是否已被其他用户占用。
     *
     * @param user 包含待校验登录名的用户，编辑时需提供用户编号
     * @return 账号未占用或属于当前记录时为 true
     */
    public boolean checkUserNameUnique(SysUser user);

    /**
     * 校验手机号是否已被其他用户占用。
     *
     * @param user 包含待校验手机号的用户，编辑时需提供用户编号
     * @return 手机号未占用或属于当前记录时为 true
     */
    public boolean checkPhoneUnique(SysUser user);

    /**
     * 校验邮箱是否已被其他用户占用。
     *
     * @param user 包含待校验邮箱的用户，编辑时需提供用户编号
     * @return 邮箱未占用或属于当前记录时为 true
     */
    public boolean checkEmailUnique(SysUser user);

    /**
     * 校验指定用户是否在当前操作人的数据范围内，管理员免检。
     *
     * @param userIds 待操作的用户编号，任一用户不可见时拒绝整批操作
     * @throws com.ruoyi.common.exception.ServiceException 用户不在可见范围内
     */
    public void checkUserDataScope(String... userIds);

    /**
     * 校验用户资料后生成编号并新增用户，同步建立岗位和角色关联。
     *
     * @param user 包含账号资料及所选岗位和角色的用户
     * @return 新增用户成功时返回 1
     */
    public int insertUser(SysUser user);

    /**
     * 为注册账号生成编号并保存用户基础资料。
     *
     * @param user 待注册的账号资料
     * @return 是否成功写入用户记录
     */
    public boolean registerUser(SysUser user);

    /**
     * 按版本更新用户资料并整体替换角色和岗位，保留原密码和头像。
     *
     * @param user 携带原版本号、完整岗位及角色编号的用户资料
     * @return 更新成功时返回 1
     */
    public int updateUser(SysUser user);

    /**
     * 校验用户和角色权限后按用户版本整体替换角色授权，提交后使权限缓存失效。
     *
     * @param userId 待授权的用户编号
     * @param roleIds 完整角色编号数组，空数组表示撤销全部角色
     * @param version 用户原版本号
     */
    public void insertUserAuth(String userId, String[] roleIds, Integer version);

    /**
     * 校验可操作性和数据权限后按版本修改账号状态，提交后使权限缓存失效。
     *
     * @param user 用户编号、原版本号和目标状态
     * @return 更新成功时返回 1
     */
    public int updateUserStatus(SysUser user);

    /**
     * 按用户编号和版本号保存个人资料。
     *
     * @param user 带原版本号的个人资料变更信息
     * @return 更新成功时返回 1
     */
    public int updateUserProfile(SysUser user);

    /**
     * 读取用户当前版本并更新头像，成功后替换头像对应的文件引用。
     *
     * @param userId 用户编号
     * @param avatar 新头像的资源地址
     * @return 是否更新成功，版本冲突时返回 false
     */
    public boolean updateUserAvatar(String userId, String avatar);

    /**
     * 按用户编号保存最近一次登录的 IP 和时间。
     *
     * @param userId 用户编号
     * @param loginIp 登录 IP 地址
     * @param loginDate 本次登录时间
     */
    public void updateLoginInfo(String userId, String loginIp, Date loginDate);

    /**
     * 校验目标用户和数据权限后按最新版本重置密码。
     *
     * @param user 用户编号和已加密的新密码
     * @return 重置成功时返回 1
     */
    public int resetPwd(SysUser user);

    /**
     * 按指定用户版本保存新密码并更新密码修改时间。
     *
     * @param userId 用户编号
     * @param password 已加密的新密码
     * @param version 用户原版本号
     * @return 修改成功时返回 1
     */
    public int resetUserPwd(String userId, String password, Integer version);

    /**
     * 校验删除限制和数据权限后删除用户，移除角色、岗位和头像引用。
     *
     * @param userId 用户编号
     * @return 删除成功时返回 1
     */
    public int deleteUserById(String userId);

    /**
     * 校验全部用户的删除权限后批量删除，同步清理授权、岗位和头像引用。
     *
     * @param userIds 待删除的用户编号数组
     * @return 实际删除的用户数
     */
    public int deleteUserByIds(String[] userIds);

    /**
     * 分批校验并逐行提交导入数据，存在失败行时抛出汇总错误，成功行保留。
     *
     * @param rows 从导入模板解析的用户记录
     * @param isUpdateSupport 为 true 时允许更新同名账号
     * @return 全部成功时的导入条数和逐行处理结果
     */
    public String importUser(List<SysUserImportPojo> rows, Boolean isUpdateSupport);

    /**
     * 批量插入用户，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的用户列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    int batchInsertOrUpdate(List<SysUser> list);

    /**
     * 按主键批量物理删除用户，调用前须确认允许移除原始记录。
     *
     * @param list 待删除的用户主键列表，不能为空
     * @return 实际删除的记录数
     */
    int deleteByPrimaryKeyIn(List<String> list);

    /**
     * 按主键批量更新用户，映射列的空值也会参与写入。
     *
     * @param list 包含主键和目标字段值的非空列表
     * @return 数据库返回的受影响行数
     */
    int updateBatch(List<SysUser> list);

    /**
     * 批量新增用户，空值字段使用数据库列的默认值。
     *
     * @param list 非空的用户列表
     * @return 数据库返回的受影响行数
     */
    int batchInsertSelectiveUseDefaultForNull(List<SysUser> list);

    /**
     * 插入用户，遇到重复键时更新已存在的记录。
     *
     * @param record 待写入的用户
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdate(SysUser record);

    /**
     * 仅使用有值的字段插入用户，遇到重复键时更新相应字段。
     *
     * @param record 待写入的用户，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdateSelective(SysUser record);

    /**
     * 在独立事务中保存一条已校验的导入记录，更新用户时同步维护版本和权限缓存。
     *
     * @param user 待保存的用户资料
     * @param insert 为 true 时新增账号，为 false 时更新已有账号
     * @param eventId 关联同一次导入审计记录的事件编号
     * @return 成功写入的用户数
     */
    int saveImportedUser(SysUser user, boolean insert, String eventId);

    /**
     * 为用户新增或编辑页组装角色和岗位选项，编辑时附带现有资料及已选项。
     *
     * @param userId 待编辑的用户编号，新增时传 null
     * @return 表单所需的可选项和用户详情
     */
    SysUserDetailVo detail(String userId);

    /**
     * 校验数据权限后组装用户资料及带选中标记的角色选项。
     *
     * @param userId 待授权的用户编号
     * @return 角色授权页所需的用户和角色数据
     */
    SysUserAuthRoleVo roleOptions(String userId);

    /**
     * 从数据库读取当前用户资料和对应版本，并附带角色及岗位名称。
     *
     * @param loginUser 当前登录会话
     * @return 当前用户的个人资料及所属角色和岗位
     */
    SysProfileVo currentProfile(LoginUser loginUser);

    /**
     * 校验手机号和邮箱唯一性后按版本保存个人资料，并同步当前会话中的用户信息。
     *
     * @param loginUser 当前登录会话
     * @param updateUserProfileDto 个人资料和原版本号
     */
    void updateCurrentProfile(LoginUser loginUser, UpdateUserProfileDto updateUserProfileDto);

    /**
     * 核对原密码并校验新密码，保存加密密码后同步当前会话的密码及更新时间。
     *
     * @param loginUser 当前登录会话
     * @param updatePasswordDto 原密码和新密码
     */
    void updateCurrentPassword(LoginUser loginUser, UpdatePasswordDto updatePasswordDto);

    /**
     * 核验头像对象键归属后更新头像及文件引用，并同步当前会话。
     *
     * @param loginUser 当前登录会话
     * @param updateAvatarDto 新头像的存储对象键
     * @return 更新后的头像访问地址
     */
    UpdateAvatarVo updateCurrentAvatar(LoginUser loginUser, UpdateAvatarDto updateAvatarDto);

    /**
     * 读取内存中的演示用户列表。
     *
     * @return 当前进程保存的演示用户
     */
    List<TestUserListVo> listTestUsers();

    /**
     * 按编号查询内存中的演示用户并校验其存在。
     *
     * @param userId 演示用户编号
     * @return 演示用户详情
     */
    TestUserDetailVo getTestUser(Integer userId);

    /**
     * 按编号写入内存中的演示用户，相同编号会覆盖原记录。
     *
     * @param testUserCreateDto 演示用户新增请求
     */
    void saveTestUser(TestUserCreateDto testUserCreateDto);

    /**
     * 按编号替换内存中已有的演示用户资料。
     *
     * @param testUserUpdateDto 包含演示用户编号的更新请求
     */
    void updateTestUser(TestUserUpdateDto testUserUpdateDto);

    /**
     * 按编号移除内存中的演示用户并校验删除结果。
     *
     * @param userId 演示用户编号
     */
    void deleteTestUser(Integer userId);

    /**
     * 按用户导入模板读取 Excel 首个工作表并逐行导入。
     *
     * @param sysUserImportDto 包含文件字节和同名账号更新标记的导入请求
     * @return 全部成功时的导入条数和逐行处理结果
     * @throws IOException 关闭导入文件输入流失败
     */
    String importData(SysUserImportDto sysUserImportDto) throws IOException;
}
