package jwt.gestion.utilisateur.service.map;

import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class GeoJsonService {

    private static final Map<String, String> CACHE = new ConcurrentHashMap<>();

    public String loadGeoJson(String admLevel) {
        if (admLevel == null) throw new IllegalArgumentException("admLevel is required");
        String key = admLevel.toLowerCase().trim();

        if (!key.matches("^adm[0-4]$")) {
            throw new IllegalArgumentException("admLevel must be adm0..adm4");
        }

        return CACHE.computeIfAbsent(key, this::readFileForAdm);
    }

    public MediaType contentType() {
        return MediaType.parseMediaType("application/geo+json");
    }

    private String readFileForAdm(String adm) {
        String filename = switch (adm) {
            case "adm0" -> "geoBoundaries-MDG-ADM0_simplified.geojson";
            case "adm1" -> "geoBoundaries-MDG-ADM1.geojson";
            case "adm2" -> "geoBoundaries-MDG-ADM2.geojson";
            case "adm3" -> "geoBoundaries-MDG-ADM3.geojson";
            case "adm4" -> "geoBoundaries-MDG-ADM4.geojson";
            default -> throw new IllegalArgumentException("Unsupported: " + adm);
        };

        try {
            ClassPathResource res = new ClassPathResource("geojson/" + filename);
            byte[] bytes = res.getInputStream().readAllBytes();
            return new String(bytes, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException("Unable to load geojson: " + filename, e);
        }
    }
}