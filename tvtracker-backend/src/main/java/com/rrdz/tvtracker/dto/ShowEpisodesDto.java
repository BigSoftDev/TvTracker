package com.rrdz.tvtracker.dto;

import java.util.ArrayList;
import java.util.List;

import com.rrdz.tvtracker.entity.Show;

public class ShowEpisodesDto {

    private Show show;
    private List<UserEpisodeDto> episodes = new ArrayList<>();

    public ShowEpisodesDto() {
    }

    public ShowEpisodesDto(Show show) {
        this.show = show;
    }

    public Show getShow() {
        return show;
    }

    public void setShow(Show show) {
        this.show = show;
    }

    public List<UserEpisodeDto> getEpisodes() {
        return episodes;
    }

    public void setEpisodes(List<UserEpisodeDto> episodes) {
        this.episodes = episodes;
    }
}
