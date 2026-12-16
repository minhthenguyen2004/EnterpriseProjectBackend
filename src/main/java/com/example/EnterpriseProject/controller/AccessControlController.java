package com.example.EnterpriseProject.controller;

import com.example.EnterpriseProject.entity.Permission;
import com.example.EnterpriseProject.entity.Role;
import com.example.EnterpriseProject.entity.User;
import com.example.EnterpriseProject.enums.UserStatus;
import com.example.EnterpriseProject.payload.output.APIResponse;
import com.example.EnterpriseProject.repository.PermissionRepository;
import com.example.EnterpriseProject.repository.RoleRepository;
import com.example.EnterpriseProject.repository.UserRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@Tag(name = "Access Control", description = "Endpoints for managing users, roles, and permissions")
@RestController
@RequestMapping("/api/access-control")
public class AccessControlController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PermissionRepository permissionRepository;

    @Autowired
    private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    @Operation(summary = "List all users with their roles")
    @GetMapping("/users")
    public ResponseEntity<?> getAllUsers() {
        List<Map<String, Object>> users = userRepository.findAll().stream().map(u -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", u.getId());
            map.put("cardId", u.getCardId());
            map.put("username", u.getUsername());
            map.put("fullName", u.getFullName());
            map.put("department", u.getDepartment());
            map.put("status", u.getStatus() != null ? u.getStatus().name() : "ACTIVE");
            map.put("roles", u.getRoles().stream().map(r -> r.getRoleName().name()).toList());
            List<String> userPerms = (u.getPermissions() != null && !u.getPermissions().isEmpty())
                    ? u.getPermissions().stream().map(Permission::getCode).toList()
                    : u.getRoles().stream().flatMap(r -> r.getPermissions().stream()).map(Permission::getCode).distinct().toList();
            map.put("permissions", userPerms);
            return map;
        }).toList();
        return ResponseEntity.ok(users);
    }

    @Operation(summary = "Create a new user with a general role (USER, ADMIN, SUPER_ADMIN)")
    @PostMapping("/users")
    public ResponseEntity<?> createUser(@RequestBody Map<String, String> body) {
        String cardId = body.get("cardId");
        String username = body.get("username");
        String password = body.get("password");
        String fullName = body.get("fullName");
        String department = body.get("department");
        String roleStr = body.getOrDefault("role", "ROLE_USER");
        if (!roleStr.startsWith("ROLE_")) {
            roleStr = "ROLE_" + roleStr;
        }

        if (userRepository.existsByUsername(username)) {
            return ResponseEntity.badRequest().body(new APIResponse(false, "Username already exists"));
        }

        User user = new User();
        user.setCardId(cardId);
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setFullName(fullName);
        user.setDepartment(department);
        user.setStatus(UserStatus.ACTIVE);

        com.example.EnterpriseProject.enums.RoleName roleName =
                com.example.EnterpriseProject.enums.RoleName.valueOf(roleStr);
        Role role = roleRepository.findByRoleName(roleName)
                .orElseThrow(() -> new RuntimeException("Role not found: " + roleName));
        user.setRoles(Set.of(role));
        user.setPermissions(new HashSet<>(role.getPermissions()));
        userRepository.save(user);

        return ResponseEntity.ok(new APIResponse(true, "Created user successfully"));
    }

    @Operation(summary = "Update user basic info")
    @PutMapping("/users/{userId}")
    public ResponseEntity<?> updateUserInfo(@PathVariable Long userId, @RequestBody Map<String, String> body) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        if (body.containsKey("fullName")) user.setFullName(body.get("fullName"));
        if (body.containsKey("department")) user.setDepartment(body.get("department"));
        if (body.containsKey("status")) user.setStatus(UserStatus.valueOf(body.get("status")));
        userRepository.save(user);
        return ResponseEntity.ok(new APIResponse(true, "Updated user info successfully"));
    }

    @Operation(summary = "Delete a user account")
    @DeleteMapping("/users/{userId}")
    public ResponseEntity<?> deleteUser(@PathVariable Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        user.getRoles().clear();
        user.getPermissions().clear();
        userRepository.save(user);
        userRepository.delete(user);
        return ResponseEntity.ok(new APIResponse(true, "Deleted user successfully"));
    }

    @Operation(summary = "Assign roles to a user")
    @PutMapping("/users/{userId}/roles")
    public ResponseEntity<?> updateUserRoles(@PathVariable Long userId, @RequestBody List<Long> roleIds) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        Set<Role> roles = new HashSet<>(roleRepository.findAllById(roleIds));
        user.setRoles(roles);
        userRepository.save(user);
        return ResponseEntity.ok(new APIResponse(true, "Updated user roles successfully"));
    }

    @Operation(summary = "Update individual permissions for a user")
    @PutMapping("/users/{userId}/permissions")
    public ResponseEntity<?> updateUserPermissions(@PathVariable Long userId, @RequestBody List<String> permissionCodes) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        Set<Permission> permissions = permissionCodes.stream()
                .map(code -> permissionRepository.findByCode(code).orElse(null))
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        user.setPermissions(permissions);
        userRepository.save(user);
        return ResponseEntity.ok(new APIResponse(true, "Updated user permissions successfully"));
    }

    @Operation(summary = "Toggle user status (ACTIVE/LOCKED)")
    @PatchMapping("/users/{userId}/status")
    public ResponseEntity<?> updateUserStatus(@PathVariable Long userId, @RequestBody Map<String, String> body) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        UserStatus newStatus = UserStatus.valueOf(body.getOrDefault("status", "ACTIVE"));
        user.setStatus(newStatus);
        userRepository.save(user);
        return ResponseEntity.ok(new APIResponse(true, "Updated user status successfully"));
    }

    @Operation(summary = "List all roles with their permissions")
    @GetMapping("/roles")
    public ResponseEntity<?> getAllRoles() {
        List<Map<String, Object>> roles = roleRepository.findAll().stream().map(r -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", r.getId());
            map.put("roleName", r.getRoleName().name());
            map.put("description", r.getDescription());
            map.put("permissions", r.getPermissions().stream().map(Permission::getCode).toList());
            return map;
        }).toList();
        return ResponseEntity.ok(roles);
    }

    @Operation(summary = "Update permissions for a role")
    @PutMapping("/roles/{roleId}/permissions")
    public ResponseEntity<?> updateRolePermissions(@PathVariable Long roleId, @RequestBody List<String> permissionCodes) {
        Role role = roleRepository.findById(roleId)
                .orElseThrow(() -> new RuntimeException("Role not found"));
        Set<Permission> permissions = permissionCodes.stream()
                .map(code -> permissionRepository.findByCode(code).orElse(null))
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        role.setPermissions(permissions);
        roleRepository.save(role);
        return ResponseEntity.ok(new APIResponse(true, "Updated role permissions successfully"));
    }

    @Operation(summary = "List all permissions")
    @GetMapping("/permissions")
    public ResponseEntity<?> getAllPermissions() {
        return ResponseEntity.ok(permissionRepository.findAll());
    }

    @Operation(summary = "Update API endpoint mapping for a permission")
    @PutMapping("/permissions/{permissionId}/mapping")
    public ResponseEntity<?> updatePermissionMapping(@PathVariable Long permissionId, @RequestBody Map<String, String> body) {
        Permission permission = permissionRepository.findById(permissionId)
                .orElseThrow(() -> new RuntimeException("Permission not found"));
        permission.setHttpMethod(body.get("httpMethod"));
        permission.setUrlPattern(body.get("urlPattern"));
        permissionRepository.save(permission);
        return ResponseEntity.ok(new APIResponse(true, "Updated API mapping successfully"));
    }
}

