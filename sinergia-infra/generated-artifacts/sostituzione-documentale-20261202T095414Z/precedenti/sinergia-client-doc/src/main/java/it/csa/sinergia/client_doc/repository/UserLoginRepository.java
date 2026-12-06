package it.csa.sinergia.client_doc.repository;

import it.csa.sinergia.client_doc.model.UserLogin;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserLoginRepository extends JpaRepository<UserLogin, UUID> {

    long count(); // conta tutti i login attivi

    Optional<UserLogin> findByUsername(String username);

    void deleteByUserId(String userId);
}
