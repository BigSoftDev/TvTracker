import { Component, inject, signal } from '@angular/core';
import { ShowService, ShowSort } from '../../service/show.service';
import { ShowIndexComponent } from '../show-index/show-index.component';
import { UserService } from '../../service/user.service';
import { UserShowService } from '../../service/userShow.service';
import { toObservable } from '@angular/core/rxjs-interop';
import { combineLatest, of, switchMap } from 'rxjs';
import { ShowAction } from '../../models/showAction';
import { UserShowDto } from '../../models/userShowDto';
import { FormsModule } from '@angular/forms';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';

@Component({
  selector: 'new-shows',
  standalone: true,
  imports: [
    FormsModule,
    MatButtonModule,
    MatButtonToggleModule,
    MatFormFieldModule,
    MatInputModule,
    ShowIndexComponent
  ],
  templateUrl: './new-shows.component.html',
  styleUrl: './new-shows.component.scss'
})
export class NewShowsComponent {

  private userService = inject(UserService);
  private showService = inject(ShowService);
  private userShowService = inject(UserShowService);

  user = this.userService.currentUser;

  userShows = signal<UserShowDto[]>([]);
  query = signal({
    page: 0,
    search: '',
    englishOnly: true,
    sortBy: 'score' as ShowSort
  });
  searchText = '';
  englishOnly = true;
  sortBy: ShowSort = 'score';
  pageSize = 20;
  totalPages = signal(0);
  totalElements = signal(0);

  showActions: ShowAction[] = [
    {
      label: 'Remove from MyShows',
      visible: show => this.isShowFollowed(show),
      execute: show => this.removeFromMyShows(show)
    },
    {
      label: 'Add to MyShows',
      visible: show => !this.isShowFollowed(show),
      execute: show => this.addToMyShows(show)
    }
  ];

  constructor() {
    combineLatest([
      toObservable(this.user),
      toObservable(this.query)
    ])
      .pipe(
        switchMap(([user, query]) =>
          user
            ? this.showService.getAllShowsByUserId(
                user.id,
                query.page,
                this.pageSize,
                query.search,
                query.englishOnly,
                query.sortBy
              )
            : of({
                content: [],
                totalPages: 0,
                totalElements: 0,
                size: this.pageSize,
                number: 0,
                first: true,
                last: true
              })
        )
      )
      .subscribe(result => {
        this.userShows.set(result.content);
        this.totalPages.set(result.totalPages);
        this.totalElements.set(result.totalElements);
      });
  }

  searchShows() {
    this.query.update(() => ({
      page: 0,
      search: this.searchText.trim(),
      englishOnly: this.englishOnly,
      sortBy: this.sortBy
    }));
  }

  setEnglishOnly(englishOnly: boolean) {
    this.englishOnly = englishOnly;
    this.searchShows();
  }

  previousPage() {
    if (this.query().page > 0) {
      this.query.update(query => ({ ...query, page: query.page - 1 }));
      window.scrollTo({ top: 0, behavior: 'smooth' });
    }
  }

  nextPage() {
    if (this.query().page + 1 < this.totalPages()) {
      this.query.update(query => ({ ...query, page: query.page + 1 }));
      window.scrollTo({ top: 0, behavior: 'smooth' });
    }
  }

  isShowFollowed(show: UserShowDto) {
    return !!show.userShowId;
  }

  removeFromMyShows(show: UserShowDto) {
    const currentShow = show.show;
    const user = this.userService.currentUser();

    if (!user) {
      console.error('No user is currently selected.');
      return;
    }

    this.userShowService.unfollowShow(user.id, currentShow.id).subscribe({
      next: () => {
        this.userShows.update(shows =>
          shows.map(userShow =>
            userShow.show.id === currentShow.id
              ? {
                  ...userShow,
                  userShowId: 0
                }
              : userShow
          )
        );

        console.log(
          `Successfully removed show: ${currentShow.name} from My Shows for user: ${user.username}`
        );
      },
      error: err => {
        console.error('Error removing show from My Shows:', err);
      }
    });
  }

  addToMyShows(show: UserShowDto) {
    const currentShow = show.show;
    const user = this.userService.currentUser();

    if (!user) {
      console.error('No user is currently selected.');
      return;
    }

    this.userShowService.followShow(user.id, currentShow.id).subscribe({
      next: userShow => {
this.userShows.update(shows =>
  shows.map(userShowDto =>
    userShowDto.show.id === currentShow.id
      ? {
          ...userShowDto,
          userShowId: userShow.id,
          favorite: userShow.favorite,
          rating: userShow.rating,
          status: userShow.status
        }
      : userShowDto
  )
);

        console.log(
          `Successfully added show: ${currentShow.name} to My Shows for user: ${user.username}`
        );
      },
      error: err => {
        console.error('Error adding show to My Shows:', err);
      }
    });
  }
}