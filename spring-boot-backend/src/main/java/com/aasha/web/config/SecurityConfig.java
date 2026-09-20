package com.aasha.web.config;

import com.aasha.web.entity.AppUser;
import com.aasha.web.repository.UserRepository;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;

import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public RestTemplate restTemplate(
            @Value("${matching.connect-timeout-ms:5000}") int connectTimeoutMs,
            @Value("${matching.read-timeout-ms:120000}") int readTimeoutMs) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeoutMs);
        factory.setReadTimeout(readTimeoutMs);
        return new RestTemplate(factory);
    }

    private final JwtAuthFilter jwtAuthFilter;
    private final UserRepository userRepo;

    public SecurityConfig(JwtAuthFilter jwtAuthFilter, UserRepository userRepo) {
        this.jwtAuthFilter = jwtAuthFilter;
        this.userRepo = userRepo;
    }

    @Bean
    public UserDetailsService userDetailsService() {
        return email -> {
            var userOpt = userRepo.findByEmail(email);
            if (userOpt.isEmpty()) {
                throw new UsernameNotFoundException("User not found: " + email);
            }
            AppUser user = userOpt.get();
            return new User(
                user.getEmail(),
                user.getPasswordHash(),
                user.isEnabled() && !("official".equalsIgnoreCase(user.getRole()) && !Boolean.TRUE.equals(user.getApproved())),
                true, true, true,
                List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().toUpperCase()))
            );
        };
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf
                .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                .ignoringRequestMatchers(request -> {
                    if (!request.getRequestURI().startsWith(request.getContextPath() + "/api/")) return false;
                    String header = request.getHeader("Authorization");
                    // Browser sessions require CSRF tokens; mobile bearer requests do not use cookies.
                    return (header != null && header.startsWith("Bearer "))
                            || request.getSession(false) == null
                            || request.getSession(false).getAttribute("aashaUid") == null;
                })
            )
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/css/**", "/js/**", "/images/**", "/login", "/register", "/health", "/error").permitAll()
                .requestMatchers("/api/auth/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/stats", "/api/camps", "/api/camps/list/active", "/api/alerts/active").permitAll()
                // Citizens can read records after login; only officials can modify them.
                .requestMatchers(HttpMethod.GET, "/api/normal-records/**", "/api/critical-records/**").authenticated()
                .requestMatchers("/api/normal-records/**", "/api/critical-records/**",
                        "/api/sync/normal-records", "/api/sync/critical-records", "/api/camps/**").hasRole("OFFICIAL")
                .requestMatchers("/api/v1/images/**", "/api/v1/match/**", "/api/saved-searches/**", "/api/webhook/**").permitAll()
                .requestMatchers("/api/**").authenticated()
                .anyRequest().authenticated()
            )
            .exceptionHandling(exceptions -> exceptions
                .authenticationEntryPoint((request, response, exception) -> {
                    if (request.getRequestURI().startsWith(request.getContextPath() + "/api/")) response.sendError(401);
                    else response.sendRedirect(request.getContextPath() + "/login");
                }))
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .usernameParameter("email")
                .successHandler((request, response, authentication) -> {
                    AppUser user = userRepo.findByEmail(authentication.getName()).orElseThrow();
                    request.getSession().setAttribute("aashaUid", user.getUid());
                    request.getSession().setAttribute("aashaAccessVersion", user.getAccessVersion());
                    response.sendRedirect(request.getContextPath() + ("official".equalsIgnoreCase(user.getRole()) ? "/official/dashboard" : "/"));
                })
                .failureUrl("/login?error")
                .permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login")
                .permitAll()
            )
            .userDetailsService(userDetailsService())
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
