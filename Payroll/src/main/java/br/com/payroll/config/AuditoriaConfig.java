package br.com.payroll.config;

import br.com.payroll.seguranca.ContextoSeguranca;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;

import java.util.Optional;

@Configuration
public class AuditoriaConfig {

    @Bean
    AuditorAware<String> auditor(ContextoSeguranca ctx) {
        return () -> Optional.of(ctx.login());
    }
}
