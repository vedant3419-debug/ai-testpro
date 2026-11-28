package com.aitestpro.backend.project;

import com.aitestpro.backend.dto.project.CreateProjectRequest;
import com.aitestpro.backend.dto.project.PermanentDeleteProjectRequest;
import com.aitestpro.backend.dto.project.ProjectResponse;
import com.aitestpro.backend.dto.project.ProjectVerifyResponse;
import com.aitestpro.backend.dto.project.SoftDeleteProjectRequest;
import com.aitestpro.backend.dto.project.UpdateProjectRequest;
import com.aitestpro.backend.domain.enums.ProjectType;
import com.aitestpro.backend.domain.enums.UserRole;
import com.aitestpro.backend.dto.user.CreateUserRequest;
import com.aitestpro.backend.dto.user.UserResponse;
import com.aitestpro.backend.repository.ProjectRepository;
import com.aitestpro.backend.security.UserPrincipal;
import com.aitestpro.backend.service.ProjectService;
import com.aitestpro.backend.service.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * TC001–TC009, TC012 — Project CRUD against isolated MySQL database ai_testpro_test.
 * Requires local MySQL; uses DB_USERNAME / DB_PASSWORD env vars (same as main app).
 */
@SpringBootTest
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ProjectCrudIntegrationTest {

    @Autowired
    private ProjectService projectService;

    @Autowired
    private UserService userService;

    @Autowired
    private ProjectRepository projectRepository;

    private static Long userId;
    private static Long projectId;
    private static final String PROJECT_NAME = "CRUD-Demo-Project-" + System.currentTimeMillis();

    @BeforeEach
    void ensureUser() {
        if (userId == null) {
            CreateUserRequest req = new CreateUserRequest();
            req.setUsername("crud_demo_" + System.currentTimeMillis());
            req.setEmail("crud_demo_" + System.currentTimeMillis() + "@example.com");
            req.setPassword("TestPass123!");
            req.setFullName("CRUD Demo User");
            req.setRole(UserRole.QA_TESTER);
            UserResponse user = userService.create(req);
            userId = user.getId();
        }
        UserPrincipal principal = new UserPrincipal(userService.findUser(userId));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }

    @AfterEach
    void clearAuth() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @Order(1)
    void tc001_createProjectAndVerifyMysql() {
        CreateProjectRequest request = new CreateProjectRequest();
        request.setName(PROJECT_NAME);
        request.setDescription("Integration test project");
        request.setProjectType(ProjectType.WEBSITE);
        request.setWebsiteUrl("https://example.com");
        request.setCreatedByUserId(userId);

        ProjectResponse created = projectService.create(request);
        projectId = created.getId();

        assertNotNull(projectId);
        assertTrue(projectRepository.findById(projectId).isPresent());
        ProjectVerifyResponse verify = projectService.verifyInDatabase(projectId);
        assertTrue(verify.isExists());
        assertEquals("ACTIVE", verify.getDeletionStatus());
        assertEquals(PROJECT_NAME, verify.getRecord().getName());
    }

    @Test
    @Order(2)
    void tc002_fetchSavedProject() {
        ProjectResponse fetched = projectService.getById(projectId);
        assertEquals(PROJECT_NAME, fetched.getName());
        assertFalse(fetched.isDeleted());
    }

    @Test
    @Order(3)
    void tc003_updateProjectNamePersists() {
        String updatedName = PROJECT_NAME + "-Updated";
        UpdateProjectRequest request = new UpdateProjectRequest();
        request.setName(updatedName);
        request.setDescription("Updated description");
        request.setProjectType(ProjectType.WEBSITE);
        request.setWebsiteUrl("https://example.com/app");

        ProjectResponse updated = projectService.update(projectId, request);
        assertEquals(updatedName, updated.getName());

        ProjectVerifyResponse verify = projectService.verifyInDatabase(projectId);
        assertEquals(updatedName, verify.getRecord().getName());
    }

    @Test
    @Order(4)
    void tc004_softDeleteHidesFromActive() {
        SoftDeleteProjectRequest request = new SoftDeleteProjectRequest();
        request.setDeletedByUserId(userId);
        projectService.softDelete(projectId, request);

        assertThrows(Exception.class, () -> projectService.getById(projectId));
        assertTrue(projectService.listAll().stream().noneMatch(p -> p.getId().equals(projectId)));
        ProjectVerifyResponse verify = projectService.verifyInDatabase(projectId);
        assertTrue(verify.isExists());
        assertEquals("SOFT_DELETED", verify.getDeletionStatus());
    }

    @Test
    @Order(5)
    void tc005_fetchFromRecycleBin() {
        assertTrue(projectService.listDeleted().stream().anyMatch(p -> p.getId().equals(projectId)));
    }

    @Test
    @Order(6)
    void tc006_restoreMakesActive() {
        ProjectResponse restored = projectService.restore(projectId);
        assertFalse(restored.isDeleted());
        assertEquals(projectId, projectService.getById(projectId).getId());
    }

    @Test
    @Order(7)
    void tc007_softDeleteAgain() {
        SoftDeleteProjectRequest request = new SoftDeleteProjectRequest();
        request.setDeletedByUserId(userId);
        projectService.softDelete(projectId, request);
        assertEquals("SOFT_DELETED", projectService.verifyInDatabase(projectId).getDeletionStatus());
    }

    @Test
    @Order(8)
    void tc008_permanentDeleteAfterConfirmation() {
        ProjectResponse deleted = projectService.listDeleted().stream()
                .filter(p -> p.getId().equals(projectId))
                .findFirst()
                .orElseThrow();

        PermanentDeleteProjectRequest request = new PermanentDeleteProjectRequest();
        request.setConfirmedByUserId(userId);
        request.setConfirmName(deleted.getName());
        request.setConfirmCascade(true);

        assertTrue(projectService.permanentDelete(projectId, request));
        assertFalse(projectRepository.findById(projectId).isPresent());
        // Repeated permanent delete must not throw (idempotent)
        assertFalse(projectService.permanentDelete(projectId, request));
    }

    @Test
    @Order(9)
    void tc009_deletedCannotBeFetched() {
        ProjectVerifyResponse verify = projectService.verifyInDatabase(projectId);
        assertFalse(verify.isExists());
        assertEquals("ABSENT", verify.getDeletionStatus());
        assertThrows(Exception.class, () -> projectService.getById(projectId));
    }

    @Test
    @Order(10)
    void tc012_invalidInputRejected() {
        CreateProjectRequest bad = new CreateProjectRequest();
        bad.setName(" ");
        bad.setCreatedByUserId(userId);
        // Validation normally happens at controller; service still rejects empty after trim via unique/blank rules.
        // Use invalid URL to prove DB is untouched for a clear business rule.
        CreateProjectRequest invalidUrl = new CreateProjectRequest();
        invalidUrl.setName("Invalid-URL-" + System.currentTimeMillis());
        invalidUrl.setProjectType(ProjectType.WEBSITE);
        invalidUrl.setWebsiteUrl("ftp://not-allowed.example");
        invalidUrl.setCreatedByUserId(userId);

        long before = projectRepository.count();
        assertThrows(Exception.class, () -> projectService.create(invalidUrl));
        assertEquals(before, projectRepository.count());
    }
}
