package com.aasha.web.controller;
import com.aasha.web.config.SecurityConfig;
import com.aasha.web.entity.AppUser;
import com.aasha.web.repository.*;
import com.aasha.web.security.HeadOfficialAuthorization;
import com.aasha.web.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import java.util.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
@WebMvcTest(value={OfficerManagementController.class,ActivityLogController.class},properties="head-official.email=head@example.test")
@Import({SecurityConfig.class,HeadOfficialAuthorization.class,OfficerManagementService.class})
class OfficerManagementTest {
 @Autowired MockMvc mvc;
 @MockBean UserRepository users;
 @MockBean JwtService jwt;
 @MockBean ActivityLogService activity;
 AppUser officer(){AppUser u=new AppUser();u.setUid("officer");u.setEmail("officer@example.test");u.setRole("official");u.setName("Officer");return u;}
 @Test void anonymousBlocked() throws Exception{mvc.perform(get("/api/official/officers")).andExpect(status().isUnauthorized());}
 @Test @WithMockUser(roles="OFFICIAL") void ordinaryOfficerBlocked() throws Exception{
  mvc.perform(get("/api/official/officers")).andExpect(status().isForbidden());
  mvc.perform(get("/api/official/activity")).andExpect(status().isForbidden());
 }
 @Test @WithMockUser(username="head@example.test",roles="USER") void emailAloneCannotManage() throws Exception{
  mvc.perform(get("/api/official/officers")).andExpect(status().isForbidden());
 }
 @Test @WithMockUser(username="head@example.test",roles="OFFICIAL") void createPendingOfficerWithoutLeakingPassword() throws Exception{
  mvc.perform(post("/api/official/officers").contentType(APPLICATION_JSON)
   .content("{\"name\":\"Officer\",\"email\":\"officer@example.test\",\"password\":\"secure-password\"}"))
   .andExpect(status().isCreated()).andExpect(jsonPath("$.approved").value(false))
   .andExpect(jsonPath("$.passwordHash").doesNotExist()).andExpect(jsonPath("$.password").doesNotExist());
  verify(users).save(argThat(u -> "official".equals(u.getRole()) && u.getPasswordHash().startsWith("$2")));
  verify(activity).record(eq("CREATE_OFFICER"),eq("OFFICER"),anyString());
 }
 @Test @WithMockUser(username="head@example.test",roles="OFFICIAL") void disableAndApproveInvalidateOldAccess() throws Exception{
  AppUser u=officer();when(users.findById("officer")).thenReturn(Optional.of(u));
  mvc.perform(patch("/api/official/officers/officer/enabled").contentType(APPLICATION_JSON).content("{\"enabled\":false}"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.enabled").value(false));
  org.junit.jupiter.api.Assertions.assertEquals(1,u.getAccessVersion());
  mvc.perform(patch("/api/official/officers/officer/approval").contentType(APPLICATION_JSON).content("{\"approved\":true}"))
   .andExpect(status().isOk());
  org.junit.jupiter.api.Assertions.assertEquals(2,u.getAccessVersion());
 }
 @Test @WithMockUser(username="head@example.test",roles="OFFICIAL") void cannotDisableHeadOrPassInvalidFlag() throws Exception{
  AppUser u=officer();u.setEmail("head@example.test");when(users.findById("officer")).thenReturn(Optional.of(u));
  mvc.perform(patch("/api/official/officers/officer/enabled").contentType(APPLICATION_JSON).content("{\"enabled\":false}"))
   .andExpect(status().isBadRequest());
  mvc.perform(patch("/api/official/officers/officer/enabled").contentType(APPLICATION_JSON).content("{}"))
   .andExpect(status().isBadRequest());verify(users,never()).save(any());
 }

 @Test @WithMockUser(username="head@example.test",roles="OFFICIAL") void browserMutationRequiresCsrf() throws Exception {
  var session=new org.springframework.mock.web.MockHttpSession();session.setAttribute("aashaUid","head");session.setAttribute("aashaAccessVersion",0);
  AppUser head=officer();head.setUid("head");head.setEmail("head@example.test");
  when(users.findById("head")).thenReturn(Optional.of(head));when(users.findById("officer")).thenReturn(Optional.of(officer()));
  mvc.perform(patch("/api/official/officers/officer/enabled").session(session).contentType(APPLICATION_JSON).content("{\"enabled\":false}"))
   .andExpect(status().isForbidden());
  mvc.perform(patch("/api/official/officers/officer/enabled").session(session)
   .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
   .contentType(APPLICATION_JSON).content("{\"enabled\":false}"))
   .andExpect(status().isOk());
 }
 @Test @WithMockUser(roles="OFFICIAL") void assignmentDirectoryContainsOnlyEligibleOfficers() throws Exception {
  AppUser active=officer();AppUser disabled=officer();disabled.setEnabled(false);
  when(users.findByRoleIgnoreCaseOrderByNameAsc("official")).thenReturn(List.of(active,disabled));
  mvc.perform(get("/api/official/officers/assignable")).andExpect(status().isOk())
   .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].email").doesNotExist());
 }
}
