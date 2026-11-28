package com.postuli.backend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/** Vérifie que l'application démarre entièrement (avec la base H2 du profil "test"). */
@SpringBootTest
@ActiveProfiles("test")
class PostuliBackendApplicationTests {

	@Test
	void contextLoads() {
	}

}
