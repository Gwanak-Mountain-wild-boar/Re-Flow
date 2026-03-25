export interface BaseResponse<T> {
  isSuccess: boolean;
  message: string;
  data: T;
}

export interface ListResponse<T> {
  isSuccess: boolean;
  message: string;
  data: T[];
}

export interface PageResponse<T> {
  page: number;
  size: number;
  totalElements: number;
  items: T[];
}
