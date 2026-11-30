package jwt.gestion.utilisateur.service.ref;

import jwt.gestion.utilisateur.dto.ref.RefCreateRequest;
import jwt.gestion.utilisateur.dto.ref.RefResponse;
import jwt.gestion.utilisateur.exception.BadRequestException;
import jwt.gestion.utilisateur.exception.NotFoundException;
import jwt.gestion.utilisateur.model.ref.*;
import jwt.gestion.utilisateur.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class ReferentielService {

    private final MinistereRepository ministereRepository;
    private final RegionRepository regionRepository;
    private final DistrictRepository districtRepository;
    private final CommuneRepository communeRepository;

    public ReferentielService(MinistereRepository ministereRepository,
                              RegionRepository regionRepository,
                              DistrictRepository districtRepository,
                              CommuneRepository communeRepository) {
        this.ministereRepository = ministereRepository;
        this.regionRepository = regionRepository;
        this.districtRepository = districtRepository;
        this.communeRepository = communeRepository;
    }

    // ---------- Ministere ----------
    public List<RefResponse> listMinisteres() {
        return ministereRepository.findAll().stream()
                .map(m -> RefResponse.builder().id(m.getId()).code(m.getCode()).nom(m.getNom()).build())
                .toList();
    }

    public RefResponse createMinistere(RefCreateRequest req) {
        if (ministereRepository.existsByCode(req.getCode())) throw new BadRequestException("Ministere code already exists");
        Ministere m = new Ministere();
        m.setCode(req.getCode().trim());
        m.setNom(req.getNom().trim());
        ministereRepository.save(m);
        return RefResponse.builder().id(m.getId()).code(m.getCode()).nom(m.getNom()).build();
    }

    public RefResponse updateMinistere(Long id, RefCreateRequest req) {
        Ministere m = ministereRepository.findById(id).orElseThrow(() -> new NotFoundException("Ministere not found"));
        m.setCode(req.getCode().trim());
        m.setNom(req.getNom().trim());
        return RefResponse.builder().id(m.getId()).code(m.getCode()).nom(m.getNom()).build();
    }

    public void deleteMinistere(Long id) {
        if (!ministereRepository.existsById(id)) throw new NotFoundException("Ministere not found");
        ministereRepository.deleteById(id);
    }

    // ---------- Region ----------
    public List<RefResponse> listRegions() {
        return regionRepository.findAll().stream()
                .map(r -> RefResponse.builder().id(r.getId()).code(r.getCode()).nom(r.getNom()).build())
                .toList();
    }

    public RefResponse createRegion(RefCreateRequest req) {
        if (regionRepository.existsByCode(req.getCode())) throw new BadRequestException("Region code already exists");
        Region r = new Region();
        r.setCode(req.getCode().trim());
        r.setNom(req.getNom().trim());
        regionRepository.save(r);
        return RefResponse.builder().id(r.getId()).code(r.getCode()).nom(r.getNom()).build();
    }

    public RefResponse updateRegion(Long id, RefCreateRequest req) {
        Region r = regionRepository.findById(id).orElseThrow(() -> new NotFoundException("Region not found"));
        r.setCode(req.getCode().trim());
        r.setNom(req.getNom().trim());
        return RefResponse.builder().id(r.getId()).code(r.getCode()).nom(r.getNom()).build();
    }

    public void deleteRegion(Long id) {
        if (!regionRepository.existsById(id)) throw new NotFoundException("Region not found");
        regionRepository.deleteById(id);
    }

    // ---------- District ----------
    public List<RefResponse> listDistricts(Long regionId) {
        List<District> list = (regionId == null) ? districtRepository.findAll() : districtRepository.findByRegionId(regionId);
        return list.stream()
                .map(d -> RefResponse.builder()
                        .id(d.getId()).code(d.getCode()).nom(d.getNom())
                        .parentId(d.getRegion().getId())
                        .build())
                .toList();
    }

    public RefResponse createDistrict(RefCreateRequest req) {
        if (req.getParentId() == null) throw new BadRequestException("parentId (regionId) is required for district");
        if (districtRepository.existsByCode(req.getCode())) throw new BadRequestException("District code already exists");

        Region region = regionRepository.findById(req.getParentId())
                .orElseThrow(() -> new NotFoundException("Region not found"));

        District d = new District();
        d.setCode(req.getCode().trim());
        d.setNom(req.getNom().trim());
        d.setRegion(region);
        districtRepository.save(d);

        return RefResponse.builder().id(d.getId()).code(d.getCode()).nom(d.getNom()).parentId(region.getId()).build();
    }

    public RefResponse updateDistrict(Long id, RefCreateRequest req) {
        District d = districtRepository.findById(id).orElseThrow(() -> new NotFoundException("District not found"));
        d.setCode(req.getCode().trim());
        d.setNom(req.getNom().trim());

        if (req.getParentId() != null) {
            Region region = regionRepository.findById(req.getParentId())
                    .orElseThrow(() -> new NotFoundException("Region not found"));
            d.setRegion(region);
        }

        return RefResponse.builder().id(d.getId()).code(d.getCode()).nom(d.getNom()).parentId(d.getRegion().getId()).build();
    }

    public void deleteDistrict(Long id) {
        if (!districtRepository.existsById(id)) throw new NotFoundException("District not found");
        districtRepository.deleteById(id);
    }

    // ---------- Commune ----------
    public List<RefResponse> listCommunes(Long districtId) {
        List<Commune> list = (districtId == null) ? communeRepository.findAll() : communeRepository.findByDistrictId(districtId);
        return list.stream()
                .map(c -> RefResponse.builder()
                        .id(c.getId()).code(c.getCode()).nom(c.getNom())
                        .parentId(c.getDistrict().getId())
                        .build())
                .toList();
    }

    public RefResponse createCommune(RefCreateRequest req) {
        if (req.getParentId() == null) throw new BadRequestException("parentId (districtId) is required for commune");
        if (communeRepository.existsByCode(req.getCode())) throw new BadRequestException("Commune code already exists");

        District district = districtRepository.findById(req.getParentId())
                .orElseThrow(() -> new NotFoundException("District not found"));

        Commune c = new Commune();
        c.setCode(req.getCode().trim());
        c.setNom(req.getNom().trim());
        c.setDistrict(district);
        communeRepository.save(c);

        return RefResponse.builder().id(c.getId()).code(c.getCode()).nom(c.getNom()).parentId(district.getId()).build();
    }

    public RefResponse updateCommune(Long id, RefCreateRequest req) {
        Commune c = communeRepository.findById(id).orElseThrow(() -> new NotFoundException("Commune not found"));
        c.setCode(req.getCode().trim());
        c.setNom(req.getNom().trim());

        if (req.getParentId() != null) {
            District d = districtRepository.findById(req.getParentId())
                    .orElseThrow(() -> new NotFoundException("District not found"));
            c.setDistrict(d);
        }

        return RefResponse.builder().id(c.getId()).code(c.getCode()).nom(c.getNom()).parentId(c.getDistrict().getId()).build();
    }

    public void deleteCommune(Long id) {
        if (!communeRepository.existsById(id)) throw new NotFoundException("Commune not found");
        communeRepository.deleteById(id);
    }
}