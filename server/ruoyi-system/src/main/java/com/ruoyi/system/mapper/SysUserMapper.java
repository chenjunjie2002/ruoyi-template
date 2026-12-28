package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.pojo.SysUserQueryPojo;
import com.ruoyi.common.enums.DeleteFlag;
import org.apache.ibatis.annotations.Param;

import java.util.Arrays;
import java.util.List;

/**
 * 按权限查询用户，维护账号、密码、登录信息和个人资料。
 *
 * @author ruoyi
 */
public interface SysUserMapper extends BaseMapper<SysUser> {
    /**
     * 按条件查询当前数据范围内的用户。
     *
     * @param sysUser 用户筛选条件
     * @param page 分页对象，传 null 时不分页
     * @return 匹配的用户列表
     */
    public List<SysUser> selectUserList(@Param("query") SysUserQueryPojo sysUser, @Param("page") IPage<SysUser> page);

    /**
     * 按条件查询当前数据范围内的已获指定角色的用户。
     *
     * @param user 已获指定角色的用户筛选条件
     * @param page 分页对象，传 null 时不分页
     * @return 匹配的已获指定角色的用户列表
     */
    public List<SysUser> selectAllocatedList(@Param("query") SysUserQueryPojo user, @Param("page") IPage<SysUser> page);

    /**
     * 按条件查询当前数据范围内的尚未获指定角色的用户。
     *
     * @param user 尚未获指定角色的用户筛选条件
     * @param page 分页对象，传 null 时不分页
     * @return 匹配的尚未获指定角色的用户列表
     */
    public List<SysUser> selectUnallocatedList(@Param("query") SysUserQueryPojo user, @Param("page") IPage<SysUser> page);

    /**
     * 按登录用户名查询未删除的用户及其部门。
     *
     * @param userName 登录用户名
     * @return 用户详情，不存在时返回 null
     */
    public SysUser selectUserByUserName(String userName);

    /**
     * 按编号查询未删除的用户及其部门。
     *
     * @param userId 用户编号
     * @return 用户详情，不存在时返回 null
     */
    public SysUser selectUserById(String userId);

    /**
     * 为单个用户的详情读取登录角色及其数据权限。
     *
     * @param userId 用户编号
     * @return 用户关联的未删除角色
     */
    List<SysRole> selectDetailRoles(String userId);

    /**
     * 保存账号、加密密码和用户资料。
     *
     * @param user 待新增的用户
     * @return 新增的用户数
     */
    public int insertUser(SysUser user);

    /**
     * 按编号和版本号更新用户资料并递增版本号，部门使用保留标记时维持原归属。
     *
     * @param user 携带原版本号的用户变更信息
     * @return 更新的用户数，版本冲突时为零
     */
    public int updateUser(SysUser user);

    /**
     * 按编号和版本号更新用户头像并递增版本号。
     *
     * @param user 包含用户编号、原版本号和头像地址的记录
     * @return 更新的用户数，版本冲突时为零
     */
    public int updateUserAvatar(SysUser user);

    /**
     * 按编号和版本号更新账号启停状态并递增版本号。
     *
     * @param user 包含用户编号、原版本号和目标状态的记录
     * @return 更新的用户数，版本冲突时为零
     */
    public int updateUserStatus(SysUser user);

    /**
     * 按用户编号记录最近登录 IP 和时间并递增版本号。
     *
     * @param user 用户编号、本次登录地址及时间
     * @return 更新的用户数
     */
    public int updateLoginInfo(SysUser user);

    /**
     * 按编号和版本号更新加密密码及密码修改时间。
     *
     * @param user 包含用户编号、原版本号和加密密码的记录
     * @return 更新的用户数，版本冲突时为零
     */
    public int resetUserPwd(SysUser user);

    /**
     * 按编号逻辑删除用户。
     *
     * @param userId 用户编号
     * @return 实际删除的用户数
     */
    default int deleteUserById(String userId) {
        return update(new SysUser(), Wrappers.<SysUser>lambdaUpdate()
                .eq(SysUser::getId, userId)
                .set(SysUser::getDelFlag, DeleteFlag.DELETED.getValue())
                .setIncrBy(SysUser::getVersion, 1));
    }

    /**
     * 按编号批量逻辑删除用户。
     *
     * @param userIds 用户编号数组
     * @return 实际删除的用户数
     */
    default int deleteUserByIds(String[] userIds) {
        return update(new SysUser(), Wrappers.<SysUser>lambdaUpdate()
                .in(SysUser::getId, Arrays.asList(userIds))
                .set(SysUser::getDelFlag, DeleteFlag.DELETED.getValue())
                .setIncrBy(SysUser::getVersion, 1));
    }

    /**
     * 查找占用指定登录名的未删除用户。
     *
     * @param userName 待校验的登录用户名
     * @return 匹配的用户编号和登录名，不存在时返回 null
     */
    public SysUser checkUserNameUnique(String userName);

    /**
     * 查找占用指定手机号的未删除用户。
     *
     * @param phonenumber 待校验的手机号
     * @return 匹配的用户编号和手机号，不存在时返回 null
     */
    public SysUser checkPhoneUnique(String phonenumber);

    /**
     * 查找占用指定邮箱的未删除用户。
     *
     * @param email 待校验的邮箱地址
     * @return 匹配的用户编号和邮箱，不存在时返回 null
     */
    public SysUser checkEmailUnique(String email);

    /**
     * 批量插入用户，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的用户列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    int batchInsertOrUpdate(@Param("list") List<SysUser> list);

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
    int updateBatch(@Param("list") List<SysUser> list);

    /**
     * 批量新增用户，空值字段使用数据库列的默认值。
     *
     * @param list 非空的用户列表
     * @return 数据库返回的受影响行数
     */
    int batchInsertSelectiveUseDefaultForNull(@Param("list") List<SysUser> list);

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
}
