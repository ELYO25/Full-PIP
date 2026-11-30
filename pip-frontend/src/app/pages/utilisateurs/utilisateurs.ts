// src/app/pages/utilisateurs/utilisateurs.ts
import { CommonModule } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';

import { UserService, type ApiError } from '../../services/user.service';
import { RoleName } from '../../constants/roles';
import { RefResponse } from '../../models/ref.model';
import { UserResponse, UserCreateRequest, UserUpdateRequest } from '../../models/users.model';

type UiMode = 'LIST' | 'CREATE' | 'EDIT' | 'RESET_PASSWORD';

@Component({
  selector: 'app-utilisateurs',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './utilisateurs.html',
  styleUrls: ['./utilisateurs.scss'],
})
export class Utilisateurs {
  private readonly userService = inject(UserService);
  private readonly fb = inject(FormBuilder);

  // state
  readonly loading = signal(false);
  readonly errorMsg = signal<string | null>(null);
  readonly infoMsg = signal<string | null>(null);

  readonly mode = signal<UiMode>('LIST');
  readonly users = signal<UserResponse[]>([]);
  readonly ministeres = signal<RefResponse[]>([]);
  readonly selected = signal<UserResponse | null>(null);

  readonly roles: RoleName[] = ['ADMIN', 'MINISTERE', 'AUDITEUR', 'VISITEUR'];

  // forms
  readonly createForm = this.fb.nonNullable.group({
    username: ['', [Validators.required, Validators.minLength(3)]],
    password: ['', [Validators.required, Validators.minLength(4)]],
    role: ['MINISTERE' as RoleName, [Validators.required]],
    nomComplet: [''],
    email: [''],
    ministereId: [null as number | null],
    enabled: [true],
  });

  readonly editForm = this.fb.nonNullable.group({
    role: ['MINISTERE' as RoleName, [Validators.required]],
    nomComplet: [''],
    email: [''],
    ministereId: [null as number | null],
    enabled: [true],
  });

  readonly resetPwdForm = this.fb.nonNullable.group({
    newPassword: ['', [Validators.required, Validators.minLength(4)]],
  });

  // computed: ministere required if role MINISTERE (front-level check to avoid 400)
  readonly createNeedsMinistere = computed(() => this.createForm.controls.role.value === 'MINISTERE');
  readonly editNeedsMinistere = computed(() => this.editForm.controls.role.value === 'MINISTERE');

  constructor() {
    this.loadInitial();
  }

  // ---------------- LOAD ----------------

  loadInitial(): void {
    this.errorMsg.set(null);
    this.infoMsg.set(null);
    this.loading.set(true);

    // Load users and ministeres (ministeres used only if role MINISTERE)
    this.userService.list().subscribe({
      next: (u) => this.users.set(u ?? []),
      error: (e) => this.setError(e),
    });

    this.userService.listMinisteres().subscribe({
      next: (m) => this.ministeres.set(m ?? []),
      error: (e) => {
        // ministeres not critical for Admin/Auditeur/Visiteur, keep soft
        console.error('ministeres error', e);
      },
      complete: () => this.loading.set(false),
    });
  }

  refreshUsers(): void {
    this.loading.set(true);
    this.userService.list().subscribe({
      next: (u) => this.users.set(u ?? []),
      error: (e) => this.setError(e),
      complete: () => this.loading.set(false),
    });
  }

  // ---------------- NAV ----------------

  openCreate(): void {
    this.clearMessages();
    this.mode.set('CREATE');
    this.selected.set(null);
    this.createForm.reset({
      username: '',
      password: '',
      role: 'MINISTERE',
      nomComplet: '',
      email: '',
      ministereId: null,
      enabled: true,
    });
  }

  openEdit(u: UserResponse): void {
    this.clearMessages();
    this.mode.set('EDIT');
    this.selected.set(u);
    this.editForm.reset({
      role: u.role,
      nomComplet: u.nomComplet ?? '',
      email: u.email ?? '',
      ministereId: u.ministereId ?? null,
      enabled: u.enabled ?? true,
    });
  }

  openResetPassword(u: UserResponse): void {
    this.clearMessages();
    this.mode.set('RESET_PASSWORD');
    this.selected.set(u);
    this.resetPwdForm.reset({ newPassword: '' });
  }

  backToList(): void {
    this.clearMessages();
    this.mode.set('LIST');
    this.selected.set(null);
  }

  // ---------------- ACTIONS ----------------

