package com.example.productivity;
import com.example.productivity.Entities.*;
import com.example.productivity.Domain.*;
import com.example.productivity.repository.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.core.io.FileSystemResource;
import org.springframework.web.server.ResponseStatusException;
import java.nio.file.Files;
import java.nio.file.Path;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Path;
import java.time.*;
import java.util.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

public class Api { private Api(){}
 public record Register(@NotBlank String fullName,@Email String email,@Size(min=8) String password,String employeeCode){}
 public record Login(@Email String email,@NotBlank String password){}
 public record AuthResult(String token,Long id,String fullName,String email,String role){}
 public record GoalInput(@NotBlank String title,String description,@NotNull Long ownerId,Long parentGoalId,@NotBlank String period,Double targetValue,String unit,Double weight,LocalDate startDate,LocalDate endDate){}
 public record KpiInput(@NotBlank String name,String description,@NotBlank String unit,@NotNull Direction direction,@Positive Double targetValue,@Positive Double weight,String applicableRole){}
 public record ProgressInput(Long goalId,@NotNull Long kpiId,@NotNull Double actualValue,String remarks,String evidenceReference,@NotBlank String period){}
 record OrgUnitInput(
         String name,
         String unitType,
         Long parentId
 ) {}
 record EmployeeUpdateInput(
         String fullName,
         String email,
         String employeeCode,
         Long departmentId
 ) {}
 public record AuditLogResponse(
         Long id,
         Long userId,
         String performedBy,
         String action,
         String entityType,
         Long entityId,
         String details,
         LocalDateTime createdAt
 ) {}
 public record NotificationResponse(
         Long id,
         String title,
         String message,
         String type,
         boolean isRead,
         LocalDateTime createdAt
 ) {}
 public record ReviewInput(boolean approved,String comment){}
 public record DisputeInput(@NotBlank String reason){}
 public record ResolveInput(@NotBlank String resolution){}
 public record Breakdown(Long kpiId,String name,double actual,double target,double weight,double score,int samples){}
 public record ScoreResult(Long scoreId,Long employeeId,String period,double score,String rating,int validKpis,List<Breakdown> breakdown){}
 public record GoalResponse(
         Long id,
         String title,
         String description,
         Long ownerId,
         String period,
         Double targetValue,
         String unit,
         Double weight,
         LocalDate startDate,
         LocalDate endDate,
         String status
 ) {}
}
@Service @RequiredArgsConstructor
class BackendService {
 private final Users users; private final Goals goals; private final Kpis kpis; private final Progresses progress;
 private final Scores scores; private final Disputes disputes; private final PasswordEncoder encoder;
 private final AuthenticationManager authManager; private final JwtService jwt;
 private final OrgUnits orgUnits;
 private final AuditLogs auditLogs;
 private final Notifications notifications;

 Map<String, Object> getDashboardStats() {

  Map<String, Object> stats = new LinkedHashMap<>();

  long totalEmployees = users.countByRole(Role.EMPLOYEE);

  long totalGoals = goals.count();

  long pendingSubmissions =
          progress.countByApproval(Approval.PENDING);

  long approvedSubmissions =
          progress.countByApproval(Approval.APPROVED);

  Double averageScore = scores.findAverageScore();

  stats.put("totalEmployees", totalEmployees);
  stats.put("totalGoals", totalGoals);
  stats.put("pendingSubmissions", pendingSubmissions);
  stats.put("approvedSubmissions", approvedSubmissions);

  stats.put(
          "averageProductivityScore",
          averageScore == null
                  ? 0.0
                  : Math.round(averageScore * 100.0) / 100.0
  );

  return stats;
 }

 @Transactional(readOnly = true)
 List<Map<String, Object>> getEmployeeProductivityReports() {

  List<Score> allScores =
          scores.findAllByOrderByCalculatedAtDesc();

  return allScores.stream()
          .map(score -> {

           AppUser employee = users.findById(
                   score.getEmployee().getId()
           ).orElseThrow();

           Map<String, Object> report = new LinkedHashMap<>();

           report.put("employeeId", employee.getId());
           report.put("employeeName", employee.getFullName());
           report.put("email", employee.getEmail());
           report.put("period", score.getPeriod());
           report.put("score", score.getScore());
           report.put("rating", score.getRating());
           report.put("calculatedAt", score.getCalculatedAt());

           return report;
          })
          .toList();
 }
 List<Map<String, Object>> getDepartmentProductivity() {

  List<Object[]> results = scores.findDepartmentProductivity();

  return results.stream().map(row -> {

   Map<String, Object> department = new LinkedHashMap<>();

   department.put("departmentId", row[0]);
   department.put("departmentName", row[1]);
   department.put("averageScore", row[2]);
   department.put("totalRecords", row[3]);

   return department;

  }).toList();
 }
 List<Map<String, Object>> getProductivityTrends(Long employeeId) {

  List<Score> allScores =
          scores.findByEmployeeIdOrderByCalculatedAtAsc(employeeId);

  return allScores.stream()
          .map(score -> {
           Map<String, Object> trend = new LinkedHashMap<>();

           trend.put("period", score.getPeriod());
           trend.put("score", score.getScore());
           trend.put("rating", score.getRating());
           trend.put("calculatedAt", score.getCalculatedAt());

           return trend;
          })
          .toList();
 }



 @Transactional
 OrgUnit createOrgUnit(Api.OrgUnitInput input) {

  OrgUnit orgUnit = new OrgUnit();

  orgUnit.setName(input.name());
  orgUnit.setUnitType(input.unitType());

  if (input.parentId() != null) {
   OrgUnit parent = orgUnits.findById(input.parentId())
           .orElseThrow(() ->
                   new RuntimeException("Parent department not found"));

   orgUnit.setParent(parent);
  }

  return orgUnits.save(orgUnit);
 }

