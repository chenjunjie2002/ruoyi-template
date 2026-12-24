package com.ruoyi.web.controller.business;

import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.dto.TestUserCreateDto;
import com.ruoyi.common.core.domain.dto.TestUserUpdateDto;
import com.ruoyi.common.core.domain.vo.TestUserDetailVo;
import com.ruoyi.common.core.domain.vo.TestUserListVo;
import com.ruoyi.system.service.ISysUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * swagger 用户测试方法
 *
 * @author ruoyi
 */
@Tag(name = "用户信息管理")
@RestController
@RequestMapping("/test/user")
public class TestController extends BaseController {
    @Autowired
    private ISysUserService userService;

    @Operation(summary = "获取用户列表")
    @GetMapping("/list")
    public R<List<TestUserListVo>> userList() {
        return R.ok(userService.listTestUsers());
    }

    @Operation(summary = "获取用户详细")
    @GetMapping("/{userId}")
    public R<TestUserDetailVo> getUser(@PathVariable Integer userId) {
        return R.ok(userService.getTestUser(userId));
    }

    @Operation(summary = "新增用户")
    @PostMapping("/save")
    public R<Void> save(@Valid TestUserCreateDto testUserCreateDto) {
        userService.saveTestUser(testUserCreateDto);
        return R.ok();
    }

    @Operation(summary = "更新用户")
    @PutMapping("/update")
    public R<Void> update(@Valid @RequestBody TestUserUpdateDto testUserUpdateDto) {
        userService.updateTestUser(testUserUpdateDto);
        return R.ok();
    }

    @Operation(summary = "删除用户信息")
    @DeleteMapping("/{userId}")
    public R<Void> delete(@PathVariable Integer userId) {
        userService.deleteTestUser(userId);
        return R.ok();
    }
}
