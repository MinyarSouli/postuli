package com.postuli.backend.surveillance;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;

import com.postuli.backend.offre.Etablissement;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Page d'un établissement visitée régulièrement par le surveillant (phase 15)
 * pour détecter de nouveaux appels à candidature.
 */
@Entity
@Table(name = "site_surveille")
@Getter
@Setter
@NoArgsConstructor
public class SiteSurveille {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "etablissement_id", nullable = false)
	private Etablissement etablissement;

	@Column(nullable = false)
	private String url;

	/** Mots qui signalent un appel à candidature (ex. « mastère »), en table liée comme les listes du dossier. */
	@ElementCollection
	@CollectionTable(name = "site_surveille_mot_cle", joinColumns = @JoinColumn(name = "site_id"))
	@Column(name = "mot_cle", nullable = false)
	private Set<String> motsCles = new LinkedHashSet<>();

	/** Empreinte du contenu lors de la dernière visite, pour savoir si la page a changé. */
	@Column(name = "dernier_hash")
	private String dernierHash;

	@Column(name = "dernier_scan")
	private Instant dernierScan;

	@Column(nullable = false)
	private boolean actif = true;

	/**
	 * Adresse du formulaire de candidature de l'établissement (remplissage automatique, phase 17) ;
	 * null si on ne connaît pas son formulaire. Ses champs sont décrits par FieldMapping.
	 */
	@Column(name = "url_formulaire")
	private String urlFormulaire;

	/**
	 * Page publique des résultats de l'établissement (correctif 06), ex. /demo/iset-b/resultats : le surveillant y lit
	 * les décisions par numéro de dossier. null si l'établissement n'en publie pas (vrais sites).
	 */
	@Column(name = "url_resultats")
	private String urlResultats;
}