 List<OrgUnit> getAllDepartments() {
  return orgUnits.findAll();
 }

 @Transactional
 void assignEmployeeToDepartment(Long employeeId, Long departmentId) {

  AppUser employee = users.findById(employeeId)
          .orElseThrow(() ->
                  new RuntimeException("Employee not found"));

  OrgUnit department = orgUnits.findById(departmentId)
          .orElseThrow(() ->
                  new RuntimeException("Department not found"));

  employee.setOrgUnit(department);

  users.save(employee);
 }
 @Transactional(readOnly = true)
 Map<String, Object> getCurrentUserProfile(Long userId) {

  AppUser user = users.findById(userId)
          .orElseThrow(() ->
                  new RuntimeException("User not found"));

  Map<String, Object> response = new LinkedHashMap<>();

  response.put("id", user.getId());
  response.put("fullName", user.getFullName());
  response.put("email", user.getEmail());
  response.put("role", user.getRole().name());

  OrgUnit department = user.getOrgUnit();

  response.put(
          "departmentId",
          department != null ? department.getId() : null
  );

  response.put(
          "departmentName",
          department != null ? department.getName() : null
  );

  return response;
 }
 @Transactional
 OrgUnit updateOrgUnit(Long departmentId, Api.OrgUnitInput input) {

  OrgUnit department = orgUnits.findById(departmentId)
          .orElseThrow(() ->
                  new RuntimeException("Department not found"));

  department.setName(input.name());
  department.setUnitType(input.unitType());

  if (input.parentId() != null) {

   OrgUnit parent = orgUnits.findById(input.parentId())
           .orElseThrow(() ->
                   new RuntimeException("Parent department not found"));

   department.setParent(parent);
  } else {
   department.setParent(null);
  }

  return orgUnits.save(department);
 }
 @Transactional
 void deleteOrgUnit(Long departmentId) {

  OrgUnit department = orgUnits.findById(departmentId)
          .orElseThrow(() ->
                  new RuntimeException("Department not found"));

  if (users.existsByOrgUnitId(departmentId)) {
   throw new IllegalStateException(
           "Cannot delete department because employees are assigned to it"
   );
  }

  if (orgUnits.existsByParentId(departmentId)) {
   throw new IllegalStateException(
           "Cannot delete department because child departments exist"
   );
  }

  orgUnits.delete(department);
 }
 @Transactional(readOnly = true)
 public List<Map<String, Object>> getAllEmployees() {

  return users.findAllByRole(Role.EMPLOYEE)
          .stream()
          .map(user -> {

           Map<String, Object> employee = new LinkedHashMap<>();

           employee.put("id", user.getId());
           employee.put("fullName", user.getFullName());
           employee.put("email", user.getEmail());
           employee.put("employeeCode", user.getEmployeeCode());
           employee.put("active", user.isActive());

           OrgUnit department = user.getOrgUnit();

           employee.put(
                   "departmentName",
                   department != null ? department.getName() : null
           );

           return employee;
          })
          .toList();
 }
 @Transactional(readOnly = true)
 Map<String, Object> getEmployeeById(Long employeeId) {

  AppUser user = users.findById(employeeId)
          .orElseThrow(() -> new RuntimeException("Employee not found"));

  if (user.getRole() != Role.EMPLOYEE) {
   throw new RuntimeException("User is not an employee");
  }

  Map<String, Object> employee = new LinkedHashMap<>();

  employee.put("id", user.getId());
  employee.put("fullName", user.getFullName());
  employee.put("email", user.getEmail());
  employee.put("employeeCode", user.getEmployeeCode());
  employee.put("active", user.isActive());

  OrgUnit department = user.getOrgUnit();

  employee.put("departmentId",
          department != null ? department.getId() : null);

  employee.put("departmentName",
          department != null ? department.getName() : null);

  return employee;
 }
 @Transactional
 void updateEmployee(
         Long employeeId,
         Api.EmployeeUpdateInput input,
         Long adminId) {

  AppUser employee = users.findById(employeeId)
          .orElseThrow(() -> new RuntimeException("Employee not found"));

  if (employee.getRole() != Role.EMPLOYEE) {
   throw new RuntimeException("User is not an employee");
  }

  if (users.existsByEmail(input.email().toLowerCase())
          && !employee.getEmail().equals(input.email())) {
   throw new RuntimeException("Email is already registered");
  }

  employee.setFullName(input.fullName());
  employee.setEmail(input.email().toLowerCase());
  employee.setEmployeeCode(input.employeeCode());

  if (input.departmentId() != null) {
   OrgUnit department = orgUnits.findById(input.departmentId())
           .orElseThrow(() -> new RuntimeException("Department not found"));

   employee.setOrgUnit(department);
  } else {
   employee.setOrgUnit(null);
  }

  users.save(employee);

  saveAuditLog(
          adminId,
          "UPDATE_EMPLOYEE",
          "EMPLOYEE",
          employee.getId(),
          "Admin updated employee details for: " + employee.getFullName()
  );
 }
 @Transactional
 void updateEmployeeStatus(Long employeeId, boolean active, Long adminId) {

  AppUser employee = users.findById(employeeId)
          .orElseThrow(() -> new RuntimeException("Employee not found"));

  if (employee.getRole() != Role.EMPLOYEE) {
   throw new RuntimeException("User is not an employee");
  }

  employee.setActive(active);

  users.save(employee);

  String action = active ? "ACTIVATE_EMPLOYEE" : "DEACTIVATE_EMPLOYEE";

  saveAuditLog(
          adminId,
          action,
          "EMPLOYEE",
          employee.getId(),
          "Admin " + (active ? "activated " : "deactivated ")
                  + employee.getFullName()
  );
 }
 @Transactional(readOnly = true)
 List<Map<String, Object>> getEmployeeProgressHistory(Long employeeId) {

  AppUser employee = users.findById(employeeId)
          .orElseThrow(() -> new RuntimeException("Employee not found"));

  if (employee.getRole() != Role.EMPLOYEE) {
   throw new RuntimeException("User is not an employee");
  }

  List<Progress> submissions =
          progress.findByEmployeeIdOrderByIdDesc(employeeId);

  return submissions.stream()
          .map(submission -> {
           Map<String, Object> result = new LinkedHashMap<>();

           result.put("progressId", submission.getId());
           result.put("goalId", submission.getGoal().getId());
           result.put("kpiId", submission.getKpi().getId());
           result.put("actualValue", submission.getActualValue());
           result.put("period", submission.getPeriod());
           result.put("approval", submission.getApproval());
           result.put("remarks", submission.getRemarks());
           result.put("evidenceReference",
                   submission.getEvidenceReference());

           return result;
          })
          .toList();
 }
 @Transactional
 Api.ScoreResult recalculateEmployeeScore(Long employeeId, String period) {

  AppUser employee = users.findById(employeeId)
          .orElseThrow(() ->
                  new RuntimeException("Employee not found"));

  if (employee.getRole() != Role.EMPLOYEE) {
   throw new RuntimeException("User is not an employee");
  }

  return calculate(employeeId, period);
 }
 @Transactional(readOnly = true)
 List<Map<String, Object>> getAllDisputes() {

  List<Dispute> allDisputes =
          disputes.findAllByOrderByIdDesc();

  return allDisputes.stream()
          .map(dispute -> {
           Map<String, Object> result = new LinkedHashMap<>();

           result.put("disputeId", dispute.getId());
           result.put("scoreId", dispute.getScore().getId());
           result.put("employeeId",
                   dispute.getScore().getEmployee().getId());
           result.put("reason", dispute.getReason());
           result.put("resolution", dispute.getResolution());
           result.put("status", dispute.getStatus());

           return result;
          })
          .toList();
 }
 @Transactional
 Map<String, Object> importEmployees(MultipartFile file , Long adminId) {

  if (file == null || file.isEmpty()) {
   throw new RuntimeException("Please upload a CSV file");
  }

  int successCount = 0;
  int failureCount = 0;

  List<String> errors = new ArrayList<>();

  try (BufferedReader reader = new BufferedReader(
          new InputStreamReader(file.getInputStream()))) {

   String header = reader.readLine();

   if (header == null || !header.startsWith("fullName,email,password")) {
    throw new RuntimeException("Invalid CSV header");
   } // Skip header

   int rowNumber = 1;
   String line;
   while ((line = reader.readLine()) != null) {

    rowNumber++;

    if (line.isBlank()) {
     continue;
    }

    try {
     String[] data = line.split(",", -1);

     if (data.length != 5) {
      throw new RuntimeException("Invalid number of columns");
     }

     String fullName = data[0].trim();
     String email = data[1].trim();
     String rawPassword = data[2].trim();
     String employeeCode = data[3].trim();
     Long departmentId = Long.parseLong(data[4].trim());

     if (fullName.isBlank() || email.isBlank()
             || rawPassword.isBlank() || employeeCode.isBlank()) {
      throw new RuntimeException("Required fields cannot be empty");
     }

     if (users.existsByEmail(email)) {
      throw new RuntimeException("Email already exists");
     }

     OrgUnit department = orgUnits.findById(departmentId)
             .orElseThrow(() ->
                     new RuntimeException("Department not found"));

     AppUser employee = new AppUser();
     employee.setFullName(fullName);
     employee.setEmail(email);
     employee.setPassword(encoder.encode(rawPassword));
     employee.setEmployeeCode(employeeCode);
     employee.setRole(Role.EMPLOYEE);
     employee.setOrgUnit(department);
     employee.setActive(true);

     users.save(employee);

     successCount++;

    } catch (Exception e) {
     failureCount++;
     errors.add("Row " + rowNumber + ": " + e.getMessage());
    }
   }

  } catch (Exception e) {
   throw new RuntimeException("Failed to read CSV file: " + e.getMessage());
  }

  saveAuditLog(
          adminId,
          "IMPORT_EMPLOYEES",
          "EMPLOYEE_IMPORT",
          null,
          "CSV employee import completed. Successful imports: "
                  + successCount + ", Failed imports: " + failureCount
  );

  Map<String, Object> response = new LinkedHashMap<>();
  response.put("successCount", successCount);
  response.put("failureCount", failureCount);
  response.put("errors", errors);

  return response;
 }
 @Transactional
 void saveAuditLog(
         Long userId,
         String action,
         String entityType,
         Long entityId,
         String details) {

  AppUser user = users.findById(userId)
          .orElseThrow(() -> new RuntimeException("User not found"));

  AuditLog log = new AuditLog();

  log.setPerformedBy(user);
  log.setAction(action);
  log.setEntityType(entityType);
  log.setEntityId(entityId);
  log.setDetails(details);
  log.setCreatedAt(LocalDateTime.now());

  auditLogs.save(log);
 }
 @Transactional(readOnly = true)
 List<Api.AuditLogResponse> getAuditLogs() {

  return auditLogs.findAllByOrderByCreatedAtDesc()
          .stream()
          .map(log -> new Api.AuditLogResponse(
                  log.getId(),
                  log.getPerformedBy().getId(),
                  log.getPerformedBy().getFullName(),
                  log.getAction(),
                  log.getEntityType(),
                  log.getEntityId(),
                  log.getDetails(),
                  log.getCreatedAt()
          ))
          .toList();
 }
 @Transactional
 void createNotification(
         Long userId,
         String title,
         String message,
         String type) {

  AppUser user = users.findById(userId)
          .orElseThrow(() -> new RuntimeException("User not found"));

  Notification notification = new Notification();
  notification.setRecipient(user);
  notification.setTitle(title);
  notification.setMessage(message);
  notification.setType(type);
  notification.setRead(false);
  notification.setCreatedAt(LocalDateTime.now());

  notifications.save(notification);
 }
 @Transactional(readOnly = true)
 List<Api.NotificationResponse> getMyNotifications(Long userId) {

  return notifications.findByRecipientIdOrderByCreatedAtDesc(userId)
          .stream()
          .map(notification -> new Api.NotificationResponse(
                  notification.getId(),
                  notification.getTitle(),
                  notification.getMessage(),
                  notification.getType(),
                  notification.isRead(),
                  notification.getCreatedAt()
          ))
          .toList();
 }
 @Transactional
 void markNotificationAsRead(Long notificationId, Long userId) {

  Notification notification = notifications
          .findByIdAndRecipientId(notificationId, userId)
          .orElseThrow(() ->
                  new RuntimeException("Notification not found"));

  notification.setRead(true);

  notifications.save(notification);
 }
 long getUnreadNotificationCount(Long userId) {
  return notifications.countByRecipientIdAndIsReadFalse(userId);
 }
 @Transactional
 Api.AuthResult register(Api.Register r) {

  if (users.existsByEmail(r.email().toLowerCase())) {
   throw new IllegalArgumentException("Email already registered");
  }

  AppUser u = new AppUser();

  u.setFullName(r.fullName());
  u.setEmail(r.email().toLowerCase());
  u.setPassword(encoder.encode(r.password()));
  u.setRole(Role.EMPLOYEE);
  u.setEmployeeCode(r.employeeCode());

  AppUser savedUser = users.save(u);

  saveAuditLog(
          savedUser.getId(),
          "REGISTER",
          "EMPLOYEE",
          savedUser.getId(),
          "Employee registered: " + savedUser.getFullName()
  );

  return authResult(savedUser);
 }
 Api.AuthResult login(Api.Login r){
  authManager.authenticate(new UsernamePasswordAuthenticationToken(r.email().toLowerCase(),r.password()));
  return authResult(users.findByEmail(r.email().toLowerCase()).orElseThrow());
 }
 private Api.AuthResult authResult(AppUser u){return new Api.AuthResult(jwt.create(u),u.getId(),u.getFullName(),u.getEmail(),u.getRole().name());}
 @Transactional Goal createGoal(Api.GoalInput r){
  Goal g=new Goal();g.setTitle(r.title());g.setDescription(r.description());g.setOwner(users.findById(r.ownerId()).orElseThrow());
  if(r.parentGoalId()!=null)g.setParentGoal(goals.findById(r.parentGoalId()).orElseThrow());
  g.setPeriod(r.period());g.setTargetValue(r.targetValue());g.setUnit(r.unit());g.setWeight(r.weight()==null?1:r.weight());
  g.setStartDate(r.startDate());g.setEndDate(r.endDate());return goals.save(g);
 }
 @Transactional Goal reviewGoal(Long id,boolean approved){Goal g=goals.findById(id).orElseThrow();g.setStatus(approved?GoalStatus.APPROVED:GoalStatus.REJECTED);return g;}
 Kpi createKpi(Api.KpiInput r){Kpi k=new Kpi();k.setName(r.name());k.setDescription(r.description());k.setUnit(r.unit());k.setDirection(r.direction());k.setTargetValue(r.targetValue());k.setWeight(r.weight());k.setApplicableRole(r.applicableRole());return kpis.save(k);}
 @Transactional Progress submit(Long userId,Api.ProgressInput r){
  Progress p=new Progress();p.setEmployee(users.findById(userId).orElseThrow());p.setKpi(kpis.findById(r.kpiId()).orElseThrow());
  if(r.goalId()!=null)p.setGoal(goals.findById(r.goalId()).orElseThrow());
  p.setActualValue(r.actualValue());p.setRemarks(r.remarks());p.setEvidenceReference(r.evidenceReference());p.setPeriod(r.period());return progress.save(p);
 }
 @Transactional
 Progress reviewProgress(Long reviewerId, Long id, Api.ReviewInput r) {

  Progress p = progress.findById(id).orElseThrow();

  p.setReviewedBy(users.findById(reviewerId).orElseThrow());
  p.setReviewComment(r.comment());
  p.setReviewedAt(LocalDateTime.now());

  p.setApproval(
          r.approved() ? Approval.APPROVED : Approval.REJECTED
  );

  progress.save(p);

  if (r.approved()) {
   createNotification(
           p.getEmployee().getId(),
           "Progress Approved",
           "Your progress submission has been approved by the administrator.",
           "PROGRESS_APPROVED"
   );
  } else {
   createNotification(
           p.getEmployee().getId(),
           "Progress Rejected",
           "Your progress submission was rejected. Reason: " + r.comment(),
           "PROGRESS_REJECTED"
   );
  }

  return p;
 }
 @Transactional
 Api.ScoreResult calculate(Long employeeId, String period) {

  AppUser employee = users.findById(employeeId)
          .orElseThrow(() ->
                  new RuntimeException("Employee not found"));

  // Fetch only approved progress submissions
  List<Progress> rows =
          progress.findByEmployeeIdAndPeriodAndApproval(
                  employeeId,
                  period,
                  Approval.APPROVED
          );

  if (rows.isEmpty()) {
   throw new IllegalStateException(
           "No approved KPI progress for this employee and period"
   );
  }

  // Group submissions by KPI
  Map<Long, List<Progress>> grouped = new LinkedHashMap<>();

  for (Progress p : rows) {
   grouped.computeIfAbsent(
           p.getKpi().getId(),
           x -> new ArrayList<>()
   ).add(p);
  }

  double numerator = 0;
  double denominator = 0;

  List<Api.Breakdown> detail = new ArrayList<>();

  // Calculate each KPI score
  for (List<Progress> list : grouped.values()) {

   Kpi kpi = list.get(0).getKpi();

   // Individual task submissions are cumulative
   double actual = list.stream()
           .mapToDouble(Progress::getActualValue)
           .sum();

   double target = kpi.getTargetValue();
   double weight = kpi.getWeight();

   if (target <= 0) {
    throw new IllegalStateException(
            "KPI target must be greater than zero: "
                    + kpi.getName()
    );
   }

   if (weight <= 0) {
    throw new IllegalStateException(
            "KPI weight must be greater than zero: "
                    + kpi.getName()
    );
   }

   double ratio;

   if (kpi.getDirection() == Direction.HIGHER_IS_BETTER) {

    ratio = actual / target;

   } else {

    ratio = actual <= 0
            ? 1.2
            : target / actual;
   }

   // Cap individual KPI achievement at 120%
   double kpiScore = Math.max(
           0,
           Math.min(120, ratio * 100)
   );

   numerator += kpiScore * weight;
   denominator += weight;

   detail.add(
           new Api.Breakdown(
                   kpi.getId(),
                   kpi.getName(),
                   actual,
                   target,
                   weight,
                   kpiScore,
                   list.size()
           )
   );
  }

  if (denominator <= 0) {
   throw new IllegalStateException(
           "No valid KPI weights available"
   );
  }

  // Calculate weighted productivity score
  double total = Math.round(
          (numerator / denominator) * 100.0
  ) / 100.0;

  String rating;

  if (total >= 100) {
   rating = "OUTSTANDING";
  } else if (total >= 85) {
   rating = "VERY_GOOD";
  } else if (total >= 70) {
   rating = "GOOD";
  } else if (total >= 50) {
   rating = "NEEDS_IMPROVEMENT";
  } else {
   rating = "POOR";
  }

  // Update existing score instead of creating duplicates
  Score score = scores
          .findTopByEmployeeIdAndPeriodOrderByCalculatedAtDesc(
                  employeeId,
                  period
          )
          .orElseGet(Score::new);

  score.setEmployee(employee);
  score.setPeriod(period);
  score.setScore(total);
  score.setRating(rating);
  score.setValidKpiCount(detail.size());

  Score savedScore = scores.save(score);

  return new Api.ScoreResult(
          savedScore.getId(),
          employeeId,
          period,
          total,
          rating,
          detail.size(),
          detail
  );
 }

