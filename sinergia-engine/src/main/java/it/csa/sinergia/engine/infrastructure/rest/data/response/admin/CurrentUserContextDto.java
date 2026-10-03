package it.csa.sinergia.engine.infrastructure.rest.data.response.admin;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Contesto applicativo dell'utente autenticato.
 *
 * I dati anagrafici e il profilo vengono sempre risolti dall'IDM applicativo;
 * il JWT identifica soltanto l'utente che sta effettuando la richiesta.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CurrentUserContextDto {
    private User user;
    private Profile activeProfile;
    private Profile defaultProfile;
    private List<Profile> profiles;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class User {
        private String id;
        private String firstName;
        private String lastName;
        private String email;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Profile {
        private String id;
        private String name;
        private String label;
        private String roleName;
        private boolean current;
    }
}