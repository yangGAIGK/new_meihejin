package com.platform.magnesium_alloy_platform.controller;

import com.platform.magnesium_alloy_platform.service.PSORecordService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/PSOrecords")
public class PSORecordController {

    @Autowired
    private PSORecordService PSORecordsService;
    @DeleteMapping("/delete")
    public ResponseEntity<Map<String, Object>> batchDeletePSORecords(@RequestBody Map<String, List<Integer>> req) {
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
            boolean success = PSORecordsService.deleteRecordsByIds(ids);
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
}