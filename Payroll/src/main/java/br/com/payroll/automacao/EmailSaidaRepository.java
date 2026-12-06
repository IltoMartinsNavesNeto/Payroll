package br.com.payroll.automacao;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EmailSaidaRepository extends JpaRepository<EmailSaida, Long> {
    List<EmailSaida> findTop50ByStatusInOrderById(List<String> status);
}
