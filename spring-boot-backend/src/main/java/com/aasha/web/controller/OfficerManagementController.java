package com.aasha.web.controller;
import com.aasha.web.service.OfficerManagementService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;
@RestController
@RequestMapping("/api/official/officers")
@PreAuthorize("@headOfficialAuthorization.isHeadOfficial(authentication)")
public class OfficerManagementController {
 @Autowired private OfficerManagementService service;
 @GetMapping public List<Map<String,Object>> all(){return service.all();}
 @GetMapping("/assignable")
 @PreAuthorize("hasRole('OFFICIAL')")
 public List<Map<String,String>> assignable(){return service.assignable();}
 @PostMapping public ResponseEntity<Map<String,Object>> create(@RequestBody Map<String,String> body){return ResponseEntity.status(201).body(service.create(body));}
 @PatchMapping("/{id}/approval") public Map<String,Object> approve(@PathVariable String id,@RequestBody Map<String,Object> body){return service.approve(id,flag(body,"approved"));}
 @PatchMapping("/{id}/enabled") public Map<String,Object> enable(@PathVariable String id,@RequestBody Map<String,Object> body){return service.enable(id,flag(body,"enabled"));}
 private boolean flag(Map<String,Object> body,String key){if(!(body.get(key) instanceof Boolean value))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,key+" must be true or false");return value;}
 @ExceptionHandler(ResponseStatusException.class) public ResponseEntity<Map<String,String>> error(ResponseStatusException e){return ResponseEntity.status(e.getStatusCode()).body(Map.of("error",e.getReason()));}
}
