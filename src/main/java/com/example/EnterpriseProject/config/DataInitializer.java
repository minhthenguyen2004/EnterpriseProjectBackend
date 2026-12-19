package com.example.EnterpriseProject.config;

import com.example.EnterpriseProject.entity.*;
import com.example.EnterpriseProject.repository.MachineStatusRepository;
import com.example.EnterpriseProject.repository.PermissionRepository;
import com.example.EnterpriseProject.repository.RoleRepository;
import com.example.EnterpriseProject.repository.UserRepository;
import com.example.EnterpriseProject.enums.RoleName;
import com.example.EnterpriseProject.enums.UserStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.*;

@Configuration
public class DataInitializer {

    private static final Logger logger = LoggerFactory.getLogger(DataInitializer.class);

    private static final String[] FIRST_NAMES = {
            "Nguyễn", "Trần", "Lê", "Phạm", "Hoàng", "Huỳnh", "Phan", "Vũ",
            "Võ", "Đặng", "Bùi", "Đỗ", "Hồ", "Ngô", "Dương", "Lý"
    };

    private static final String[] MIDDLE_NAMES = {
            "Văn", "Thị", "Đức", "Minh", "Quang", "Hải", "Thanh", "Ngọc",
            "Xuân", "Thành", "Hữu", "Gia", "Bảo", "Tuấn", "Hồng", "Khánh"
    };

    private static final String[] LAST_NAMES = {
            "An", "Bình", "Cường", "Dũng", "Dương", "Giang", "Hà", "Hải",
            "Hiếu", "Hoàng", "Hùng", "Huy", "Khoa", "Khánh", "Linh", "Long",
            "Mai", "Minh", "Nam", "Nghĩa", "Phong", "Phúc", "Quân", "Quang",
            "Sơn", "Tâm", "Thắng", "Thảo", "Thịnh", "Trang", "Trung", "Tuấn",
            "Tùng", "Vinh", "Vy", "Yến"
    };

    private static final String[] DEPARTMENTS = {
            "Phòng Kỹ Thuật", "Phòng Kinh Doanh", "Phòng Kế Toán",
            "Phòng Nhân Sự", "Phòng Marketing", "Phòng Chăm Sóc Khách Hàng"
    };

