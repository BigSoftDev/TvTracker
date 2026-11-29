import { Episode } from "./episode";

export interface UserEpisodeDto {
    episode: Episode;
    watched: boolean;
}