 @Transactional(readOnly = true)
 Api.ScoreResult latest(Long employeeId, String period) {

  Score score = scores
          .findTopByEmployeeIdAndPeriodOrderByCalculatedAtDesc(
                  employeeId,
                  period
          )
          .orElseThrow(() ->
                  new IllegalStateException(
                          "Productivity score not calculated for this period"
                  )
          );

  return new Api.ScoreResult(
          score.getId(),
          employeeId,
          period,
          score.getScore(),
          score.getRating(),
          score.getValidKpiCount(),
          List.of()
  );
 }
 @Transactional Dispute dispute(Long scoreId,Long userId,String reason){
  Score s=scores.findById(scoreId).orElseThrow();if(!s.getEmployee().getId().equals(userId))throw new IllegalArgumentException("You can dispute only your own score");
  Dispute d=new Dispute();d.setScore(s);d.setRaisedBy(users.findById(userId).orElseThrow());d.setReason(reason);return disputes.save(d);
 }
 @Transactional Dispute resolve(Long disputeId,Long reviewerId,String resolution){
  Dispute d=disputes.findById(disputeId).orElseThrow();d.setResolvedBy(users.findById(reviewerId).orElseThrow());
  d.setResolution(resolution);d.setStatus("RESOLVED");d.setResolvedAt(LocalDateTime.now());return d;
 }
}

