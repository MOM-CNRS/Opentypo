/**
 * Synchronise l'URL du navigateur avec l'élément sélectionné dans la typologie.
 * Permet le partage de liens (ex: /DECOCER) et la navigation par historique.
 */
(function() {
    'use strict';

    function getContextPath() {
        var body = document.body;
        return (body && body.getAttribute('data-context-path')) || '';
    }

    /**
     * Met à jour l'URL du navigateur sans recharger la page.
     * @param {string} code - Code de l'entité (ex: DECOCER) ou vide pour la racine /
     */
    window.updateBrowserUrlAfterNavigation = function(code) {
        var ctx = getContextPath();
        var trimmed = (code != null && code !== '') ? String(code).trim() : '';
        var newPath = trimmed ? (ctx + '/' + encodeURIComponent(trimmed)) : (ctx + '/');
        var currentPath = window.location.pathname;
        if (newPath === currentPath) return;
        try {
            window.history.pushState({ entityCode: trimmed || null }, '', newPath);
        } catch (e) {
            console.warn('urlSync: pushState failed', e);
        }
    };

    /**
     * Récupère le code depuis l'élément sélectionné dans l'arbre (ui-state-highlight).
     */
    window.getEntityCodeFromHighlightedTreeNode = function() {
        var content = document.querySelector('.simple-tree .simple-tree-node-content.ui-state-highlight');
        return content ? (content.getAttribute('data-code') || '') : '';
    };

    /**
     * Écoute popstate pour gérer le bouton Précédent/Suivant du navigateur.
     * Recharge la page pour afficher l'élément correspondant à la nouvelle URL.
     */
    function initPopstateListener() {
        window.addEventListener('popstate', function() {
            var path = window.location.pathname;
            var ctx = getContextPath();
            var relativePath = path.replace(ctx, '') || '/';
            relativePath = relativePath.replace(/^\//, '');
            if (relativePath === 'index.xhtml') relativePath = '';
            if (relativePath.indexOf('/') >= 0 || relativePath.indexOf('.') >= 0) return;
            window.location.reload();
        });
    }

    /**
     * Affiche l'arbre sur mobile lorsqu'on accède via URL (ex: /DECOCER).
     * Sur desktop, l'arbre a display:none uniquement en mobile ; on vérifie quand même.
     */
    function showTreeOnUrlLoadIfNeeded() {
        if (!window.showTreeOnUrlLoad) return;
        var tree = document.getElementById('leftTreePanel');
        if (!tree) return;
        var cs = window.getComputedStyle ? window.getComputedStyle(tree) : null;
        var display = tree.style.display || (cs ? cs.display : '');
        if (display === 'none' && typeof toggleTreePanel === 'function') {
            toggleTreePanel();
        }
    }

    /**
     * Fait défiler l'arbre vers l'élément sélectionné lorsqu'on accède via URL.
     */
    function ensureTreeSelectionVisible() {
        if (!window.showTreeOnUrlLoad) return;
        setTimeout(function() {
            if (typeof applyTreeSelectionHighlight === 'function') applyTreeSelectionHighlight();
        }, 400);
    }

    /**
     * Précharge le shell catalogue en session (survol carte typologie) pour un clic quasi instantané.
     */
    window.scheduleCatalogPreload = (function() {
        var timers = {};
        var preloaded = {};

        return function scheduleCatalogPreload(entityId) {
            if (entityId == null || entityId === '') {
                return;
            }
            var key = String(entityId);
            if (preloaded[key] || timers[key]) {
                return;
            }
            timers[key] = setTimeout(function() {
                timers[key] = null;
                if (typeof PrimeFaces === 'undefined') {
                    return;
                }
                var sourceId = (function() {
                    var el = document.querySelector('[id$=":preloadCatalogShell"], [id$="preloadCatalogShell"]');
                    return el ? el.id : null;
                })();
                if (!sourceId) {
                    return;
                }
                PrimeFaces.ab({
                    source: sourceId,
                    process: sourceId,
                    update: '@none',
                    global: false,
                    params: [{ name: 'preloadEntityId', value: key }],
                    oncomplete: function() {
                        preloaded[key] = true;
                    }
                });
            }, 120);
        };
    })();

    /**
     * Après navigation catalogue AJAX : retire d'éventuels display inline obsolètes
     * (showOnlyCardsContainer, toggle mobile). Ne force pas l'affichage sur l'accueil typologies.
     */
    window.reconcileCatalogLayoutAfterNavigation = function() {
        var cards = document.getElementById('cardsContainer');
        var content = document.getElementById('contentPanels');
        if (cards && !cards.classList.contains('catalog-home-hidden')) {
            cards.style.display = '';
        }
        if (content) {
            content.style.display = '';
        }
        var tree = document.getElementById('leftTreePanel');
        if (tree && !tree.classList.contains('left-tree-home-hidden')) {
            tree.style.display = '';
        }
    };

    function init() {
        initPopstateListener();
        showTreeOnUrlLoadIfNeeded();
        ensureTreeSelectionVisible();
    }

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', init);
    } else {
        setTimeout(init, 100);
    }
})();
