package com.aasha.web.security;
import com.aasha.web.config.JwtAuthFilter;
import com.aasha.web.entity.AppUser;
import com.aasha.web.repository.UserRepository;
import com.aasha.web.service.JwtService;
import org.junit.jupiter.api.*;
import org.springframework.mock.web.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import java.util.*;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;
class AccountAccessTest {
 UserRepository users=mock(UserRepository.class);
 JwtService jwt=new JwtService("test-secret-with-at-least-thirty-two-characters",3600000);
 JwtAuthFilter filter=new JwtAuthFilter(jwt,users);
 AppUser user;
 @BeforeEach void setup(){user=new AppUser();user.setUid("u");user.setEmail("u@example.test");user.setRole("official");when(users.findById("u")).thenReturn(Optional.of(user));}
 @AfterEach void clear(){SecurityContextHolder.clearContext();}
 int send(String token) throws Exception{
  var request=new MockHttpServletRequest("GET","/api/sos");request.addHeader("Authorization","Bearer "+token);
  var response=new MockHttpServletResponse();filter.doFilter(request,response,new MockFilterChain());return response.getStatus();
 }
 @Test void validTokenWorksButDisabledAccountDoesNot() throws Exception{
  String token=jwt.generateToken("u",user.getEmail(),"official",0);assertEquals(200,send(token));
  user.setEnabled(false);assertEquals(401,send(token));
 }
 @Test void oldTokenStaysInvalidAfterReenable() throws Exception{
  String old=jwt.generateToken("u",user.getEmail(),"official",0);user.setAccessVersion(2);
  assertEquals(401,send(old));assertEquals(200,send(jwt.generateToken("u",user.getEmail(),"official",2)));
 }
 @Test void unapprovedAndDeletedAccountsAreBlocked() throws Exception{
  String token=jwt.generateToken("u",user.getEmail(),"official",0);user.setApproved(false);assertEquals(401,send(token));
  when(users.findById("u")).thenReturn(Optional.empty());assertEquals(401,send(token));
 }
 @Test void oldBrowserSessionIsInvalidated() throws Exception{
  SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("u@example.test",null,List.of(new SimpleGrantedAuthority("ROLE_OFFICIAL"))));
  var session=new MockHttpSession();session.setAttribute("aashaUid","u");session.setAttribute("aashaAccessVersion",0);
  user.setAccessVersion(1);var request=new MockHttpServletRequest("GET","/api/sos");request.setSession(session);
  var response=new MockHttpServletResponse();filter.doFilter(request,response,new MockFilterChain());
  assertEquals(401,response.getStatus());assertTrue(session.isInvalid());
 }
}
