package com.postuli.backend.config;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.postuli.backend.auth.JwtService;
import com.postuli.backend.etudiant.Etudiant;
import com.postuli.backend.etudiant.EtudiantRepository;
import com.postuli.backend.etudiant.Role;
import com.postuli.backend.offre.Etablissement;
import com.postuli.backend.offre.EtablissementRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * Teste la chaîne de sécurité complète (JwtFilter + règles d'accès + format des erreurs) sur une base H2.
 * Chaque test est annulé à la fin (@Transactional) ; tous les comptes et offres sont fictifs.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SecurityIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private EtudiantRepository etudiantRepository;

	@Autowired
	private EtablissementRepository etablissementRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private JwtService jwtService;

	@Test
	void routesPubliques_accessiblesSansJeton() throws Exception {
		mockMvc.perform(get("/api/v1/health")).andExpect(status().isOk());
		mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email": "personne@example.com", "motDePasse": "motdepasse123"}
								"""))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("NON_AUTHENTIFIE"));
	}

	@Test
	void ping_sansJeton_reponseQuiIdentifieLeServeur() throws Exception {
		mockMvc.perform(get("/api/ping"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.app").value("postuli"));
	}

	@Test
	void routeProtegee_sansJetonOuJetonFaux_renvoie401AuFormatCommun() throws Exception {
		mockMvc.perform(get("/api/v1/offres"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.status").value(401))
				.andExpect(jsonPath("$.code").value("NON_AUTHENTIFIE"))
				.andExpect(jsonPath("$.timestamp").isString());
		mockMvc.perform(get("/api/v1/offres").header("Authorization", "Bearer faux.jeton.invalide"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void inscription_puisJeton_donneAccesAuxOffres() throws Exception {
		String reponse = mockMvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nom": "Test", "prenom": "Amira", "email": "amira.securite@example.com",
								 "motDePasse": "motdepasse123"}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.token").isString())
				.andExpect(jsonPath("$.etudiant.role").value("ETUDIANT"))
				.andReturn().getResponse().getContentAsString();
		String jeton = JsonPath.read(reponse, "$.token");

		mockMvc.perform(get("/api/v1/offres").header("Authorization", "Bearer " + jeton))
				.andExpect(status().isOk());

		mockMvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nom": "Test", "prenom": "Amira", "email": "AMIRA.securite@example.com",
								 "motDePasse": "motdepasse123"}
								"""))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("CONFLIT"));
	}

	@Test
	void inscription_champsInvalides_renvoie400() throws Exception {
		mockMvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nom": "", "prenom": "Amira", "email": "pas-un-email", "motDePasse": "court"}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
	}

	@Test
	void creationOffre_etudiante403_admin201() throws Exception {
		Long etablissementId = etablissementRepository
				.save(new Etablissement("Institut Test (fictif)", "Nabeul", null)).getId();
		String corps = """
				{
				  "etablissementId": %d,
				  "titre": "Mastère de test (fictif)",
				  "type": "MASTERE_RECHERCHE",
				  "domaine": "informatique",
				  "nbPlaces": 20,
				  "dateOuverture": "2026-06-10",
				  "dateLimite": "2026-07-20",
				  "statut": "OUVERTE",
				  "conditions": [
				    { "type": "ANNEE_MIN", "valeur": "2024", "cible": null },
				    { "type": "MOYENNE_MIN", "valeur": "11", "cible": "MOY_GENERALE" }
				  ],
				  "piecesRequises": ["CIN", "DIPLOME"],
				  "formuleScore": { "moy_l1": 1, "moy_l2": 1, "moy_l3": 1, "diviseur": 3 },
				  "seuilAnneePrecedente": null
				}
				""".formatted(etablissementId);

		mockMvc.perform(post("/api/v1/admin/offres").header("Authorization", "Bearer " + jetonPour(Role.ETUDIANT))
						.contentType(MediaType.APPLICATION_JSON).content(corps))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("ACCES_REFUSE"));

		mockMvc.perform(post("/api/v1/admin/offres").header("Authorization", "Bearer " + jetonPour(Role.ADMIN))
						.contentType(MediaType.APPLICATION_JSON).content(corps))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.source").value("MANUELLE"))
				.andExpect(jsonPath("$.conditions", hasSize(2)))
				.andExpect(jsonPath("$.conditions[1].cible").value("MOY_GENERALE"))
				.andExpect(jsonPath("$.piecesRequises", hasSize(2)))
				.andExpect(jsonPath("$.formuleScore.diviseur").value(3));
	}

	@Test
	void creationOffre_conditionSansCible_renvoie400() throws Exception {
		mockMvc.perform(post("/api/v1/admin/offres").header("Authorization", "Bearer " + jetonPour(Role.ADMIN))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"etablissementId": 1, "titre": "Test (fictif)", "type": "INGENIEUR",
								 "domaine": "informatique", "statut": "OUVERTE",
								 "conditions": [ { "type": "MOYENNE_MIN", "valeur": "12", "cible": null } ]}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
	}

	/** Crée un compte fictif du rôle demandé et renvoie un jeton valide pour lui. */
	private String jetonPour(Role role) {
		Etudiant compte = new Etudiant();
		compte.setNom("Compte");
		compte.setPrenom(role.name());
		compte.setEmail(role.name().toLowerCase() + ".test@example.com");
		compte.setPasswordHash(passwordEncoder.encode("motdepasse123"));
		compte.setRole(role);
		return jwtService.genererJeton(etudiantRepository.save(compte));
	}

	/** Routes ajoutées aux phases 15 à 17 : admin réservé au rôle ADMIN, le reste demande un jeton. */
	@Test
	void routesDesPhases15a17_protegees() throws Exception {
		String reponse = mockMvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nom": "Test", "prenom": "Lina", "email": "lina.securite@example.com",
								 "motDePasse": "motdepasse123"}
								"""))
				.andReturn().getResponse().getContentAsString();
		String jeton = JsonPath.read(reponse, "$.token");

		mockMvc.perform(get("/api/v1/admin/sites").header("Authorization", "Bearer " + jeton))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("ACCES_REFUSE"));
		mockMvc.perform(post("/api/v1/admin/sites/1/scan").header("Authorization", "Bearer " + jeton))
				.andExpect(status().isForbidden());
		mockMvc.perform(get("/api/v1/admin/offres").header("Authorization", "Bearer " + jeton))
				.andExpect(status().isForbidden());
		mockMvc.perform(post("/api/v1/devices").contentType(MediaType.APPLICATION_JSON).content("{\"token\": \"x\"}"))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(get("/api/v1/autofill/offres/1")).andExpect(status().isUnauthorized());
		mockMvc.perform(post("/api/v1/candidatures/1/envoi-automatique")).andExpect(status().isUnauthorized());
		mockMvc.perform(post("/api/v1/devices").header("Authorization", "Bearer " + jeton)
						.contentType(MediaType.APPLICATION_JSON).content("{\"token\": \"jeton-de-test\"}"))
				.andExpect(status().isNoContent());
	}
}
