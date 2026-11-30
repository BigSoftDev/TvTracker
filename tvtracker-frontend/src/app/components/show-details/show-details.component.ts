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
  Number = Number;
    reverseNumericOrder = (a: { key: number }, b: { key: number }): number => {
    return b.key - a.key; // Descending order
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

  saveUserShow(userShow: UserShowDto): void {
    this.userShowService.updateUserShow(userShow, this.userService.currentUser()!.id).subscribe(() => {
      this.show = userShow;
    });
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

   markEpisodeAsWatched(episode: UserEpisodeDto, isWatched: boolean):void {
    if(!isWatched){
      this.episodeService.markUnwatched(episode.episode.id, this.userService.currentUser()!.id).subscribe(() => {
        episode.watched = isWatched;
      });
    } else {
      this.episodeService.markWatched(episode.episode.id, this.userService.currentUser()!.id).subscribe(() => {
        episode.watched = isWatched;
      });
    }
  }

  markSeasonAsWatched(seasonNumber: number, seasonEpisodes: UserEpisodeDto[]): void {
    const user = this.userService.currentUser();
    const showId = this.show?.show.id;

    if (!user || !showId) {
      console.error('Cannot mark season watched without a selected user and show.');
      return;
    }

    this.episodeService.markSeasonWatched(showId, seasonNumber, user.id).subscribe({
      next: () => {
        seasonEpisodes.forEach(episode => {
          episode.watched = true;
        });
      },
      error: error => {
        console.error(`Error marking season ${seasonNumber} as watched:`, error);
      }
    });
  }
}
