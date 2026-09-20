package com.aasha.web.service;
import com.aasha.web.entity.AppUser;
import com.aasha.web.repository.UserRepository;
import org.springframework.beans.factory.annotation.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.*;
@Service
public class OfficerManagementService {
 @Autowired private UserRepository users;
 @Autowired private PasswordEncoder encoder;
 @Autowired private ActivityLogService activity;
 @Value("${head-official.email}") private String headEmail;
 public List<Map<String,Object>> all() {
  List<Map<String,Object>> result=new ArrayList<>();
  for(AppUser user:users.findByRoleIgnoreCaseOrderByNameAsc("official")) result.add(view(user));
  return result;
 }
 public List<Map<String,String>> assignable() {
  List<Map<String,String>> result=new ArrayList<>();
  for(AppUser user:users.findByRoleIgnoreCaseOrderByNameAsc("official")) {
   if(user.isEnabled() && Boolean.TRUE.equals(user.getApproved())) result.add(Map.of("uid",user.getUid(),"name",user.getName()));
  }
  return result;
 }
 @Transactional
 public Map<String,Object> create(Map<String,String> request) {
  String name=required(request,"name",255), email=required(request,"email",255).toLowerCase(Locale.ROOT);
  String password=request.get("password");
  if(!email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) throw bad("Enter a valid email");
  if(password==null || password.length()<8 || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72)
   throw bad("Password must be at least 8 characters and at most 72 UTF-8 bytes");
  if(email.equalsIgnoreCase(headEmail.trim())) throw bad("Head Official account cannot be created here");
  if(users.existsByEmail(email)) throw new ResponseStatusException(HttpStatus.CONFLICT,"Email already registered");
  AppUser user=new AppUser(); user.setUid(UUID.randomUUID().toString()); user.setName(name); user.setEmail(email);
  user.setRole("official"); user.setApproved(false); user.setPasswordHash(encoder.encode(password));
  users.save(user); activity.record("CREATE_OFFICER","OFFICER",user.getUid()); return view(user);
 }
 @Transactional
 public Map<String,Object> approve(String id, boolean approved) {
  AppUser user=editable(id); user.setApproved(approved); user.setAccessVersion(user.getAccessVersion()+1);
  users.save(user); activity.record(approved?"APPROVE_OFFICER":"REVOKE_APPROVAL","OFFICER",id); return view(user);
 }
 @Transactional
 public Map<String,Object> enable(String id, boolean enabled) {
  AppUser user=editable(id); user.setEnabled(enabled); user.setAccessVersion(user.getAccessVersion()+1);
  users.save(user); activity.record(enabled?"ENABLE_OFFICER":"DISABLE_OFFICER","OFFICER",id); return view(user);
 }
 private AppUser editable(String id) {
  AppUser user=users.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Officer not found"));
  if(!"official".equalsIgnoreCase(user.getRole())) throw bad("Account is not an officer");
  if(user.getEmail().equalsIgnoreCase(headEmail.trim())) throw bad("Head Official access cannot be changed here");
  return user;
 }
 private String required(Map<String,String> body,String key,int max) {
  String value=body.get(key); if(value==null || value.isBlank() || value.trim().length()>max) throw bad(key+" is required and must not exceed "+max+" characters");
  return value.trim();
 }
 private ResponseStatusException bad(String message){return new ResponseStatusException(HttpStatus.BAD_REQUEST,message);}
 private Map<String,Object> view(AppUser u) {
  Map<String,Object> result=new LinkedHashMap<>(); result.put("uid",u.getUid()); result.put("name",u.getName());
  result.put("email",u.getEmail()); result.put("approved",u.getApproved()); result.put("enabled",u.isEnabled()); return result;
 }
}