@RestController @RequestMapping("/api/auth") @RequiredArgsConstructor
class AuthController {
 private final BackendService service;
 @PostMapping("/register") Api.AuthResult register(@Valid @RequestBody Api.Register r){return service.register(r);}
 @PostMapping("/login") Api.AuthResult login(@Valid @RequestBody Api.Login r){return service.login(r);}
}
@RestController @RequestMapping("/api") @RequiredArgsConstructor
class MainController {
 private final BackendService service; private final Goals goals; private final Kpis kpis; private final Progresses progress;private final PdfReportService pdfReportService;private final ProgressFileStorageService fileStorageService;
 private Long uid(Authentication a){return ((AppUser)a.getPrincipal()).getId();}

 private void checkProgressAccess(Authentication authentication,
                                  Progress p) {

  AppUser user = (AppUser) authentication.getPrincipal();

  String role = user.getRole().name();

  boolean isAdminOrManager =
          role.equals("ADMIN") || role.equals("MANAGER");

  boolean isOwner =
          p.getEmployee().getId().equals(user.getId());

  if (!isAdminOrManager && !isOwner) {
   throw new ResponseStatusException(
           HttpStatus.FORBIDDEN,
           "You are not allowed to access this evidence"
   );
  }
 }

 @GetMapping("/users/me")
 Map<String, Object> me(Authentication a) {

  AppUser user = (AppUser) a.getPrincipal();

  return service.getCurrentUserProfile(user.getId());
 }
 @PostMapping("/goals")
 @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
 Api.GoalResponse createGoal(@Valid @RequestBody Api.GoalInput r) {
  Goal goal = service.createGoal(r);

  return new Api.GoalResponse(
          goal.getId(),
          goal.getTitle(),
          goal.getDescription(),
          goal.getOwner().getId(),
          goal.getPeriod(),
          goal.getTargetValue(),
          goal.getUnit(),
          goal.getWeight(),
          goal.getStartDate(),
          goal.getEndDate(),
          goal.getStatus().name()
  );
 }
 @GetMapping("/dashboard/stats")
 @PreAuthorize("hasRole('ADMIN')")
 Map<String, Object> dashboardStats() {
  return service.getDashboardStats();
 }

