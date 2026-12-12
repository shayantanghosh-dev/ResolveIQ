package com.resolveiq.security;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import java.util.List;
public class Principal extends User {
 private final Account account;
 public Principal(Account account,String hash,boolean active){super(account.username(),hash,active,true,true,true,List.of(new SimpleGrantedAuthority("ROLE_"+account.role())));this.account=account;}
 public Account account(){return account;}
}
