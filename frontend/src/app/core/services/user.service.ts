import { Injectable, inject } from "@angular/core";
import { HttpClient } from "@angular/common/http";
import { Observable } from "rxjs";
import { ApiResponse } from "../models";
import { CreateStaffUserRequest, CreateUserRequest, UpdateCurrentUserProfileRequest, UpdateUserRequest, User, UserResponse, UserRole } from "../models";
import { environment } from '../../../environments/environment';

@Injectable({
    providedIn: 'root'
})

export class UserApiService {
    private http = inject(HttpClient);
    private apiUrl = `${environment.apiUrl}/users`;

    // GET all users
    getUsers(): Observable<User[]>{
        return this.http.get<User[]>(this.apiUrl)
    }

    //GET 1 user by id
    getUser(id: string): Observable<User>{
        return this.http.get<User>(`${this.apiUrl}/${id}`);
    }

    getCurrentUser(): Observable<ApiResponse<UserResponse>> {
        return this.http.get<ApiResponse<UserResponse>>(`${this.apiUrl}/me`);
    }

    updateCurrentUser(request: UpdateCurrentUserProfileRequest): Observable<ApiResponse<UserResponse>> {
        return this.http.put<ApiResponse<UserResponse>>(`${this.apiUrl}/me`, request);
    }

    uploadCurrentUserAvatar(file: File): Observable<ApiResponse<UserResponse>> {
        const formData = new FormData();
        formData.append('file', file);
        return this.http.post<ApiResponse<UserResponse>>(`${this.apiUrl}/me/avatar`, formData);
    }

    //POST create user
    createUser(user: CreateUserRequest):Observable<ApiResponse<User>>{
        return this.http.post<ApiResponse<User>>(this.apiUrl, user);
    }

    createStaffUser(user: CreateStaffUserRequest): Observable<ApiResponse<User>> {
        return this.http.post<ApiResponse<User>>(`${environment.apiUrl}/admin/users`, user);
    }

    updateUserRole(id: string, role: UserRole): Observable<ApiResponse<UserRole>> {
        return this.http.patch<ApiResponse<UserRole>>(
            `${environment.apiUrl}/admin/users/${id}/role`,
            { role },
        );
    }

    //PUT update user
    updateUser(id: string, user: UpdateUserRequest): Observable<ApiResponse<User>>{
        return this.http.put<ApiResponse<User>>(`${this.apiUrl}/${id}`, user);
    }

    //DELETE user
    deleteUser(id: string): Observable<ApiResponse<void>>{
        return this.http.delete<ApiResponse<void>>(`${this.apiUrl}/${id}`);
    }

    updateUserStatus(id: string, status: 'ACTIVE' | 'INACTIVE'): Observable<ApiResponse<User>> {
        return this.http.patch<ApiResponse<User>>(`${this.apiUrl}/${id}/status`, { status });
    }
}