  submitCreate(): void {
    this.clearMessages();

    if (this.createForm.invalid) {
      this.errorMsg.set('Formulaire invalide (champs requis manquants).');
      this.createForm.markAllAsTouched();
      return;
    }

    const v = this.createForm.getRawValue();
    if (v.role === 'MINISTERE' && (v.ministereId == null || Number.isNaN(v.ministereId))) {
      this.errorMsg.set('ministereId est requis pour le rôle MINISTERE.');
      return;
    }

    const payload: UserCreateRequest = {
      username: v.username,
      password: v.password,
      role: v.role,
      nomComplet: v.nomComplet || null,
      email: v.email || null,
      ministereId: v.role === 'MINISTERE' ? v.ministereId : null,
      enabled: v.enabled ?? true,
    };

    this.loading.set(true);
    this.userService.create(payload).subscribe({
      next: () => {
        this.infoMsg.set('Utilisateur créé.');
        this.backToList();
        this.refreshUsers();
      },
      error: (e) => this.setError(e),
      complete: () => this.loading.set(false),
    });
  }

  submitEdit(): void {
    this.clearMessages();

    const current = this.selected();
    if (!current) {
      this.errorMsg.set('Aucun utilisateur sélectionné.');
      return;
    }

    if (this.editForm.invalid) {
      this.errorMsg.set('Formulaire invalide.');
      this.editForm.markAllAsTouched();
      return;
    }

    const v = this.editForm.getRawValue();
    if (v.role === 'MINISTERE' && (v.ministereId == null || Number.isNaN(v.ministereId))) {
      this.errorMsg.set('ministereId est requis pour le rôle MINISTERE.');
      return;
    }

    const payload: UserUpdateRequest = {
      role: v.role,
      nomComplet: v.nomComplet || null,
      email: v.email || null,
      ministereId: v.role === 'MINISTERE' ? v.ministereId : null,
      enabled: v.enabled ?? current.enabled,
    };

    this.loading.set(true);
    this.userService.update(current.id, payload).subscribe({
      next: () => {
        this.infoMsg.set('Utilisateur mis à jour.');
        this.backToList();
        this.refreshUsers();
      },
      error: (e) => this.setError(e),
      complete: () => this.loading.set(false),
    });
  }

  toggleEnabled(u: UserResponse): void {
    this.clearMessages();
    this.loading.set(true);
    this.userService.setEnabled(u.id, !u.enabled).subscribe({
      next: () => {
        this.infoMsg.set(`Utilisateur ${!u.enabled ? 'activé' : 'désactivé'}.`);
        this.refreshUsers();
      },
      error: (e) => this.setError(e),
      complete: () => this.loading.set(false),
    });
  }

  submitResetPassword(): void {
    this.clearMessages();

    const current = this.selected();
    if (!current) {
      this.errorMsg.set('Aucun utilisateur sélectionné.');
      return;
    }

    if (this.resetPwdForm.invalid) {
      this.errorMsg.set('Mot de passe invalide.');
      this.resetPwdForm.markAllAsTouched();
      return;
    }

    const v = this.resetPwdForm.getRawValue();

    this.loading.set(true);
    this.userService.resetPassword(current.id, { newPassword: v.newPassword }).subscribe({
      next: () => {
        this.infoMsg.set('Mot de passe réinitialisé.');
        this.backToList();
      },
      error: (e) => this.setError(e),
      complete: () => this.loading.set(false),
    });
  }

  deleteUser(u: UserResponse): void {
    this.clearMessages();
    const ok = confirm(`Supprimer l'utilisateur "${u.username}" ?`);
    if (!ok) return;

    this.loading.set(true);
    this.userService.delete(u.id).subscribe({
      next: () => {
        this.infoMsg.set('Utilisateur supprimé.');
        this.refreshUsers();
      },
      error: (e) => this.setError(e),
      complete: () => this.loading.set(false),
    });
  }

  // ---------------- UI helpers ----------------

  ministereLabel(id: number | null | undefined): string {
    if (!id) return '-';
    const m = this.ministeres().find((x) => x.id === id);
    return m?.nom || m?.code || String(id);
  }

  private clearMessages(): void {
    this.errorMsg.set(null);
    this.infoMsg.set(null);
  }

  private setError(e: unknown): void {
    const err = e as ApiError;
    this.errorMsg.set(err?.message || 'Erreur.');
    console.error('API error', e);
  }
}