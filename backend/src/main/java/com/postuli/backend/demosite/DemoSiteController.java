package com.postuli.backend.demosite;

import com.postuli.backend.common.RegleMetierException;
import com.postuli.backend.common.RessourceIntrouvableException;
import com.postuli.backend.demosite.dto.FormulaireAppel;
import com.postuli.backend.demosite.dto.FormulaireIsetA;
import com.postuli.backend.demosite.dto.FormulaireIsetB;
import com.postuli.backend.dossier.TypeDocument;
import com.postuli.backend.offre.CibleCondition;
import jakarta.validation.Valid;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Pages HTML (Thymeleaf) du faux site « ISET Démo », hors API (pas de JWT, routes /demo/** publiques) :
 * - /demo/iset-a/appels et /demo/iset-b/appels : liste des appels, avec leurs conditions (pages lues par le surveillant) ;
 * - /demo/iset-a/candidature et /demo/iset-b/candidature : même formulaire, noms de champs différents ;
 * - /demo/{site}/confirmation/{numero} : la candidature reçue ;
 * - /demo/{site}/resultats : décisions de l'établissement (numéro de dossier, décision), lues par le surveillant ;
 * - /demo/admin : publier un appel, voir les dernières candidatures et décider (accepter, refuser, liste d'attente).
 * Aucune logique métier ici : le contrôleur valide le formulaire et appelle DemoSiteService.
 */
@Controller
@RequiredArgsConstructor
public class DemoSiteController {

	private final DemoSiteService service;

	@GetMapping("/demo")
	public String accueil() {
		return "demo/accueil";
	}

	@GetMapping("/demo/iset-a/appels")
	public String appels(Model model) {
		model.addAttribute("site", SiteDemo.ISET_A);
		model.addAttribute("appels", service.listerAppels(SiteDemo.ISET_A));
		return "demo/appels";
	}

	@GetMapping("/demo/iset-b/appels")
	public String appelsB(Model model) {
		model.addAttribute("site", SiteDemo.ISET_B);
		model.addAttribute("appels", service.listerAppels(SiteDemo.ISET_B));
		return "demo/appels";
	}

	// --- ISET Démo A ---

	@GetMapping("/demo/iset-a/candidature")
	public String formulaireA(@RequestParam(name = "appel", required = false) Long appelId, Model model) {
		FormulaireIsetA formulaire = new FormulaireIsetA();
		formulaire.setAppelId(appelId);
		return afficherA(formulaire, model);
	}

	@PostMapping("/demo/iset-a/candidature")
	public String envoyerA(@Valid @ModelAttribute("formulaire") FormulaireIsetA formulaire, BindingResult erreurs,
			Model model) {
		if (erreurs.hasErrors()) {
			return afficherA(formulaire, model);
		}
		try {
			String numero = service.recevoirCandidature(SiteDemo.ISET_A, formulaire.getAppelId(), formulaire.enDonnees());
			return "redirect:/demo/iset-a/confirmation/" + numero;
		} catch (RegleMetierException e) {
			erreurs.rejectValue("appelId", "appel", e.getMessage());
			return afficherA(formulaire, model);
		}
	}

	private String afficherA(FormulaireIsetA formulaire, Model model) {
		model.addAttribute("site", SiteDemo.ISET_A);
		model.addAttribute("formulaire", formulaire);
		model.addAttribute("appels", service.listerAppels(SiteDemo.ISET_A));
		return "demo/candidature-a";
	}

	// --- ISET Démo B ---

	@GetMapping("/demo/iset-b/candidature")
	public String formulaireB(@RequestParam(name = "formation", required = false) Long formationId, Model model) {
		FormulaireIsetB formulaire = new FormulaireIsetB();
		formulaire.setFormationId(formationId);
		return afficherB(formulaire, model);
	}

	@PostMapping("/demo/iset-b/candidature")
	public String envoyerB(@Valid @ModelAttribute("formulaire") FormulaireIsetB formulaire, BindingResult erreurs,
			Model model) {
		if (erreurs.hasErrors()) {
			return afficherB(formulaire, model);
		}
		try {
			String numero = service.recevoirCandidature(SiteDemo.ISET_B, formulaire.getFormationId(), formulaire.enDonnees());
			return "redirect:/demo/iset-b/confirmation/" + numero;
		} catch (RegleMetierException e) {
			erreurs.rejectValue("formationId", "formation", e.getMessage());
			return afficherB(formulaire, model);
		}
	}

	private String afficherB(FormulaireIsetB formulaire, Model model) {
		model.addAttribute("site", SiteDemo.ISET_B);
		model.addAttribute("formulaire", formulaire);
		model.addAttribute("formations", service.listerAppels(SiteDemo.ISET_B));
		return "demo/candidature-b";
	}

	// --- Résultats (correctif 06) ---

	/** Page publique des décisions de l'établissement, lue par le surveillant. */
	@GetMapping("/demo/{segment}/resultats")
	public String resultats(@PathVariable String segment, Model model) {
		SiteDemo site = SiteDemo.depuisSegment(segment)
				.orElseThrow(() -> new RessourceIntrouvableException("Site inconnu : " + segment + "."));
		model.addAttribute("site", site);
		model.addAttribute("resultats", service.resultats(site));
		return "demo/resultats";
	}

	// --- Confirmation ---

	@GetMapping("/demo/{segment}/confirmation/{numero}")
	public String confirmation(@PathVariable String segment, @PathVariable String numero, Model model) {
		SiteDemo site = SiteDemo.depuisSegment(segment)
				.orElseThrow(() -> new RessourceIntrouvableException("Site inconnu : " + segment + "."));
		model.addAttribute("candidature", service.confirmation(site, numero));
		return "demo/confirmation";
	}

	// --- Administration ---

	@GetMapping("/demo/admin")
	public String admin(Model model) {
		return afficherAdmin(new FormulaireAppel(), model);
	}

	@PostMapping("/demo/admin/appels")
	public String publier(@Valid @ModelAttribute("formulaire") FormulaireAppel formulaire, BindingResult erreurs,
			Model model) {
		if (erreurs.hasErrors()) {
			return afficherAdmin(formulaire, model);
		}
		service.publierAppel(formulaire);
		return "redirect:/demo/admin?publie";
	}

	/** Accepter, refuser ou mettre en liste d'attente une candidature reçue (correctif 06). */
	@PostMapping("/demo/admin/candidatures/{numero}/decision")
	public String decider(@PathVariable String numero, @RequestParam DecisionDemo decision) {
		service.decider(numero, decision);
		return "redirect:/demo/admin?decide=" + numero + "&decision=" + decision.name();
	}

	private String afficherAdmin(FormulaireAppel formulaire, Model model) {
		model.addAttribute("formulaire", formulaire);
		model.addAttribute("sites", SiteDemo.values());
		model.addAttribute("gouvernorats", GouvernoratsTunisie.LISTE);
		model.addAttribute("domainesConnus", service.domainesConnus());
		model.addAttribute("decisions", DecisionDemo.values());
		model.addAttribute("decisionsParCode", Arrays.stream(DecisionDemo.values())
				.collect(Collectors.toMap(DecisionDemo::name, DecisionDemo::getLibelle)));
		model.addAttribute("cibles", List.of(CibleCondition.MOY_GENERALE, CibleCondition.MOY_L1, CibleCondition.MOY_L2,
				CibleCondition.MOY_L3));
		model.addAttribute("typesPieces", TypeDocument.values());
		model.addAttribute("appels", service.listerTousLesAppels());
		model.addAttribute("candidatures", service.dernieresCandidatures());
		return "demo/admin";
	}

	/** Page introuvable du faux site : une page HTML (et non le JSON de l'API). */
	@ExceptionHandler(RessourceIntrouvableException.class)
	@ResponseStatus(HttpStatus.NOT_FOUND)
	public String introuvable(RessourceIntrouvableException e, Model model) {
		model.addAttribute("message", e.getMessage());
		return "demo/introuvable";
	}
}
