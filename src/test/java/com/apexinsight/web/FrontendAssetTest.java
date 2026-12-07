package com.apexinsight.web;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertTrue;

class FrontendAssetTest {
    @Test
    void assetsAreModularAndExposeCsrfAndValidationBoundaries() throws IOException {
        assertTrue(resource("/web/app.js").contains("import { api }"));
        assertTrue(resource("/web/api.js").contains("X-ApexInsight-CSRF"));
        assertTrue(resource("/web/validation.js").contains("validatePasswordChange"));
        assertTrue(resource("/web/index.html").contains("type=\"module\""));
    }

    @Test
    void migrationScriptsDocumentInitialSchemaAndJobTitleVersion() throws IOException {
        assertTrue(resource("/db/migrations/V1__initial_schema.sql").contains("CREATE TABLE IF NOT EXISTS users"));
        assertTrue(resource("/db/migrations/V2__add_user_job_title.sql").contains("ADD COLUMN job_title"));
    }

    private static String resource(String name) throws IOException {
        try (var stream = FrontendAssetTest.class.getResourceAsStream(name)) {
            if (stream == null) throw new IOException("Missing test resource: " + name);
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
