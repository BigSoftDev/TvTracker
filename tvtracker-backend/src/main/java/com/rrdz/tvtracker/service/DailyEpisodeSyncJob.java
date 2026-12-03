package com.rrdz.tvtracker.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.rrdz.tvtracker.entity.Show;
import com.rrdz.tvtracker.repository.UserShowRepository;

@Component
public class DailyEpisodeSyncJob {

    private static final Logger logger = LoggerFactory.getLogger(DailyEpisodeSyncJob.class);

    private final UserShowRepository userShowRepository;
    private final TvdbService tvdbService;

    public DailyEpisodeSyncJob(
            UserShowRepository userShowRepository,
            TvdbService tvdbService) {
        this.userShowRepository = userShowRepository;
        this.tvdbService = tvdbService;
    }

    @Scheduled(cron = "${tvtracker.episode-sync.cron:0 0 3 * * *}")
    public void syncFollowedShowEpisodes() {
        List<Show> shows = userShowRepository.findDistinctShowsFollowedByAnyUser();
        logger.info("Starting daily TVDB episode sync for {} followed shows", shows.size());
        tvdbService.syncEpisodesForShows(shows);
    }
}
