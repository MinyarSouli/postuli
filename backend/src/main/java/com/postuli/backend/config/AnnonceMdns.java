package com.postuli.backend.config;

import jakarta.annotation.PreDestroy;
import java.io.Closeable;
import java.io.IOException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.jmdns.JmDNS;
import javax.jmdns.ServiceInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * Annonce du serveur sur le réseau local en mDNS (correctif 04), pour que l'app de debug trouve toute seule l'adresse
 * du PC : service « _postuli._tcp » sur le port du serveur (8080), sur chaque adresse IPv4 privée du PC (Wi-Fi,
 * Ethernet, partage de connexion du téléphone). Bibliothèque JmDNS.
 * Une annonce qui échoue (pare-feu, carte réseau) est seulement écrite dans le journal : le backend démarre quand même,
 * et l'app trouvera le serveur en balayant le réseau (GET /api/ping). Désactivée en test (postuli.mdns.active: false).
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "postuli.mdns.active", havingValue = "true", matchIfMissing = true)
public class AnnonceMdns {

	/** Annonce le service sur une adresse ; ce qui est renvoyé retire l'annonce quand on le ferme. */
	@FunctionalInterface
	interface Annonceur {
		Closeable annoncer(InetAddress adresse, int port) throws IOException;
	}

	static final String TYPE = "_postuli._tcp.local.";

	private final int port;
	private final Annonceur annonceur;
	private final List<Closeable> annonces = Collections.synchronizedList(new ArrayList<>());

	@Autowired
	public AnnonceMdns(@Value("${server.port:8080}") int port) {
		this(port, AnnonceMdns::annoncerAvecJmdns);
	}

	AnnonceMdns(int port, Annonceur annonceur) {
		this.port = port;
		this.annonceur = annonceur;
	}

	/** Après le démarrage complet, en arrière-plan : l'annonce prend quelques secondes et ne retarde rien. */
	@Async
	@EventListener(ApplicationReadyEvent.class)
	public void annoncerAuDemarrage() {
		List<InetAddress> adresses;
		try {
			adresses = adressesLocales();
		} catch (SocketException | RuntimeException e) {
			log.warn("Annonce mDNS impossible (cartes réseau illisibles : {}) ; l'app trouvera le serveur en balayant le réseau.",
					e.getMessage());
			return;
		}
		annoncer(adresses);
	}

	/** Annonce sur chaque adresse ; renvoie celles qui ont réussi (« 192.168.1.111:8080 »). Ne lance jamais d'exception. */
	List<String> annoncer(List<InetAddress> adresses) {
		List<String> reussies = new ArrayList<>();
		for (InetAddress adresse : adresses) {
			String texte = adresse.getHostAddress() + ":" + port;
			try {
				annonces.add(annonceur.annoncer(adresse, port));
				reussies.add(texte);
			} catch (IOException | RuntimeException e) {
				log.warn("Annonce mDNS impossible sur {} : {}", texte, e.getMessage());
			}
		}
		if (reussies.isEmpty()) {
			log.warn("Serveur annoncé sur aucune adresse (mDNS) : l'app trouvera le serveur en balayant le réseau.");
		} else {
			log.info("Serveur annoncé sur {} (mDNS {})", String.join(", ", reussies), TYPE);
		}
		return reussies;
	}

	@PreDestroy
	public void retirer() {
		synchronized (annonces) {
			for (Closeable annonce : annonces) {
				try {
					annonce.close();
				} catch (IOException | RuntimeException e) {
					log.debug("Retrait de l'annonce mDNS : {}", e.getMessage());
				}
			}
			annonces.clear();
		}
	}

	/** Adresses IPv4 privées des cartes réseau actives (pas la boucle locale 127.0.0.1). */
	static List<InetAddress> adressesLocales() throws SocketException {
		List<InetAddress> adresses = new ArrayList<>();
		for (NetworkInterface carte : Collections.list(NetworkInterface.getNetworkInterfaces())) {
			if (!carte.isUp() || carte.isLoopback()) {
				continue;
			}
			for (InetAddress adresse : Collections.list(carte.getInetAddresses())) {
				if (adresse instanceof Inet4Address && adresse.isSiteLocalAddress()) {
					adresses.add(adresse);
				}
			}
		}
		return adresses;
	}

	private static Closeable annoncerAvecJmdns(InetAddress adresse, int port) throws IOException {
		JmDNS jmdns = JmDNS.create(adresse, "postuli-" + adresse.getHostAddress().replace('.', '-'));
		try {
			jmdns.registerService(ServiceInfo.create(TYPE, "Postuli", port, "app=postuli"));
		} catch (IOException | RuntimeException e) {
			jmdns.close();
			throw e;
		}
		return jmdns;
	}
}
