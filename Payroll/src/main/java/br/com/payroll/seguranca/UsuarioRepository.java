package br.com.payroll.seguranca;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    List<Usuario> findByEmpresaIdOrderByNome(Long empresaId);

    List<Usuario> findAllByOrderByNome();

    @Query("select u from Usuario u where u.ativo = true and u.papel = :papel and (u.empresaId = :empresaId or (u.papel = br.com.payroll.seguranca.Papel.ADMIN and u.empresaId is null))")
    List<Usuario> ativosPorPapel(Papel papel, Long empresaId);

    @Query("select u from Usuario u where u.ativo = true and u.papel = :papel")
    List<Usuario> ativosPorPapelGlobal(Papel papel);

    Optional<Usuario> findFirstByColaboradorIdAndAtivoTrue(Long colaboradorId);

    long countByEmpresaIdAndPapelAndAtivoTrue(Long empresaId, Papel papel);
}
