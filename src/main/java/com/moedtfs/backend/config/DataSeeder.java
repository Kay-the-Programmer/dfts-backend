package com.moedtfs.backend.config;

import com.moedtfs.backend.entity.*;
import com.moedtfs.backend.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final OfficeRepository officeRepository;
    private final PermissionRepository permissionRepository;
    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final CaseTypeRepository caseTypeRepository;
    private final WorkflowTemplateRepository workflowTemplateRepository;
    private final FileRepository fileRepository;
    private final CaseRepository caseRepository;
    private final PasswordEncoder passwordEncoder;

    private record TestUserSeed(String id, String name, String email, String officeId) {}

    @Override
    public void run(String... args) throws Exception {
        if (officeRepository.count() == 0) {
            bulkSeed();
        }
        // Always-run pass: ensures named test users exist for every listed office,
        // even on databases that were seeded before this set was added.
        ensureOfficeTestUsers();
    }

    private void bulkSeed() {
        // 1. Permissions
        List<String> permissionStrings = Arrays.asList(
                "admin:view", "users:manage", "roles:manage", "offices:manage", "files:register", "cases:create",
                "cases:send", "cases:receive", "cases:approve", "cases:reject", "cases:comment", "cases:share",
                "workflows:manage", "casetypes:manage", "access_requests:manage"
        );
        List<Permission> permissions = permissionStrings.stream()
                .map(p -> Permission.builder().permission(p).build())
                .collect(Collectors.toList());
        permissionRepository.saveAll(permissions);

        // 2. Roles
        Role adminRole = Role.builder().id("role-admin").name("System Administrator").permissions(new HashSet<>(permissions)).build();
        Role clerkRole = Role.builder().id("role-clerk").name("Office Clerk").permissions(
                permissions.stream().filter(p -> Arrays.asList("files:register", "cases:create", "cases:send", "cases:receive", "cases:comment", "cases:share")
                        .contains(p.getPermission())).collect(Collectors.toSet())
        ).build();
        Role directorRole = Role.builder().id("role-director").name("Director").permissions(
                permissions.stream().filter(p -> Arrays.asList("files:register", "cases:create", "cases:send", "cases:receive", "cases:approve", "cases:reject", "cases:comment", "cases:share")
                        .contains(p.getPermission())).collect(Collectors.toSet())
        ).build();
        roleRepository.saveAll(Arrays.asList(adminRole, clerkRole, directorRole));

        // 3. Offices
        List<Office> offices = Arrays.asList(
                Office.builder().id("ministry-hq").name("Ministry of Education").build(),
                Office.builder().id("minister").name("Office of the Minister").parentId("ministry-hq").build(),
                Office.builder().id("ps-admin").name("Permanent Secretary Administration (A)").parentId("minister").build(),
                Office.builder().id("ps-es").name("Permanent Secretary Educational Services (Es)").parentId("minister").build(),
                Office.builder().id("dir-hr").name("Directorate of Human Resources management and Administration").parentId("ps-admin").build(),
                Office.builder().id("dir-planning").name("Directorate of Planning").parentId("ps-admin").build(),
                Office.builder().id("dir-data").name("Directorate of Data management and information").parentId("ps-admin").build(),
                Office.builder().id("dir-finance").name("Directorate of Finance").parentId("ps-admin").build(),
                Office.builder().id("regional-office").name("Regional Office South").parentId("ministry-hq").build()
        );
        officeRepository.saveAll(offices);

        // 4. Users
        String encodedPassword = passwordEncoder.encode("password");
        User adminUser = User.builder().id("user-admin").name("Kanyanta Pythias").email("admin@gov.zm").password(encodedPassword).officeId("ministry-hq").roles(Set.of(adminRole)).build();
        User ministerUser = User.builder().id("user-minister").name("Hon. Minister").email("minister@gov.zm").password(encodedPassword).officeId("minister").roles(Set.of(directorRole)).build();
        User clerkUser = User.builder().id("user-clerk-fin1").name("Mary Zulu").email("m.zulu@gov.zm").password(encodedPassword).officeId("dir-finance").roles(Set.of(clerkRole)).build();
        User testUserA = User.builder().id("user-test-hq").name("HQ Test User").email("hq.test@gov.zm").password(encodedPassword).officeId("ministry-hq").roles(Set.of(clerkRole)).build();
        User testUserB = User.builder().id("user-test-regional").name("Regional Test User").email("regional.test@gov.zm").password(encodedPassword).officeId("regional-office").roles(Set.of(directorRole)).build();
        userRepository.saveAll(Arrays.asList(adminUser, ministerUser, clerkUser, testUserA, testUserB));

        // 5. Case Types
        CaseType budgetType = CaseType.builder().id("ct-budget").name("Budgetary Approval").description("Workflows related to financial approvals.").build();
        CaseType hrType = CaseType.builder().id("ct-hr").name("Human Resources").description("Workflows for HR processes.").build();
        caseTypeRepository.saveAll(Arrays.asList(budgetType, hrType));

        // 6. Workflow Templates
        WorkflowTemplate budgetTemplate = WorkflowTemplate.builder().id("wt-budget-approval").name("Standard Budget Approval Process").caseTypeId("ct-budget").build();
        workflowTemplateRepository.save(budgetTemplate);

        // 7. Files
        FileEntity file1 = FileEntity.builder().id("F2025-001").title("National Budget Proposal 2026").subject("All cases related to the national budget.").originatingOfficeId("dir-finance").createdAt(LocalDateTime.now().minusDays(15)).tags(Arrays.asList("budget", "finance")).build();
        fileRepository.save(file1);

        // 8. Cases
        CaseEntity case1 = CaseEntity.builder().id("C001").fileId("F2025-001").caseNumber("F2025-001/C1").title("Initial Budget Review").details("<h3>National Budget Proposal - Fiscal Year 2026</h3>").originatingOfficeId("dir-finance").currentOfficeId("dir-finance").status(CaseEntity.CaseStatus.IN_TRAY).createdAt(LocalDateTime.now().minusDays(15)).build();
        caseRepository.save(case1);

        System.out.println("Database seeding completed successfully!");
    }

    /**
     * Adds one named director-role user per office listed in the testing flow, skipping
     * any users that already exist. Safe to run repeatedly — does not modify existing
     * users or other data.
     */
    private void ensureOfficeTestUsers() {
        Role directorRole = roleRepository.findById("role-director").orElse(null);
        if (directorRole == null) {
            // Roles not seeded yet — nothing to do on this pass.
            return;
        }

        String encodedPassword = passwordEncoder.encode("password");

        List<TestUserSeed> testUsers = List.of(
                new TestUserSeed("user-office-minister", "Hon. Charles Mwila", "minister.office@moe.gov.zm", "minister"),
                new TestUserSeed("user-office-ps-admin", "Mrs. Margaret Banda", "ps.admin@moe.gov.zm", "ps-admin"),
                new TestUserSeed("user-office-ps-es", "Dr. Joseph Phiri", "ps.es@moe.gov.zm", "ps-es"),
                new TestUserSeed("user-office-dir-hr", "Mrs. Grace Tembo", "dir.hr@moe.gov.zm", "dir-hr"),
                new TestUserSeed("user-office-dir-planning", "Mr. Daniel Mwanza", "dir.planning@moe.gov.zm", "dir-planning"),
                new TestUserSeed("user-office-dir-data", "Mr. Brian Sinkala", "dir.data@moe.gov.zm", "dir-data"),
                new TestUserSeed("user-office-dir-finance", "Mrs. Janet Lungu", "dir.finance@moe.gov.zm", "dir-finance")
        );

        int created = 0;
        for (TestUserSeed seed : testUsers) {
            if (userRepository.existsById(seed.id())) continue;
            if (userRepository.findByEmail(seed.email()).isPresent()) continue;

            User user = User.builder()
                    .id(seed.id())
                    .name(seed.name())
                    .email(seed.email())
                    .password(encodedPassword)
                    .officeId(seed.officeId())
                    .roles(Set.of(directorRole))
                    .build();
            userRepository.save(user);
            created++;
        }

        if (created > 0) {
            System.out.println("Seeded " + created + " per-office test user(s).");
        }
    }
}
