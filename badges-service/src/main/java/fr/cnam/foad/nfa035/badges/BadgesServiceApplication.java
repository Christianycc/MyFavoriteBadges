package fr.cnam.foad.nfa035.badges;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.info.License;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Main Spring Boot application entry point for the Digital Badge Wallet REST service.
 *
 * Bootstraps the Spring application context, component scanning, auto-configuration,
 * embedded Tomcat server, and OpenAPI/Swagger metadata for CRUD operations on the
 * JSON-backed badge wallet.
 *
 * ============================================================================
 * IMPORTANT - FILE & STREAM I/O NOTE:
 * - This bootstrap class does not perform direct file I/O on startup by itself.
 * - Once running, incoming REST calls to controllers/DAOs will read from and
 *   write/update the backing JSON wallet file on disk according to configured paths.
 * ============================================================================
 */
@OpenAPIDefinition(
        info = @Info(
                title = "Service d'accès au Portefeuille de Badge",
                version = "1.0.0-SNAPSHOT",
                description = "API permettant la manipulation d'entité de type DigitalBadges au sein de notre portefeuille au format JSON (Wallet). " +
                        "<br/>Il s'agit simplement, en termes d'opérations, de réponde aux exigences CRUD (Create, Read, Update, et Delete), ",
                license = @License(name = "Tous droits réservés", url = "https://lecnam.net/"),
                contact = @Contact(name = "Tanguy von Stebut", email = "t.stebut@gmail.com")
        )
)
@SpringBootApplication
public class BadgesServiceApplication {

  /**
   * Application entry point that launches the Spring Boot runtime and embedded web server.
   *
   * @param args command-line arguments passed when starting the application
   */
  public static void main(String[] args) {
    // Starts the Spring container and embedded web server (no direct file writes here)
    SpringApplication.run(BadgesServiceApplication.class, args);
  }

}