package com.aasha.web.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
@Entity
@Table(name="activity_logs")
public class ActivityLog {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false) private String actor;
 @Column(nullable=false, length=80) private String action;
 @Column(name="entity_type", nullable=false, length=50) private String entityType;
 @Column(name="entity_id", nullable=false, length=128) private String entityId;
 @Column(name="created_at", nullable=false) private LocalDateTime createdAt;
 public ActivityLog() {}
 public ActivityLog(String actor, String action, String type, String id) {
  this.actor=actor; this.action=action; entityType=type; entityId=id; createdAt=LocalDateTime.now();
 }
 public Long getId(){return id;} public String getActor(){return actor;}
 public String getAction(){return action;} public String getEntityType(){return entityType;}
 public String getEntityId(){return entityId;} public LocalDateTime getCreatedAt(){return createdAt;}
}
