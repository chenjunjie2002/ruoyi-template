package com.ruoyi.web.controller.business;

import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.dto.TestUserCreateDto;
import com.ruoyi.common.core.domain.dto.TestUserDeleteDto;
import com.ruoyi.common.core.domain.dto.TestUserDetailDto;
import com.ruoyi.common.core.domain.dto.TestUserListDto;
import com.ruoyi.common.core.domain.dto.TestUserUpdateDto;
import com.ruoyi.common.core.domain.vo.TestUserDetailVo;
import com.ruoyi.common.core.domain.vo.TestUserListVo;
import com.ruoyi.system.service.ISysUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * swagger 用户测试方法
 *
 * @author ruoyi
 */
@Tag(name = "用户信息管理")
@RestController
@RequestMapping("/test/user")
public class TestController {
    @Autowired
    private ISysUserService userService;

    @Operation(summary = "获取用户列表")
    @PostMapping("/list")
    public R<List<TestUserListVo>> userList(@RequestBody TestUserListDto request) {
        return R.ok(userService.listTestUsers());
    }

    @Operation(summary = "获取用户详细")
    @PostMapping("/detail")
    public R<TestUserDetailVo> getUser(@Valid @RequestBody TestUserDetailDto request) {
        return R.ok(userService.getTestUser(request.getUserId()));
    }

    @Operation(summary = "新增用户")
    @PostMapping("/add")
    public R<Void> save(@Valid @RequestBody TestUserCreateDto testUserCreateDto) {
        userService.saveTestUser(testUserCreateDto);
        return R.ok();
    }

    @Operation(summary = "更新用户")
    @PostMapping("/edit")
    public R<Void> update(@Valid @RequestBody TestUserUpdateDto testUserUpdateDto) {
        userService.updateTestUser(testUserUpdateDto);
        return R.ok();
    }

    @Operation(summary = "删除用户信息")
    @PostMapping("/remove")
    public R<Void> delete(@Valid @RequestBody TestUserDeleteDto request) {
        userService.deleteTestUser(request.getUserId());
        return R.ok();
    }
}
