package com.resolveiq.controller;
import com.resolveiq.security.Account;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class AccountAuthorizationTest {
 @Test void employeeOwnership(){var a=new Account(1L,"employee","EMPLOYEE",2,null);assertTrue(a.owns(2,8));assertFalse(a.owns(3,8));}
 @Test void technicianOwnership(){var a=new Account(1L,"tech","TECHNICIAN",null,8);assertTrue(a.owns(2,8));assertFalse(a.owns(2,9));assertFalse(a.owns(2,null));}
 @Test void missingProfileNeverOwnsUnassignedTicket(){assertFalse(new Account(1L,"tech","TECHNICIAN",null,null).owns(2,null));assertFalse(new Account(2L,"employee","EMPLOYEE",null,null).owns(null,8));}
 @Test void adminOwnership(){assertTrue(new Account(1L,"admin","ADMIN",null,null).owns(2,8));}
}
