import { Component } from '@angular/core';
  import { ActivatedRoute } from '@angular/router';
import { inject } from '@angular/core';
import { EpisodeService } from '../../service/episode.service';
import { UserService } from '../../service/user.service';
import { UserEpisodeDto } from '../../models/userEpisodeDto';
import { Show } from '../../models/show';
import { ShowTileComponent } from '../show-tile/show-tile.component';
import { UserShowDto } from '../../models/userShowDto';
import { EpisodeIndexComponent } from '../episode-index/episode-index.component';
import { KeyValuePipe } from '@angular/common';
import { EpisodeAction } from '../../models/episodeAction';
import { forkJoin } from 'rxjs/internal/observable/forkJoin';
import { UserShowService } from '../../service/userShow.service';
import { UserShowFormComponent } from '../user-show-form/user-show-form.component';


@Component({
  selector: 'show-details',
  standalone: true,
  imports: [UserShowFormComponent, EpisodeIndexComponent, KeyValuePipe],
  templateUrl: './show-details.component.html',
  styleUrl: './show-details.component.scss'
})
export class ShowDetailsComponent {


private route = inject(ActivatedRoute);
  private episodeService = inject(EpisodeService);
  private userService = inject(UserService);
  private userShowService = inject(UserShowService);

  episodes: Map<number, UserEpisodeDto[]> = new Map();
  openSeason: number | null = null;
  actions: EpisodeAction[] = [
    {
      label: 'Mark as Watched',
      visible: (episode) => { return !this.isEpisodeWatched(episode) },
      execute: (episode) => {
        this.markEpisodeAsWatched(episode, true);
        }},
            {
      label: 'Mark as Unwatched',
      visible: (episode) => { return this.isEpisodeWatched(episode) },
      execute: (episode) => {
        this.markEpisodeAsWatched(episode, false);
        }
    }
  ];
  show: UserShowDto | undefined;
  fullLink : string | null = null;
  actionMessage = '';
  actionMessageIsError = false;
  Number = Number;
    reverseNumericOrder = (a: { key: number }, b: { key: number }): number => {
      return b.key - a.key;
  };

  ngOnInit() {
    const showId = Number(this.route.snapshot.queryParamMap.get('showId'));
    const user = this.userService.currentUser();

    if (!showId || !user) {
      return;
    }

    forkJoin([
      this.userShowService.getUserShow(user.id, showId),
      this.episodeService.getEpisodesByShow(showId, user.id)
    ]).subscribe({    
      next: ([userShowDtoData, episodes]) => {
        this.show = userShowDtoData;
        this.fullLink = userShowDtoData.show?.imgLink ? `https://artworks.thetvdb.com${userShowDtoData.show.imgLink.startsWith('/') ? '' : '/'}${userShowDtoData.show.imgLink}` : null;

  this.episodes = episodes.reduce((map, userEpisode) => {
  const season = userEpisode.episode.seasonNumber;

  if (!map.has(season)) {
    map.set(season, []);
  }

  map.get(season)!.push(userEpisode);

  return map;
}, new Map<number, UserEpisodeDto[]>());
        const seasons = Array.from(this.episodes.keys());
        this.initOpenSeason();
        const show = episodes[0].episode.show;
        const userShowDto: UserShowDto = {
          show: show || null
        };
        this.show = userShowDtoData;
        this.fullLink = show?.imgLink ? `https://artworks.thetvdb.com${show.imgLink.startsWith('/') ? '' : '/'}${show.imgLink}` : null;
      },
      error: error => {
        console.error('Error loading episodes:', error);
      }
    });
  }

  toggleSeason(seasonNumber: number): void {
    this.openSeason = this.openSeason === seasonNumber ? null : seasonNumber;
  }

  saveUserShow(userShow: UserShowDto): void {
    const user = this.userService.currentUser();
    if (!user) {
      this.showActionError('Select a user before saving show details.');
      return;
    }

    this.actionMessage = '';
    this.userShowService.updateUserShow(userShow, user.id).subscribe({
      next: () => {
        this.show = userShow;
        this.actionMessageIsError = false;
        this.actionMessage = 'Show details saved successfully.';
      },
      error: error => {
        console.error('Error saving show details:', error);
        this.showActionError('Could not save show details. Please try again.');
      }
    });
  }

  initOpenSeason(): void {
    let maxSeason = Math.max(...Array.from(this.episodes.keys()));
    for (const season of this.episodes.keys()) {
        const seasonEpisodes = this.episodes.get(season) || [];
        if (seasonEpisodes.some(episode => !episode.watched)) {
          if (season < maxSeason && season > 0) {
          maxSeason = season;
          break;
          }
        }
      }
    if(this.openSeason != maxSeason){
    this.openSeason = maxSeason;
    }
  }

  isEpisodeWatched(episode: UserEpisodeDto): boolean {
    return episode.watched;
  }

  getUnwatchedEpisodeCount(): number {
    const today = this.getTodayDateString();

    return Array.from(this.episodes.values())
      .flat()
      .filter(({ episode, watched }) =>
        !watched
        && episode.seasonNumber !== 0
        && !!episode.airDate
        && episode.airDate <= today
      ).length;
  }

  private getTodayDateString(): string {
    const today = new Date();
    const year = today.getFullYear();
    const month = String(today.getMonth() + 1).padStart(2, '0');
    const day = String(today.getDate()).padStart(2, '0');
    return `${year}-${month}-${day}`;
  }

  markEpisodeAsWatched(episode: UserEpisodeDto, isWatched: boolean): void {
    const user = this.userService.currentUser();
    if (!user) {
      this.showActionError('Select a user before changing watched status.');
      return;
    }

    this.actionMessage = '';
    const request = isWatched
      ? this.episodeService.markWatched(episode.episode.id, user.id)
      : this.episodeService.markUnwatched(episode.episode.id, user.id);

    request.subscribe({
      next: () => {
        episode.watched = isWatched;
        this.actionMessageIsError = false;
        this.actionMessage = isWatched
          ? 'Episode marked as watched.'
          : 'Episode marked as unwatched.';
      },
      error: error => {
        console.error('Error updating episode watched status:', error);
        this.showActionError('Could not update episode watched status. Please try again.');
      }
    });
  }

  markSeasonAsWatched(seasonNumber: number, seasonEpisodes: UserEpisodeDto[]): void {
    const user = this.userService.currentUser();
    const showId = this.show?.show.id;

    if (!user || !showId) {
      this.showActionError('Could not mark the season watched. Select a user and show, then try again.');
      return;
    }

    this.actionMessage = '';
    this.episodeService.markSeasonWatched(showId, seasonNumber, user.id).subscribe({
      next: () => {
        seasonEpisodes.forEach(episode => {
          episode.watched = true;
        });
        this.actionMessageIsError = false;
        this.actionMessage = `Season ${seasonNumber} marked as watched.`;
        this.initOpenSeason();
      },
      error: error => {
        console.error(`Error marking season ${seasonNumber} as watched:`, error);
        this.showActionError(`Could not mark season ${seasonNumber} as watched. Please try again.`);
      }
    });
  }

  private showActionError(message: string): void {
    this.actionMessageIsError = true;
    this.actionMessage = message;
  }
}
