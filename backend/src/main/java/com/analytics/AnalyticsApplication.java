package com.analytics;

import com.analytics.config.SshTunnelInitializer;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableCaching
@EnableAsync
public class AnalyticsApplication {
    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(AnalyticsApplication.class);
        // Open the SSH tunnel (if enabled) BEFORE the DataSource bean is initialized.
        app.addInitializers(new SshTunnelInitializer());
        app.run(args);
    }
}
