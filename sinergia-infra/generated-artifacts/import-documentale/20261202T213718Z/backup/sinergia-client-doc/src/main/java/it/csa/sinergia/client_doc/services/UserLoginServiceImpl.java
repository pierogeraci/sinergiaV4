package it.csa.sinergia.client_doc.services;


import it.csa.sinergia.client_doc.model.UserLogin;
import it.csa.sinergia.client_doc.repository.UserLoginRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class UserLoginServiceImpl implements UserLoginService {

    @Value("${keycloak.max-sessions}")
    private int maxSessions;

    private final UserLoginRepository repo;

    public UserLoginServiceImpl(UserLoginRepository repo) {
        this.repo = repo;
    }

    @Override
    public long countActive() {
        return repo.count();
    }

    @Override
    public boolean isUserLogged(String username) {
        return repo.findByUsername(username).isPresent();
    }

    @Override
    @Transactional
    public void login(String username) {
        if (isUserLogged(username)) {
            return;
        }
        repo.save(new UserLogin(UUID.randomUUID().toString(), username));

    }

    @Override
    @Transactional
    public void logout(String username) {
        repo.findByUsername(username).ifPresent(userLogin -> repo.deleteByUserId(userLogin.getUserId()));
    }

    @Override
    public boolean checkUserLoginEligibility(String username) {
        return isUserLogged(username) || countActive() < maxSessions;
    }
}
