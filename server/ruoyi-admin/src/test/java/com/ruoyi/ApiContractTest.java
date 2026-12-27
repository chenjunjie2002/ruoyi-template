package com.ruoyi;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.constant.FileConstants;
import com.ruoyi.common.constant.HttpStatus;
import com.ruoyi.common.core.domain.BaseEntity;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.converter.SysUserConverter;
import com.ruoyi.common.core.domain.dto.BasePageDto;
import com.ruoyi.common.core.domain.dto.SysUserImportDto;
import com.ruoyi.common.core.domain.dto.SysUserListDto;
import com.ruoyi.common.core.domain.dto.SysUserOnlineListDto;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.entity.SysUserOnline;
import com.ruoyi.common.core.domain.pojo.SysUserQueryPojo;
import com.ruoyi.common.core.domain.vo.SysUserListVo;
import com.ruoyi.common.core.page.PageRes;
import com.ruoyi.common.enums.ErrorCodeEnums;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.filter.RepeatableFilter;
import com.ruoyi.framework.config.FileRequestBodyAdvice;
import com.ruoyi.framework.web.exception.GlobalExceptionHandler;
import com.ruoyi.system.service.ISysUserService;
import com.ruoyi.system.service.impl.facility.SysUserOnlineServiceImplFacility;
import com.ruoyi.web.controller.business.SysUserController;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.apache.commons.io.input.NullInputStream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.MediaType;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.OutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Parameter;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ApiContractTest {
    @Test
    void controllerContractsAreTypedIncludingNestedFields() throws ClassNotFoundException {
        ClassPathScanningCandidateComponentProvider scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.setEnvironment(new MockEnvironment().withProperty("storage.type", "local"));
        scanner.addIncludeFilter(new AnnotationTypeFilter(RestController.class));
        Map<Class<?>, Method> owners = new HashMap<Class<?>, Method>();
        HashSet<String> routes = new HashSet<String>();
        HashSet<String> anonymous = new HashSet<String>();
        for (BeanDefinition candidate : scanner.findCandidateComponents("com.ruoyi.web.controller.business")) {
            Class<?> controller = Class.forName(candidate.getBeanClassName(), false, getClass().getClassLoader());
            assertThat(controller.getSuperclass()).as(controller.getName()).isEqualTo(Object.class);
            RequestMapping root = controller.getAnnotation(RequestMapping.class);
            String prefix = root == null ? "" : root.value()[0];
            for (Method method : controller.getDeclaredMethods()) {
                if (!AnnotatedElementUtils.hasAnnotation(method, RequestMapping.class)) {
                    continue;
                }
                PostMapping mapping = method.getAnnotation(PostMapping.class);
                assertThat(mapping).as(method.toString()).isNotNull();
                assertThat(mapping.value()).hasSizeLessThanOrEqualTo(1);
                String path = prefix + (mapping.value().length == 0 ? "" : mapping.value()[0]);
                assertThat(path).doesNotContain("{", "}");
                assertThat(routes.add(path)).as("Duplicate route %s", path).isTrue();
                if (controller.isAnnotationPresent(Anonymous.class) || method.isAnnotationPresent(Anonymous.class)) {
                    anonymous.add(path);
                }
                List<Parameter> bodies = Arrays.stream(method.getParameters())
                        .filter((Parameter p) -> p.isAnnotationPresent(RequestBody.class)).toList();
                assertThat(bodies).as(method.toString()).hasSize(1);
                Parameter body = bodies.getFirst();
                assertThat(body.getAnnotation(RequestBody.class).required()).isTrue();
                assertThat(body.getType().getPackageName()).isEqualTo("com.ruoyi.common.core.domain.dto");
                for (Parameter parameter : method.getParameters()) {
                    assertThat(parameter.isAnnotationPresent(PathVariable.class)
                            || parameter.isAnnotationPresent(RequestParam.class)).as(method.toString()).isFalse();
                }
                if (method.getReturnType() == PageRes.class) {
                    assertThat(body.isAnnotationPresent(Valid.class)).as(method.toString()).isTrue();
                    assertThat(BasePageDto.class.isAssignableFrom(body.getType())).as(method.toString()).isTrue();
                }
                for (Type type : method.getGenericParameterTypes()) {
                    checkType(type, method, owners);
                }
                if (method.getReturnType() == void.class) {
                    assertThat(method.getParameterTypes()).as(method.toString()).contains(HttpServletResponse.class);
                    continue;
                }
                assertThat(method.getReturnType()).as(method.toString()).isIn(R.class, PageRes.class);
                assertThat(method.getGenericReturnType()).as(method.toString()).isInstanceOf(ParameterizedType.class);
                checkType(method.getGenericReturnType(), method, owners);
            }
        }
        assertThat(routes).contains("/system/user/list", "/system/user/detail", "/system/user/remove", "/logout",
                "/test/user/list", "/test/user/add", "/test/user/edit", "/test/user/detail", "/test/user/remove");
        assertThat(anonymous).containsExactlyInAnyOrder("/", "/login", "/register", "/captchaImage",
                "/system/version", "/common/storage/upload", "/common/storage/read", "/common/storage/probe");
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
    void flatFiltersNeverBindInternalScope() throws Exception {
        ObjectMapper mapper = new ObjectMapper().disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        SysUserListDto query = mapper.readValue("""
                {"filterNickName":"测试","params":{"dataScope":"client"},"scopeIds":["100"],"password":"client"}
                """, SysUserListDto.class);
        SysUserQueryPojo filter = SysUserConverter.sysUserListDtoToSysUserQueryPojo(query);
        assertThat(filter.getFilterNickName()).isEqualTo("测试");
        assertThat(mapper.writeValueAsString(filter)).doesNotContain("client", "100");
        assertThat(BaseEntity.class.getDeclaredFields()).extracting(Field::getName)
                .doesNotContain("params", "searchValue");
    }

    @Test
    void onlineDateRangeIncludesTheWholeLastSecond() throws Exception {
        SysUserOnlineListDto filter = new ObjectMapper().readValue("""
                {"beginLoginTime":"2026-12-25 13:25:00","endLoginTime":"2026-12-25 13:25:01"}
                """, SysUserOnlineListDto.class);
        SysUserOnline session = new SysUserOnline();
        session.setLoginTime(filter.getBeginLoginTime().getTime() - 1);
        assertThat(SysUserOnlineServiceImplFacility.matchesSession(session, filter)).isFalse();
        session.setLoginTime(filter.getEndLoginTime().getTime() + 999);
        assertThat(SysUserOnlineServiceImplFacility.matchesSession(session, filter)).isTrue();
        session.setLoginTime(filter.getEndLoginTime().getTime() + 1000);
        assertThat(SysUserOnlineServiceImplFacility.matchesSession(session, filter)).isFalse();
    }

    @Test
    void missingDetailsConflictButVoidSuccessAndEmptyListsRemainValid() {
        assertThatThrownBy(() -> R.detail(null)).isInstanceOfSatisfying(ServiceException.class,
                (ServiceException ex) -> assertThat(ex.getCode()).isEqualTo(ErrorCodeEnums.VERSION_CONFLICT.getValue()));
        assertThat(R.detail("record").getData()).isEqualTo("record");
        assertThat(R.ok().getCode()).isEqualTo(R.SUCCESS);
        assertThat(R.ok(List.of()).getCode()).isEqualTo(R.SUCCESS);
    }

    @Test
    void invalidRequestsUseClientErrorCodesWithoutExposingJavaDetails() throws Exception {
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new SysUserController())
                .setControllerAdvice(new GlobalExceptionHandler()).build();
        String path = "/system/user/list";
        for (String body : List.of("", "{", "{\"pageSize\":-1}")) {
            mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(jsonPath("$.code").value(HttpStatus.BAD_REQUEST))
                    .andExpect((MvcResult result) -> assertThat(result.getResponse().getContentAsString())
                            .doesNotContain("com.ruoyi", "java.lang"));
        }
        mvc.perform(post(path).contentType(MediaType.APPLICATION_FORM_URLENCODED).content("pageNum=1"))
                .andExpect(jsonPath("$.code").value(HttpStatus.UNSUPPORTED_TYPE));
        mvc.perform(get(path)).andExpect(jsonPath("$.code").value(HttpStatus.BAD_METHOD));
    }

    @Test
    void paginationKeepsTheOriginalTotalAndExcludesInternalFields() {
        SysUser user = new SysUser();
        user.setId("1234567890123456789");
        user.setPassword("hidden");
        Page<SysUser> page = new BasePageDto(2, 1).toPage();
        page.setRecords(List.of(user));
        page.setTotal(3);
        PageRes<SysUserListVo> result = PageRes.from(page, SysUserConverter::sysUserToSysUserListVo);
        assertThat(result.getTotal()).isEqualTo(3);
        assertThat(result.getPageNum()).isEqualTo(2);
        assertThat(result.getPageSize()).isOne();
        assertThat(result.getPages()).isEqualTo(3);
        assertThat(result.getData()).hasSize(1);
        assertThat(result.getCode()).isEqualTo(R.SUCCESS);
        assertThat(result.getMessage()).isNotBlank();
        JsonNode body = new ObjectMapper().valueToTree(result);
        assertThat(body.has("rows") || body.has("msg")).isFalse();
        JsonNode row = body.path("data").get(0);
        assertThat(row.path("userId").asText()).isEqualTo(user.getId());
        assertThat(row.has("password") || row.has("params") || row.has("scopeIds")).isFalse();

        PageRes<SysUserListVo> empty = PageRes.from(new Page<SysUserListVo>(1, 20));
        assertThat(empty.getTotal()).isZero();
        assertThat(empty.getPages()).isZero();
        assertThat(empty.getData()).isEmpty();
    }

    @Test
    void fileBodiesAllowFullSizeBase64AndBoundStreamingReads() throws Exception {
        ISysUserService users = mock(ISysUserService.class);
        SysUserController controller = new SysUserController();
        ReflectionTestUtils.setField(controller, "userService", users);
        FileRequestBodyAdvice advice = new FileRequestBodyAdvice();
        MockMvc mvc = MockMvcBuilders.standaloneSetup(controller).setControllerAdvice(advice)
                .addFilters(new RepeatableFilter()).build();
        String path = "/system/user/importData";
        byte[] file = new byte[Constants.FILE_MAX_BYTES];
        file[file.length - 1] = 42;
        byte[] json = new ObjectMapper().writeValueAsBytes(new SysUserImportDto(file, true));
        assertThat(json.length).isLessThan(FileConstants.MAX_FILE_BODY_BYTES);
        mvc.perform(post(path).servletPath(path).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(R.SUCCESS));
        verify(users).importData(argThat((SysUserImportDto dto) -> dto.isUpdateSupport() && Arrays.equals(dto.getFile(), file)));

        MockHttpInputMessage input = new MockHttpInputMessage(new NullInputStream(FileConstants.MAX_FILE_BODY_BYTES + 1));
        assertThat(input.getHeaders().getContentLength()).isNegative();
        HttpInputMessage body = advice.beforeBodyRead(input, null, SysUserImportDto.class, null);
        assertThatThrownBy(() -> body.getBody().transferTo(OutputStream.nullOutputStream()))
                .isInstanceOf(ServiceException.class).hasMessageContaining("大小限制");
    }

    @Test
    void jsonBodyBindsStringIdsAndRejectsInvalidPagesAndLegacyVerbs() throws Exception {
        ISysUserService users = mock(ISysUserService.class);
        SysUserController controller = new SysUserController();
        ReflectionTestUtils.setField(controller, "userService", users);
        MockMvc mvc = MockMvcBuilders.standaloneSetup(controller).build();
        String[] ids = new String[]{"1234567890123456789", "9876543210987654321"};
        when(users.deleteUserByIds(ids)).thenReturn(ids.length);
        mvc.perform(post("/system/user/remove").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"userIds":["1234567890123456789","9876543210987654321"]}
                                """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(R.SUCCESS));
        verify(users).deleteUserByIds(ids);
        mvc.perform(post("/system/user/remove").contentType(MediaType.APPLICATION_JSON).content("{\"userIds\":[]}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/system/user/list").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pageNum\":0,\"pageSize\":-1}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/system/user/detail").param("userId", ids[0])).andExpect(status().isBadRequest());
        mvc.perform(get("/system/user/list")).andExpect(status().isMethodNotAllowed());
        mvc.perform(delete("/system/user/" + ids[0])).andExpect(status().isNotFound());
        verifyNoMoreInteractions(users);
    }
}
