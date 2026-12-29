package com.ruoyi.system.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.common.core.domain.entity.SysConfig;
import com.ruoyi.common.core.domain.pojo.SysConfigQueryPojo;

import java.util.List;

/**
 * 管理系统参数及其缓存。
 *
 * @author ruoyi
 */
public interface ISysConfigService extends IService<SysConfig> {
    /**
     * 按主键读取系统参数。
     *
     * @param configId 系统参数编号
     * @return 参数记录，不存在时返回 null
     */
    public SysConfig selectConfigById(String configId);

    /**
     * 按键名读取系统参数值，缓存未命中时查询数据库并回填。
     *
     * @param configKey 参数键名
     * @return 记录不存在时返回空字符串，记录存在时原样返回参数值，允许为 null
     */
    public String selectConfigByKey(String configKey);

    /**
     * 读取登录验证码开关，未配置或值为空时默认开启。
     *
     * @return 是否启用登录验证码
     */
    public boolean selectCaptchaEnabled();

    /**
     * 按条件查询全部系统参数，用于导出等不分页的场景。
     *
     * @param config 系统参数筛选条件
     * @return 匹配的系统参数列表
     */
    public List<SysConfig> selectConfigList(SysConfigQueryPojo config);

    /**
     * 分页查询系统参数。
     *
     * @param config 系统参数筛选条件
     * @param page 请求页码和每页条数
     * @return 填入系统参数列表和总数的分页对象
     */
    public IPage<SysConfig> selectConfigList(SysConfigQueryPojo config, IPage<SysConfig> page);

    /**
     * 校验键名唯一性并新增系统参数，事务提交后写入缓存。
     *
     * @param config 包含键名和参数值的新增记录
     * @return 新增成功时返回 1
     */
    public int insertConfig(SysConfig config);

    /**
     * 校验键名及版本后更新参数，提交后清除失效的旧键并刷新缓存。
     *
     * @param config 携带原版本号的参数变更信息
     * @return 更新成功时返回 1
     */
    public int updateConfig(SysConfig config);

    /**
     * 批量锁定并逻辑删除非内置参数，事务提交后清除对应缓存。
     *
     * @param configIds 待删除的系统参数编号数组
     */
    public void deleteConfigByIds(String[] configIds);

    /** 按键名将全部系统参数写入缓存。 */
    public void loadingConfigCache();

    /** 清除系统参数前缀下的全部缓存项。 */
    public void clearConfigCache();

    /** 先清除系统参数缓存，再从数据库重新加载。 */
    public void resetConfigCache();

    /**
     * 批量插入系统参数，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的系统参数列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    int batchInsertOrUpdate(List<SysConfig> list);

    /**
     * 按主键批量物理删除系统参数，调用前须确认允许移除原始记录。
     *
     * @param list 待删除的系统参数主键列表，不能为空
     * @return 实际删除的记录数
     */
    int deleteByPrimaryKeyIn(List<String> list);

    /**
     * 按主键批量更新系统参数，映射列的空值也会参与写入。
     *
     * @param list 包含主键和目标字段值的非空列表
     * @return 数据库返回的受影响行数
     */
    int updateBatch(List<SysConfig> list);

    /**
     * 批量新增系统参数，空值字段使用数据库列的默认值。
     *
     * @param list 非空的系统参数列表
     * @return 数据库返回的受影响行数
     */
    int batchInsertSelectiveUseDefaultForNull(List<SysConfig> list);

    /**
     * 插入系统参数，遇到重复键时更新已存在的记录。
     *
     * @param record 待写入的系统参数
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdate(SysConfig record);

    /**
     * 仅使用有值的字段插入系统参数，遇到重复键时更新相应字段。
     *
     * @param record 待写入的系统参数，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdateSelective(SysConfig record);
}
