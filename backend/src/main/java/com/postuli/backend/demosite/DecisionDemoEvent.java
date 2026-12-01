package com.postuli.backend.demosite;

/**
 * Publié quand l'établissement décide sur /demo/admin (correctif 06) : le surveillant lit tout de suite la page
 * Résultats de ce site, sans attendre son passage planifié.
 */
public record DecisionDemoEvent(SiteDemo site) {
}
