package com.E2P.Exchange.backend.repository;

import com.E2P.Exchange.backend.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;


@Repository
public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> { // ¡AÑADE ESTA INTERFAZ!

    // Spring Data JPA automáticamente generará la implementación para este método
    Optional<User> findByEmail(String email);

    // Si necesitas buscar por RUT, también puedes añadir
    Optional<User> findByRut(String rut);

}
