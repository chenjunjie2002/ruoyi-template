package com.ruoyi;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.pagehelper.Page;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.BaseEntity;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.converter.SysUserConverter;
import com.ruoyi.common.core.domain.dto.SysUserListDto;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.vo.SysUserListVo;
import com.ruoyi.common.core.page.TableDataInfo;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.MutablePropertyValues;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.validation.DataBinder;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ApiContractTest extends BaseController {
    @Test
    void controllerContractsAreTypedIncludingNestedFields() throws ClassNotFoundException {
        var scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(RestController.class));
        Map<Class<?>, Method> owners = new HashMap<>();
        for (String root : List.of("com.ruoyi.web.controller.business", "com.ruoyi.quartz.controller",
                "com.ruoyi.generator.controller")) {
            for (var candidate : scanner.findCandidateComponents(root)) {
                Class<?> controller = Class.forName(candidate.getBeanClassName(), false, getClass().getClassLoader());
                for (Method method : controller.getDeclaredMethods()) {
                    if (!AnnotatedElementUtils.hasAnnotation(method, RequestMapping.class)) {
                        continue;
                    }
                    for (Type type : method.getGenericParameterTypes()) {
                        checkType(type, method, owners);
                    }
                    if (method.getReturnType() == void.class) {
                        assertThat(method.getParameterTypes()).as(method.toString()).contains(HttpServletResponse.class);
                        continue;
                    }
                    assertThat(method.getReturnType()).as(method.toString()).isIn(R.class, TableDataInfo.class);
                    assertThat(method.getGenericReturnType()).as(method.toString()).isInstanceOf(ParameterizedType.class);
                    checkType(method.getGenericReturnType(), method, owners);
                }
            }
        }
        assertThat(owners).containsKeys(SysUserListDto.class, SysUserListVo.class);
    }

    private void checkType(Type type, Method method, Map<Class<?>, Method> owners) {
        if (type instanceof ParameterizedType generic) {
            assertThat(Map.class.isAssignableFrom((Class<?>) generic.getRawType())).as(method.toString()).isFalse();
            for (Type argument : generic.getActualTypeArguments()) {
                checkType(argument, method, owners);
            }
            return;
        }
        assertThat(type).as(method.toString()).isInstanceOf(Class.class);
        Class<?> valueType = (Class<?>) type;
        if (valueType.isArray()) {
            checkType(valueType.getComponentType(), method, owners);
            return;
        }
        assertThat(valueType).as(method.toString()).isNotEqualTo(Object.class);
        assertThat(Map.class.isAssignableFrom(valueType) || BaseEntity.class.isAssignableFrom(valueType))
                .as("%s exposes %s", method, valueType).isFalse();
        if (!valueType.getPackageName().startsWith("com.ruoyi.")) {
            return;
        }
        assertThat(valueType.getPackageName()).as(method.toString())
                .isIn("com.ruoyi.common.core.domain.dto", "com.ruoyi.common.core.domain.vo");
        Method previous = owners.putIfAbsent(valueType, method);
        if (previous != null) {
            assertThat(previous).as(valueType.getName()).isEqualTo(method);
            return;
        }
        for (Field field : valueType.getDeclaredFields()) {
            if (!Modifier.isStatic(field.getModifiers())) {
                checkType(field.getGenericType(), method, owners);
            }
        }
    }

    @Test
    void flatFiltersNeverBindInternalScope() {
        SysUserListDto query = new SysUserListDto();
        DataBinder binder = new DataBinder(query);
        binder.bind(new MutablePropertyValues()
                .add(SysUserListDto.Fields.filterNickName, "测试")
                .add("params[dataScope]", "client")
                .add("scopeIds[0]", "100")
                .add("password", "client"));
        SysUser filter = SysUserConverter.sysUserListDtoToSysUser(query);
        assertThat(filter.getParams()).containsEntry(SysUserListDto.Fields.filterNickName, "测试")
                .doesNotContainKeys("dataScope", "password");
        assertThat(filter.getScopeIds()).isNull();
        assertThat(filter.getPassword()).isNull();
    }

    @Test
    void paginationKeepsTheOriginalTotalAndExcludesInternalFields() {
        SysUser user = new SysUser();
        user.setUserId("1234567890123456789");
        user.setPassword("hidden");
        user.getParams().put("dataScope", "internal");
        Page<SysUser> page = new Page<>(2, 1);
        page.add(user);
        page.setTotal(3);
        TableDataInfo<SysUserListVo> result = getDataTable(page, SysUserConverter::sysUserToSysUserListVo);
        assertThat(result.getTotal()).isEqualTo(3);
        assertThat(result.getRows()).hasSize(1);
        JsonNode row = new ObjectMapper().valueToTree(result).path("rows").get(0);
        assertThat(row.path("userId").asText()).isEqualTo(user.getUserId());
        assertThat(row.has("password") || row.has("params") || row.has("scopeIds")).isFalse();
    }
}
