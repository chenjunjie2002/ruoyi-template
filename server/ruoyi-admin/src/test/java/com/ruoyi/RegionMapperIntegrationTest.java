package com.ruoyi;

import com.ruoyi.system.mapper.SysRegionMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** 在隔离库验证生成的单条和批量映射，结束时自动回滚。 */
@EnabledIfEnvironmentVariable(named = "RUOYI_REGION_IT", matches = "isolated")
@EnabledIfEnvironmentVariable(named = "SPRING_DATASOURCE_DRUID_MASTER_URL", matches = "jdbc:mysql://127[.]0[.]0[.]1:.*")
@EnabledIfEnvironmentVariable(named = "SPRING_DATA_REDIS_HOST", matches = "127[.]0[.]0[.]1")
@SpringBootTest(classes = RuoYiApplication.class)
class RegionMapperIntegrationTest {
    @Autowired
    private SysRegionMapper regions;

    @Test
    @Transactional
    void upsertKeepsPostalZerosAndCoordinatePrecision() {
        String code = "420683";
        var region = regions.selectById(code);
        assertThat(region).isNotNull();
        region.setRegionAbbr("鄂F").setPostalCode("013006")
                .setCenterLongitude(new BigDecimal("112.12345678")).setCenterLatitude(new BigDecimal("32.87654321"));
        regions.insertOnDuplicateUpdate(region);
        var loaded = regions.selectById(code);
        assertThat(loaded.getRegionAbbr()).isEqualTo("鄂F");
        assertThat(loaded.getPostalCode()).isEqualTo("013006");
        assertThat(loaded.getCenterLongitude()).isEqualByComparingTo("112.12345678");
        assertThat(loaded.getCenterLatitude()).isEqualByComparingTo("32.87654321");
        region.setPostalCode("441200");
        regions.batchInsertOrUpdate(List.of(region));
        assertThat(regions.selectById(code).getPostalCode()).isEqualTo("441200");
    }
}
