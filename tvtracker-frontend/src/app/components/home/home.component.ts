import { Component, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { toObservable } from '@angular/core/rxjs-interop';
import { of, switchMap } from 'rxjs';
import { ShowEpisodes } from '../../models/showEpisodes';
import { EpisodeService } from '../../service/episode.service';
import { UserService } from '../../service/user.service';
import { ShowTileComponent } from '../show-tile/show-tile.component';

@Component({
  selector: 'app-home',
  standalone: true,
  imports: [ShowTileComponent],
  templateUrl: './home.component.html',
  styleUrls: ['./home.component.css']
})
export class HomeComponent {

  private readonly episodeService = inject(EpisodeService);
  private readonly userService = inject(UserService);
  private readonly router = inject(Router);

  readonly showsWithUnwatchedEpisodes = signal<ShowEpisodes[]>([]);

  constructor() {
    toObservable(this.userService.currentUser)
      .pipe(
        switchMap(user =>
          user
            ? this.episodeService.getUnwatchedEpisodes(user.id)
            : of([])
        )
      )
      .subscribe({
        next: shows => { debugger; this.showsWithUnwatchedEpisodes.set(shows); },
        error: error => {
          console.error('Error loading unwatched episodes:', error);
          this.showsWithUnwatchedEpisodes.set([]);
        }
      });
  }

  goToShowDetails(showId: number): void {
    this.router.navigate(['/show-details'], {
      queryParams: { showId }
    });
  }
}
