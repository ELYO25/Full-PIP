// src/app/pages/cartographie/cartographie.component.ts
import { CommonModule } from '@angular/common';
import { Component, OnDestroy, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { LeafletModule } from '@bluehalo/ngx-leaflet';
import * as L from 'leaflet';
import { Subject, takeUntil } from 'rxjs';

import { MapService } from '../../services/map.service';
import { API } from '../../constants/api.endpoints';
import type { AdmLevel, GeoJsonFeatureCollection } from '../../models/map.model';

// Ajuste si ton projet.model.ts a déjà ces types.
// Ici on mappe seulement ce qu’on utilise (localisation + champs affichés).
type ProjetListResponse = {
  id: number;
  intitule: string;
  statut?: string | null;
  coutPrevisionnel?: number | null;
  ministereNom?: string | null;
  ministere?: { libelle?: string | null } | null;
  localisation?: { latitude?: number | null; longitude?: number | null } | null;
};

@Component({
  selector: 'app-cartographie',
  standalone: true,
  imports: [CommonModule, FormsModule, LeafletModule],
  templateUrl: './cartographie.html',
  styleUrls: ['./cartographie.scss'],
})
export class Cartographie implements OnInit, OnDestroy {
  private readonly destroy$ = new Subject<void>();

  levels: AdmLevel[] = ['ADM0', 'ADM1', 'ADM2', 'ADM3', 'ADM4'];
  selectedLevel: AdmLevel = 'ADM1';

  loadingAdmin = false;
  loadingProjets = false;
  errorAdmin: string | null = null;
  errorProjets: string | null = null;

  // Map config
  options: L.MapOptions = {
    center: L.latLng(-18.9, 47.5),
    zoom: 6,
    layers: [
      L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
        maxZoom: 19,
        attribution: '&copy; OpenStreetMap contributors',
      }),
    ],
  };

  layers: L.Layer[] = [];
  fitBounds?: L.LatLngBounds;

  levelLabels: Record<AdmLevel, string> = {
    ADM0: 'Vue generale',
    ADM1: 'Régions',
    ADM2: 'Districts',
    ADM3: 'Communes',
    ADM4: 'Fokontany',
  };


  private selectedZoneId: number | null = null;
  private selectedZoneName: string | null = null;
  private map?: L.Map;
  private readonly baseTiles = this.options.layers![0] as L.TileLayer;
  private adminLayer?: L.GeoJSON;
  private readonly markers = L.layerGroup();

  private readonly defaultIcon = L.icon({
    iconUrl: 'assets/geojson/marker-icon.png',
    iconRetinaUrl: 'assets/geojson/marker-icon-2x.png',
    shadowUrl: 'assets/geojson/marker-shadow.png',
    iconSize: [25, 41],
    iconAnchor: [12, 41],
    popupAnchor: [1, -34],
    shadowSize: [41, 41],
  });

  private levelToQueryKey(level: AdmLevel): 'regionId' | 'districtId' | 'communeId' | null {
  switch (level) {
    case 'ADM1': return 'regionId';
    case 'ADM2': return 'districtId';
    case 'ADM3': return 'communeId';
    default: return null;
  }
}

  constructor(private mapSvc: MapService, private http: HttpClient) {}

  ngOnInit(): void {
    (L.Marker.prototype as any).options.icon = this.defaultIcon;
    this.layers = [this.baseTiles, this.markers];
    this.loadAdmin(this.selectedLevel);
    this.loadProjets();
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  onLevelChange(lv: AdmLevel) {
    this.selectedLevel = lv;
    this.loadAdmin(lv);
  }

  reloadAll() {
    this.selectedZoneId = null;
    this.selectedZoneName = null;

    this.loadAdmin(this.selectedLevel);
    this.loadProjets();
  }

  onMapReady(map: L.Map) {
    this.map = map;

    setTimeout(() => this.map?.invalidateSize(), 0);

    // Click sur le fond (pas sur une feature) => reset filtre
    this.map.on('click', () => {
      if (this.selectedZoneId != null) {
        this.selectedZoneId = null;
        this.selectedZoneName = null;
        this.loadProjets();
      }
    });
  }

  private loadAdmin(level: AdmLevel) {
    this.loadingAdmin = true;
    this.errorAdmin = null;

    this.mapSvc
      .getAdminGeo(level)
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (fc) => {
          this.applyAdminLayer(fc);
          this.loadingAdmin = false;
        },
        error: (err: unknown) => {
          this.loadingAdmin = false;
          this.errorAdmin = this.httpErrorToMessage(err, 'Impossible de charger la couche administrative.');
          // garde la carte utilisable même sans couche admin
        },
      });
  }

