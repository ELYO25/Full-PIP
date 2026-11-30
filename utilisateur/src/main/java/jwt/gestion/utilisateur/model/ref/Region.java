package jwt.gestion.utilisateur.model.ref;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "region", indexes = {
        @Index(name = "idx_region_code", columnList = "code", unique = true)
})
@Getter
@Setter
public class Region {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String code; // si tu veux mapper avec ADM1/2 etc

    @Column(nullable = false, length = 150)
    private String nom;
}