package com.postuli.backend.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import java.io.IOException;
import java.net.InetAddress;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Annonce mDNS (correctif 04) avec un faux annonceur (aucun paquet n'est envoyé sur le réseau) :
 * une adresse en échec n'empêche ni les autres, ni le démarrage ; les annonces sont retirées à l'arrêt.
 */
class AnnonceMdnsTest {

	@Test
	void uneAdresseEnEchec_lesAutresSontAnnoncees_sansException() throws Exception {
		InetAddress wifi = InetAddress.getByName("192.168.1.111");
		InetAddress virtuelle = InetAddress.getByName("192.168.56.1");
		List<String> fermees = new ArrayList<>();
		AnnonceMdns annonce = new AnnonceMdns(8080, (adresse, port) -> {
			if (adresse.equals(virtuelle)) {
				throw new IOException("carte réseau refusée");
			}
			return () -> fermees.add(adresse.getHostAddress());
		});

		List<String> annoncees = annonce.annoncer(List.of(virtuelle, wifi));

		assertThat(annoncees).containsExactly("192.168.1.111:8080");
		annonce.retirer();
		assertThat(fermees).containsExactly("192.168.1.111");
	}

	@Test
	void toutEchoue_leServeurDemarreQuandMeme() throws Exception {
		AnnonceMdns annonce = new AnnonceMdns(8080, (adresse, port) -> {
			throw new IllegalStateException("multicast interdit");
		});

		assertThatCode(() -> assertThat(annonce.annoncer(List.of(InetAddress.getByName("10.0.0.5")))).isEmpty())
				.doesNotThrowAnyException();
	}

	@Test
	void adressesLocales_seulementIpv4Privees() throws Exception {
		assertThat(AnnonceMdns.adressesLocales())
				.allSatisfy(adresse -> assertThat(adresse.isSiteLocalAddress() && !adresse.isLoopbackAddress()).isTrue());
	}
}
