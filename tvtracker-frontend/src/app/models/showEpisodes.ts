import { Show } from './show';
import { UserEpisodeDto } from './userEpisodeDto';

export interface ShowEpisodes {
  show: Show;
  episodes: UserEpisodeDto[];
}
