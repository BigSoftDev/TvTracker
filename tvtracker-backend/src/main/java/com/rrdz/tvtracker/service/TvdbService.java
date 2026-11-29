package com.rrdz.tvtracker.service;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.rrdz.tvtracker.entity.Episode;
import com.rrdz.tvtracker.entity.Show;
import com.rrdz.tvtracker.repository.EpisodeRepository;
import com.rrdz.tvtracker.repository.ShowRepository;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.Map;

@Service
public class TvdbService {

    private static final Logger logger = LoggerFactory.getLogger(TvdbService.class);

    private record EpisodeNumber(Integer season, Integer episode) {}

    private final ShowRepository showRepository;
    private final EpisodeRepository episodeRepository;
    @Value("${tvdb.api.key}")
    private String apiKey;

    public TvdbService(ShowRepository showRepository, EpisodeRepository episodeRepository) {
        this.showRepository = showRepository;
        this.episodeRepository = episodeRepository;
    }
public List<Show> fetchAndSaveTopShows() {

    String token = getTvdbToken(apiKey);

    RestTemplate restTemplate = new RestTemplate();

    HttpHeaders headers = new HttpHeaders();
    headers.setBearerAuth(token);

    HttpEntity<Void> entity = new HttpEntity<>(headers);

    String url = "https://api.thetvdb.com/v4/series/filter?country=usa&lang=eng";

    String urlTest = "https://api4.thetvdb.com/v4/series";

    ResponseEntity<Map> response = restTemplate.exchange(
            urlTest,
            HttpMethod.GET,
            entity,
            Map.class
    );

    List<Map<String, Object>> data =
            (List<Map<String, Object>>) response.getBody().get("data");

     List<Show> shows = new ArrayList<>();
    for (Map<String, Object> item : data) {

     Object nameObj = item.get("name");
     Object idObj = item.get("id");
     Object scoreObj = item.get("score");
     Object imgObj = item.get("image");

     String name = nameObj != null ? nameObj.toString() : null;
     if (name == null || name.isBlank()) {
         logger.warn("Skipping TVDB series with missing name and ID {}", idObj);
         continue;
     }

     Long tvdbId = idObj != null ? ((Number) idObj).longValue() : null;
     Long score = scoreObj != null ? ((Number) scoreObj).longValue() : null;
     String imgLink = imgObj != null ? imgObj.toString() : null;

     Show show = new Show();
     show.setName(name);
    show.setTvdbId(tvdbId);
    show.setScore(score);
    show.setImgLink(imgLink);

    shows.add(show);
}

    showRepository.saveAll(shows);

    return shows;
}

public List<Show> fetchAndSaveAllShows() {
    String token = getTvdbToken(apiKey);
    RestTemplate restTemplate = new RestTemplate();

    HttpHeaders headers = new HttpHeaders();
    headers.setBearerAuth(token);
    HttpEntity<Void> entity = new HttpEntity<>(headers);

    String url = "https://api4.thetvdb.com/v4/series?page=0";
    Set<Long> existingTvdbIds = showRepository.findAll().stream()
            .map(Show::getTvdbId)
            .filter(tvdbId -> tvdbId != null)
            .collect(Collectors.toSet());
    List<Show> savedShows = new ArrayList<>();
    int pageNumber = 0;

    while (url != null) {
        ResponseEntity<Map> response = restTemplate.exchange(
                url,
                HttpMethod.GET,
                entity,
                Map.class
        );

        Map<String, Object> responseBody = response.getBody();
        if (responseBody == null) {
            throw new IllegalStateException("TVDB returned an empty series response");
        }

        List<Map<String, Object>> data =
                (List<Map<String, Object>>) responseBody.get("data");
        if (data == null) {
            throw new IllegalStateException("TVDB series response did not contain data");
        }

        List<Show> showsToSave = new ArrayList<>();
        for (Map<String, Object> item : data) {
            Object idObj = item.get("id");
            Long tvdbId = idObj != null ? ((Number) idObj).longValue() : null;

            Object nameObj = item.get("name");
            String name = nameObj != null ? nameObj.toString() : null;
            if (name == null || name.isBlank()) {
                logger.warn("Skipping TVDB series with missing name and ID {}", tvdbId);
                continue;
            }

            if (tvdbId == null || !existingTvdbIds.add(tvdbId)) {
                continue;
            }

            Show show = new Show();
            Object scoreObj = item.get("score");
            Object imgObj = item.get("image");

            show.setName(name);
            show.setTvdbId(tvdbId);
            show.setScore(scoreObj != null ? ((Number) scoreObj).longValue() : null);
            show.setImgLink(imgObj != null ? imgObj.toString() : null);
            showsToSave.add(show);
        }

        List<Show> pageSavedShows = showRepository.saveAll(showsToSave);
        savedShows.addAll(pageSavedShows);
        logger.info("TVDB import page {}: added {} shows, skipped {} shows",
                pageNumber, pageSavedShows.size(), data.size() - pageSavedShows.size());

        Map<String, Object> links = (Map<String, Object>) responseBody.get("links");
        if (links == null) {
            throw new IllegalStateException("TVDB series response did not contain pagination links");
        }

        Object nextPage = links.get("next");
        url = nextPage != null && !nextPage.toString().isBlank()
                ? nextPage.toString()
                : null;
        pageNumber++;
    }

    return savedShows;
}

public List<Episode> fetchEpisodesForShow(Long showId) {
    Show show = showRepository.findById(showId)
            .orElseThrow(() -> new RuntimeException("Show not found"));

    List<Episode> existingEpisodes = episodeRepository.findByShow(show);

    if (!existingEpisodes.isEmpty()) {
        return existingEpisodes;
    }

    String token = getTvdbToken(apiKey);

    RestTemplate restTemplate = new RestTemplate();

    HttpHeaders headers = new HttpHeaders();
    headers.setBearerAuth(token);
    headers.setContentType(MediaType.APPLICATION_JSON);

    HttpEntity<Void> entity = new HttpEntity<>(headers);

    String url = "https://api4.thetvdb.com/v4/series/"
            + show.getTvdbId()
            + "/episodes/official?page=0";

    ResponseEntity<Map> response = restTemplate.exchange(
            url,
            HttpMethod.GET,
            entity,
            Map.class
    );

    Map<String, Object> responseData =
            (Map<String, Object>) response.getBody().get("data");

    List<Map<String, Object>> data =
            (List<Map<String, Object>>) responseData.get("episodes");

    List<Episode> episodes = new ArrayList<>();
    Set<EpisodeNumber> episodeNumbers = new HashSet<>();

    for (Map<String, Object> item : data) {
        Object seasonObj = item.get("seasonNumber");
        Object numberObj = item.get("number");
        Integer seasonNumber = seasonObj != null
                ? ((Number) seasonObj).intValue()
                : 0;
        Integer episodeNumber = numberObj != null
                ? ((Number) numberObj).intValue()
                : 0;

        if (!episodeNumbers.add(new EpisodeNumber(seasonNumber, episodeNumber))) {
            logger.warn("Skipping duplicate TVDB episode for show {}, season {}, episode {}",
                    showId, seasonNumber, episodeNumber);
            continue;
        }

        Episode episode = new Episode();

        Object nameObj = item.get("name");
        Object airDate = item.get("aired");
        Object descriptionObj = item.get("overview");
        Object imageObj = item.get("image");


        episode.setName(
                nameObj != null ? nameObj.toString() : null
        );

        episode.setSeasonNumber(seasonNumber);
        episode.setEpisodeNumber(episodeNumber);

        episode.setAirDate(
                airDate != null ? LocalDate.parse(airDate.toString()) : null
        );

        episode.setDescription(
                descriptionObj != null ? descriptionObj.toString() : null
        );

        episode.setImgLink(
                imageObj != null ? imageObj.toString() : null
        );

        episode.setCreatedAt(LocalDateTime.now());

        episode.setShow(show);

        episodes.add(episode);
    }

    episodeRepository.saveAll(episodes);

    return episodes;
}



    // token method from step 2
    private String getTvdbToken(String apiKey) {

        RestTemplate restTemplate = new RestTemplate();

        String url = "https://api4.thetvdb.com/v4/login";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        Map<String, String> body = new HashMap<>();
        body.put("apikey", apiKey);

        HttpEntity<Map<String, String>> entity =
                new HttpEntity<>(body, headers);

        ResponseEntity<Map> response = restTemplate.exchange(
                url,
                HttpMethod.POST,
                entity,
                Map.class
        );

        Map<String, Object> data =
                (Map<String, Object>) response.getBody().get("data");

        return (String) data.get("token");
    }
}