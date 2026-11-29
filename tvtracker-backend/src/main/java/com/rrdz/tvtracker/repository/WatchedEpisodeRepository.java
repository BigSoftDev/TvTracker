package com.rrdz.tvtracker.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.rrdz.tvtracker.entity.WatchedEpisode;

import java.util.Collection;
import java.util.List;

import jakarta.transaction.Transactional;

public interface WatchedEpisodeRepository extends JpaRepository<WatchedEpisode, Long> { 

    WatchedEpisode findByUserIdAndEpisodeId(Long userId, Long episodeId);

    List<WatchedEpisode> findAllByUserIdAndEpisodeIdIn(Long userId, Collection<Long> episodeIds);

    @Transactional 
    void deleteByUserIdAndEpisodeId(Long userId, Long episodeId);
    
}
