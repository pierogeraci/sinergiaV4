package it.csa.sinergia.client_doc.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import javax.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "user_login", schema = "sinergia_user_manager")
public class UserLogin {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "user_id", nullable = false, unique = true)
    private String userId;

    @Column(name = "username", nullable = false, unique = true)
    private String username;

    @CreationTimestamp
    @Column(name = "login_at", nullable = false, updatable = false, columnDefinition = "timestamptz")
    private Instant loginAt;

    public UserLogin(String userId, String username) { this.userId = userId; this.username = username; }
}
