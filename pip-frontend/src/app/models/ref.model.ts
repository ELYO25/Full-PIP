export type RefResponse = {
  id: number;
  code: string;
  nom: string;
  parentId: number | null;
};

export type RefKind = 'MINISTERE' | 'REGION' | 'DISTRICT' | 'COMMUNE';

export interface RefItem {
  id: number;
  code: string;
  nom: string;
  parentId: number | null; // regionId pour district, districtId pour commune, sinon null
}

export interface RefCreateRequest {
  code: string;
  nom: string;
  parentId?: number | null;
}