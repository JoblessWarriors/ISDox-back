package com.isdox.back;

import com.isdox.back.domain.Institution;
import com.isdox.back.repository.InstitutionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

@SpringBootTest
@AutoConfigureMockMvc
public abstract class BaseIntegrationTest {

    @Autowired
    protected InstitutionRepository institutionRepository;

    @MockitoBean
    protected JavaMailSender javaMailSender;

    protected Institution testInstitution;

    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15-alpine");

    static GenericContainer<?> minio = new GenericContainer<>(DockerImageName.parse("minio/minio:latest"))
            .withExposedPorts(9000)
            .withEnv("MINIO_ROOT_USER", "minioadmin")
            .withEnv("MINIO_ROOT_PASSWORD", "minioadmin")
            .withCommand("server /data");

    static {
        postgres.start();
        minio.start();
    }

    @DynamicPropertySource
    static void minioProperties(DynamicPropertyRegistry registry) {
        registry.add("storage.s3.endpoint", () -> "http://" + minio.getHost() + ":" + minio.getMappedPort(9000));
        registry.add("storage.s3.access-key", () -> "minioadmin");
        registry.add("storage.s3.secret-key", () -> "minioadmin");
        registry.add("storage.s3.region", () -> "us-east-1");
        registry.add("storage.s3.docs-bucket", () -> "isdox-documents");
        registry.add("storage.s3.avatar-bucket", () -> "isdox-avatars");
        registry.add("storage.s3.avatar-public-url", () -> "http://" + minio.getHost() + ":" + minio.getMappedPort(9000) + "/isdox-avatars");
    }

    @BeforeEach
    void setUpTestInstitution() {
        if (institutionRepository.findByName("Test Institution").isEmpty()) {
            final Institution institution = Institution.builder()
                    .name("Test Institution")
                    .cif("TEST-CIF")
                    .isActive(true)
                    .build();
            testInstitution = institutionRepository.save(institution);
        } else {
            testInstitution = institutionRepository.findByName("Test Institution").get();
        }
    }
}
