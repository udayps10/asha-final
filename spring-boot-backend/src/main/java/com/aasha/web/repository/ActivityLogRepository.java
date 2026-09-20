package com.aasha.web.repository;
import com.aasha.web.entity.ActivityLog;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ActivityLogRepository extends JpaRepository<ActivityLog, Long> {}
