package com.ruoyi.system.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.common.core.domain.dto.SysChangeLogQueryDto;
import com.ruoyi.common.core.domain.entity.SysChangeLog;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.domain.pojo.DataScopePojo;
import com.ruoyi.common.core.domain.vo.SysChangeLogVo;
import com.ruoyi.common.core.domain.vo.SysChangeOptionsVo;
import com.ruoyi.common.core.page.PageRes;
import com.ruoyi.common.enums.ChangeObjectType;
import com.ruoyi.common.enums.UserStatus;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.mapper.SysChangeLogMapper;
import com.ruoyi.system.mapper.SysUserMapper;
import com.ruoyi.system.service.ISysChangeLogService;
import com.ruoyi.system.service.ISysMenuService;
import com.ruoyi.system.service.impl.facility.SysChangeLogServiceImplFacility;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.ruoyi.common.constant.ChangeLogConstants.*;

/** 按业务权限和数据范围查询变更日志，控制字段可见性。 */
@Service
public class SysChangeLogServiceImpl extends ServiceImpl<SysChangeLogMapper, SysChangeLog> implements ISysChangeLogService {

    /**
     * 批量插入变更日志，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的变更日志列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    @Override
public int batchInsertOrUpdate(List<SysChangeLog> list) {
return baseMapper.batchInsertOrUpdate(list);
}
    /**
     * 按主键批量物理删除变更日志，调用前须确认允许移除原始记录。
     *
     * @param list 待删除的变更日志主键列表，不能为空
     * @return 实际删除的记录数
     */
    @Override
public int deleteByPrimaryKeyIn(List<String> list) {
return baseMapper.deleteByPrimaryKeyIn(list);
}
    /**
     * 按主键批量更新变更日志，映射列的空值也会参与写入。
     *
     * @param list 包含主键和目标字段值的非空列表
     * @return 数据库返回的受影响行数
     */
    @Override
public int updateBatch(List<SysChangeLog> list) {
return baseMapper.updateBatch(list);
}
    /**
     * 批量新增变更日志，空值字段使用数据库列的默认值。
     *
     * @param list 非空的变更日志列表
     * @return 数据库返回的受影响行数
     */
    @Override
public int batchInsertSelectiveUseDefaultForNull(List<SysChangeLog> list) {
return baseMapper.batchInsertSelectiveUseDefaultForNull(list);
}
    /**
     * 插入变更日志，遇到重复键时更新已存在的记录。本方法不写入字段变更明细。
     *
     * @param record 待写入的变更日志
     * @return 数据库返回的受影响行数
     */
    @Override
public int insertOnDuplicateUpdate(SysChangeLog record) {
return baseMapper.insertOnDuplicateUpdate(record);
}
    /**
     * 仅使用有值的字段插入变更日志，遇到重复键时更新相应字段。
     *
     * @param record 待写入的变更日志，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    @Override
public int insertOnDuplicateUpdateSelective(SysChangeLog record) {
return baseMapper.insertOnDuplicateUpdateSelective(record);
}
    /**
     * 插入包含字段变更明细的变更日志，遇到重复键时更新已存在的记录。
     *
     * @param record 包含长字段的变更日志
     * @return 数据库返回的受影响行数
     */
    @Override
public int insertOrUpdateWithBLOBs(SysChangeLog record) {
return baseMapper.insertOrUpdateWithBLOBs(record);
}

    @Autowired
    private SysUserMapper userMapper;

    @Autowired
    private ISysMenuService menuService;

