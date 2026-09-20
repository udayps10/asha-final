package com.aasha.web.service;
import com.aasha.web.entity.ActivityLog;
import com.aasha.web.repository.ActivityLogRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.*;
@Service
public class ActivityLogService {
 @Autowired private ActivityLogRepository repository;
 @Transactional
 public void record(String action, String type, String id) {
  var auth=SecurityContextHolder.getContext().getAuthentication();
  String actor=auth == null ? "SYSTEM" : auth.getName();
  repository.save(new ActivityLog(actor, action, type, id));
 }
 public Page<ActivityLog> list(int page, int size) {
  if(page<0 || size<1 || size>100) throw new org.springframework.web.server.ResponseStatusException(
    org.springframework.http.HttpStatus.BAD_REQUEST, "page must be nonnegative and size must be 1 to 100");
  return repository.findAll(PageRequest.of(page,size,Sort.by(Sort.Direction.DESC,"createdAt","id")));
 }
}
