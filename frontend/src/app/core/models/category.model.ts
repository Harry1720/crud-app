export type CategoryStatus = 'ACTIVE' | 'INACTIVE';

export interface Category {
  id: number;
  name: string;
  description: string | null;
  bannerImageUrl: string | null;
  status: CategoryStatus;
  deletedAt: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface CategoryRequest {
  name: string;
  description: string;
}

