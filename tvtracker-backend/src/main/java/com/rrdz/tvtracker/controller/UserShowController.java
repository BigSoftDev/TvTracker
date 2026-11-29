package com.rrdz.tvtracker.controller;

import java.util.List;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.rrdz.tvtracker.dto.UserShowDto;
import com.rrdz.tvtracker.entity.UserShow;
import com.rrdz.tvtracker.service.UserShowService;

@RestController
@RequestMapping("/api/user-shows")
public class UserShowController {

    private final UserShowService userShowService;

    public UserShowController(UserShowService userShowService) {
        this.userShowService = userShowService;
    }

    @PostMapping("/follow")
    public UserShow followShow(@RequestParam Long userId, @RequestParam Long showId) {
        return userShowService.addShow(userId, showId);
    }

    @GetMapping("/following/{userId}")
    public List<UserShow> getFollowing(@PathVariable Long userId) {
        return userShowService.getShowsForUser(userId);
    }

    @DeleteMapping("/unfollow")
    public void unfollowShow(@RequestParam Long userId, @RequestParam Long showId) {
        userShowService.removeShow(userId, showId);
    }   

    @GetMapping ("get-user-shows/{userId}")
    public List<UserShowDto> getUserShows(@PathVariable Long userId) {
        return userShowService.findUserShowsDtoByUserId(userId);
    }

    @GetMapping("/user-show/{userId}/{showId}")
    public UserShowDto getUserShow(@PathVariable Long userId, @PathVariable Long showId) {
        return userShowService.findUserShowDtoByUserIdAndShowId(userId, showId);
    }

    @PutMapping("/user-show/{userId}")
    public UserShowDto updateUserShow(@RequestBody UserShowDto userShow, @PathVariable Long userId) {
        return userShowService.updateUserShow(userShow, userId);
    }
}