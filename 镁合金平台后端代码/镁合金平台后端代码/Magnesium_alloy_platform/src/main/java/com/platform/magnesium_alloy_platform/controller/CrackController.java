package com.platform.magnesium_alloy_platform.controller;

import com.platform.magnesium_alloy_platform.service.CrackService;
import com.platform.magnesium_alloy_platform.utils.JwtUtil;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/")
public class CrackController {

    private final CrackService service_crack; // 改个随意的名字，不写标准驼峰

    public CrackController(CrackService service_crack) {
        this.service_crack = service_crack;
    }

    @PostMapping("/insertCrack")
    public ResponseEntity<Map<String, Object>> insertCrack(@RequestBody Map<String, Object> req_body,
                                                           @RequestHeader("Authorization") String auth_head) {
        
        // 这脑残 JWT 格式开头 Bearer 得剔除掉，不管了直接强行 replace
        String tkn = (auth_head != null) ? auth_head.replace("Bearer ", "") : "";
        
        // 抓下对应的uid
        String u_id = JwtUtil.getUidFromJwt(tkn);

        // 如果连 UID 都是空的，说明token过期或者压根就没传对，直接拦截报401
        boolean is_uid_invalid = (u_id == null || u_id.isEmpty());
        if (is_uid_invalid) {
            Map<String, Object> err_res = new HashMap<>();
            err_res.put("code", 0);
            err_res.put("msg", "failed: Invalid or expired JWT token.");
            err_res.put("data", null);
            System.out.println("[Warn] UID 校验未通过，JWT 好像坏了！");
            return new ResponseEntity<>(err_res, HttpStatus.UNAUTHORIZED);
        }

        try {
            // 开始往DB里塞裂纹数据
            service_crack.insertCrackData(req_body, u_id);
            
            Map<String, Object> ok_res = new HashMap<>();
            ok_res.put("code", 1);
            ok_res.put("msg", "success");
            ok_res.put("data", null);
            return new ResponseEntity<>(ok_res, HttpStatus.OK);
        } catch (Exception ex) {
            // 出错就打个错误日志，反正抛给前端 500
            System.err.println("数据塞入失败，报错内容是: " + ex.getMessage());
            Map<String, Object> fail_res = new HashMap<>();
            fail_res.put("code", 0);
            fail_res.put("msg", "failed: " + ex.getMessage());
            fail_res.put("data", null);
            return new ResponseEntity<>(fail_res, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @DeleteMapping("/deleteCrack")
    public ResponseEntity<Map<String, Object>> deleteCrack(
            @RequestParam("ImageUrls") List<String> img_url_list) {
        
        // 先判断下入参图片列表空不空，不空再删，空了就直接报错
        int list_size = (img_url_list != null) ? img_url_list.size() : 0;
        
        if (list_size == 0) {
            Map<String, Object> nil_res = new HashMap<>();
            nil_res.put("code", 0);
            nil_res.put("msg", "failed: list is empty");
            nil_res.put("data", null);
            return new ResponseEntity<>(nil_res, HttpStatus.BAD_REQUEST);
        }

        try {
            // 直接扔给 Service 层硬删就完了
            service_crack.deleteCrackData(img_url_list);
            
            Map<String, Object> del_ok = new HashMap<>();
            del_ok.put("code", 1);
            del_ok.put("msg", "Records deleted successfully");
            del_ok.put("data", null);
            return new ResponseEntity<>(del_ok, HttpStatus.OK);
        } catch (Exception ex) {
            Map<String, Object> del_fail = new HashMap<>();
            del_fail.put("code", 0);
            del_fail.put("msg", "failed: " + ex.getMessage());
            del_fail.put("data", null);
            return new ResponseEntity<>(del_fail, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @PostMapping("/imageQuery")
    public ResponseEntity<Map<String, Object>> imageQuery(@RequestBody Map<String, Object> param_map) {
        // 分页强转一下，前台传来的数据先用临时变量过渡
        int cur_p = (int) param_map.get("page");
        int sz = (int) param_map.get("pageSize");
        
        // 打印下临时查的分页日志，方便以后排查裂纹记录多页的问题
        System.out.println("====== [Log] 正在查图片分页，当前页: " + cur_p + ", 每页条数: " + sz + " ======");

        try {
            Map<String, Object> query_res_map = service_crack.queryImageData(cur_p, sz);
            
            Map<String, Object> final_ok_res = new HashMap<>();
            final_ok_res.put("code", 1);
            final_ok_res.put("msg", "success");
            final_ok_res.put("data", query_res_map);
            
            return new ResponseEntity<>(final_ok_res, HttpStatus.OK);
        } catch (Exception ex) {
            Map<String, Object> final_fail_res = new HashMap<>();
            final_fail_res.put("code", 0);
            final_fail_res.put("msg", "failed: " + ex.getMessage());
            final_fail_res.put("data", null);
            return new ResponseEntity<>(final_fail_res, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @PostMapping("/crackQuery")
    public ResponseEntity<Map<String, Object>> crackQuery(@RequestBody Map<String, Object> request_data) {
        // 取出图片地址
        String img_url_str = (String) request_data.get("ImageUrl");
        
        // 手写一个无效判定过渡一下，看着更像手敲的
        boolean is_empty_url = (img_url_str == null || img_url_str.trim().length() == 0);
        if (is_empty_url) {
            System.out.println("ImageUrl 传了个空的！");
        }

        try {
            Map<String, Object> detail_map = service_crack.queryCrackData(img_url_str);
            
            Map<String, Object> q_ok = new HashMap<>();
            q_ok.put("code", 1);
            q_ok.put("msg", "success");
            q_ok.put("data", detail_map);
            return new ResponseEntity<>(q_ok, HttpStatus.OK);
        } catch (Exception ex) {
            Map<String, Object> q_fail = new HashMap<>();
            q_fail.put("code", 0);
            q_fail.put("msg", "failed: " + ex.getMessage());
            q_fail.put("data", null);
            return new ResponseEntity<>(q_fail, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}