 @PostMapping("/departments")
 @PreAuthorize("hasRole('ADMIN')")
 OrgUnit createDepartment(@RequestBody Api.OrgUnitInput input) {
  return service.createOrgUnit(input);
 }
 @Transactional(readOnly = true)
 @GetMapping("/departments")
 @PreAuthorize("hasRole('ADMIN')")
 List<Map<String, Object>> getAllDepartments() {

  return service.getAllDepartments()
          .stream()
          .map(department -> {

           Map<String, Object> result = new LinkedHashMap<>();

           result.put("id", department.getId());
           result.put("name", department.getName());
           result.put("unitType", department.getUnitType());
           result.put(
                   "parentId",
                   department.getParent() != null
                           ? department.getParent().getId()
                           : null
           );

           return result;
          })
          .toList();
 }
 @PutMapping("/departments/assign")
 @PreAuthorize("hasRole('ADMIN')")
 void assignEmployeeToDepartment(
         @RequestParam Long employeeId,
         @RequestParam Long departmentId) {

  service.assignEmployeeToDepartment(employeeId, departmentId);
 }
 @PutMapping("/departments/{id}")
 @PreAuthorize("hasRole('ADMIN')")
 OrgUnit updateDepartment(
         @PathVariable Long id,
         @RequestBody Api.OrgUnitInput input) {

  return service.updateOrgUnit(id, input);
 }
 @DeleteMapping("/departments/{id}")
 @PreAuthorize("hasRole('ADMIN')")
 Map<String, String> deleteDepartment(@PathVariable Long id) {

  service.deleteOrgUnit(id);

  return Map.of(
          "message",
          "Department deleted successfully"
  );
 }
 @GetMapping("/employees")
 @PreAuthorize("hasRole('ADMIN')")
 List<Map<String, Object>> getAllEmployees() {

  return service.getAllEmployees();
 }
 @GetMapping("/employees/{employeeId}")
 @PreAuthorize("hasRole('ADMIN')")
 Map<String, Object> getEmployeeById(@PathVariable Long employeeId) {
  return service.getEmployeeById(employeeId);
 }
 @PutMapping("/employees/{employeeId}")
 @PreAuthorize("hasRole('ADMIN')")
 Map<String, String> updateEmployee(
         @PathVariable Long employeeId,
         @RequestBody Api.EmployeeUpdateInput input,
         Authentication authentication) {

  service.updateEmployee(
          employeeId,
          input,
          uid(authentication)
  );

  return Map.of("message", "Employee updated successfully");
 }
 @PutMapping("/employees/{employeeId}/status")
 @PreAuthorize("hasRole('ADMIN')")
 Map<String, String> updateEmployeeStatus(
         @PathVariable Long employeeId,
         @RequestParam boolean active,
         Authentication authentication) {

  service.updateEmployeeStatus(employeeId, active, uid(authentication));

  return Map.of(
          "message",
          active ? "Employee activated successfully"
                  : "Employee deactivated successfully"
  );
 }
 @GetMapping("/employees/{employeeId}/progress")
 @PreAuthorize("hasRole('ADMIN')")
 List<Map<String, Object>> getEmployeeProgressHistory(
         @PathVariable Long employeeId) {

  return service.getEmployeeProgressHistory(employeeId);
 }
 @PostMapping("/productivity/employee/{employeeId}/recalculate")
 @PreAuthorize("hasRole('ADMIN')")
 Api.ScoreResult recalculateEmployeeScore(
         @PathVariable Long employeeId,
         @RequestParam String period) {

  return service.recalculateEmployeeScore(employeeId, period);
 }
 @GetMapping("/productivity/disputes")
 @PreAuthorize("hasRole('ADMIN')")
 List<Map<String, Object>> getAllDisputes() {
  return service.getAllDisputes();
 }
 @PostMapping("/employees/import")
 @PreAuthorize("hasRole('ADMIN')")
 Map<String, Object> importEmployees(
         @RequestParam("file") MultipartFile file,
         Authentication authentication) {

  return service.importEmployees(file, uid(authentication));
 }
 @Transactional(readOnly = true)
 @GetMapping("/progress/{progressId}/attachments")
 List<Map<String, Object>> getProgressAttachments(
         Authentication authentication,
         @PathVariable Long progressId) {

  Progress p = progress.findById(progressId)
          .orElseThrow(() -> new ResponseStatusException(
                  HttpStatus.NOT_FOUND,
                  "Progress record not found"
          ));

  checkProgressAccess(authentication, p);

  return fileStorageService.getAttachments(progressId)
          .stream()
          .map(file -> {
           Map<String, Object> item = new LinkedHashMap<>();

           item.put("id", file.getId());
           item.put("filename", file.getOriginalFilename());
           item.put("contentType", file.getContentType());
           item.put("size", file.getFileSize());
           item.put("uploadedAt", file.getUploadedAt());

           return item;
          })
          .toList();
 }
 @Transactional(readOnly = true)
 @GetMapping("/progress/attachments/{attachmentId}/download")
 ResponseEntity<Resource> downloadAttachment(
         Authentication authentication,
         @PathVariable Long attachmentId) {

  ProgressAttachment attachment = fileStorageService
          .getAttachmentById(attachmentId);

  checkProgressAccess(authentication, attachment.getProgress());

  Path filePath = fileStorageService.getFilePath(attachment);

  Resource resource = new FileSystemResource(filePath);

  String contentType;

  try {
   contentType = Files.probeContentType(filePath);
  } catch (Exception e) {
   contentType = null;
  }

  if (contentType == null) {
   contentType = MediaType.APPLICATION_OCTET_STREAM_VALUE;
  }

  return ResponseEntity.ok()
          .contentType(MediaType.parseMediaType(contentType))
          .header(
                  HttpHeaders.CONTENT_DISPOSITION,
                  ContentDisposition.attachment()
                          .filename(attachment.getOriginalFilename())
                          .build()
                          .toString()
          )
          .header("X-Content-Type-Options", "nosniff")
          .body(resource);
 }
 @GetMapping("/audit-logs")
 @PreAuthorize("hasRole('ADMIN')")
 List<Api.AuditLogResponse> getAuditLogs() {
  return service.getAuditLogs();
 }
 @GetMapping("/notifications/me")
 List<Api.NotificationResponse> getMyNotifications(
         Authentication authentication) {

  return service.getMyNotifications(uid(authentication));
 }
 @PutMapping("/notifications/{notificationId}/read")
 void markNotificationAsRead(
         @PathVariable Long notificationId,
         Authentication authentication) {

  service.markNotificationAsRead(
          notificationId,
          uid(authentication)
  );
 }
 @GetMapping("/notifications/unread-count")
 long getUnreadNotificationCount(Authentication authentication) {

  return service.getUnreadNotificationCount(uid(authentication));
 }
 @GetMapping(
         value = "/reports/test-pdf",
         produces = MediaType.APPLICATION_PDF_VALUE
 )
 @PreAuthorize("hasRole('ADMIN')")
 ResponseEntity<byte[]> downloadTestPdf() {

  byte[] pdf = pdfReportService.generateTestPdf();

  return ResponseEntity.ok()
          .header(
                  HttpHeaders.CONTENT_DISPOSITION,
                  "attachment; filename=productivity-report.pdf"
          )
          .contentType(MediaType.APPLICATION_PDF)
          .body(pdf);
 }
 @GetMapping("/reports/employee/{employeeId}")
 @PreAuthorize("hasRole('ADMIN')")
 public ResponseEntity<byte[]> downloadEmployeeReport(
         @PathVariable Long employeeId,
         @RequestParam String period
 ) {
  byte[] pdf = pdfReportService.generateEmployeeReport(
          employeeId, period
  );

  return ResponseEntity.ok()
          .header(
                  HttpHeaders.CONTENT_DISPOSITION,
                  "attachment; filename=employee-productivity-report.pdf"
          )
          .contentType(MediaType.APPLICATION_PDF)
          .body(pdf);
 }
 @GetMapping("/dashboard/employees")
 @PreAuthorize("hasRole('ADMIN')")
 List<Map<String, Object>> employeeProductivityReports() {
  return service.getEmployeeProductivityReports();
 }
 @GetMapping("/dashboard/employees/{employeeId}/trends")
 @PreAuthorize("hasRole('ADMIN')")
 List<Map<String, Object>> productivityTrends(
         @PathVariable Long employeeId) {

  return service.getProductivityTrends(employeeId);
 }
 @GetMapping("/dashboard/departments")
 @PreAuthorize("hasRole('ADMIN')")
 List<Map<String, Object>> departmentProductivity() {

  return service.getDepartmentProductivity();
 }
 @GetMapping("/goals")
 List<Api.GoalResponse> allGoals() {
  return goals.findAll()
          .stream()
          .map(g -> new Api.GoalResponse(
                  g.getId(),
                  g.getTitle(),
                  g.getDescription(),
                  g.getOwner().getId(),
                  g.getPeriod(),
                  g.getTargetValue(),
                  g.getUnit(),
                  g.getWeight(),
                  g.getStartDate(),
                  g.getEndDate(),
                  g.getStatus().name()
          ))
          .toList();
 }
 @GetMapping("/goals/owner/{id}")
 List<Api.GoalResponse> ownerGoals(@PathVariable Long id) {
  return goals.findByOwnerId(id)
          .stream()
          .map(g -> new Api.GoalResponse(
                  g.getId(),
                  g.getTitle(),
                  g.getDescription(),
                  g.getOwner().getId(),
                  g.getPeriod(),
                  g.getTargetValue(),
                  g.getUnit(),
                  g.getWeight(),
                  g.getStartDate(),
                  g.getEndDate(),
                  g.getStatus().name()
          ))
          .toList();
 }
 @PutMapping("/goals/{id}/review")
 @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
 Api.GoalResponse reviewGoal(
         @PathVariable Long id,
         @RequestParam boolean approved) {

  Goal goal = service.reviewGoal(id, approved);

  return new Api.GoalResponse(
          goal.getId(),
          goal.getTitle(),
          goal.getDescription(),
          goal.getOwner().getId(),
          goal.getPeriod(),
          goal.getTargetValue(),
          goal.getUnit(),
          goal.getWeight(),
          goal.getStartDate(),
          goal.getEndDate(),
          goal.getStatus().name()
  );
 }
 @GetMapping("/kpis") List<Kpi> allKpis(){return kpis.findAll();}
 @PostMapping("/kpis") @PreAuthorize("hasRole('ADMIN')") Kpi createKpi(@Valid @RequestBody Api.KpiInput r){return service.createKpi(r);}
 @PostMapping("/progress")
 Map<String, Object> submit(
         Authentication a,
         @Valid @RequestBody Api.ProgressInput r
 ) {
  Progress p = service.submit(uid(a), r);

  return Map.of(
          "id", p.getId(),
          "employeeId", p.getEmployee().getId(),
          "kpiId", p.getKpi().getId(),
          "goalId", p.getGoal().getId(),
          "actualValue", p.getActualValue(),
          "period", p.getPeriod(),
          "approval", p.getApproval().name(),
          "remarks", p.getRemarks()
  );
 }

