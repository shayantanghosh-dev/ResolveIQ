package com.resolveiq.security;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
@Configuration
public class DemoAccounts {
 @Bean ApplicationRunner demoUsers(JdbcTemplate db, PasswordEncoder encoder){return args->{
  if(!Boolean.parseBoolean(System.getenv().getOrDefault("RESOLVEIQ_DEMO_MODE","false")))return;
  for(int i=1;i<=2;i++){
   seed(db,encoder,"employee0"+i,"Employee@2026","EMPLOYEE","employee_id","employees",i);
   seed(db,encoder,"technician0"+i,"Technician@2026","TECHNICIAN","technician_id","technicians",i);
  }
 };}
 private void seed(JdbcTemplate db,PasswordEncoder encoder,String username,String password,String role,String column,String table,int id){
  if(db.queryForObject("SELECT COUNT(*) FROM users WHERE username=? OR "+column+"=?",Integer.class,username,id)>0)return;
  if(db.queryForObject("SELECT COUNT(*) FROM "+table+" WHERE "+column+"=?"+(role.equals("TECHNICIAN")?" AND is_active=TRUE":""),Integer.class,id)==0){System.err.println("Demo profile unavailable: "+username);return;}
  db.update("INSERT INTO users(username,password_hash,role,"+column+") VALUES(?,?,?,?)",username,encoder.encode(password),role,id);
 }
}
