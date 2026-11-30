import { Component, OnInit } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { catchError, of } from 'rxjs';
import { AuthService } from './services/auth.service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet],
  templateUrl: './app.html',
  styleUrl: './app.scss',
})
export class App implements OnInit {
  constructor(private auth: AuthService) {}

  ngOnInit(): void {
    // Si token déjà stocké => sync role/username depuis backend
    if (this.auth.snapshot.accessToken) {
      this.auth
        .me()
        .pipe(
          catchError(() => {
            // Token invalide => logout propre
            this.auth.logout();
            return of(null);
          })
        )
        .subscribe();
    }
  }
}