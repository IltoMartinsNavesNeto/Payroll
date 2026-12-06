package br.com.payroll;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;

import java.nio.file.Path;

/**
 * Sobe a aplicação com um PostgreSQL embutido (sem instalar nada e sem tocar em bancos reais).
 * Os dados ficam em ./target/pgdata-dev e sobrevivem entre execuções até um "mvn clean".
 *
 * <pre>mvn spring-boot:test-run</pre>
 * Login: admin@payroll.local / Admin@12345 (sobrescreva com PAYROLL_ADMIN_SENHA).
 */
public class PayrollDev {

    public static void main(String[] args) throws Exception {
        System.setProperty("spring.devtools.restart.enabled", "false");
        Path dados = Path.of("target", "pgdata-dev").toAbsolutePath();
        EmbeddedPostgres pg = EmbeddedPostgres.builder()
                .setDataDirectory(dados)
                .setCleanDataDirectory(false)
                .setPort(54329)
                .start();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                pg.close();
            } catch (Exception ignored) {
            }
        }));
        System.setProperty("spring.datasource.url", pg.getJdbcUrl("postgres", "postgres"));
        System.setProperty("spring.datasource.username", "postgres");
        System.setProperty("spring.datasource.password", "postgres");
        if (System.getenv("PAYROLL_ADMIN_SENHA") == null) System.setProperty("payroll.admin.senha", "Admin@12345");
        PayrollApplication.main(args);
    }
}
