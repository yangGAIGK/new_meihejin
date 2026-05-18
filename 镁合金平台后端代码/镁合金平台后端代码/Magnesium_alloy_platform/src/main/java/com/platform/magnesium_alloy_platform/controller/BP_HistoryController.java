package com.platform.magnesium_alloy_platform.controller;

import com.platform.magnesium_alloy_platform.service.BP_HistoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@RestController
@RequestMapping("/BPHistory")
public class BP_HistoryController {

    private static final Logger logger = LoggerFactory.getLogger(BP_HistoryController.class);

    @Autowired
    private BP_HistoryService historyBpService;

    @DeleteMapping("/delete")
    public ResponseEntity<Map<String, Object>> deleteHistory(@RequestBody Map<String, List<Integer>> req) {
        Map<String, Object> res = new HashMap<>();
        try {
            logger.info("Received delete req: {}", req);

            // 检查 req 中是否包含 "ids" 键
            if (req == null || !req.containsKey("ids")) {
                logger.warn("Request does not contain 'ids' key.");
                res.put("code", 0);
                res.put("msg", "Request does not contain 'ids' key.");
                res.put("data", null);
                return new ResponseEntity<>(res, HttpStatus.BAD_REQUEST);
            }
            List<Integer> ids = req.get("ids");
            // 检查 ids 是否为 null
            if (ids == null) {
                logger.warn("The 'ids' value is null.");
                res.put("code", 0);
                res.put("msg", "The 'ids' value is null.");
                res.put("data", null);
                return new ResponseEntity<>(res, HttpStatus.BAD_REQUEST);
            }

            // 检查 ids 是否都为正整数
            List<Integer> invalidIds = ids.stream()
                    .filter(id -> id == null || id <= 0)
                    .collect(Collectors.toList());

            if (!invalidIds.isEmpty()) {
                logger.warn("Invalid ids: {}", invalidIds);
                res.put("code", 0);
                res.put("msg", "Invalid ids: " + invalidIds);
                res.put("data", null);
                return new ResponseEntity<>(res, HttpStatus.BAD_REQUEST);
            }

            boolean success = historyBpService.deleteByIds(ids);
            if (success) {
                logger.info("Records deleted successfully.");
                res.put("code", 1);
                res.put("msg", "Records deleted successfully");
                res.put("data", null);
                return new ResponseEntity<>(res, HttpStatus.OK);
            } else {
                logger.error("Failed to delete records.");
                res.put("code", 0);
                res.put("msg", "Failed to delete records");
                res.put("data", null);
                return new ResponseEntity<>(res, HttpStatus.INTERNAL_SERVER_ERROR);
            }
        } catch (Exception e) {
            logger.error("An error occurred while deleting records: ", e);
            res.put("code", 0);
            res.put("msg", "An error occurred while deleting records: " + e.getMessage());
            res.put("data", null);
            return new ResponseEntity<>(res, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @GetMapping("/filter")
    public ResponseEntity<Map<String, Object>> filterBPHistory(
            @RequestParam(required = false) Double minAveLength,
            @RequestParam(required = false) Double maxAveLength,
            @RequestParam(required = false) Double minLisanValue,
            @RequestParam(required = false) Double maxLisanValue,
            @RequestHeader("Authorization") String authorizationHeader
    ) {
        // 从 Authorization 头中提取 JWT token（假设格式为 "Bearer <token>"）
        String token = authorizationHeader.replace("Bearer ", "");

        // 获取当前用户的 UID，从 JWT token 中提取
        String uid = null;
        try {
            uid = org.apache.tomcat.util.codec.binary.Base64.encodeBase64String(authorizationHeader.getBytes());
        }catch (Exception e){
            logger.error("Failed to decode token", e);
        }

        // 检查 uid 是否为 null 或空
        if (uid == null || uid.isEmpty()) {
            Map<String, Object> result1 = new HashMap<>();
            result1.put("code", 0);
            result1.put("msg", "Invalid or expired JWT token.");
            result1.put("data", null);
            return new ResponseEntity<>(result1, HttpStatus.UNAUTHORIZED);
        }
        Map<String, Object> res = new HashMap<>();
        try {
            List<Map<String, Object>> data = historyBpService.filterBPHistory(uid, minAveLength, maxAveLength, minLisanValue, maxLisanValue);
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
    }
}
