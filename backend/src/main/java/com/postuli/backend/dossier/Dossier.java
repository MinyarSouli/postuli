package com.postuli.backend.dossier;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.postuli.backend.etudiant.Etudiant;
import com.postuli.backend.offre.TypeOffre;
import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.UpdateTimestamp;

/**
 * Dossier unique d'une étudiante : informations personnelles, parcours, préférences et documents.
 * Une étudiante a un seul dossier (relation 1–1), réutilisé pour toutes ses candidatures.
 */
@Entity
@Table(name = "dossier")
@Getter
@Setter
@NoArgsConstructor
public class Dossier {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	/** Propriétaire du dossier ; la colonne etudiant_id est unique (un seul dossier par étudiante). */
	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "etudiant_id", nullable = false, unique = true)
	private Etudiant etudiant;

	// --- Informations personnelles (BF3) ---
	private String cin;

	@Column(name = "date_naissance")
	private LocalDate dateNaissance;

	@Column(name = "lieu_naissance")
	private String lieuNaissance;

	private String telephone;

	private String adresse;

	// --- Parcours (BF4) ---
	@Column(name = "bac_section")
	private String bacSection;

	@Column(name = "bac_annee")
	private Integer bacAnnee;

	@Column(name = "bac_moyenne")
	private Double bacMoyenne;

	private String licence;

	private String parcours;

	@Column(name = "etablissement_origine")
	private String etablissementOrigine;

	@Column(name = "moy_l1")
	private Double moyL1;

	@Column(name = "moy_l2")
	private Double moyL2;

	@Column(name = "moy_l3")
	private Double moyL3;

	/** Mention obtenue (ex. « AB », « B ») : mêmes clés que bonus_mention dans la formule de score. */
	private String mention;

	/** Session d'obtention (ex. « PRINCIPALE », « CONTROLE »). */
	private String session;

	@Column(name = "nb_redoublements")
	private Integer nbRedoublements;

	@Column(name = "annee_obtention")
	private Integer anneeObtention;

	// --- Préférences (BF6) : tables liées, pas de texte séparé par des virgules (section 10) ---
	@ElementCollection
	@CollectionTable(name = "dossier_domaine", joinColumns = @JoinColumn(name = "dossier_id"))
	@Column(name = "domaine", nullable = false)
	private Set<String> domaines = new LinkedHashSet<>();

	@ElementCollection
	@Enumerated(EnumType.STRING)
	@CollectionTable(name = "dossier_type_souhaite", joinColumns = @JoinColumn(name = "dossier_id"))
	@Column(name = "type_offre", nullable = false)
	private Set<TypeOffre> typesSouhaites = new LinkedHashSet<>();

	@ElementCollection
	@CollectionTable(name = "dossier_ville", joinColumns = @JoinColumn(name = "dossier_id"))
	@Column(name = "ville", nullable = false)
	private Set<String> villes = new LinkedHashSet<>();

	// --- Documents (BF5) : supprimés avec le dossier, ou quand on les retire de la liste ---
	@OneToMany(mappedBy = "dossier", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<Document> documents = new ArrayList<>();

	/** Numéro de version, incrémenté à chaque enregistrement (phase 5). */
	@Column(nullable = false)
	private int version = 0;

	@UpdateTimestamp
	@Column(name = "updated_at")
	private Instant updatedAt;

	/** Ajoute un document en remplissant les deux côtés de la relation. */
	public void addDocument(Document document) {
		documents.add(document);
		document.setDossier(this);
	}

	public void removeDocument(Document document) {
		documents.remove(document);
		document.setDossier(null);
	}
}
