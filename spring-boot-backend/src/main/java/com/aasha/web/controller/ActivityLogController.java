package com.aasha.web.controller;
import com.aasha.web.service.ActivityLogService;
import com.aasha.web.entity.ActivityLog;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.data.domain.Page;
@RestController
@RequestMapping("/api/official/activity")
@PreAuthorize("@headOfficialAuthorization.isHeadOfficial(authentication)")
public class ActivityLogController {
 @Autowired private ActivityLogService service;
 @GetMapping public Page<ActivityLog> list(@RequestParam(defaultValue="0") int page,
   @RequestParam(defaultValue="25") int size) { return service.list(page,size); }
}
