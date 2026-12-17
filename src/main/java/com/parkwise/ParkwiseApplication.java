package com.parkwise;

import java.net.URI;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class ParkwiseApplication {

  public static void main(String[] args) {
    configureCloudDatabaseFromEnv();
    SpringApplication.run(ParkwiseApplication.class, args);
  }

  /**
   * Normalizes cloud provider DATABASE_URL values (such as Render PostgreSQL
   * postgres:// or postgresql:// URLs) when DB_URL is not explicitly supplied.
   */
  static void configureCloudDatabaseFromEnv() {
    String dbUrl = System.getenv("DB_URL");
    String rawDatabaseUrl = System.getenv("DATABASE_URL");
    if ((dbUrl == null || dbUrl.isBlank()) && rawDatabaseUrl != null && !rawDatabaseUrl.isBlank()) {
      if (rawDatabaseUrl.startsWith("jdbc:")) {
        System.setProperty("spring.datasource.url", rawDatabaseUrl);
        return;
      }
      if (rawDatabaseUrl.startsWith("postgres://") || rawDatabaseUrl.startsWith("postgresql://")
          || rawDatabaseUrl.startsWith("mysql://")) {
        URI uri = URI.create(rawDatabaseUrl);
        String scheme = uri.getScheme().startsWith("postgres") ? "postgresql" : "mysql";
        int port = uri.getPort() > 0 ? uri.getPort() : ("postgresql".equals(scheme) ? 5432 : 3306);
        String query = uri.getQuery() != null ? "?" + uri.getQuery() : "";
        String jdbcUrl = "jdbc:" + scheme + "://" + uri.getHost() + ":" + port + uri.getPath() + query;
        System.setProperty("spring.datasource.url", jdbcUrl);
        if (uri.getUserInfo() != null && uri.getUserInfo().contains(":")) {
          String[] parts = uri.getUserInfo().split(":", 2);
          System.setProperty("spring.datasource.username", parts[0]);
          System.setProperty("spring.datasource.password", parts[1]);
        }
      }
    }
  }
}
