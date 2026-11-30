// src/app/models/map.model.ts
export type AdmLevel = 'ADM0' | 'ADM1' | 'ADM2' | 'ADM3' | 'ADM4' ;

export type GeoJsonGeometry =
  | { type: 'Point'; coordinates: [number, number] }
  | { type: 'MultiPoint'; coordinates: [number, number][] }
  | { type: 'LineString'; coordinates: [number, number][] }
  | { type: 'MultiLineString'; coordinates: [number, number][][] }
  | { type: 'Polygon'; coordinates: [number, number][][] }
  | { type: 'MultiPolygon'; coordinates: [number, number][][][] }
  | { type: string; coordinates?: any };

export type GeoJsonFeature<P = Record<string, any>> = {
  type: 'Feature';
  geometry: GeoJsonGeometry;
  properties?: P;
  id?: string | number;
};

export type GeoJsonFeatureCollection<P = Record<string, any>> = {
  type: 'FeatureCollection';
  features: Array<GeoJsonFeature<P>>;
};

export type ProjetMarker = {
  id: number;
  intitule: string;
  ministere?: string | null;
  statut?: string | null;
  cout?: number | null;
  lat: number;
  lng: number;
};