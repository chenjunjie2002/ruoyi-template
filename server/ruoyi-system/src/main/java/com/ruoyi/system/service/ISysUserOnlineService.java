package com.ruoyi.system.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.common.core.domain.dto.SysUserOnlineListDto;
import com.ruoyi.common.core.domain.entity.SysUserOnline;
import com.ruoyi.common.core.domain.model.LoginUser;

import java.util.List;

/**
 * 在线用户 服务层
 *
 * @author ruoyi
 */
public interface ISysUserOnlineService extends IService<SysUserOnline> {
    /**
     * 事务提交后标记授权变更，在线用户下次请求时重新核验。
     */
    void invalidatePermissionsAfterCommit();

    /**
     * 通过登录地址查询信息
     *
     * @param ipaddr 登录地址
     * @param user   用户信息
     * @return 在线用户信息
     */
    public SysUserOnline selectOnlineByIpaddr(String ipaddr, LoginUser user);

    /**
     * 通过用户名称查询信息
     *
     * @param userName 用户名称
     * @param user     用户信息
     * @return 在线用户信息
     */
    public SysUserOnline selectOnlineByUserName(String userName, LoginUser user);

    /**
     * 通过登录地址/用户名称查询信息
     *
     * @param ipaddr   登录地址
     * @param userName 用户名称
     * @param user     用户信息
     * @return 在线用户信息
     */
    public SysUserOnline selectOnlineByInfo(String ipaddr, String userName, LoginUser user);

    /**
     * 设置在线用户信息
     *
     * @param user 用户信息
     * @return 在线用户
     */
    public SysUserOnline loginUserToUserOnline(LoginUser user);

    int batchInsertOrUpdate(List<SysUserOnline> list);

    int deleteByPrimaryKeyIn(List<String> list);

    int updateBatch(List<SysUserOnline> list);

    int batchInsertSelectiveUseDefaultForNull(List<SysUserOnline> list);

    int insertOnDuplicateUpdate(SysUserOnline record);

    int insertOnDuplicateUpdateSelective(SysUserOnline record);

    int insertOrUpdateWithBLOBs(SysUserOnline record);

    IPage<SysUserOnline> selectOnlineSessions(SysUserOnlineListDto sysUserOnlineListDto);

    void forceLogout(String tokenId);
}
