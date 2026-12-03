package com.rrdz.tvtracker.repository;

import com.rrdz.tvtracker.dto.UserShowDto;
import com.rrdz.tvtracker.entity.Show;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ShowRepository extends JpaRepository<Show, Long> {

    Optional<Show> findByTvdbId(Long tvdbId);

    @Query(value = """
    SELECT new com.rrdz.tvtracker.dto.UserShowDto(
        s,
        us.id,
        COALESCE(us.favorite, false),
        us.rating,
        us.status
    )
    FROM Show s
    LEFT JOIN UserShow us
        ON us.show = s
        AND us.user.id = :userId
    WHERE LOWER(s.name) LIKE LOWER(CONCAT('%', :search, '%'))
        AND (
            :englishOnly = false
            OR (
                LENGTH(s.name) > 0
                AND LOCATE(
                    UPPER(SUBSTRING(s.name, 1, 1)),
                    'ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789'
                ) > 0
            )
        )
""", countQuery = """
    SELECT COUNT(s)
    FROM Show s
    WHERE LOWER(s.name) LIKE LOWER(CONCAT('%', :search, '%'))
        AND (
            :englishOnly = false
            OR (
                LENGTH(s.name) > 0
                AND LOCATE(
                    UPPER(SUBSTRING(s.name, 1, 1)),
                    'ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789'
                ) > 0
            )
        )
""")
    Page<UserShowDto> findAllShowsForUser(
            @Param("userId") Long userId,
            @Param("search") String search,
            @Param("englishOnly") boolean englishOnly,
            Pageable pageable);
}