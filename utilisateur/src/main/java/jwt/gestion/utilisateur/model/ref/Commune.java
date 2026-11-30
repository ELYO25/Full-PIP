package jwt.gestion.utilisateur.model.ref;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "commune", indexes = {
        @Index(name = "idx_commune_code", columnList = "code", unique = true),
        @Index(name = "idx_commune_district", columnList = "district_id")
})
@Getter
@Setter
public class Commune {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String code;

    @Column(nullable = false, length = 150)
    private String nom;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "district_id", nullable = false)
    private District district;
}