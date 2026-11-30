package com.salvo.salvo_api.repositories;

import com.salvo.salvo_api.domain.usuario.PerfilUsuario;
import com.salvo.salvo_api.entities.Usuario;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    @EntityGraph(attributePaths = {"oficina"})
    Optional<Usuario> findByAuthUserId(UUID authUserId);
    @EntityGraph(attributePaths = {"oficina"})
    Optional<Usuario> findByEmailIgnoreCase(String email);

    @EntityGraph(attributePaths = {"oficina"})
    List<Usuario> findByOficinaIdAndAtivoTrue(Long oficinaId);

    boolean existsByEmail(String email);
}
