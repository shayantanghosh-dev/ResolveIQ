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
 private static final java.util.concurrent.atomic.AtomicInteger GUESTS = new java.util.concurrent.atomic.AtomicInteger();
 private final org.springframework.core.env.Environment environment;
 private boolean publicDemo(){return environment.acceptsProfiles(org.springframework.core.env.Profiles.of("hosted-demo")) && environment.getProperty("RESOLVEIQ_PUBLIC_DEMO",Boolean.class,false);}
 private final JdbcTemplate db; private final PasswordEncoder encoder;
 public AccountController(JdbcTemplate db,PasswordEncoder encoder,org.springframework.core.env.Environment environment){this.db=db;this.encoder=encoder;this.environment=environment;}
 private boolean signupEnabled(){return publicDemo() || (!environment.acceptsProfiles(org.springframework.core.env.Profiles.of("hosted-demo")) && environment.getProperty("RESOLVEIQ_SIGNUP_ENABLED",Boolean.class,false));}
 @GetMapping("/registration") public Map<String,Boolean> registration(){return Map.of("enabled",signupEnabled(),"demoEnabled",publicDemo());}
 private void reserveDemo(){if(GUESTS.incrementAndGet()>40){GUESTS.decrementAndGet();throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Demo capacity reached");}}
 @GetMapping("/csrf") public Map<String,String> csrf(CsrfToken token){return Map.of("token",token.getToken(),"headerName",token.getHeaderName(),"parameterName",token.getParameterName());}
 @GetMapping("/me") public Account me(){return Account.current();}
 @GetMapping("/users") public List<Map<String,Object>> users(){return db.queryForList("SELECT user_id,username,role,employee_id,technician_id,is_active FROM users ORDER BY user_id");}
 // A unique throwaway employee account, never a shared admin credential.
 @PostMapping("/demo")
 @org.springframework.transaction.annotation.Transactional
 public Map<String,String> demo(){
  if(!publicDemo()) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Demo unavailable");
  reserveDemo();
  String id=UUID.randomUUID().toString().replace("-","");
  String username="demo_"+id.substring(0,16), password=(UUID.randomUUID().toString()+UUID.randomUUID()).replace("-","");
  String email=username+"@example.test";
  try{
   db.update("INSERT INTO employees(name,email,department) VALUES(?,?,?)","Demo employee",email,"Portfolio demo");
   Integer employee=db.queryForObject("SELECT employee_id FROM employees WHERE email=?",Integer.class,email);
   db.update("INSERT INTO users(username,password_hash,role,employee_id) VALUES(?,?,'EMPLOYEE',?)",username,encoder.encode(password),employee);
   var now=java.time.LocalDateTime.now().withNano(0);
   db.update("INSERT INTO tickets(title,description,employee_id,category_id,sla_policy_id,status,created_at,updated_at,sla_deadline) VALUES(?,?,?,?,?,'OPEN',?,?,?)","Unable to connect to Wi-Fi","Synthetic example: workplace network connection is intermittent.",employee,3,3,now,now,now.plusHours(24));
   Long ticket=db.queryForObject("SELECT ticket_id FROM tickets WHERE employee_id=?",Long.class,employee);
   db.update("INSERT INTO ticket_history(ticket_id,old_status,new_status,changed_at,remarks) VALUES(?,NULL,'OPEN',?,?)",ticket,now,"Synthetic sample ticket created");
   return Map.of("username",username,"password",password);
  }catch(RuntimeException e){GUESTS.decrementAndGet();throw e;}
 }
 public record NewUser(String username,String password,String role,Integer employeeId,Integer technicianId){}
 private void bad(boolean ok){if(!ok)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid account data");}
 private void password(String p){bad(p!=null && p.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>=12 && p.getBytes(java.nio.charset.StandardCharsets.UTF_8).length<=72);}
 @PostMapping("/users") public void create(@RequestBody NewUser u){bad(u.username()!=null && u.username().matches("[A-Za-z0-9._-]{3,100}"));password(u.password());bad("EMPLOYEE".equals(u.role()) && u.employeeId()!=null && u.technicianId()==null || "TECHNICIAN".equals(u.role()) && u.technicianId()!=null && u.employeeId()==null);try{db.update("INSERT INTO users(username,password_hash,role,employee_id,technician_id) VALUES(?,?,?,?,?)",u.username(),encoder.encode(u.password()),u.role(),u.employeeId(),u.technicianId());}catch(org.springframework.dao.DataIntegrityViolationException e){throw new ResponseStatusException(HttpStatus.CONFLICT,"Account or profile unavailable");}}
 public record Signup(String username,String password,String name,String email,String department){}
 @PostMapping("/signup")
 @org.springframework.transaction.annotation.Transactional
 public Map<String,String> signup(@RequestBody Signup u){
  if(!signupEnabled()) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Registration disabled");
  if(publicDemo()){
   // Public registration is restricted to isolated synthetic employee identities.
   bad(u.username()!=null && u.username().matches("[a-z0-9_-]{3,24}") && !u.username().startsWith("demo_"));
   password(u.password());
   String username="demo_"+u.username(), email=username+"@example.test";
   reserveDemo();
   try{
    db.update("INSERT INTO employees(name,email,department) VALUES(?,?,?)","Demo employee",email,"Portfolio demo");
    Integer id=db.queryForObject("SELECT employee_id FROM employees WHERE email=?",Integer.class,email);
    db.update("INSERT INTO users(username,password_hash,role,employee_id) VALUES(?,?,'EMPLOYEE',?)",username,encoder.encode(u.password()),id);
    return Map.of("username",username);
   }catch(org.springframework.dao.DataIntegrityViolationException e){GUESTS.decrementAndGet();throw new ResponseStatusException(HttpStatus.CONFLICT,"Username unavailable");}
    catch(RuntimeException e){GUESTS.decrementAndGet();throw e;}
  }
  bad(u.username()!=null && u.username().matches("[A-Za-z0-9._-]{3,100}") && !u.username().startsWith("demo_")); password(u.password());
  bad(u.name()!=null && !u.name().isBlank() && u.name().length()<=100 && u.department()!=null && !u.department().isBlank() && u.department().length()<=100 && u.email()!=null && u.email().length()<=150 && u.email().matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"));
  try { db.update("INSERT INTO employees(name,email,department) VALUES(?,?,?)",u.name().trim(),u.email().trim(),u.department().trim());
   Integer id=db.queryForObject("SELECT employee_id FROM employees WHERE email=?",Integer.class,u.email().trim());
   db.update("INSERT INTO users(username,password_hash,role,employee_id) VALUES(?,?,'EMPLOYEE',?)",u.username(),encoder.encode(u.password()),id);
  } catch(org.springframework.dao.DataIntegrityViolationException e){throw new ResponseStatusException(HttpStatus.CONFLICT,"Username or email unavailable");}
  return Map.of("username",u.username());
 }
 public record Activation(boolean active){}
 @PatchMapping("/users/{id}") public void active(@PathVariable Long id,@RequestBody Activation a){bad(db.update("UPDATE users SET is_active=? WHERE user_id=? AND role<>'ADMIN'",a.active(),id)==1);}
 public record PasswordChange(String oldPassword,String newPassword){}
 @PostMapping("/me/password") public void change(@RequestBody PasswordChange p,jakarta.servlet.http.HttpServletRequest request){password(p.newPassword());var a=Account.current();String hash=db.queryForObject("SELECT password_hash FROM users WHERE user_id=?",String.class,a.id());bad(p.oldPassword()!=null && p.oldPassword().getBytes(java.nio.charset.StandardCharsets.UTF_8).length<=72 && encoder.matches(p.oldPassword(),hash));db.update("UPDATE users SET password_hash=? WHERE user_id=?",encoder.encode(p.newPassword()),a.id());request.getSession().invalidate();org.springframework.security.core.context.SecurityContextHolder.clearContext();}
}
