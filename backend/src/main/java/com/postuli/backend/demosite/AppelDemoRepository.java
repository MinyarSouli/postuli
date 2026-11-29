package com.postuli.backend.demosite;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Accès aux appels du faux site. */
public interface AppelDemoRepository extends JpaRepository<AppelDemo, Long> {

	/** Appels d'un site, la date limite la plus proche d'abord. */
	List<AppelDemo> findBySiteOrderByDateLimiteAscIdAsc(SiteDemo site);

	List<AppelDemo> findAllByOrderByPublieLeDesc();
}
