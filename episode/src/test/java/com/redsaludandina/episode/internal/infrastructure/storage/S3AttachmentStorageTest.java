package com.redsaludandina.episode.internal.infrastructure.storage;

import static org.assertj.core.api.Assertions.assertThat;

import com.redsaludandina.episode.internal.application.query.UploadLink;
import com.redsaludandina.shared.domain.ClinicalId;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

/** El enlace de subida lleva firmadas las condiciones que S3 debe exigir; firmar no sale a la red. */
class S3AttachmentStorageTest {

    private static final ClinicalId EPISODE = ClinicalId.of("01JZ0000000000000000000001");
    private static final ClinicalId ATTACHMENT = ClinicalId.of("01JZ0000000000000000000002");

    @Test
    void theUploadLinkSignsEncryptionChecksumAndNoOverwrite() {
        try (S3Presigner presigner = S3Presigner.builder().region(Region.US_EAST_1)
                .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create("local", "local")))
                .build()) {
            UploadLink link = new S3AttachmentStorage(presigner, "bucket", "key-arn", Duration.ofMinutes(10))
                    .presignUpload(EPISODE, ATTACHMENT, "00".repeat(32));

            assertThat(link.headers())
                    .containsEntry("if-none-match", List.of("*"))
                    .containsEntry("x-amz-server-side-encryption", List.of("aws:kms"))
                    .containsEntry("x-amz-server-side-encryption-aws-kms-key-id", List.of("key-arn"))
                    .containsEntry("x-amz-checksum-sha256", List.of("AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA="));
            assertThat(link.url().getQuery()).contains("if-none-match");
        }
    }
}
