import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { Show } from '../models/show';
import { UserShowDto } from '../models/userShowDto';

export type ShowSort = 'name' | 'score';

export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
  first: boolean;
  last: boolean;
}

@Injectable({
  providedIn: 'root'
})
export class ShowService {

  private baseUrl = '/api/shows';

  constructor(private http: HttpClient) {}

  getAllShows(): Observable<Show[]> {
    return this.http.get<Show[]>(`${this.baseUrl}/allShows`);
  }

  getAllShowsByUserId(
    userId: number,
    page = 0,
    size = 20,
    search = '',
    englishOnly = true,
    sortBy: ShowSort = 'score'
  ): Observable<PageResponse<UserShowDto>> {
    return this.http.get<PageResponse<UserShowDto>>(
      `${this.baseUrl}/allShowsByUser/${userId}`,
      { params: { page, size, search, englishOnly, sortBy } }
    );
  }
}
