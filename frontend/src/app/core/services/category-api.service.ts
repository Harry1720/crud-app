import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { ApiResponse, Category, CategoryRequest } from '../models';
import { environment } from '../../../environments/environment';

@Injectable({ providedIn: 'root' })
export class CategoryApiService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${environment.apiUrl}/categories`;

  importCategories(file: File): Observable<ApiResponse<{ importedCount: number; errors: string[] }>> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http.post<ApiResponse<{ importedCount: number; errors: string[] }>>(`${this.apiUrl}/import`, formData);
  }

  getCategories(): Observable<Category[]> {
    return this.http.get<Category[]>(`${this.apiUrl}/manage`);
  }

  getActiveCategories(): Observable<Category[]> {
    return this.http.get<Category[]>(this.apiUrl);
  }

  createCategory(request: CategoryRequest, file?: File): Observable<ApiResponse<Category>> {
    const formData = new FormData();
    formData.append('name', request.name);
    formData.append('description', request.description);
    if (file) formData.append('file', file);
    return this.http.post<ApiResponse<Category>>(this.apiUrl, formData);
  }

  updateCategory(id: number, request: CategoryRequest): Observable<ApiResponse<Category>> {
    return this.http.put<ApiResponse<Category>>(`${this.apiUrl}/${id}`, request);
  }

  deactivateCategory(id: number): Observable<ApiResponse<Category>> {
    return this.http.patch<ApiResponse<Category>>(`${this.apiUrl}/${id}/status`, {
      status: 'INACTIVE',
    });
  }

  activateCategory(id: number): Observable<ApiResponse<Category>> {
    return this.http.patch<ApiResponse<Category>>(`${this.apiUrl}/${id}/status`, {
      status: 'ACTIVE',
    });
  }

  softDeleteCategory(id: number): Observable<ApiResponse<Category>> {
    return this.http.delete<ApiResponse<Category>>(`${this.apiUrl}/${id}`);
  }

  restoreCategory(id: number): Observable<ApiResponse<Category>> {
    return this.http.patch<ApiResponse<Category>>(`${this.apiUrl}/${id}/restore`, {});
  }

  updateCategoryImage(id: number, file: File): Observable<ApiResponse<Category>> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http.put<ApiResponse<Category>>(`${this.apiUrl}/${id}/image`, formData);
  }
}
