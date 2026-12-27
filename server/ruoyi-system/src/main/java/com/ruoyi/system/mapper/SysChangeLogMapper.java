package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ruoyi.common.core.domain.dto.SysChangeLogQueryDto;
import com.ruoyi.common.core.domain.entity.SysChangeLog;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.pojo.DataScopePojo;
import com.ruoyi.common.core.domain.vo.SysChangeLogVo;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/** 采集审计对象和关联快照，按数据权限查询变更明细。 */
public interface SysChangeLogMapper extends BaseMapper<SysChangeLog> {
    /**
     * 批量插入变更日志，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的变更日志列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    int batchInsertOrUpdate(@Param("list") List<SysChangeLog> list);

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
    int updateBatch(@Param("list") List<SysChangeLog> list);

    /**
     * 批量新增变更日志，空值字段使用数据库列的默认值。
     *
     * @param list 非空的变更日志列表
     * @return 数据库返回的受影响行数
     */
    int batchInsertSelectiveUseDefaultForNull(@Param("list") List<SysChangeLog> list);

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
     * 锁定部门变更涉及的当前节点、后代、新上级及其祖先。
     *
     * @param deptId 待变更的部门编号
     * @param parentId 拟设置的上级部门编号
     * @return 按编号排序的受影响部门编号
     */
    List<String> selectAffectedDeptIds(@Param("deptId") String deptId, @Param("parentId") String parentId);

    /**
     * 锁定指定字典类型下的字典项，供采集变更快照。
     *
     * @param dictType 字典类型标识
     * @return 锁定的字典项编号
     */
    List<String> selectDictCodes(String dictType);

    /**
     * 按审计对象类型批量读取允许记录的业务字段。
     *
     * @param objectType 支持采集快照的业务对象类型
     * @param ids 业务对象编号集合
     * @return 以字段名为键的对象快照列表
     */
    List<Map<String, Object>> selectAuditObjects(@Param("objectType") String objectType,
                                                 @Param("ids") Collection<String> ids);

    /**
     * 批量读取授权等关联信息，供比较变更前后的关联集合。
     *
     * @param relation 关联关系类型
     * @param ids 待采集关联的主体编号集合
     * @return 包含主体编号、关联对象编号和名称的记录
     */
    List<Map<String, Object>> selectAuditLinks(@Param("relation") String relation,
                                              @Param("ids") Collection<String> ids);

    /**
     * 按对象权限及数据范围分页查询变更日志，控制已删除对象明细的可见性。
     *
     * @param query 业务对象、操作人及时间等筛选条件
     * @param objectTypes 允许查看的业务对象类型
     * @param menuRoles 用于限定菜单范围的角色编号集合
     * @param deptScope 部门可见范围
     * @param userScope 用户可见范围
     * @param roleScope 角色可见范围
     * @param deletedDetail 是否允许查看已删除对象的变更明细
     * @param page 请求页码和每页条数
     * @return 符合权限和查询条件的变更日志
     */
    List<SysChangeLogVo> selectChanges(@Param("query") SysChangeLogQueryDto query,
                                       @Param("objectTypes") Collection<String> objectTypes,
                                       @Param("menuRoles") Collection<String> menuRoles,
                                       @Param("deptScope") DataScopePojo deptScope,
                                       @Param("userScope") DataScopePojo userScope,
                                       @Param("roleScope") DataScopePojo roleScope,
                                       @Param("deletedDetail") boolean deletedDetail,
                                       @Param("page") IPage<SysChangeLogVo> page);

    /**
     * 读取查看人的已启用角色及其数据权限配置。
     *
     * @param userId 查看人编号
     * @return 用于计算可见范围的角色列表
     */
    List<SysRole> selectViewerRoles(@Param("userId") String userId);
}
