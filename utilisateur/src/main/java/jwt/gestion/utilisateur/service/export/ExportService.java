package jwt.gestion.utilisateur.service.export;

import jwt.gestion.utilisateur.model.projet.Projet;
import jwt.gestion.utilisateur.repository.ProjetRepository;
import jwt.gestion.utilisateur.service.scope.ScopeService;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ExportService {

    private final ProjetRepository projetRepository;
    private final ScopeService scopeService;

    public ExportService(ProjetRepository projetRepository, ScopeService scopeService) {
        this.projetRepository = projetRepository;
        this.scopeService = scopeService;
    }

    /** CSV UTF-8 (avec BOM pour Excel Windows). */
    public byte[] exportProjetsCsvBytes() {
        List<Projet> projets = scopeService.filterProjetsForCurrentUser(projetRepository.findAll());

        StringBuilder sb = new StringBuilder();
        sb.append("id;intitule;statut;budgetInitial;ministere;region;district;commune;latitude;longitude\n");

        for (Projet p : projets) {
            sb.append(csv(p.getId())).append(';')
              .append(csv(p.getIntitule())).append(';')
              .append(csv(p.getStatut() != null ? p.getStatut().name() : null)).append(';')
              .append(csv(p.getBudgetInitial())).append(';')
              .append(csv(p.getMinistere() != null ? p.getMinistere().getNom() : null)).append(';')
              .append(csv(p.getRegion() != null ? p.getRegion().getNom() : null)).append(';')
              .append(csv(p.getDistrict() != null ? p.getDistrict().getNom() : null)).append(';')
              .append(csv(p.getCommune() != null ? p.getCommune().getNom() : null)).append(';')
              .append(csv(p.getLatitude())).append(';')
              .append(csv(p.getLongitude()))
              .append('\n');
        }

        // BOM UTF-8 pour Excel Windows
        byte[] bom = new byte[]{(byte)0xEF, (byte)0xBB, (byte)0xBF};
        byte[] body = sb.toString().getBytes(StandardCharsets.UTF_8);

        byte[] out = new byte[bom.length + body.length];
        System.arraycopy(bom, 0, out, 0, bom.length);
        System.arraycopy(body, 0, out, bom.length, body.length);
        return out;
    }

    public byte[] exportProjetsXlsx() {
        List<Projet> projets = scopeService.filterProjetsForCurrentUser(projetRepository.findAll());

        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            Sheet sh = wb.createSheet("Projets");

            // Header style
            CellStyle headerStyle = wb.createCellStyle();
            Font f = wb.createFont();
            f.setBold(true);
            headerStyle.setFont(f);

            String[] headers = {
                    "ID", "Intitulé", "Statut", "Budget initial",
                    "Ministère", "Région", "District", "Commune",
                    "Latitude", "Longitude"
            };

            Row hr = sh.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                Cell c = hr.createCell(i);
                c.setCellValue(headers[i]);
                c.setCellStyle(headerStyle);
            }

            int r = 1;
            for (Projet p : projets) {
                Row row = sh.createRow(r++);
                int c = 0;

                // ID (vide si null)
                if (p.getId() != null) row.createCell(c).setCellValue(p.getId());
                c++;

                row.createCell(c++).setCellValue(nvl(p.getIntitule()));
                row.createCell(c++).setCellValue(p.getStatut() == null ? "" : p.getStatut().name());

                if (p.getBudgetInitial() != null) row.createCell(c).setCellValue(p.getBudgetInitial());
                c++;

                row.createCell(c++).setCellValue(p.getMinistere() != null ? nvl(p.getMinistere().getNom()) : "");
                row.createCell(c++).setCellValue(p.getRegion() != null ? nvl(p.getRegion().getNom()) : "");
                row.createCell(c++).setCellValue(p.getDistrict() != null ? nvl(p.getDistrict().getNom()) : "");
                row.createCell(c++).setCellValue(p.getCommune() != null ? nvl(p.getCommune().getNom()) : "");

                if (p.getLatitude() != null) row.createCell(c).setCellValue(p.getLatitude());
                c++;

                if (p.getLongitude() != null) row.createCell(c).setCellValue(p.getLongitude());
            }

            for (int i = 0; i < headers.length; i++) sh.autoSizeColumn(i);

            wb.write(bos);
            return bos.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Excel export failed", e);
        }
    }

    /**
     * CSV avec séparateur ';' :
     * - supprime CR/LF
     * - remplace ';' par ','
     */
    private String csv(Object o) {
        if (o == null) return "";
        String s = String.valueOf(o);
        s = s.replace("\r", " ").replace("\n", " ").trim();
        s = s.replace(";", ",");
        return s;
    }

    private String nvl(String s) {
        return s == null ? "" : s;
    }
}