    @Bean
    public CommandLineRunner initData(RoleRepository roleRepository,
                                      PermissionRepository permissionRepository,
                                      UserRepository userRepository,
                                      MachineStatusRepository machineStatusRepository,
                                      PasswordEncoder passwordEncoder
                                      ) {
        return args -> {
            // 1. Initialize default roles
            List<Role> defaultRoles = List.of(
                    new Role(RoleName.ROLE_SUPER_ADMIN, "Siêu quản trị viên hệ thống (Toàn quyền + tạo tài khoản & phân quyền)"),
                    new Role(RoleName.ROLE_ADMIN, "Quản trị viên hệ thống (Xem, Thêm, Sửa, Xóa, Điều khiển)"),
                    new Role(RoleName.ROLE_USER, "Người dùng hệ thống (Chủ yếu quyền Xem)")
            );

            for (Role role : defaultRoles) {
                if (!roleRepository.existsByRoleName(role.getRoleName())) {
                    roleRepository.save(role);
                    logger.info("Create role: {}", role.getRoleName());
                }
            }

            Role superAdminRole = roleRepository.findByRoleName(RoleName.ROLE_SUPER_ADMIN).orElse(null);
            Role adminRole = roleRepository.findByRoleName(RoleName.ROLE_ADMIN).orElse(null);
            Role userRole = roleRepository.findByRoleName(RoleName.ROLE_USER).orElse(null);

            // 1.1. Initialize default permissions
            List<Permission> defaultPermissions = List.of(
                    new Permission("AUTOLINE_MGMT:VIEW", "AUTOLINE_MGMT", "Xem quản lý dây chuyền tự động", "GET", "/api/autoline/**"),
                    new Permission("MACHINE_STATUS:VIEW", "MACHINE_STATUS", "Xem trạng thái máy", "GET", "/api/machine-status/**"),
                    new Permission("MACHINE_STATUS:UPDATE", "MACHINE_STATUS", "Cập nhật trạng thái máy", "PUT", "/api/machine-status/**"),
                    new Permission("AUTOLINE_CONTROL:VIEW", "AUTOLINE_CONTROL", "Xem điều khiển dây chuyền", "GET", "/api/autoline-control/**"),
                    new Permission("AUTOLINE_OPS:VIEW", "AUTOLINE_OPS", "Tra cứu thao tác dây chuyền", "GET", "/api/autoline-operations/**"),
                    new Permission("CARRIER:VIEW", "CARRIER", "Xem cấu hình & trạng thái khay", "GET", "/api/carriers/**"),
                    new Permission("CARRIER:CREATE", "CARRIER", "Thêm cấu hình khay", "POST", "/api/carriers/configs"),
                    new Permission("CARRIER:UPDATE", "CARRIER", "Sửa/Kiểm tra/Khóa khay", "PUT", "/api/carriers/**"),
                    new Permission("CARRIER:UNLOCK", "CARRIER", "Mở khóa khay", "POST", "/api/carriers/*/unlock"),
                    new Permission("CARRIER:DELETE", "CARRIER", "Xóa cấu hình khay", "DELETE", "/api/carriers/configs/*"),
                    new Permission("MACHINE_CONFIG:VIEW", "MACHINE_CONFIG", "Xem cấu hình máy", "GET", "/api/machine-configs/**"),
                    new Permission("MACHINE_CONFIG:CREATE", "MACHINE_CONFIG", "Thêm cấu hình máy", "POST", "/api/machine-configs/**"),
                    new Permission("MACHINE_CONFIG:UPDATE", "MACHINE_CONFIG", "Sửa cấu hình máy", "PUT", "/api/machine-configs/**"),
                    new Permission("MACHINE_CONFIG:DELETE", "MACHINE_CONFIG", "Xóa cấu hình máy", "DELETE", "/api/machine-configs/**"),
                    new Permission("API_LOG:VIEW", "API_LOG", "Xem lịch sử gọi API", "GET", "/api/api-request-logs/**"),
                    new Permission("ACCESS_CONTROL:VIEW", "SYSTEM", "Xem phân quyền hệ thống", "GET", "/api/access-control/**"),
                    new Permission("USER:CREATE", "SYSTEM", "Tạo tài khoản mới", "POST", "/api/access-control/users"),
                    new Permission("USER:ASSIGN_ROLE", "SYSTEM", "Phân quyền người dùng", "PUT", "/api/access-control/users/*/roles"),
                    new Permission("ROLE:UPDATE", "SYSTEM", "Bật/tắt quyền theo vai trò", "PUT", "/api/access-control/roles/*/permissions")
            );

            for (Permission perm : defaultPermissions) {
                if (!permissionRepository.existsByCode(perm.getCode())) {
                    permissionRepository.save(perm);
                }
            }

            List<Permission> allPerms = permissionRepository.findAll();
            if (userRole != null && userRole.getPermissions().isEmpty()) {
                userRole.setPermissions(allPerms.stream()
                        .filter(p -> p.getCode().endsWith(":VIEW"))
                        .collect(java.util.stream.Collectors.toSet()));
                roleRepository.save(userRole);
            }
            if (adminRole != null && adminRole.getPermissions().isEmpty()) {
                adminRole.setPermissions(allPerms.stream()
                        .filter(p -> !p.getModule().equals("SYSTEM"))
                        .collect(java.util.stream.Collectors.toSet()));
                roleRepository.save(adminRole);
            }
            if (superAdminRole != null && superAdminRole.getPermissions().isEmpty()) {
                superAdminRole.setPermissions(new HashSet<>(allPerms));
                roleRepository.save(superAdminRole);
            }

            String defaultEncodedPassword = passwordEncoder.encode("12345678");

            // 2. Initialize 2 core accounts (CARD001 = SUPER_ADMIN, CARD004 = USER)
            createTestUser(userRepository, defaultEncodedPassword,
                    "CARD001", "admin", "Nguyễn Quản Trị", "admin@example.com", "Ban Quản Trị",
                    superAdminRole != null ? Set.of(superAdminRole) : Set.of());

            createTestUser(userRepository, defaultEncodedPassword,
                    "CARD004", "user", "Phạm Người Dùng", "user@example.com", "Khách Hàng",
                    userRole != null ? Set.of(userRole) : Set.of());
        };
    }


