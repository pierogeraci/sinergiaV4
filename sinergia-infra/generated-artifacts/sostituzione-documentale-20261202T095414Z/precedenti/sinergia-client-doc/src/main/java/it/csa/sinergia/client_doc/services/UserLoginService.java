package it.csa.sinergia.client_doc.services;


public interface UserLoginService {

    /** Conta quanti utenti sono loggati */
    long countActive();

    /** Verifica se un utente è già loggato */
    boolean isUserLogged(String username);

    /** Aggiunge un nuovo login */
    void login(String username);

    /** Rimuove il login (logout) */
    void logout(String username);

    /** Verifica se è stato raggiunto il limite massimo di utenti loggati */
    boolean checkUserLoginEligibility(String username);
}
