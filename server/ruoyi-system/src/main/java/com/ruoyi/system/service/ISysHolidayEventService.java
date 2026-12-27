package com.ruoyi.system.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.common.core.domain.entity.SysHoliday;
import com.ruoyi.common.core.domain.entity.SysHolidayEvent;
import com.ruoyi.common.core.domain.pojo.HolidaySchedulePojo;
import java.util.List;

/** 管理日历事件，同步历法和公告产生的明细。 */
public interface ISysHolidayEventService extends IService<SysHolidayEvent> {
    /**
     * 按日期记录批量读取有效的日历事件。
     *
     * @param days 需要展示事件的日期记录
     * @return 按事件类型和名称排序的事件列表
     */
    List<SysHolidayEvent> listEvents(List<SysHoliday> days);

    /**
     * 比对并新增、撤销或恢复历法及公告事件，保留自定义事件。
     *
     * @param days 本次同步涉及的日期记录
     * @param announcement 年度公告，传 null 时仅更新本地历法事件
     */
    void syncEvents(List<SysHoliday> days, HolidaySchedulePojo announcement);

    /**
     * 批量插入日历事件，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的日历事件列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    int batchInsertOrUpdate(List<SysHolidayEvent> list);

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
    int updateBatch(List<SysHolidayEvent> list);

    /**
     * 批量新增日历事件，空值字段使用数据库列的默认值。
     *
     * @param list 非空的日历事件列表
     * @return 数据库返回的受影响行数
     */
    int batchInsertSelectiveUseDefaultForNull(List<SysHolidayEvent> list);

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
