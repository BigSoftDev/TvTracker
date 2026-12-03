package com.rrdz.tvtracker.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.net.URI;

import com.rrdz.tvtracker.entity.Episode;
import com.rrdz.tvtracker.entity.Show;
import com.rrdz.tvtracker.repository.EpisodeRepository;
import com.rrdz.tvtracker.repository.ShowRepository;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.dao.DataAccessException;
import org.springframework.web.client.RestClientException;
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
    private record EpisodeSyncCounts(int added, int updated) {}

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
    syncEpisodesForShow(show, token, new RestTemplate());
    return episodeRepository.findByShow(show);
}

public void syncEpisodesForShows(List<Show> shows) {
    if (shows.isEmpty()) {
        logger.info("Skipping daily TVDB episode sync because no shows are followed");
        return;
    }

    String token = getTvdbToken(apiKey);
    RestTemplate restTemplate = new RestTemplate();

    for (Show show : shows) {
        if (show.getTvdbId() == null) {
            logger.warn("Skipping episode sync for show {} ({}) because it has no TVDB ID",
                    show.getId(), show.getName());
            continue;
        }

        try {
            EpisodeSyncCounts counts = syncEpisodesForShow(show, token, restTemplate);
            logger.info("TVDB episode sync for show {} ({}): added {}, filled missing details for {}",
                    show.getId(), show.getName(), counts.added(), counts.updated());
        } catch (RestClientException | DataAccessException | IllegalArgumentException | IllegalStateException exception) {
            logger.error("TVDB episode sync failed for show {} ({})",
                    show.getId(), show.getName(), exception);
        }
    }
}

private EpisodeSyncCounts syncEpisodesForShow(
        Show show,
        String token,
        RestTemplate restTemplate) {
    List<Episode> tvdbEpisodes = fetchTvdbEpisodes(show, token, restTemplate);
    Map<EpisodeNumber, Episode> existingByNumber = new HashMap<>();
    for (Episode episode : episodeRepository.findByShow(show)) {
        existingByNumber.putIfAbsent(
                new EpisodeNumber(episode.getSeasonNumber(), episode.getEpisodeNumber()),
                episode);
    }

    List<Episode> episodesToSave = new ArrayList<>();
    int added = 0;
    int updated = 0;
    LocalDateTime createdAt = LocalDateTime.now();

    for (Episode tvdbEpisode : tvdbEpisodes) {
        EpisodeNumber number = new EpisodeNumber(
                tvdbEpisode.getSeasonNumber(),
                tvdbEpisode.getEpisodeNumber());
        Episode existing = existingByNumber.get(number);

        if (existing == null) {
            tvdbEpisode.setCreatedAt(createdAt);
            episodesToSave.add(tvdbEpisode);
            existingByNumber.put(number, tvdbEpisode);
            added++;
        } else if (fillMissingEpisodeDetails(existing, tvdbEpisode)) {
            episodesToSave.add(existing);
            updated++;
        }
    }

    if (!episodesToSave.isEmpty()) {
        episodeRepository.saveAll(episodesToSave);
    }
    return new EpisodeSyncCounts(added, updated);
}

