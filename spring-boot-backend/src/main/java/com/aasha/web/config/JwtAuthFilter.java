package com.aasha.web.config;
import com.aasha.web.service.JwtService;
import com.aasha.web.entity.AppUser;
import com.aasha.web.repository.UserRepository;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {
 private final JwtService jwtService;
 private final UserRepository users;
 public JwtAuthFilter(JwtService jwtService, UserRepository users){this.jwtService=jwtService;this.users=users;}
 @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain)
   throws ServletException,IOException {
  String header=request.getHeader("Authorization");
  if(header!=null && header.startsWith("Bearer ")) {
   SecurityContextHolder.clearContext();
   String token=header.substring(7);
   if(!jwtService.isValid(token)){response.sendError(401);return;}
   var claims=jwtService.parseToken(token);
   AppUser user=users.findById(claims.getSubject()).orElse(null);
   Number version=claims.get("accessVersion",Number.class);
   if(!allowed(user) || user.getAccessVersion()!=(version==null?0:version.intValue())){response.sendError(401);return;}
   authenticate(user);
  } else {
   var auth=SecurityContextHolder.getContext().getAuthentication();
   var session=request.getSession(false);
   if(auth!=null && auth.isAuthenticated() && session!=null && session.getAttribute("aashaUid") instanceof String uid){
    AppUser user=users.findById(uid).orElse(null);
    Object version=session.getAttribute("aashaAccessVersion");
    if(!allowed(user) || !(version instanceof Integer) || user.getAccessVersion()!=(Integer)version){
     session.invalidate(); SecurityContextHolder.clearContext();
     if(request.getRequestURI().startsWith(request.getContextPath()+"/api/")) response.sendError(401);
     else response.sendRedirect(request.getContextPath()+"/login");
     return;
    }
    authenticate(user);
   }
  }
  chain.doFilter(request,response);
 }
 private boolean allowed(AppUser user){return user!=null && user.isEnabled() &&
   (!"official".equalsIgnoreCase(user.getRole()) || Boolean.TRUE.equals(user.getApproved()));}
 private void authenticate(AppUser user){
  var auth=new UsernamePasswordAuthenticationToken(user.getUid(),null,List.of(new SimpleGrantedAuthority("ROLE_"+user.getRole().toUpperCase(java.util.Locale.ROOT))));
  auth.setDetails(user.getEmail()); SecurityContextHolder.getContext().setAuthentication(auth);
 }
}
