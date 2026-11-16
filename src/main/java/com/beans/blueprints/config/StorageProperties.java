package com.beans.blueprints.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/** Binds app.storage.* from application.properties, so the upload folder is configurable, not hard-coded. */
@Configuration
@ConfigurationProperties(prefix = "app.storage")
public class StorageProperties {

    private String uploadDir = "uploads";

    public String getUploadDir() {
        return uploadDir;
    }

    public void setUploadDir(String uploadDir) {
        this.uploadDir = uploadDir;
    }
}
