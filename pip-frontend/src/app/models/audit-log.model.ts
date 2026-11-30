export interface AuditLog {
  id: number;
  timestamp: string; // Instant ISO
  username: string | null;
  role: string | null;

  httpMethod: string;
  path: string;

  status: number;
  success: boolean;

  durationMs: number;
  ip: string | null;

  requestBody: string | null;
  errorMessage: string | null;
}