package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.common.core.domain.entity.SysUserOnline;
import org.apache.ibatis.annotations.Param;

import java.util.List;


/** 读写持久化的在线会话及其会话数据。 */
public interface SysUserOnlineMapper extends BaseMapper<SysUserOnline> {
    /**
     * 批量插入在线会话，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的在线会话列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    int batchInsertOrUpdate(@Param("list") List<SysUserOnline> list);

    /**
     * 按主键批量物理删除在线会话，调用前须确认允许移除原始记录。
     *
     * @param list 待删除的在线会话主键列表，不能为空
     * @return 实际删除的记录数
     */
    int deleteByPrimaryKeyIn(List<String> list);

    /**
     * 按主键批量更新在线会话，映射列的空值也会参与写入。
     *
     * @param list 包含主键和目标字段值的非空列表
     * @return 数据库返回的受影响行数
     */
    int updateBatch(@Param("list") List<SysUserOnline> list);

    /**
     * 批量新增在线会话，空值字段使用数据库列的默认值。
     *
     * @param list 非空的在线会话列表
     * @return 数据库返回的受影响行数
     */
    int batchInsertSelectiveUseDefaultForNull(@Param("list") List<SysUserOnline> list);

    /**
     * 插入在线会话，遇到重复键时更新已存在的记录。本方法不写入会话数据。
     *
     * @param record 待写入的在线会话
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdate(SysUserOnline record);

    /**
     * 仅使用有值的字段插入在线会话，遇到重复键时更新相应字段。
     *
     * @param record 待写入的在线会话，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdateSelective(SysUserOnline record);

    /**
     * 插入包含会话数据的在线会话，遇到重复键时更新已存在的记录。
     *
     * @param record 包含长字段的在线会话
     * @return 数据库返回的受影响行数
     */
    int insertOrUpdateWithBLOBs(SysUserOnline record);
}