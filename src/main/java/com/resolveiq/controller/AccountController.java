package com.resolveiq.controller;
import com.resolveiq.security.Account;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.*;
@RestController
@RequestMapping("/api")
public class AccountController {
 private final JdbcTemplate db; private final PasswordEncoder encoder;
 public AccountController(JdbcTemplate db,PasswordEncoder encoder){this.db=db;this.encoder=encoder;}
 @GetMapping("/registration") public Map<String,Boolean> registration(){return Map.of("enabled",Boolean.parseBoolean(System.getenv().getOrDefault("RESOLVEIQ_SIGNUP_ENABLED","false")));}
 @GetMapping("/csrf") public Map<String,String> csrf(CsrfToken token){return Map.of("token",token.getToken(),"headerName",token.getHeaderName(),"parameterName",token.getParameterName());}
 @GetMapping("/me") public Account me(){return Account.current();}
 @GetMapping("/users") public List<Map<String,Object>> users(){return db.queryForList("SELECT user_id,username,role,employee_id,technician_id,is_active FROM users ORDER BY user_id");}
 public record NewUser(String username,String password,String role,Integer employeeId,Integer technicianId){}
 private void bad(boolean ok){if(!ok)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid account data");}
 private void password(String p){bad(p!=null && p.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>=12 && p.getBytes(java.nio.charset.StandardCharsets.UTF_8).length<=72);}
 @PostMapping("/users") public void create(@RequestBody NewUser u){bad(u.username()!=null && u.username().matches("[A-Za-z0-9._-]{3,100}"));password(u.password());bad("EMPLOYEE".equals(u.role()) && u.employeeId()!=null && u.technicianId()==null || "TECHNICIAN".equals(u.role()) && u.technicianId()!=null && u.employeeId()==null);try{db.update("INSERT INTO users(username,password_hash,role,employee_id,technician_id) VALUES(?,?,?,?,?)",u.username(),encoder.encode(u.password()),u.role(),u.employeeId(),u.technicianId());}catch(org.springframework.dao.DataIntegrityViolationException e){throw new ResponseStatusException(HttpStatus.CONFLICT,"Account or profile unavailable");}}
 public record Signup(String username,String password,String name,String email,String department){}
 @PostMapping("/signup")
 @org.springframework.transaction.annotation.Transactional
 public void signup(@RequestBody Signup u){
  if(!Boolean.parseBoolean(System.getenv().getOrDefault("RESOLVEIQ_SIGNUP_ENABLED","false"))) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Registration disabled");
  bad(u.username()!=null && u.username().matches("[A-Za-z0-9._-]{3,100}")); password(u.password());
  bad(u.name()!=null && !u.name().isBlank() && u.name().length()<=100 && u.department()!=null && !u.department().isBlank() && u.department().length()<=100 && u.email()!=null && u.email().length()<=150 && u.email().matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"));
  try { db.update("INSERT INTO employees(name,email,department) VALUES(?,?,?)",u.name().trim(),u.email().trim(),u.department().trim());
   Integer id=db.queryForObject("SELECT employee_id FROM employees WHERE email=?",Integer.class,u.email().trim());
   db.update("INSERT INTO users(username,password_hash,role,employee_id) VALUES(?,?,'EMPLOYEE',?)",u.username(),encoder.encode(u.password()),id);
  } catch(org.springframework.dao.DataIntegrityViolationException e){throw new ResponseStatusException(HttpStatus.CONFLICT,"Username or email unavailable");}
 }
 public record Activation(boolean active){}
 @PatchMapping("/users/{id}") public void active(@PathVariable Long id,@RequestBody Activation a){bad(db.update("UPDATE users SET is_active=? WHERE user_id=? AND role<>'ADMIN'",a.active(),id)==1);}
 public record PasswordChange(String oldPassword,String newPassword){}
 @PostMapping("/me/password") public void change(@RequestBody PasswordChange p,jakarta.servlet.http.HttpServletRequest request){password(p.newPassword());var a=Account.current();String hash=db.queryForObject("SELECT password_hash FROM users WHERE user_id=?",String.class,a.id());bad(p.oldPassword()!=null && p.oldPassword().getBytes(java.nio.charset.StandardCharsets.UTF_8).length<=72 && encoder.matches(p.oldPassword(),hash));db.update("UPDATE users SET password_hash=? WHERE user_id=?",encoder.encode(p.newPassword()),a.id());request.getSession().invalidate();org.springframework.security.core.context.SecurityContextHolder.clearContext();}
}
