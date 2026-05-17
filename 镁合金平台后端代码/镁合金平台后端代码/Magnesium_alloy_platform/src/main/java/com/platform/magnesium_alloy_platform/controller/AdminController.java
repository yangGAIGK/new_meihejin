package com.platform.magnesium_alloy_platform.controller;

import com.platform.magnesium_alloy_platform.pojo.Result;
import com.platform.magnesium_alloy_platform.pojo.User;
import com.platform.magnesium_alloy_platform.service.UserService;
import com.platform.magnesium_alloy_platform.utils.JwtUtil;
import com.platform.magnesium_alloy_platform.utils.Md5Util;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/admin")
public class AdminController {

    @Autowired
    private UserService userService;

    @GetMapping("/users")
    public Result getAllUsers(@RequestHeader(value = "Authorization", required = false) String token) {
        if (!isAdmin(token)) return Result.error("权限不足");
        List<User> users = userService.getAllUsers();
        return Result.success(users);
    }

    @DeleteMapping("/user/{uid}")
    public Result deleteUser(@PathVariable String uid, @RequestHeader(value = "Authorization", required = false) String token) {
        if (!isAdmin(token)) return Result.error("权限不足");
        // 防止删除自己
        if (token == null) return Result.error("未登录或 Token 无效");
        String currentUid = JwtUtil.getUidFromJwt(token.replace("Bearer ", ""));
        if (uid.equals(currentUid)) return Result.error("不能删除当前登录的管理员账号");
        
        if (userService.deleteUser(uid)) {
            return Result.success("用户已成功移除");
        }
        return Result.error("用户移除失败");
    }

    private boolean isAdmin(String token) {
        if (token == null || token.isEmpty()) return false;
        try {
            String jwt = token.startsWith("Bearer ") ? token.replace("Bearer ", "") : token;
            String uid = JwtUtil.getUidFromJwt(jwt);
            if (uid == null) return false;
            User user = userService.getUserByUid(uid);
            return user != null && user.getRole() == 1;
        } catch (Exception e) {
            return false;
        }
    }
   @PostMapping("/login")
    public Result adminLogin(@RequestBody com.platform.magnesium_alloy_platform.pojo.User loginUser) {

        if (loginUser == null || loginUser.getUsername() == null || loginUser.getPassword() == null) {
            return Result.error("请输入管理员账号和密码");
     }

        // 查库
     com.platform.magnesium_alloy_platform.pojo.User user =
             userService.getUserByUsername(loginUser.getUsername());

        if (user != null) {
        
           // 密码校验
           if (user.getPassword().equals(Md5Util.getMD5String(loginUser.getPassword()))) {

              // 判断管理员
              if (user.getRole() == 1) {

                  // ===== 生成真正JWT =====
                  String token = JwtUtil.generateJwt(user.getUid());

                 // ===== 返回数据 =====
                 java.util.Map<String, Object> innerData = new java.util.HashMap<>();

                 innerData.put("token", token);
                 innerData.put("uid", user.getUid());
                 innerData.put("role", 1);

                  return Result.success(innerData);

             } else {
                    return Result.error("您不具备管理员权限");
             }
         }
     }

     return Result.error("管理员账号或密码错误");
    }
}