private applyAdminLayer(fc: GeoJsonFeatureCollection) {
  // remove old admin layer
  if (this.adminLayer) {
    const i = this.layers.indexOf(this.adminLayer);
    if (i >= 0) this.layers.splice(i, 1);
    this.adminLayer.remove();
  }

  // helper: extract readable name + numeric id (if exists)
  const getZoneName = (p: any): string => {
    return (
      p.shapeName ??
      p.NAME_4 ??
      p.NAME_3 ??
      p.NAME_2 ??
      p.NAME_1 ??
      p.NAME ??
      'Zone'
    );
  };

  const getZoneId = (p: any): number | null => {
    // try many common keys (GeoJSON varies)
    const candidate =
      p.id ??
      p.ID ??
      p.OBJECTID ??
      p.objectid ??
      p.gid ??
      p.ID_0 ??
      p.ID_1 ??
      p.ID_2 ??
      p.ID_3 ??
      p.ID_4 ??
      p.ADM0_ID ??
      p.ADM1_ID ??
      p.ADM2_ID ??
      p.ADM3_ID ??
      p.ADM4_ID ??
      null;

    const n = Number(candidate);
    return Number.isFinite(n) ? n : null;
  };

  this.adminLayer = L.geoJSON(fc as any, {
    style: () => ({ weight: 1, opacity: 1, fillOpacity: 0.08 }),
    onEachFeature: (feat, layer) => {
      const p: any = (feat as any).properties || {};
      const name = getZoneName(p);
      const zoneId = getZoneId(p);

      layer.bindPopup(`<b>${this.escapeHtml(String(name))}</b>`);

      // Click -> (optional) filter projects by selected admin area if we can extract an id
      layer.on('click', (e: any) => {
        // empêche le click de remonter au map.on('click')
        e?.originalEvent?.stopPropagation?.();

        const zoneId = getZoneId(p);
        this.selectedZoneName = String(name);
        this.selectedZoneId = zoneId;

        if (this.selectedZoneId != null) {
          this.loadProjets();
        }
      });

      // UX: highlight on hover
      layer.on('mouseover', () => {
        (layer as any).setStyle?.({ weight: 2, fillOpacity: 0.15 });
      });
      layer.on('mouseout', () => {
        (layer as any).setStyle?.({ weight: 1, fillOpacity: 0.08 });
      });
    },
  });

  // insert under markers (keep tiles at 0)
  this.layers.splice(1, 0, this.adminLayer);

  const b = this.adminLayer.getBounds();
  if (b.isValid()) this.fitBounds = b;
}

  private loadProjets() {
    this.markers.clearLayers();
    this.loadingProjets = true;
    this.errorProjets = null;
    // base URL
    let url = `${API.projets}`;

    // option: filtrer par zone si on a un id et un niveau compatible
    const key = this.levelToQueryKey(this.selectedLevel);
    if (key && this.selectedZoneId != null) {
      url += `?${key}=${this.selectedZoneId}`;
    }

    this.http.get<ProjetListResponse[]>(url).pipe(takeUntil(this.destroy$)).subscribe({
      next: (rows) => {
        const pts: L.LatLngExpression[] = [];
        let skippedNoCoords = 0;
        let skippedOutOfMG = 0;
        let swappedFixed = 0;

        const inMG = (la: number, lo: number) => la >= -27 && la <= -10 && lo >= 42 && lo <= 52;

        // debug utile: voir le shape réel du payload
        if (rows?.length) console.log('PROJETS[0]=', rows[0]);

        for (const p of rows ?? []) {
          // ✅ extraction coords robuste (ton backend ne renvoie peut-être pas "localisation")
          const lat =
            (p as any)?.localisation?.latitude ??
            (p as any)?.localisation?.lat ??
            (p as any)?.latitude ??
            (p as any)?.lat ??
            (p as any)?.coord?.latitude ??
            (p as any)?.coord?.lat ??
            null;

          const lng =
            (p as any)?.localisation?.longitude ??
            (p as any)?.localisation?.lng ??
            (p as any)?.longitude ??
            (p as any)?.lng ??
            (p as any)?.coord?.longitude ??
            (p as any)?.coord?.lng ??
            null;

          const latN = Number(lat);
          const lngN = Number(lng);

          // filtre coords invalides
          if (!Number.isFinite(latN) || !Number.isFinite(lngN)) {
            skippedNoCoords++;
            continue;
          }

          // ✅ auto-correction si inversion lat/lng (cas fréquent)
          let finalLat = latN;
          let finalLng = lngN;

          if (!inMG(finalLat, finalLng) && inMG(finalLng, finalLat)) {
            console.warn('Coords inversées, correction auto:', (p as any).id, { lat: latN, lng: lngN });
            finalLat = lngN;
            finalLng = latN;
            swappedFixed++;
          }

          // garde-fou Madagascar
          if (!inMG(finalLat, finalLng)) {
            console.warn('Coordonnées hors Madagascar (skip):', (p as any).id, finalLat, finalLng);
            skippedOutOfMG++;
            continue;
          }

          const ministere =
            (p as any).ministereNom ??
            (p as any).ministere?.libelle ??
            (p as any).ministere?.nom ??
            null;

          const cout =
            (p as any).coutPrevisionnel ??
            (p as any).budgetInitial ??
            null;

          const popup = `
            <div style="min-width:220px">
              <b>${this.escapeHtml(String((p as any).intitule ?? 'Projet'))}</b><br/>
              <small>Ministère: ${this.escapeHtml(String(ministere ?? '-'))}</small><br/>
              <small>Statut: ${this.escapeHtml(String((p as any).statut ?? '-'))}</small><br/>
              <small>Coût: ${cout ?? '-'}</small><br/>
              <hr style="margin:6px 0"/>
              <a href="/projets/${(p as any).id}" target="_blank" rel="noopener">Ouvrir fiche projet</a>
            </div>
          `;

          const m = L.marker([finalLat, finalLng], { icon: this.defaultIcon }).bindPopup(popup);
          this.markers.addLayer(m);
          pts.push([finalLat, finalLng]);
        }

        // si on a des markers -> zoom dessus
        if (pts.length) {
          this.fitBounds = L.latLngBounds(pts).pad(0.15);
        }

        // message utile si aucun marker
        if (!pts.length) {
          this.errorProjets =
            skippedNoCoords > 0
              ? `Aucun projet avec coordonnées. (${skippedNoCoords} projet(s) sans latitude/longitude)`
              : 'Aucun projet à afficher sur la carte.';
        } else if (swappedFixed > 0 || skippedOutOfMG > 0) {
          // info non bloquante (tu peux enlever si tu veux)
          console.info(`Cartographie: swapped=${swappedFixed}, outOfMG=${skippedOutOfMG}`);
        }

        this.loadingProjets = false;
      },
      
      error: (err) => {
        this.loadingProjets = false;
        this.errorProjets = this.httpErrorToMessage(err, 'Impossible de charger les projets.');
      },
    });
  }

  private httpErrorToMessage(err: unknown, fallback: string): string {
    if (err instanceof HttpErrorResponse) {
      const code = err.status;
      const msg = (err.error && (err.error.message || err.error.error)) ? (err.error.message || err.error.error) : err.message;
      return `[${code}] ${msg || fallback}`;
    }
    return fallback;
  }

  private escapeHtml(s: string): string {
    return s
      .replaceAll('&', '&amp;')
      .replaceAll('<', '&lt;')
      .replaceAll('>', '&gt;')
      .replaceAll('"', '&quot;')
      .replaceAll("'", '&#039;');
  }
}