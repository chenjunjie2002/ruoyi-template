package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.common.core.domain.entity.SysRegion;
import java.util.List;
import org.apache.ibatis.annotations.Param;

/** 维护行政区划记录，按层级锁定地区及其上级。 */
public interface SysRegionMapper extends BaseMapper<SysRegion> {
    /**
     * 锁定当前地区、上级及上级所属地区，供校验完整行政层级。
     *
     * @param code 当前行政区划代码
     * @param parent 拟设置的上级区划代码
     * @param active 表示未删除的标记值
     * @return 实际锁定的未删除地区
     */
    List<SysRegion> lockRegionAndParent(@Param("code") String code, @Param("parent") String parent,
                                       @Param("active") String active);

    /**
     * 按主键批量更新地区，映射列的空值也会参与写入。
     *
     * @param list 包含主键和目标字段值的非空列表
     * @return 数据库返回的受影响行数
     */
    int updateBatch(@Param("list") List<SysRegion> list);

    /**
     * 逐条拼接地区更新语句，仅写入有值的字段。
     *
     * @param list 非空地区列表，每项需有主键和至少一个更新值
     * @return 驱动返回的更新计数
     */
    int updateBatchUseMultiQuery(@Param("list") List<SysRegion> list);

    /**
     * 批量插入地区，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的地区列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    int batchInsertOrUpdate(@Param("list") List<SysRegion> list);

    /**
     * 按主键批量物理删除地区，调用前须确认允许移除原始记录。
     *
     * @param list 待删除的地区主键列表，不能为空
     * @return 实际删除的记录数
     */
    int deleteByPrimaryKeyIn(List<String> list);

    /**
     * 批量新增地区，空值字段使用数据库列的默认值。
     *
     * @param list 非空的地区列表
     * @return 数据库返回的受影响行数
     */
    int batchInsertSelectiveUseDefaultForNull(@Param("list") List<SysRegion> list);

    /**
     * 插入地区，遇到重复键时更新已存在的记录。
     *
     * @param record 待写入的地区
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdate(SysRegion record);

    /**
     * 仅使用有值的字段插入地区，遇到重复键时更新相应字段。
     *
     * @param record 待写入的地区，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdateSelective(SysRegion record);
}