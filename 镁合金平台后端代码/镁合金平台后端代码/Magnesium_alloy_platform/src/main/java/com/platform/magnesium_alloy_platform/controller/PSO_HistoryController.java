package com.platform.magnesium_alloy_platform.controller;

import com.platform.magnesium_alloy_platform.service.PSO_HistoryService;
import com.platform.magnesium_alloy_platform.utils.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/PSOHistory")
public class PSO_HistoryController {

    @Autowired
    private PSO_HistoryService historyPSOService;

    @DeleteMapping("/delete")
    public ResponseEntity<Map<String, Object>> deleteHistory(@RequestBody Map<String, List<Integer>> req) {
        Map<String, Object> res = new HashMap<>();
        try {
            // 检查 req 中是否包含 "ids" 键
            if (req == null ||!req.containsKey("ids")) {
                res.put("code", 0);
                res.put("msg", "Request does not contain 'ids' key.");
                res.put("data", null);
                return new ResponseEntity<>(res, HttpStatus.BAD_REQUEST);
            }
            List<Integer> ids = req.get("ids");
            // 检查 ids 是否为 null
            if (ids == null) {
                res.put("code", 0);
                res.put("msg", "The 'ids' value is null.");
                res.put("data", null);
                return new ResponseEntity<>(res, HttpStatus.BAD_REQUEST);
            }
            boolean success = historyPSOService.deleteByIds(ids);
            if (success) {
                res.put("code", 1);
                res.put("msg", "Records deleted successfully");
                res.put("data", null);
                return new ResponseEntity<>(res, HttpStatus.OK);
            } else {
                res.put("code", 0);
                res.put("msg", "Failed to delete records");
                res.put("data", null);
                return new ResponseEntity<>(res, HttpStatus.INTERNAL_SERVER_ERROR);
            }
        } catch (Exception e) {
            res.put("code", 0);
            res.put("msg", "An error occurred while deleting records: " + e.getMessage());
            res.put("data", null);
            return new ResponseEntity<>(res, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
    @GetMapping("/filter")
    public ResponseEntity<Map<String, Object>> filterPSOHistory(
            @RequestParam(required = false) Double minAveLength,
            @RequestParam(required = false) Double maxAveLength,
            @RequestParam(required = false) Double minLisanValue,
            @RequestParam(required = false) Double maxLisanValue,
            @RequestHeader("Authorization") String authorizationHeader
    ) {

        // 从 Authorization 头中提取 JWT token（假设格式为 "Bearer <token>"）
        String token = authorizationHeader.replace("Bearer ", "");

        // 获取当前用户的 UID，从 JWT token 中提取
        String uid = JwtUtil.getUidFromJwt(token);

        // 检查 uid 是否为 null 或空
        if (uid == null || uid.isEmpty()) {
            Map<String, Object> result1 = new HashMap<>();
            result1.put("code", 0);
            result1.put("msg", "failed");
            result1.put("data", null);
            return new ResponseEntity<>(result1, HttpStatus.valueOf("Invalid or expired JWT token."));
        }
        Map<String, Object> res = new HashMap<>();
        try {
            try {
                List<Map<String, Object>> data = historyPSOService.filterPSOHistory(uid,minAveLength, maxAveLength, minLisanValue, maxLisanValue);
                res.put("code", 1);
                res.put("msg", "success");
                Map<String, Object> dataResult = new HashMap<>();
                dataResult.put("total", data.size());
                dataResult.put("rows", data);
                res.put("data", dataResult);
                return new ResponseEntity<>(res, HttpStatus.OK);
            } catch (Exception e) {
                res.put("code", 0);
                res.put("msg", "failed");
                res.put("data", null);
                return new ResponseEntity<>(res, HttpStatus.INTERNAL_SERVER_ERROR);
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

}
