package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.common.core.domain.entity.SysHolidayEvent;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 维护日历事件，同步时锁定非自定义事件并按版本更新可见性。 */
public interface SysHolidayEventMapper extends BaseMapper<SysHolidayEvent> {
    /**
     * 锁定指定日期下的非自定义事件，包含先前已删除的事件。
     *
     * @param holidayIds 日期记录编号列表
     * @param customType 同步时需要排除的自定义事件类型
     * @return 用于比较和恢复的已有事件
     */
    List<SysHolidayEvent> lockEvents(@Param("holidayIds") List<String> holidayIds,
                                     @Param("customType") int customType);

    /**
     * 根据原删除状态和版本批量隐藏或恢复日历事件。
     *
     * @param rows 待变更的事件编号和版本号
     * @param event 目标删除状态及更新信息
     * @param previous 操作前应有的删除标记
     * @return 实际变更的事件数
     */
    int changeVisibility(@Param("rows") List<SysHolidayEvent> rows, @Param("et") SysHolidayEvent event,
                         @Param("previous") String previous);

    /**
     * 批量插入日历事件，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的日历事件列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    int batchInsertOrUpdate(@Param("list") List<SysHolidayEvent> list);

    /**
     * 按主键批量物理删除日历事件，调用前须确认允许移除原始记录。
     *
     * @param list 待删除的日历事件主键列表，不能为空
     * @return 实际删除的记录数
     */
    int deleteByPrimaryKeyIn(List<String> list);

    /**
     * 按主键批量更新日历事件，映射列的空值也会参与写入。
     *
     * @param list 包含主键和目标字段值的非空列表
     * @return 数据库返回的受影响行数
     */
    int updateBatch(@Param("list") List<SysHolidayEvent> list);

    /**
     * 批量新增日历事件，空值字段使用数据库列的默认值。
     *
     * @param list 非空的日历事件列表
     * @return 数据库返回的受影响行数
     */
    int batchInsertSelectiveUseDefaultForNull(@Param("list") List<SysHolidayEvent> list);

    /**
     * 插入日历事件，遇到重复键时更新已存在的记录。
     *
     * @param record 待写入的日历事件
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdate(SysHolidayEvent record);

    /**
     * 仅使用有值的字段插入日历事件，遇到重复键时更新相应字段。
     *
     * @param record 待写入的日历事件，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdateSelective(SysHolidayEvent record);
}