private List<Episode> fetchTvdbEpisodes(
        Show show,
        String token,
        RestTemplate restTemplate) {
    if (show.getTvdbId() == null) {
        throw new IllegalStateException("Show has no TVDB ID");
    }

    HttpHeaders headers = new HttpHeaders();
    headers.setBearerAuth(token);
    headers.setContentType(MediaType.APPLICATION_JSON);
    HttpEntity<Void> entity = new HttpEntity<>(headers);

    String url = "https://api4.thetvdb.com/v4/series/"
            + show.getTvdbId()
            + "/episodes/official?page=0";
    Set<String> visitedPages = new HashSet<>();
    Set<EpisodeNumber> episodeNumbers = new HashSet<>();
    List<Episode> episodes = new ArrayList<>();

    while (url != null) {
        if (!visitedPages.add(url)) {
            throw new IllegalStateException("TVDB episode pagination repeated a page URL");
        }

        ResponseEntity<Map> response = restTemplate.exchange(
                url,
                HttpMethod.GET,
                entity,
                Map.class);
        Map<?, ?> responseBody = response.getBody();
        if (responseBody == null) {
            throw new IllegalStateException("TVDB returned an empty episode response");
        }

        Object dataObject = responseBody.get("data");
        if (!(dataObject instanceof Map<?, ?> responseData)) {
            throw new IllegalStateException("TVDB episode response did not contain data");
        }

        Object episodesObject = responseData.get("episodes");
        if (!(episodesObject instanceof List<?> records)) {
            throw new IllegalStateException("TVDB episode response did not contain an episodes list");
        }

        for (Object record : records) {
            if (!(record instanceof Map<?, ?> item)) {
                throw new IllegalStateException("TVDB returned an invalid episode record");
            }

            Integer seasonNumber = toInteger(item.get("seasonNumber"));
            if (seasonNumber == null) {
                seasonNumber = 0;
            }
            Integer episodeNumber = toInteger(item.get("number"));
            if (episodeNumber == null) {
                logger.warn("Skipping TVDB episode for show {} with missing or invalid episode number",
                        show.getId());
                continue;
            }

            EpisodeNumber number = new EpisodeNumber(seasonNumber, episodeNumber);
            if (!episodeNumbers.add(number)) {
                logger.warn("Skipping duplicate TVDB episode for show {}, season {}, episode {}",
                        show.getId(), seasonNumber, episodeNumber);
                continue;
            }

            Episode episode = new Episode();
            episode.setShow(show);
            episode.setSeasonNumber(seasonNumber);
            episode.setEpisodeNumber(episodeNumber);
            episode.setName(toStringValue(item.get("name")));
            episode.setAirDate(parseAirDate(
                    item.get("aired"),
                    show.getId(),
                    seasonNumber,
                    episodeNumber));
            episode.setDescription(toStringValue(item.get("overview")));
            episode.setImgLink(toStringValue(item.get("image")));
            episodes.add(episode);
        }

        Object linksObject = responseBody.get("links");
        if (linksObject == null) {
            linksObject = responseData.get("links");
        }
        if (!(linksObject instanceof Map<?, ?> links)) {
            throw new IllegalStateException("TVDB episode response did not contain pagination links");
        }

        Object nextPage = links.get("next");
        if (nextPage == null || nextPage.toString().isBlank()) {
            url = null;
        } else {
            URI nextUri = URI.create(url).resolve(nextPage.toString());
            if (!"https".equalsIgnoreCase(nextUri.getScheme())
                    || !"api4.thetvdb.com".equalsIgnoreCase(nextUri.getHost())) {
                throw new IllegalStateException("TVDB returned an unexpected episode pagination URL");
            }
            url = nextUri.toString();
        }
    }

    return episodes;
}

private boolean fillMissingEpisodeDetails(Episode existing, Episode fromTvdb) {
    boolean updated = false;
    if (isMissing(existing.getName()) && !isMissing(fromTvdb.getName())) {
        existing.setName(fromTvdb.getName());
        updated = true;
    }
    if (existing.getAirDate() == null && fromTvdb.getAirDate() != null) {
        existing.setAirDate(fromTvdb.getAirDate());
        updated = true;
    }
    if (isMissing(existing.getDescription()) && !isMissing(fromTvdb.getDescription())) {
        existing.setDescription(fromTvdb.getDescription());
        updated = true;
    }
    if (isMissing(existing.getImgLink()) && !isMissing(fromTvdb.getImgLink())) {
        existing.setImgLink(fromTvdb.getImgLink());
        updated = true;
    }
    return updated;
}

private boolean isMissing(String value) {
    return value == null || value.isBlank();
}

private Integer toInteger(Object value) {
    if (value instanceof Number number) {
        return number.intValue();
    }
    if (value instanceof String text) {
        try {
            return Integer.valueOf(text);
        } catch (NumberFormatException exception) {
            return null;
        }
    }
    return null;
}

private String toStringValue(Object value) {
    return value == null ? null : value.toString();
}

private LocalDate parseAirDate(
        Object value,
        Long showId,
        Integer seasonNumber,
        Integer episodeNumber) {
    if (value == null || value.toString().isBlank()) {
        return null;
    }
    try {
        return LocalDate.parse(value.toString());
    } catch (DateTimeParseException exception) {
        logger.warn("Ignoring invalid TVDB air date for show {}, season {}, episode {}: {}",
                showId, seasonNumber, episodeNumber, value);
        return null;
    }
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