package br.com.payroll.seguranca;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class TokenService {

    private final JwtEncoder encoder;
    private final long horas;

    public TokenService(JwtEncoder encoder, @Value("${payroll.jwt.expiracao-horas:10}") long horas) {
        this.encoder = encoder;
        this.horas = horas;
    }

    public String gerar(Usuario u) {
        Instant agora = Instant.now();
        JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
                .issuer("payroll")
                .subject(u.getEmail())
                .issuedAt(agora)
                .expiresAt(agora.plus(horas, ChronoUnit.HOURS))
                .claim("uid", u.getId())
                .claim("nome", u.getNome())
                .claim("papel", u.getPapel().name())
                .claim("roles", List.of(u.getPapel().name()));
        if (u.getEmpresaId() != null) claims.claim("empresaId", u.getEmpresaId());
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims.build())).getTokenValue();
    }
}
