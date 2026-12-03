package com.rrdz.tvtracker;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.rrdz.tvtracker.dto.UserShowDto;
import com.rrdz.tvtracker.entity.Show;
import com.rrdz.tvtracker.repository.ShowRepository;

@SpringBootTest
class TvtrackerApplicationTests {

	@Autowired
	private ShowRepository showRepository;

	@Test
	void contextLoads() {
	}

	@Test
	@Transactional
	void filtersEnglishTitlesAndSortsByScore() {
		String fixtureToken = "tvtrackerEnglishSortFixture98731";
		showRepository.saveAll(List.of(
				show("Alpha " + fixtureToken, 10L),
				show("7 Wonders " + fixtureToken, 20L),
				show("Beta " + fixtureToken, 30L),
				show("Éclair " + fixtureToken, 40L),
				show("#Tag " + fixtureToken, 0L)));

		Sort scoreDescending = Sort.by(
				Sort.Order.desc("score").nullsLast(),
				Sort.Order.asc("name"));

		Page<UserShowDto> englishShows = showRepository.findAllShowsForUser(
				Long.MAX_VALUE,
				fixtureToken,
				true,
				PageRequest.of(0, 20, scoreDescending));
		assertEquals(
				List.of(
						"Beta " + fixtureToken,
						"7 Wonders " + fixtureToken,
						"Alpha " + fixtureToken),
				englishShows.getContent().stream()
						.map(userShow -> userShow.getShow().getName())
						.toList());
		assertEquals(3, englishShows.getTotalElements());

		Page<UserShowDto> allShows = showRepository.findAllShowsForUser(
				Long.MAX_VALUE,
				fixtureToken,
				false,
				PageRequest.of(0, 20, scoreDescending));
		assertEquals(
				List.of(
						"Éclair " + fixtureToken,
						"Beta " + fixtureToken,
						"7 Wonders " + fixtureToken,
						"Alpha " + fixtureToken,
						"#Tag " + fixtureToken),
				allShows.getContent().stream()
						.map(userShow -> userShow.getShow().getName())
						.toList());
	}

	private Show show(String name, Long score) {
		Show show = new Show();
		show.setName(name);
		show.setScore(score);
		return show;
	}
}