    /**
     * 构造变更日志查看人身份，普通用户按当前部门、启用角色和有效权限重新校验。
     *
     * @return 仅供本次日志权限判断使用的登录身份
     */
    @Override
    public LoginUser currentViewer() {
        if (SecurityUtils.isAdmin()) {
            return SecurityUtils.getLoginUser();
        }
        // 每次读日志都校验当前部门、在用角色和有效权限。只读取身份字段，不改变登录缓存。
        SysUser user = new LambdaQueryChainWrapper<SysUser>(userMapper)
                .select(SysUser::getId, SysUser::getSysDeptId)
                .eq(SysUser::getId, SecurityUtils.getUserId())
                .eq(SysUser::getStatus, UserStatus.OK.getValue()).one();
        SysChangeLogServiceImplFacility.requireAccess(user != null);
        List<SysRole> roles = baseMapper.selectViewerRoles(user.getId());
        Set<String> permissions = menuService.selectRolePermissions(roles);
        permissions.removeIf((String permission) -> !QUERY_PERMISSIONS.containsValue(permission) && !DELETED_DETAIL.equals(permission));
        SysChangeLogServiceImplFacility.requireAccess(permissions.stream().anyMatch(QUERY_PERMISSIONS::containsValue));
        user.setRoles(roles);
        return new LoginUser(user, permissions);
    }

    /**
     * 根据查看权限生成变更日志筛选选项。
     *
     * @return 可见的来源、操作、字段和业务对象选项
     */
    @Override
    public SysChangeOptionsVo changeOptions() {
        Map<String, String> objects = SysChangeLogServiceImplFacility.visibleObjects(currentViewer());
        return new SysChangeOptionsVo()
                .setSources(SOURCES.entrySet().stream().filter((Map.Entry<String, String> entry) -> objects.containsKey(entry.getKey()))
                        .map((Map.Entry<String, String> entry) -> new SysChangeOptionsVo.Option(entry.getKey(), entry.getValue())).toList())
                .setActions(SysChangeLogServiceImplFacility.options(ACTIONS))
                .setFields(SysChangeLogServiceImplFacility.options(FIELDS))
                .setObjects(SysChangeLogServiceImplFacility.options(objects));
    }

    /**
     * 按查看人的对象权限及数据范围分页查询，过滤不可见字段并处理敏感值。
     *
     * @param changeLogQueryDto 变更日志筛选条件和分页参数
     * @param viewer 已校验的查看人身份
     * @param userScope 用户可见范围
     * @param roleScope 角色可见范围
     * @param deptScope 部门可见范围
     * @return 处理后的变更日志分页结果
     */
    @Override
    public PageRes<SysChangeLogVo> selectChanges(SysChangeLogQueryDto changeLogQueryDto, LoginUser viewer,
                                              DataScopePojo userScope, DataScopePojo roleScope, DataScopePojo deptScope) {
        boolean admin = viewer.getUser().isAdmin();
        Set<String> allowed = SysChangeLogServiceImplFacility.visibleObjects(viewer).keySet();
        SysChangeLogServiceImplFacility.checkQuery(changeLogQueryDto, allowed);
        List<String> menuRoles = !admin && allowed.contains(ChangeObjectType.MENU.getValue())
                ? viewer.getUser().getRoles().stream().filter((SysRole role) -> !role.isAdmin()).map(SysRole::getId).toList()
                : null;
        IPage<SysChangeLogVo> page = changeLogQueryDto.toPage();
        page.setSize(Math.min(MAX_PAGE_SIZE, page.getSize()));
        List<SysChangeLogVo> rows = baseMapper.selectChanges(changeLogQueryDto, allowed, menuRoles, deptScope,
                userScope, roleScope, admin || viewer.getPermissions().contains(DELETED_DETAIL), page);
        for (SysChangeLogVo row : rows) {
            if (row.getSourceKey() != null) {
                row.setSourceName(SOURCES.get(row.getSourceKey()));
            }
            row.setActionName(ACTIONS.get(row.getActionKey()));
            if (row.getPayload() != null) {
                row.setFields(SysChangeLogServiceImplFacility.visibleFields(row.getObjectType(), row.getPayload(), admin));
                row.setPayload(null);
            }
        }
        return PageRes.from(page.setRecords(rows));
    }
}
