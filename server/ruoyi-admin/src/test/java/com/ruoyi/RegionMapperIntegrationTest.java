package com.ruoyi;

import com.ruoyi.common.constant.RegionConstants;
import com.ruoyi.common.core.domain.dto.RegionCreateDto;
import com.ruoyi.common.core.domain.dto.RegionEditDto;
import com.ruoyi.common.core.domain.dto.RegionStatusDto;
import com.ruoyi.common.core.domain.entity.SysRegion;
import com.ruoyi.common.core.domain.vo.RegionDetailVo;
import com.ruoyi.common.enums.DeleteFlag;
import com.ruoyi.common.enums.EnableStatus;
import com.ruoyi.common.enums.ErrorCodeEnums;
import com.ruoyi.common.enums.RegionLevel;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.mapper.SysRegionMapper;
import com.ruoyi.system.service.ISysRegionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** 在隔离库验证生成的单条和批量映射，结束时自动回滚。 */
@EnabledIfEnvironmentVariable(named = "RUOYI_REGION_IT", matches = "isolated")
@EnabledIfEnvironmentVariable(named = "SPRING_DATASOURCE_DRUID_MASTER_URL", matches = "jdbc:mysql://127[.]0[.]0[.]1:.*")
@EnabledIfEnvironmentVariable(named = "SPRING_DATA_REDIS_HOST", matches = "127[.]0[.]0[.]1")
@SpringBootTest(classes = RuoYiApplication.class, properties = "xxl.job.enabled=false")
class RegionMapperIntegrationTest {
    /** 地区记录映射器。 */
    @Autowired
    private SysRegionMapper regions;

    /** 地区层级与状态维护服务。 */
    @Autowired
    private ISysRegionService service;

    /** 验证停用的地区分支可以纠错但不可用于新增分配。 */
    @Test
    @Transactional
    void inactiveRegionBranchesAllowCorrectionsButNotNewAssignments() {
        String province = "999920";
        String city = "999921";
        service.addRegion(new RegionCreateDto().setRegionCode(province).setParentCode(RegionConstants.ROOT)
                .setRegionName("上级测试省").setRegionLevel(RegionLevel.PROVINCE.getValue())
                .setOrderNum(0).setStatus(EnableStatus.NORMAL.getValue()));
        service.addRegion(new RegionCreateDto().setRegionCode(city).setParentCode(province)
                .setRegionName("下级测试市").setRegionLevel(RegionLevel.CITY.getValue())
                .setOrderNum(0).setStatus(EnableStatus.NORMAL.getValue()));
        service.changeStatus(new RegionStatusDto().setRegionCode(province).setStatus(EnableStatus.DISABLED.getValue()).setVersion(0));
        service.editRegion(new RegionEditDto().setRegionCode(city).setParentCode(province).setRegionLevel(RegionLevel.CITY.getValue())
                .setRegionName("保留上级").setOrderNum(1).setVersion(0));
        assertThat(service.detail(city).getParentCode()).isEqualTo(province);
        RegionCreateDto county = new RegionCreateDto().setRegionCode("999922").setParentCode(city)
                .setRegionName("下级测试县").setRegionLevel(RegionLevel.COUNTY.getValue())
                .setOrderNum(0).setStatus(EnableStatus.NORMAL.getValue());
        for (String parent : List.of(city, province)) {
            assertThatThrownBy(() -> service.addRegion(county.setParentCode(parent)))
                    .isInstanceOf(ServiceException.class).hasMessageContaining("上级地区已停用");
        }
        assertThat(regions.selectById(county.getRegionCode())).isNull();
    }

    /** 验证按请求编码定位加锁记录并拒绝过期版本的更改。 */
    @Test
    @Transactional
    void dtoCodeIdentifiesTheLockedRowAndStaleChangesAreRejected() {
        String province = "999900";
        String city = "999901";
        service.addRegion(new RegionCreateDto().setRegionCode(province).setParentCode(RegionConstants.ROOT)
                .setRegionName("隔离测试省").setRegionLevel(RegionLevel.PROVINCE.getValue())
                .setOrderNum(0).setStatus(EnableStatus.NORMAL.getValue()));
        service.addRegion(new RegionCreateDto().setRegionCode(city).setParentCode(province)
                .setRegionName("隔离测试市").setRegionLevel(RegionLevel.CITY.getValue())
                .setOrderNum(1).setStatus(EnableStatus.NORMAL.getValue()));
        SysRegion original = regions.selectById(city);
        assertThat(original.getSysRegionId()).isEqualTo(province);
        assertThat(original.getCreateBy()).isNotBlank();
        assertThat(original.getCreateTime()).isNotNull();
        assertThat(original.getVersion()).isZero();

        RegionEditDto edit = new RegionEditDto().setRegionCode(city).setParentCode(province)
                .setRegionName("改名").setRegionLevel(RegionLevel.CITY.getValue())
                .setOrderNum(2).setVersion(original.getVersion());
        service.editRegion(edit);
        RegionDetailVo updated = service.detail(city);
        assertThat(updated.getParentCode()).isEqualTo(province);
        assertThat(updated.getRegionName()).isEqualTo("改名");
        assertThat(updated.getVersion()).isOne();

        RegionStatusDto status = new RegionStatusDto().setRegionCode(city).setStatus(EnableStatus.DISABLED.getValue())
                .setVersion(updated.getVersion());
        service.changeStatus(status);
        SysRegion disabled = regions.selectById(city);
        assertThat(disabled.getVersion()).isEqualTo(2);
        assertThat(disabled.getStatus()).isEqualTo(EnableStatus.DISABLED.getValue());
        assertThat(disabled.getCreateTime()).isEqualTo(original.getCreateTime());
        assertThat(disabled.getUpdateBy()).isNotBlank();
        assertThat(disabled.getUpdateTime()).isAfterOrEqualTo(original.getCreateTime());
        assertThatThrownBy(() -> service.editRegion(edit)).isInstanceOfSatisfying(ServiceException.class,
                (ServiceException ex) -> assertThat(ex.getCode()).isEqualTo(ErrorCodeEnums.REGION_VERSION_CONFLICT.getValue()));
        assertThat(regions.deleteById(city)).isOne();
        assertThat(regions.selectById(city)).isNull();
        assertThat(regions.lockRegionAndParent(city, province, DeleteFlag.ACTIVE.getValue()))
                .singleElement().satisfies((SysRegion row) -> assertThat(row.getId()).isEqualTo(province));
    }

    /** 验证地区写入保留邮编前导零和经纬度精度。 */
    @Test
    @Transactional
    void upsertKeepsPostalZerosAndCoordinatePrecision() {
        String code = "420683";
        SysRegion region = regions.selectById(code);
        assertThat(region).isNotNull();
        region.setRegionAbbr("鄂F").setPostalCode("013006")
                .setCenterLongitude(new BigDecimal("112.12345678")).setCenterLatitude(new BigDecimal("32.87654321"));
        regions.insertOnDuplicateUpdate(region);
        SysRegion loaded = regions.selectById(code);
        assertThat(loaded.getRegionAbbr()).isEqualTo("鄂F");
        assertThat(loaded.getPostalCode()).isEqualTo("013006");
        assertThat(loaded.getCenterLongitude()).isEqualByComparingTo("112.12345678");
        assertThat(loaded.getCenterLatitude()).isEqualByComparingTo("32.87654321");
        region.setPostalCode("441200");
        regions.batchInsertOrUpdate(List.of(region));
        assertThat(regions.selectById(code).getPostalCode()).isEqualTo("441200");
    }
}
