package com.example.productivity;
import jakarta.persistence.*;
import lombok.*;
import java.time.*;
import org.springframework.security.core.*;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import java.util.*;

public class Entities {
 private Entities(){}
 @Entity @Table(name="org_units") @Getter @Setter @NoArgsConstructor
 public static class OrgUnit {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
  @Column(nullable=false) public String name;
  @Column(nullable=false) public String unitType;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="parent_id") public OrgUnit parent;
 }
 @Entity @Table(name="app_users") @Getter @Setter @NoArgsConstructor
 public static class AppUser implements UserDetails {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
  @Column(nullable=false) public String fullName;
  @Column(nullable=false,unique=true) public String email;
  @Column(nullable=false) public String password;
  @Enumerated(EnumType.STRING) @Column(nullable=false) public Domain.Role role;
  public String employeeCode;
  @ManyToOne(fetch=FetchType.LAZY) public OrgUnit orgUnit;
  public boolean active=true;



     @Override
     public String getUsername() {
         return email;
     }

     @Override
     public String getPassword() {
         return password;
     }

     @Override
     public Collection<? extends GrantedAuthority> getAuthorities() {
         return List.of(
                 new SimpleGrantedAuthority("ROLE_" + role.name())
         );
     }

     @Override
     public boolean isAccountNonExpired() {
         return true;
     }

     @Override
     public boolean isAccountNonLocked() {
         return true;
     }

     @Override
     public boolean isCredentialsNonExpired() {
         return true;
     }

     @Override
     public boolean isEnabled() {
         return true;
     }



 }
 @Entity @Table(name="goals") @Getter @Setter @NoArgsConstructor
 public static class Goal {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
  @Column(nullable=false) public String title;
  @Column(length=2000) public String description;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="owner_id",nullable=false) public AppUser owner;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="parent_goal_id") public Goal parentGoal;
  @Column(nullable=false) public String period;
  public Double targetValue; public String unit; public Double weight=1.0;
  public LocalDate startDate,endDate;
  @Enumerated(EnumType.STRING) public Domain.GoalStatus status=Domain.GoalStatus.DRAFT;
     @ManyToMany(fetch = FetchType.LAZY)
     @JoinTable(
             name = "goal_kpis",
             joinColumns = @JoinColumn(name = "goal_id"),
             inverseJoinColumns = @JoinColumn(name = "kpi_id")
     )
     private Set<Kpi> kpis = new HashSet<>();
 }
 @Entity @Table(name="kpis") @Getter @Setter @NoArgsConstructor
 public static class Kpi {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
  @Column(nullable=false,unique=true) public String name;
  public String description;
  @Column(nullable=false) public String unit;
  @Enumerated(EnumType.STRING) @Column(nullable=false) public Domain.Direction direction;
  @Column(nullable=false) public Double targetValue,weight;
  public String applicableRole; public boolean active=true;
 }
 @Entity @Table(name="progress_updates") @Getter @Setter @NoArgsConstructor
 public static class Progress {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="employee_id",nullable=false) public AppUser employee;
  @ManyToOne(fetch=FetchType.LAZY) public Goal goal;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="kpi_id",nullable=false) public Kpi kpi;
  @Column(nullable=false) public Double actualValue;
  @Column(length=2000) public String remarks;
  public String evidenceReference;
  @Enumerated(EnumType.STRING) public Domain.Approval approval=Domain.Approval.PENDING;
  @ManyToOne(fetch=FetchType.LAZY) public AppUser reviewedBy;
  public String reviewComment,period;
  public LocalDateTime submittedAt=LocalDateTime.now(),reviewedAt;
 }
 @Entity @Table(name="productivity_scores") @Getter @Setter @NoArgsConstructor
 public static class Score {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="employee_id",nullable=false) public AppUser employee;
  public String period;
  public Double score; public String rating; public Integer validKpiCount;
  public LocalDateTime calculatedAt=LocalDateTime.now();
 }
 @Entity @Table(name="score_disputes") @Getter @Setter @NoArgsConstructor
 public static class Dispute {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
  @ManyToOne(fetch=FetchType.LAZY) public Score score;
  @ManyToOne(fetch=FetchType.LAZY) public AppUser raisedBy,resolvedBy;
  @Column(length=2000) public String reason;
  public String status="OPEN",resolution;
  public LocalDateTime createdAt=LocalDateTime.now(),resolvedAt;
 }
    @Entity
    @Table(name = "audit_logs")
    @Getter
    @Setter
    @NoArgsConstructor
    public static class AuditLog {

        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        public Long id;

        @ManyToOne(fetch = FetchType.LAZY)
        @JoinColumn(name = "user_id")
        public AppUser performedBy;

        @Column(nullable = false)
        public String action;

        public String entityType;

        public Long entityId;

        @Column(columnDefinition = "TEXT")
        public String details;

        @Column(nullable = false)
        public LocalDateTime createdAt;
    }
    @Entity
    @Table(name = "notifications")
    @Getter
    @Setter
    @NoArgsConstructor
    public static class Notification {

        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @ManyToOne(fetch = FetchType.LAZY)
        @JoinColumn(name = "user_id", nullable = false)
        private AppUser recipient;

        @Column(nullable = false)
        private String title;

        @Column(columnDefinition = "TEXT", nullable = false)
        private String message;

        @Column(nullable = false)
        private String type;

        @Column(nullable = false)
        private boolean isRead = false;

        @Column(nullable = false)
        private LocalDateTime createdAt;
    }
}