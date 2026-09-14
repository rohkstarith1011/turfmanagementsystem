import { Component, OnInit } from '@angular/core';
import { User } from '../../../services/user/user';
import { UserResponseDTO } from '../../../models/user.model';

@Component({
  selector: 'app-user-list',
  standalone: false,
  templateUrl: './user-list.html',
  styleUrl: './user-list.css',
})
export class UserList implements OnInit {
  users: UserResponseDTO[] = [];
  loading = true;
  errorMessage = '';
  successMessage = '';

  constructor(private userService: User) {}

  ngOnInit(): void {
    this.loadUsers();
  }

  loadUsers(): void {
    this.loading = true;
    this.userService.getAllUsers().subscribe({
      next: (data) => {
        this.users = data;
        this.loading = false;
      },
      error: (err) => {
        this.errorMessage = 'Failed to load users.';
        this.loading = false;
      }
    });
  }

  deactivateUser(userId: string): void {
    this.userService.deactivateUser(userId).subscribe({
      next: () => {
        this.successMessage = 'User deactivated successfully.';
        this.loadUsers();
      },
      error: (err) => {
        this.errorMessage = 'Failed to deactivate user.';
      }
    });
  }
}