    private void generate100MockUsers(UserRepository userRepository,
                                      String defaultEncodedPassword,
                                      Role superAdminRole,
                                      Role adminRole,
                                      Role userRole) {
        List<User> mockUsers = new ArrayList<>();
        int userIndex = 1;

        // 5 Admin accounts (admin01 -> admin05, CARD101 -> CARD105)
        for (int i = 1; i <= 5; i++, userIndex++) {
            String cardId = String.format("CARD%03d", 100 + userIndex);
            String username = String.format("admin%02d", i);
            mockUsers.add(buildMockUser(userIndex, cardId, username, "Ban Giám Đốc",
                    adminRole != null ? Set.of(adminRole) : Set.of(), defaultEncodedPassword));
        }

        // 30 User accounts (user01 -> user30, CARD171 -> CARD200)
        for (int i = 1; i <= 30; i++, userIndex++) {
            String cardId = String.format("CARD%03d", 100 + userIndex);
            String username = String.format("user%02d", i);
            mockUsers.add(buildMockUser(userIndex, cardId, username, "Khách Hàng",
                    userRole != null ? Set.of(userRole) : Set.of(), defaultEncodedPassword));
        }

        List<User> toSave = mockUsers.stream()
                .filter(u -> !userRepository.existsByUsername(u.getUsername()) && !userRepository.existsByCardId(u.getCardId()))
                .toList();

        if (!toSave.isEmpty()) {
            userRepository.saveAll(toSave);
            logger.info(">>> Successfully generated and saved {} mock accounts (CARD101 -> CARD200)", toSave.size());
        }
    }


    private User buildMockUser(int index,
                               String cardId,
                               String username,
                               String department,
                               Set<Role> roles,
                               String encodedPassword) {
        String firstName = FIRST_NAMES[(index * 7) % FIRST_NAMES.length];
        String middleName = MIDDLE_NAMES[(index * 3) % MIDDLE_NAMES.length];
        String lastName = LAST_NAMES[(index * 11) % LAST_NAMES.length];
        String fullName = firstName + " " + middleName + " " + lastName;

        String email = username + "@example.com";
        UserStatus status = (index % 20 == 0) ? UserStatus.INACTIVE : UserStatus.ACTIVE;

        User user = new User();
        user.setCardId(cardId);
        user.setUsername(username);
        user.setPassword(encodedPassword);
        user.setFullName(fullName);
        user.setEmail(email);
        user.setDepartment(department);
        user.setStatus(status);
        user.setRoles(new HashSet<>(roles));

        return user;
    }

    private void createTestUser(UserRepository userRepository,
                                String encodedPassword,
                                String cardId,
                                String username,
                                String fullName,
                                String email,
                                String department,
                                Set<Role> roles) {
        if (!userRepository.existsByCardId(cardId) && !userRepository.existsByUsername(username)) {
            User user = new User();
            user.setCardId(cardId);
            user.setUsername(username);
            user.setPassword(encodedPassword);
            user.setFullName(fullName);
            user.setEmail(email);
            user.setDepartment(department);
            user.setStatus(UserStatus.ACTIVE);
            user.setRoles(new HashSet<>(roles));
            Set<Permission> rolePerms = new HashSet<>();
            for (Role r : roles) {
                if (r.getPermissions() != null) {
                    rolePerms.addAll(r.getPermissions());
                }
            }
            user.setPermissions(rolePerms);
            userRepository.save(user);
        }
    }
}
