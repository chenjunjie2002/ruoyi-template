package com.ruoyi.system.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.common.core.domain.dto.SysChangeLogQueryDto;
import com.ruoyi.common.core.domain.entity.SysChangeLog;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.domain.pojo.DataScopePojo;
import com.ruoyi.common.core.domain.vo.SysChangeLogVo;
import com.ruoyi.common.core.domain.vo.SysChangeOptionsVo;
import com.ruoyi.common.core.page.PageRes;

import java.util.List;

/** 按业务权限和数据范围查询变更日志，控制字段可见性。 */
public interface ISysChangeLogService extends IService<SysChangeLog> {

    /**
     * 批量插入变更日志，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的变更日志列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    int batchInsertOrUpdate(List<SysChangeLog> list);

    /**
     * 按主键批量物理删除变更日志，调用前须确认允许移除原始记录。
     *
     * @param list 待删除的变更日志主键列表，不能为空
     * @return 实际删除的记录数
     */
    int deleteByPrimaryKeyIn(List<String> list);

    /**
     * 按主键批量更新变更日志，映射列的空值也会参与写入。
     *
     * @param list 包含主键和目标字段值的非空列表
     * @return 数据库返回的受影响行数
     */
    int updateBatch(List<SysChangeLog> list);

    /**
     * 批量新增变更日志，空值字段使用数据库列的默认值。
     *
     * @param list 非空的变更日志列表
     * @return 数据库返回的受影响行数
     */
    int batchInsertSelectiveUseDefaultForNull(List<SysChangeLog> list);

    /**
     * 插入变更日志，遇到重复键时更新已存在的记录。本方法不写入字段变更明细。
     *
     * @param record 待写入的变更日志
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdate(SysChangeLog record);

    /**
     * 仅使用有值的字段插入变更日志，遇到重复键时更新相应字段。
     *
     * @param record 待写入的变更日志，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdateSelective(SysChangeLog record);

    /**
     * 插入包含字段变更明细的变更日志，遇到重复键时更新已存在的记录。
     *
     * @param record 包含长字段的变更日志
     * @return 数据库返回的受影响行数
     */
    int insertOrUpdateWithBLOBs(SysChangeLog record);

    /**
     * 构造变更日志查看人身份，普通用户按当前部门、启用角色和有效权限重新校验。
     *
     * @return 仅供本次日志权限判断使用的登录身份
     */
    LoginUser currentViewer();

    /**
     * 根据查看权限生成变更日志筛选选项。
     *
     * @return 可见的来源、操作、字段和业务对象选项
     */
    SysChangeOptionsVo changeOptions();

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
    PageRes<SysChangeLogVo> selectChanges(SysChangeLogQueryDto changeLogQueryDto, LoginUser viewer,
                                       DataScopePojo userScope, DataScopePojo roleScope, DataScopePojo deptScope);
}
