package com.rrdz.tvtracker.service;

import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import com.rrdz.tvtracker.dto.UserEpisodeDto;
import com.rrdz.tvtracker.dto.ShowEpisodesDto;
import com.rrdz.tvtracker.entity.Episode;
import com.rrdz.tvtracker.entity.WatchedEpisode;
import com.rrdz.tvtracker.repository.EpisodeRepository;
import com.rrdz.tvtracker.repository.WatchedEpisodeRepository;
import java.time.LocalDate;

@Service
public class EpisodeService {

    private final EpisodeRepository episodeRepository;
    private final WatchedEpisodeRepository watchedEpisodeRepository;
    private final TvdbService tvdbService;


    public EpisodeService(EpisodeRepository episodeRepository,
                          WatchedEpisodeRepository watchedEpisodeRepository,
                          TvdbService tvdbService) {
        this.episodeRepository = episodeRepository;
        this.watchedEpisodeRepository = watchedEpisodeRepository;
        this.tvdbService = tvdbService;
    }


public List<UserEpisodeDto> getEpisodesByShowAndUser(
        Long showId,
        Long userId) {

    if (!episodeRepository.existsByShowId(showId)) {
      List<Episode> episodes = tvdbService.fetchEpisodesForShow(showId); 

    }

    return episodeRepository.findEpisodesByShowAndUser(showId, userId);
}

    public List<ShowEpisodesDto> getUnwatchedEpisodesForUser(Long userId) {
        List<UserEpisodeDto> unwatchedEpisodes =
                episodeRepository.findUnwatchedEpisodesForUser(userId, LocalDate.now());
        Map<Long, ShowEpisodesDto> episodesByShow = new LinkedHashMap<>();

        for (UserEpisodeDto userEpisode : unwatchedEpisodes) {
            Episode episode = userEpisode.getEpisode();
            Long showId = episode.getShow().getId();
            ShowEpisodesDto showEpisodes = episodesByShow.computeIfAbsent(
                    showId,
                    ignored -> new ShowEpisodesDto(episode.getShow()));
            showEpisodes.getEpisodes().add(userEpisode);
        }

        return List.copyOf(episodesByShow.values());
    }

    public void markWatched(Long episodeId, Long userId) {
          watchedEpisodeRepository.save(new WatchedEpisode(episodeId, userId));

    }


    public void markUnwatched(Long episodeId, Long userId) {
       watchedEpisodeRepository.deleteByUserIdAndEpisodeId(userId, episodeId);
    }

    @Transactional
    public void markSeasonWatched(Long showId, Integer seasonNumber, Long userId) {
        List<Episode> seasonEpisodes =
                episodeRepository.findByShow_IdAndSeasonNumberOrderByEpisodeNumberAsc(
                        showId,
                        seasonNumber);
        if (seasonEpisodes.isEmpty()) {
            return;
        }

        List<Long> episodeIds = seasonEpisodes.stream()
                .map(Episode::getId)
                .toList();
        Set<Long> watchedEpisodeIds = watchedEpisodeRepository
                .findAllByUserIdAndEpisodeIdIn(userId, episodeIds)
                .stream()
                .map(WatchedEpisode::getEpisodeId)
                .collect(Collectors.toSet());

        List<WatchedEpisode> episodesToMark = episodeIds.stream()
                .filter(episodeId -> !watchedEpisodeIds.contains(episodeId))
                .map(episodeId -> new WatchedEpisode(episodeId, userId))
                .toList();

        watchedEpisodeRepository.saveAll(episodesToMark);
    }
}