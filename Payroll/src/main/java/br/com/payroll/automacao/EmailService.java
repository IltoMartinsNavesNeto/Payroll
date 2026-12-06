package br.com.payroll.automacao;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/** Fila de e-mails: as automações enfileiram e a rotina ENVIAR_EMAILS envia (se houver SMTP). */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final EmailSaidaRepository repo;
    private final ObjectProvider<JavaMailSender> mailSender;
    private final String host;
    private final String remetente;

    public EmailService(EmailSaidaRepository repo, ObjectProvider<JavaMailSender> mailSender,
                        @Value("${spring.mail.host:}") String host, @Value("${payroll.mail.remetente}") String remetente) {
        this.repo = repo;
        this.mailSender = mailSender;
        this.host = host;
        this.remetente = remetente;
    }

    public boolean configurado() {
        return host != null && !host.isBlank() && mailSender.getIfAvailable() != null;
    }

    public void enfileirar(String para, String assunto, String corpo) {
        EmailSaida e = new EmailSaida();
        e.setPara(para);
        e.setAssunto(assunto == null || assunto.length() <= 200 ? assunto : assunto.substring(0, 200));
        e.setCorpo(corpo);
        repo.save(e);
    }

    public String enviarPendentes() {
        if (!configurado()) return "SMTP não configurado: e-mails mantidos na fila.";
        JavaMailSender sender = mailSender.getObject();
        int ok = 0, erro = 0;
        for (EmailSaida e : repo.findTop50ByStatusInOrderById(List.of("PENDENTE", "ERRO"))) {
            if (e.getTentativas() >= 3) {
                e.setStatus("FALHOU");
                continue;
            }
            e.setTentativas(e.getTentativas() + 1);
            try {
                SimpleMailMessage m = new SimpleMailMessage();
                m.setFrom(remetente);
                m.setTo(e.getPara().split("[,;]"));
                m.setSubject(e.getAssunto());
                m.setText(e.getCorpo());
                sender.send(m);
                e.setStatus("ENVIADO");
                e.setEnviadoEm(LocalDateTime.now());
                ok++;
            } catch (RuntimeException ex) {
                log.warn("Falha ao enviar e-mail {}: {}", e.getId(), ex.getMessage());
                e.setStatus("ERRO");
                e.setErro(ex.getMessage());
                erro++;
            }
        }
        return ok + " enviado(s), " + erro + " com erro.";
    }
}
