package com.postuli.backend.config;

import com.postuli.backend.demosite.AppelDemo;
import com.postuli.backend.demosite.AppelDemoRepository;
import com.postuli.backend.demosite.SiteDemo;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Appels FICTIFS du faux site « ISET Démo », chargés avec le profil "dev" seulement s'il n'y en a aucun :
 * deux appels pour ISET Démo A, un pour ISET Démo B. Dates calculées à partir du jour du démarrage.
 */
@Slf4j
@Component
@Profile("dev")
@RequiredArgsConstructor
public class DemoSiteSeeder implements CommandLineRunner {

	private final AppelDemoRepository appelRepository;

	@Override
	@Transactional
	public void run(String... args) {
		if (appelRepository.count() > 0) {
			return;
		}
		LocalDate aujourdhui = LocalDate.now();
		appelRepository.save(new AppelDemo(SiteDemo.ISET_A, "Mastère professionnel en génie logiciel (fictif)",
				"informatique", "Mastère professionnel", aujourdhui.plusDays(30),
				"Appel de démonstration : aucune candidature réelle n'est traitée."));
		appelRepository.save(new AppelDemo(SiteDemo.ISET_A, "Mastère de recherche en données (fictif)",
				"informatique", "Mastère de recherche", aujourdhui.plusDays(45), null));
		appelRepository.save(new AppelDemo(SiteDemo.ISET_B, "Cycle ingénieur en informatique (fictif)",
				"informatique", "Cycle ingénieur", aujourdhui.plusDays(20), null));
		log.info("Faux site ISET Démo : 3 appels fictifs chargés.");
	}
}
