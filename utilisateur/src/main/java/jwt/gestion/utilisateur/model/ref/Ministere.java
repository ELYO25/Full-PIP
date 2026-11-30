package jwt.gestion.utilisateur.model.ref;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "ministere", indexes = {
        @Index(name = "idx_ministere_code", columnList = "code", unique = true)
})
@Getter
@Setter
public class Ministere {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String code; // ex: "MEF"

    @Column(nullable = false, length = 150)
    private String nom;
}