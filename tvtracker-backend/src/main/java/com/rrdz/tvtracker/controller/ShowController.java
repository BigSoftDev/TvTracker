package com.rrdz.tvtracker.controller;

import java.util.List;
import java.util.Locale;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.rrdz.tvtracker.dto.UserShowDto;
import com.rrdz.tvtracker.entity.Show;
import com.rrdz.tvtracker.service.ShowService;

@RestController
@RequestMapping("/api/shows")
public class ShowController {
    
    private final ShowService showService;

    public ShowController(ShowService showService) {
        this.showService = showService;
    }

    @GetMapping("/allShows")
    public List<Show> getAllShows() {
        return showService.getAllShows();
    }

    @GetMapping("/allShowsByUser/{userId}")
    public Page<UserShowDto> getAllShowsForUser(
            @PathVariable Long userId,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "true") boolean englishOnly,
            @RequestParam(defaultValue = "score") String sortBy,
            @PageableDefault(size = 20) Pageable pageable) {
        Sort sort = switch (sortBy.toLowerCase(Locale.ROOT)) {
            case "name" -> Sort.by(Sort.Order.asc("name"), Sort.Order.asc("id"));
            case "score" -> Sort.by(
                    Sort.Order.desc("score").nullsLast(),
                    Sort.Order.asc("name"),
                    Sort.Order.asc("id"));
            default -> throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "sortBy must be 'name' or 'score'");
        };
        Pageable sortedPageable = PageRequest.of(
                pageable.getPageNumber(),
                pageable.getPageSize(),
                sort);
        return showService.getAllShowsForUser(
                userId,
                search,
                englishOnly,
                sortedPageable);
    }
}
