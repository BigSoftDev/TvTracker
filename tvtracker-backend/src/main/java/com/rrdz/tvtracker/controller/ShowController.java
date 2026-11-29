package com.rrdz.tvtracker.controller;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
            @PageableDefault(size = 20, sort = {"name", "id"}) Pageable pageable) {
        return showService.getAllShowsForUser(userId, search, pageable);
    }
}