 @GetMapping("/progress/pending")
 @Transactional(readOnly = true)
 List<Map<String, Object>> pending() {

  return progress.findAll()
          .stream()
          .filter(p -> p.getApproval() == Approval.PENDING)
          .map(p -> {
           Map<String, Object> result = new HashMap<>();

           result.put("id", p.getId());

           result.put("employeeId", p.getEmployee().getId());
           result.put("employeeName",
                   p.getEmployee().getFullName());

           result.put("kpiId", p.getKpi().getId());
           result.put("kpiName",
                   p.getKpi().getName());

           result.put("goalId",
                   p.getGoal() != null ? p.getGoal().getId() : null);

           result.put("goalTitle",
                   p.getGoal() != null ? p.getGoal().getTitle() : null);

           result.put("actualValue", p.getActualValue());
           result.put("period", p.getPeriod());
           result.put("remarks", p.getRemarks());
           result.put("evidenceReference", p.getEvidenceReference());

           return result;
          })
          .toList();
 }
 @PostMapping(
         value = "/progress/submit",
         consumes = MediaType.MULTIPART_FORM_DATA_VALUE
 )
 @Transactional
 Map<String, Object> submitProgressWithFiles(
         Authentication authentication,
         @RequestPart("progress") @Valid Api.ProgressInput input,
         @RequestPart(value = "files", required = false)
         List<MultipartFile> files
 ) throws IOException {

  // Save the existing progress record
  Progress savedProgress = service.submit(uid(authentication), input);

  // Save uploaded attachments
  List<ProgressAttachment> savedAttachments =
          fileStorageService.storeAll(files, savedProgress);

  Map<String, Object> response = new LinkedHashMap<>();

  response.put("id", savedProgress.getId());
  response.put("employeeId", savedProgress.getEmployee().getId());
  response.put("goalId",
          savedProgress.getGoal() != null
                  ? savedProgress.getGoal().getId()
                  : null);
  response.put("kpiId", savedProgress.getKpi().getId());
  response.put("actualValue", savedProgress.getActualValue());
  response.put("period", savedProgress.getPeriod());
  response.put("approval", savedProgress.getApproval().name());
  response.put("remarks", savedProgress.getRemarks());
  response.put("evidenceReference",
          savedProgress.getEvidenceReference());

  response.put("attachments", savedAttachments.stream()
          .map(file -> Map.of(
                  "id", file.getId(),
                  "filename", file.getOriginalFilename(),
                  "size", file.getFileSize()
          ))
          .toList());

  return response;
 }
 @PutMapping("/progress/{id}/review")
 @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
 Map<String, Object> review(
         Authentication a,
         @PathVariable Long id,
         @RequestBody Api.ReviewInput r
 ) {
  Progress p = service.reviewProgress(uid(a), id, r);

  return Map.of(
          "id", p.getId(),
          "employeeId", p.getEmployee().getId(),
          "kpiId", p.getKpi().getId(),
          "actualValue", p.getActualValue(),
          "period", p.getPeriod(),
          "approval", p.getApproval().name(),
          "reviewComment", p.getReviewComment(),
          "reviewedAt", p.getReviewedAt().toString()
  );
 }
 @GetMapping("/progress/approved/{employeeId}")
 List<Map<String, Object>> approved(
         @PathVariable Long employeeId,
         @RequestParam String period
 ) {
  return progress.findAll().stream()
          .filter(p -> p.getEmployee().getId().equals(employeeId)
                  && p.getPeriod().equals(period)
                  && p.getApproval() == Approval.APPROVED)
          .map(p -> Map.<String, Object>of(
                  "id", p.getId(),
                  "employeeId", p.getEmployee().getId(),
                  "kpiId", p.getKpi().getId(),
                  "goalId", p.getGoal() != null ? p.getGoal().getId() : 0L,
                  "actualValue", p.getActualValue(),
                  "period", p.getPeriod(),
                  "approval", p.getApproval().name(),
                  "remarks", p.getRemarks(),
                  "reviewComment", p.getReviewComment()
          ))
          .toList();
 }
 @PostMapping("/productivity/employee/{id}/calculate") @PreAuthorize("hasAnyRole('ADMIN','MANAGER')") Api.ScoreResult calculate(@PathVariable Long id,@RequestParam String period){return service.calculate(id,period);}
 @GetMapping("/productivity/employee/{id}") Api.ScoreResult latest(@PathVariable Long id,@RequestParam String period){return service.latest(id,period);}
 @PostMapping("/productivity/scores/{scoreId}/disputes")
 Map<String, Object> dispute(
         Authentication a,
         @PathVariable Long scoreId,
         @Valid @RequestBody Api.DisputeInput r
 ) {
  Dispute d = service.dispute(scoreId, uid(a), r.reason());

  return Map.of(
          "id", d.getId(),
          "scoreId", d.getScore().getId(),
          "raisedBy", d.getRaisedBy().getId(),
          "reason", d.getReason(),
          "status", d.getStatus()
  );
 }
 @PutMapping("/productivity/disputes/{id}/resolve")
 @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
 Map<String, Object> resolve(
         Authentication a,
         @PathVariable Long id,
         @Valid @RequestBody Api.ResolveInput r
 ) {
  Dispute d = service.resolve(id, uid(a), r.resolution());

  Map<String, Object> response = new LinkedHashMap<>();

  response.put("id", d.getId());
  response.put("scoreId", d.getScore().getId());
  response.put("raisedBy", d.getRaisedBy().getId());
  response.put("resolvedBy", d.getResolvedBy().getId());
  response.put("reason", d.getReason());
  response.put("resolution", d.getResolution());
  response.put("status", d.getStatus());
  response.put("resolvedAt", d.getResolvedAt());

  return response;
 }

}
@RestControllerAdvice
class Errors {
 @ExceptionHandler(IllegalArgumentException.class) ResponseEntity<?> bad(IllegalArgumentException e){return ResponseEntity.badRequest().body(Map.of("error",e.getMessage()));}
 @ExceptionHandler(IllegalStateException.class) ResponseEntity<?> conflict(IllegalStateException e){return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error",e.getMessage()));}
}
