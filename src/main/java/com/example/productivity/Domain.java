package com.example.productivity;
public final class Domain {
 private Domain(){}
 public enum Role { ADMIN, MANAGER, EMPLOYEE, AUDITOR }
 public enum Direction { HIGHER_IS_BETTER, LOWER_IS_BETTER }
 public enum Approval { PENDING, APPROVED, REJECTED }
 public enum GoalStatus { DRAFT, SUBMITTED, APPROVED, ACTIVE, ON_HOLD, CLOSED, REJECTED }
}