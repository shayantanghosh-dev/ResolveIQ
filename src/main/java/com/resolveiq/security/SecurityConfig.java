package com.resolveiq.security;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.web.util.matcher.RequestMatcher;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
@Configuration
public class SecurityConfig {
 @Bean PasswordEncoder passwordEncoder(){return new BCryptPasswordEncoder();}
 @Bean UserDetailsService userDetailsService(JdbcTemplate db){return username -> db.query("SELECT u.*, (u.is_active AND (u.role<>'TECHNICIAN' OR COALESCE(t.is_active,FALSE))) AS login_active FROM users u LEFT JOIN technicians t ON t.technician_id=u.technician_id WHERE u.username=?",(r,n)->new Principal(new Account(r.getLong("user_id"),r.getString("username"),r.getString("role"),r.getObject("employee_id",Integer.class),r.getObject("technician_id",Integer.class)),r.getString("password_hash"),r.getBoolean("login_active")),username).stream().findFirst().orElseThrow(()->new UsernameNotFoundException("Invalid credentials"));}
 @Bean ApplicationRunner bootstrap(JdbcTemplate db,PasswordEncoder encoder){return args->{String password=System.getenv("ADMIN_PASSWORD"); if(password!=null && db.queryForObject("SELECT COUNT(*) FROM users WHERE role='ADMIN'",Integer.class)==0){if(password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length<12 || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72)throw new IllegalArgumentException("Admin password must be 12-72 UTF-8 bytes");db.update("INSERT INTO users(username,password_hash,role) VALUES (?,?, 'ADMIN')","admin",encoder.encode(password));}};}
 @Bean SecurityFilterChain security(HttpSecurity http,JdbcTemplate db, @org.springframework.beans.factory.annotation.Value("${resolveiq.guard.login-per-minute:20}") int loginLimit) throws Exception {
  RequestMatcher api=r->r.getRequestURI().startsWith(r.getContextPath()+"/api/");
  http.authorizeHttpRequests(a->a.requestMatchers("/healthz","/login.html","/signup.html","/login","/api/signup","/api/demo","/api/registration","/css/**","/js/login.js","/api/csrf","/favicon.ico").permitAll().requestMatchers("/api/dashboard/**","/api/users/**","/api/technicians/**").hasRole("ADMIN").anyRequest().authenticated())
   .formLogin(f->f.loginPage("/login.html").loginProcessingUrl("/login").successHandler((r,s,a)->{s.setStatus(302);s.setHeader("Location","/");}).failureHandler((r,s,e)->{s.setStatus(302);s.setHeader("Location","/login.html?error");}))
   .logout(l->l.logoutUrl("/logout").invalidateHttpSession(true).clearAuthentication(true).deleteCookies("JSESSIONID").logoutSuccessHandler((r,s,a)->{s.setStatus(302);s.setHeader("Location","/login.html?logout");}))
   .headers(h->h.contentSecurityPolicy(c->c.policyDirectives("default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data:; object-src 'none'; base-uri 'self'; frame-ancestors 'none'; form-action 'self'")))
   .exceptionHandling(e->e.authenticationEntryPoint((r,s,x)->{
     if(api.matches(r)) s.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
     else s.sendRedirect(r.getContextPath()+"/login.html");
   }));
  http.addFilterBefore(new OncePerRequestFilter(){protected void doFilterInternal(HttpServletRequest r,HttpServletResponse s,FilterChain c)throws ServletException,IOException{Account a=Account.current();if(a!=null && db.queryForObject("SELECT COUNT(*) FROM users WHERE user_id=? AND is_active=TRUE AND (role<>'TECHNICIAN' OR EXISTS (SELECT 1 FROM technicians t WHERE t.technician_id=users.technician_id AND t.is_active=TRUE))",Integer.class,a.id())==0){if(r.getSession(false)!=null)r.getSession(false).invalidate();org.springframework.security.core.context.SecurityContextHolder.clearContext();s.setStatus(HttpServletResponse.SC_UNAUTHORIZED);return;}c.doFilter(r,s);}},UsernamePasswordAuthenticationFilter.class);
  http.addFilterBefore(new RequestGuardFilter(loginLimit), org.springframework.security.web.csrf.CsrfFilter.class);
  return http.build();
 }
}
