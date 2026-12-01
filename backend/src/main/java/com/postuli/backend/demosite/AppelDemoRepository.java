package com.postuli.backend.demosite;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** Accès aux appels du faux site. */
public interface AppelDemoRepository extends JpaRepository<AppelDemo, Long> {

	/** Appels d'un site, la date limite la plus proche d'abord. */
	List<AppelDemo> findBySiteOrderByDateLimiteAscIdAsc(SiteDemo site);

	List<AppelDemo> findAllByOrderByPublieLeDesc();

	/** Domaines déjà utilisés par les appels (proposés sur /demo/admin, correctif 06). */
	@Query("select distinct a.domaine from AppelDemo a")
	List<String> domainesConnus();
}
