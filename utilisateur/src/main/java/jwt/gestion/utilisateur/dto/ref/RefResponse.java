package jwt.gestion.utilisateur.dto.ref;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class RefResponse {
    private Long id;
    private String code;
    private String nom;
    private Long parentId; // regionId pour district, districtId pour commune (sinon null)
}