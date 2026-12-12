package com.resolveiq.security;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.access.AccessDeniedException;
import java.util.Objects;
public record Account(Long id, String username, String role, Integer employeeId, Integer technicianId) {
 public static Account current() {
  var a=SecurityContextHolder.getContext().getAuthentication();
  return a != null && a.getPrincipal() instanceof Principal p ? p.account() : null;
 }
 public static void require(boolean allowed) { if (!allowed) throw new AccessDeniedException("Access denied"); }
 public boolean admin(){return role.equals("ADMIN");}
 public boolean owns(Integer employee, Integer technician){return admin() || (role.equals("EMPLOYEE") && employeeId!=null && Objects.equals(employeeId,employee)) || (role.equals("TECHNICIAN") && technicianId!=null && Objects.equals(technicianId,technician));}
}
