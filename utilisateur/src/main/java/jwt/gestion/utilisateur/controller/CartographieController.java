package jwt.gestion.utilisateur.controller;

import jwt.gestion.utilisateur.service.map.GeoJsonService;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/map")
public class CartographieController {

    private final GeoJsonService geoJsonService;

    public CartographieController(GeoJsonService geoJsonService) {
        this.geoJsonService = geoJsonService;
    }

    @GetMapping("/admin/{admLevel}")
    public ResponseEntity<String> getAdminLayer(@PathVariable String admLevel) {
        String geojson = geoJsonService.loadGeoJson(admLevel);

        return ResponseEntity.ok()
                .contentType(geoJsonService.contentType())
                .cacheControl(CacheControl.maxAge(12, TimeUnit.HOURS).cachePublic())
                .body(geojson);
    }
}