import { Component, OnInit, inject, ChangeDetectorRef } from '@angular/core';
import { UserService, UserProfile } from '../../services/user';

import { RouterLink } from '@angular/router';
import { CommonModule } from '@angular/common';
import { Store, StoreService } from '../../services/store-service';

@Component({
  selector: 'app-profile',
  standalone: true,
  imports: [RouterLink, CommonModule],
  templateUrl: './profile.html',
  styleUrl: './profile.css'
})
export class ProfileComponent implements OnInit {
  private userService = inject(UserService);
  private storeService = inject(StoreService);
  private cdr = inject(ChangeDetectorRef);

  profile: UserProfile | null = null;
  myStores: Store[] = [];

  ngOnInit(): void {
    // 1. Cargamos los datos del usuario
    this.userService.getMyProfile().subscribe({
      next: (data) => {
        this.profile = data;
        // 2. Si es dueño de tienda, cargamos sus tiendas
        if (data.rol === 'TIENDA' || data.rol === 'ADMIN') {
          this.loadStores();
        }
        this.cdr.detectChanges();
      }
    });
  }

  loadStores() {
    this.storeService.getMyStores().subscribe({
      next: (data) => {
        this.myStores = data;
        this.cdr.detectChanges();
      }
    });
  }
}