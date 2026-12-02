# Roadmap — Mon Noël

Légende des statuts : ⬜ À faire · 🚧 En cours · 🧪 À tester · ✅ Validé · ⏸️ Reporté

> **Contrainte calendaire.** Nous sommes le 11 novembre 2026. Pour que l'application
> serve dès ce Noël, l'ordre ci-dessous fait passer en premier ce qui est utile
> **avant le 1er décembre** : sauvegarde, cadeaux, puis calendriers de l'Avent.
> Le cahier des charges place « Recherche » au lot 1 : elle arrive en v0.4, quand il
> y a assez de contenu à chercher, puis s'étend à chaque nouveau module.

## Vue d'ensemble des versions

| Version | Nom                         | Contenu principal                                                     | Statut |
| ------- | --------------------------- | --------------------------------------------------------------------- | ------ |
| v0.1.0  | Les fondations              | Socle technique, CI/APK, thème, navigation, années, accueil, export/import, sauvegarde auto | ✅ |
| v0.2.0  | La hotte                    | Personnes, idées, cadeaux prévus, statuts, photos, ajout rapide, budget et enveloppes, catégories | ✅ |
| v0.3.0  | Les calendriers de l'Avent  | Calendriers, cases en grille, glisser-déposer, fournitures, modèles, duplication | ✅ |
| v0.4.0  | Ma liste de lutin           | Tâches sans dates ni priorités, automatisations, accueil complet, recherche globale | ✅ |
| v0.5.0  | Le fournil                  | Bibliothèque de recettes (nom + photo), préparations de l'année       | ✅ |
| v0.6.0  | La table de fête            | Repas, convives, menus par moments, plats à commander                 | ✅ |
| v0.7.0  | Les comptes du Père Noël    | Onglet Budget, autres dépenses, répartition, comparaison des années   | ✅ |
| v0.8.0  | Les traditions              | Catalogue de traditions, programme annuel, inspirations               | ✅ |
| v0.9.0  | L'atelier des lutins        | Bricolages avec fournitures, tableau d'inspiration déco, poste Atelier | ✅ |
| v0.10.0 | La boîte à souvenirs        | Livre de chaque Noël, journal, bilan comparé, assistant « Nouveau Noël » (PDF reporté) | ✅ |
| v1.0.0  | Noël magique                | Neige, PDF du livre, traditions unifiées, écran unique des cadeaux, coûts réels | ✅ |
| v1.1.0  | Le grenier de Noël          | Dates annuelles, cadeaux reçus, couverture du livre, trois airs et volume, ambiances | ✅ |

Chaque version : un jalon GitHub, une checklist `docs/test-checklists/vX.Y.Z.md`,
des notes de version `docs/release-notes/vX.Y.Z.md`.

---

## v0.1.0 — Les fondations

| ID    | Fonctionnalité                                                                 | Statut |
| ----- | ------------------------------------------------------------------------------ | ------ |
| F-001 | Projet Android multi-modules (Kotlin, Compose, Hilt, Room, convention plugins) | ✅ |
| F-002 | CI : vérifications + tests à chaque push sur `develop`, APK de test signé       | ✅ |
| F-003 | CI : APK signé publié dans les Releases à chaque tag `v*`, avec notes de version | ✅ |
| F-004 | Création automatique des jalons GitHub                                          | ✅ |
| F-005 | Identité graphique « Mon Noël » : icône, palette, typographie, thème clair/sombre/système | ✅ |
| F-006 | Navigation adaptative (rail latéral sur tablette, barre du bas sur téléphone)   | ✅ |
| F-007 | Premier lancement : accueil de bienvenue, création du Noël 2026                 | ✅ |
| F-008 | Mes Noëls : créer, choisir l'année affichée, archiver / désarchiver, supprimer  | ✅ |
| F-009 | Accueil v1 : année, compte à rebours, message du jour, aperçu des modules à venir | ✅ |
| F-010 | Export complet des données (.zip) vers un emplacement choisi                    | ✅ |
| F-011 | Import d'une sauvegarde (vérification + sauvegarde de sécurité préalable)       | ✅ |
| F-012 | Sauvegarde automatique quotidienne dans un dossier choisi, 10 dernières gardées | ✅ |
| F-013 | Gestion centralisée des erreurs (messages clairs, état de la dernière sauvegarde) | ✅ |
| F-014 | Réglages : thème, sauvegarde, à propos (version)                                | ✅ |

## v0.2.0 — La hotte 🎁

| ID    | Fonctionnalité                                                                    | Statut |
| ----- | --------------------------------------------------------------------------------- | ------ |
| G-001 | Fiches personnes : nom, photo, goûts, notes (liste de souhaits retirée : doublon avec les idées) | ✅ |
| G-002 | Historique des cadeaux reçus par personne (toutes années)                         | ✅ |
| G-003 | Catalogue d'idées indépendant des années (titre, description, photo, prix, lien, boutique, notes, catégorie) | ✅ |
| G-004 | Une idée liée à plusieurs personnes / plusieurs années (« Offrir cette idée à… ») | ✅ |
| G-005 | Cadeaux prévus : instance d'une idée pour une personne et une année (snapshot)    | ✅ |
| G-006 | Statuts À acheter → Commandé → À emballer → Emballé → Offert, choisis dans un **menu déroulant** | ✅ |
| G-007 | Vues : par destinataire, par statut, par catégorie ; filtres achetés, à emballer, non reçus | ✅ |
| G-008 | Budget cadeaux : prévu / dépensé, total et par personne, **enveloppe par personne et par année** (affichage doux, jamais en rouge) | ✅ |
| G-009 | Photos : galerie, appareil photo, redimensionnement, incluses dans les sauvegardes | ✅ |
| G-010 | Ajout rapide d'une idée depuis l'accueil                                          | ✅ |
| G-011 | Partage Android → « Ajouter comme idée », pré-rempli depuis la page (titre, photo, prix, boutique) | ✅ |
| G-012 | Catégories de cadeaux modifiables dans les Réglages (ajouter, renommer, supprimer) | ✅ |
| G-013 | Accueil : résumé des cadeaux de l'année                                           | ✅ |
| G-014 | « Noter une idée » : choix des personnes et prix                                 | ✅ |
| G-015 | Vue Cadeaux façon carnet : lignes sans encadré, en-têtes sobres, une seule rangée de filtres | ✅ |

## v0.3.0 — Les calendriers de l'Avent 🗓️

| ID    | Fonctionnalité                                                                 | Statut |
| ----- | ------------------------------------------------------------------------------ | ------ |
| A-001 | Calendriers multiples : nom, destinataires, description, couverture, thème, budget, notes | ✅ |
| A-002 | Nombre de cases au choix (24 par défaut), grille avec état visuel               | ✅ |
| A-003 | Fiche case : type de surprise, contenu, photo, prix, fournisseur, lien, état (À trouver → À préparer → Prête), notes | ✅ |
| A-004 | Réorganisation par glisser-déposer (échange de deux cases)                      | ✅ |
| A-005 | Filtre « cases à préparer »                                                     | ✅ |
| A-006 | Fournitures par calendrier (quantité, prix, acheté)                             | ✅ |
| A-007 | Achat groupé réparti sur plusieurs cases                                        | ✅ |
| A-008 | Avancement et budget par calendrier (prévu / dépensé)                           | ✅ |
| A-009 | Dupliquer un calendrier d'une année à l'autre                                   | ✅ |
| A-010 | Modèles personnels : enregistrer / créer depuis un modèle, réutiliser des cases | ✅ |
| A-011 | Accueil : avancement des calendriers et « case du jour » en décembre           | ✅ |
| A-012 | Sélection multiple : type, contenu, prix, avancement ou achat groupé pour plusieurs cases | ✅ |
| A-013 | Fournitures avec photo, remplissage automatique des cases reliées              | ✅ |

## v0.4.0 — Ma liste de lutin 📝

Pas de dates ni de priorités (ADR 0006).

| ID    | Fonctionnalité                                                                    | Statut |
| ----- | --------------------------------------------------------------------------------- | ------ |
| P-001 | Tâches : titre, description, statut, module, éléments liés, notes                 | ✅ |
| P-002 | Liste regroupée par module, cases à cocher, filtre par statut                     | ✅ |
| P-003 | Automatisations : cadeau commandé → vérifier la livraison ; case non prête → préparer | ✅ |
| P-004 | Suggestions proposées : ajouter à la liste ou supprimer ; activables une à une ; coche automatique | ✅ |
| P-005 | Accueil complet : avancement des préparatifs, « Le chemin vers Noël », tâches à faire | ✅ |
| P-006 | Recherche globale (loupe dans le menu) : personnes, idées, cadeaux, calendriers, cases, tâches | ✅ |
| ~~—~~ | ~~Vues mensuelle / hebdomadaire, priorités, rappels~~ — supprimés (ADR 0006)       | — |

## v0.5.0 — Le fournil 🧁

| ID    | Fonctionnalité                                                                 | Statut |
| ----- | ------------------------------------------------------------------------------ | ------ |
| R-001 | Bibliothèque de recettes **sans détail** : nom, photo, catégorie, lien facultatif (pas d'ingrédients ni d'étapes, ADR 0011) | ✅ |
| R-002 | Catégories initiales (bûches, sablés, mendiants…) + sous-écran « Catégories de recettes » dans les Réglages | ✅ |
| R-003 | Préparations de l'année : recette ou nom libre, quantité, pour qui, avancement À faire → En cours → Faite, photo du résultat, notes | ✅ |
| R-004 | Suggestion du lutin « Préparer … » pour chaque préparation pas encore faite (coche automatique) | ✅ |
| R-005 | Recherche étendue aux recettes et préparations                                 | ✅ |
| R-006 | Partage depuis le navigateur : « Ranger comme » Idée cadeau ou **Recette** (nom, photo, lien) | ✅ |
| R-007 | Accueil : carte « Le fournil » (x sur y préparés) ; onglet **Cuisine** (les repas de la v0.6 y viendront) | ✅ |
| ~~—~~ | ~~Ingrédients, étapes, liste de courses, lien avec les cadeaux~~ — non voulus (ADR 0011) | — |

## v0.6.0 — La table de fête 🍽️

| ID    | Fonctionnalité                                                                 | Statut |
| ----- | ------------------------------------------------------------------------------ | ------ |
| M-001 | Repas de l'année : type (réveillon, déjeuner du 25, brunch…), nom, date, lieu, notes | ✅ |
| M-002 | Convives : personnes de l'application + invités en texte libre                 | ✅ |
| M-003 | Menu par moments, propres à chaque repas (un goûter : Sucré, Boissons) ; ajouter / retirer un moment | ✅ |
| M-004 | Plat : recette de la bibliothèque (nom et photo figés) ou nom libre, « qui apporte ? » | ✅ |
| M-005 | Plat « à commander » → suggestion du lutin « Commander … », cochée quand c'est commandé | ✅ |
| M-006 | Suggestion « Préparer le menu » pour un repas sans plat                         | ✅ |
| M-007 | Coût estimé par repas (alimentera le budget de la v0.7)                         | ✅ |
| M-008 | Accueil « La table de fête », recherche des repas et des plats, sauvegarde      | ✅ |
| X-101 | Retours : chemin vers Noël droit, « Ma liste », idée → cadeau depuis la fiche personne (avec photo) | ✅ |
| X-103 | Dupliquer un cadeau pour une ou plusieurs autres personnes                     | ✅ |
| X-102 | Calendrier : appui long = sélection (barre en haut), appui long + glisser = déplacer ; notes retirées | ✅ |

## v0.7.0 — Les comptes du Père Noël 💰

| ID    | Fonctionnalité                                                                 | Statut |
| ----- | ------------------------------------------------------------------------------ | ------ |
| B-001 | Onglet **Budget** : prévu / dépensé / budget global de l'année (facultatif), marge ou dépassement en douceur | ✅ |
| B-002 | Budget calculé sans double saisie : cadeaux (enveloppes), calendriers (leurs budgets), repas (dépensé à leur date) | ✅ |
| B-003 | Autres dépenses (sapin, déco, papier cadeau, tenues, sorties, divers), « payé » à cocher | ✅ |
| B-004 | Répartition du prévu (barre empilée + légende chiffrée), palette vérifiée daltonisme clair / sombre | ✅ |
| B-005 | Coût prévu de chaque Noël (colonnes par année, dès deux Noëls)                   | ✅ |
| G-020 | Idées soufflées : dans la fiche de la personne, pour un Noël, de la part de qui (anti-doublon) | ✅ |
| G-021 | Demandes d'idées dans la fiche personne (qui attend des idées, de qui on en attend) → tâche automatique dans Ma liste | ✅ |
| P-010 | Ma liste en onglets par thème (Cadeaux, Calendriers, Cuisine, Repas, Maison, Autre) avec compteurs | ✅ |
| P-011 | Cuisine : l'onglet « Gourmandises » devient « Préparations » | ✅ |
| A-020 | Calendriers achetés tout prêts : fiche simple (prix, boutique, à acheter / acheté), sans cases ; budget et suggestion « Acheter » | ✅ |
| B-006 | Accueil « Les comptes », recherche des autres dépenses, sauvegarde              | ✅ |

## v0.8.0 — Les traditions ❤️

| ID    | Fonctionnalité                                                                 | Statut |
| ----- | ------------------------------------------------------------------------------ | ------ |
| T-001 | Catalogue : nom, photo, catégorie, période (listes déroulantes), avec qui, notes, ❤️ favorites | ✅ |
| T-002 | Une vingtaine d'idées de traditions à piocher (ajoutées seulement si on les choisit) | ✅ |
| T-003 | Programme de chaque Noël : « au programme », « faite ✓ » avec photo souvenir et petit mot ; « faite en 2025, 2026 » | ✅ |
| T-004 | Inspirations (films, dessins animés, livres, musiques, sorties, activités) cochées pour chaque Noël | ✅ |
| T-005 | Recherche, accueil « Nos traditions », partage « Ranger comme : Inspiration », sauvegarde | ✅ |
| T-006 | Trois onglets : Au programme · Nos traditions · Inspirations ; une cinquantaine d'idées | ✅ |
| P-020 | Chemin vers Noël : dates qui comptent (Réglages → Le chemin vers Noël) | ✅ |
| P-021 | Ma liste et l'onglet Recherche supprimés ; loupe dans Mes Noëls ; Cadeaux → Listes | ✅ |
| P-022 | Accueil : carte Ma liste retirée, Cadeaux → onglet Cadeaux, Le fournil → Préparations ; comptes sans lignes vides | ✅ |

## v0.9.0 — L'atelier des lutins ✂️

| ID    | Fonctionnalité                                                                 | Statut |
| ----- | ------------------------------------------------------------------------------ | ------ |
| D-001 | Bricolages (dans Traditions) : titre, photo, catégorie, lien du tutoriel, notes | ✅ |
| D-002 | Fournitures avec prix facultatif, cochées « acheté » pour chaque Noël           | ✅ |
| D-003 | Avancement de l'année : Idée → Au programme → En cours → Terminé, photo du résultat, « fait en 2025, 2026 » | ✅ |
| D-004 | Décoration : tableau d'inspiration (photo, lien, commentaire, endroit, ❤️), partage « Ranger comme : Déco » | ✅ |
| D-005 | Budget : poste « Atelier » (fournitures des bricolages au programme ; cochées = dépensé) | ✅ |
| D-006 | Une quinzaine d'idées de bricolages à piocher, avec leurs fournitures            | ✅ |
| D-007 | Recherche (bricolages, fournitures, déco), accueil « L'atelier », sauvegarde     | ✅ |
| G-030 | Cadeaux : le statut « Reçu » disparaît (doublon de « À emballer ») ; les cadeaux reçus passent « À emballer » | ✅ |
| T-010 | Tradition au programme : date facultative (fiche, souvenir), affichée sur la ligne et la carte | ✅ |
| T-011 | Programme : traditions faites en bas, barrées, dans « Faites cette année » | ✅ |
| T-012 | Inspirations : date facultative pour ce Noël, affichée sur la carte ; « + Inspiration » reprend l'étiquette choisie (idem déco) | ✅ |
| T-013 | Dupliquer une tradition, une inspiration, un bricolage (avec ses fournitures), une idée déco | ✅ |
| A-030 | Accueil : résumé des calendriers (x prêts · y en préparation · z à acheter) | ✅ |
| A-031 | Calendrier : « Dépensé · Budget » (le prévu, en doublon, est retiré) | ✅ |
| M-010 | Types de repas : « Réveillon » et « Déjeuner de Noël » | ✅ |
| B-011 | Les comptes : « Prévu » = vos budgets (global, sinon enveloppes et budgets de calendrier), « Dépensé » = le réel ; postes sans budget : dépensé seul | ✅ |
| B-010 | Dépassement de budget : barre d'un orange un peu plus foncé, sans note sous la carte | ✅ |

## v0.10.0 — La boîte à souvenirs 📖

| ID    | Fonctionnalité                                                                 | Statut |
| ----- | ------------------------------------------------------------------------------ | ------ |
| S-001 | Journal de Noël : moments (texte, photos, date facultative, ⭐ marquant), modifiable même archivé | ✅ |
| S-002 | Le livre de chaque Noël (Mes Noëls → 📖 Le livre) : cadeaux offerts, calendriers, repas, traditions, bricolages, inspirations | ✅ |
| S-003 | Bilan automatique en chiffres                                                    | ✅ |
| S-004 | Assistant « Nouveau Noël » : reprendre traditions, enveloppes, calendriers, repas, bricolages (remis à zéro) | ✅ |
| S-005 | Comparaison avec le Noël précédent, dans le bilan (sans jugement)                | ✅ |
| S-006 | Export PDF du livre de l'année                                                   | ⏸️ |
| S-007 | Accueil « Le livre de Noël » (Raconter un moment), recherche dans le journal, sauvegarde | ✅ |

## v1.0.0 — Noël magique ✨

| ID    | Fonctionnalité                                                                 | Statut |
| ----- | ------------------------------------------------------------------------------ | ------ |
| X-001 | Neige sur le compte à rebours, de plus en plus jusqu'à Noël (texte toujours lisible) | ✅ |
| X-002 | Étincelle dorée en cochant (programme, cadeau emballé/offert) ; réglage « Animations féériques » ; coupé si Android supprime les animations | ✅ |
| X-003 | Aucune transition entre les écrans (changement immédiat, choix utilisatrice)   | ✅ |
| X-004 | Recherche : filtres par type et par Noël                                         | ✅ |
| X-005 | Ménage des photos inutilisées (Réglages, et après la suppression d'un Noël)      | ✅ |
| X-006 | Accessibilité : descriptions TalkBack des boutons, contrastes, grandes polices   | ✅ |
| S-006 | Export PDF du livre de Noël (partage : Fichiers, Drive, messagerie…)              | ✅ |
| T-020 | Traditions : 4 onglets (Au programme · Traditions · Inspirations · Bricolages) gérés pareil ; cartes ; « + Au programme » ; date ; souvenir | ✅ |
| T-021 | Au programme : groupes Traditions / Inspirations / Bricolages, cartes illustrées compactes, faits à la fin cochés | ✅ |
| T-022 | Inspirations : dessins animés → films, activités retirées, la décoration devient une inspiration (onglet Décoration retiré) | ✅ |
| T-023 | Traditions sans « avec qui » ni favori ; bricolages sans « En cours » ; ~40 idées de bricolages | ✅ |
| T-024 | Historique figé : un élément déjà fait un Noël est archivé (et non effacé) quand on le retire | ✅ |
| G-040 | Écran unique Cadeau / Idée / Idée soufflée (le type se change, « de la part de » pour une idée soufflée) | ✅ |
| G-041 | Petite croix pour supprimer un cadeau, une idée, une idée soufflée ; dupliquer pour les trois | ✅ |
| G-042 | Onglet Idées retiré : les idées, comme les idées soufflées, seulement dans la fiche de chaque personne | ✅ |
| G-043 | « C'est bon pour cette personne » : coche et contour verts sur sa photo | ✅ |
| M-020 | Repas : coût réel de chaque plat ; comptes : prévu = estimé, dépensé = réel     | ✅ |
| X-007 | Petite valse originale (2 min 17, stéréo, 4 parties dont un pont en ré mineur, reprise en fondu : boîte à musique, cordes, contrebasse, flûte, célesta, balais), coupée en arrière-plan ; réglage « Petite musique » | ✅ |
| H-020 | Accueil : sous le chemin vers Noël, petites tuiles colorées en grille (grand emoji, sans boutons) au lieu de grandes cartes | ✅ |
| T-025 | Cartes carrées plus petites : programme (titre sur une ligne) et listes (une carte de plus par ligne, portrait compris) | ✅ |
| S-007 | Livre : bilan centré, cadeaux / traditions / préparations / bricolages en images ; PDF en grilles de photos, calendriers sur 2 colonnes, type des inspirations, étoiles | ✅ |
| T-028 | Bricolages sans fournitures ni prix (juste des notes) ; plus de poste « Atelier » dans les comptes | ✅ |
| T-026 | Date et lieu facultatifs pour chaque tradition, inspiration, bricolage : de simples informations, sans lien avec « au programme », affichées sur les cartes | ✅ |
| T-027 | « Fait » bien visible : contour vert, rond vert avec coche blanche, voile vert sur la photo | ✅ |
| S-008 | Livre (écran et PDF) dans l'ordre : chiffres, journal, traditions, vu-lu-écouté, bricolages, calendriers, préparations, repas, cadeaux ; journal toujours dans le PDF | ✅ |
| X-008 | Toutes les cases à cocher rebondissent et lancent des étincelles dorées (`MagicCheckbox`) | ✅ |
| S-009 | Livre : préparations en images dans le PDF, « Vu, lu, écouté » groupé par type, icône du type de repas | ✅ |
| B-020 | Comptes plus chaleureux : bandeau vert étoilé, tuiles colorées par poste, dépenses en petites cartes | ✅ |
| S-010 | Livre : calendriers = titre et pour qui ; photos du journal en grand ; icônes du PDF dessinées en images | ✅ |

## v1.1.0 — Le grenier de Noël 🎀

| ID    | Fonctionnalité                                                                 | Statut |
| ----- | ------------------------------------------------------------------------------ | ------ |
| T-030 | Date « 🔁 Chaque année » pour une tradition, une inspiration, un bricolage : elle se met d'elle-même au Noël en cours | ✅ |
| G-050 | Cadeau reçu : nouveau type de l'écran unique (« de la part de »), section dans la fiche de la personne ; une idée soufflée devient un cadeau reçu d'un geste | ✅ |
| S-020 | Livre (écran et PDF) : section « Les cadeaux reçus », en images                | ✅ |
| S-021 | Couverture du livre : photo et petite phrase (par défaut, la photo d'un moment ⭐) ; page de garde du PDF | ✅ |
| X-020 | Réglages → 🎵 Musique : marche/arrêt, volume, trois airs (Valse des flocons, Berceuse au coin du feu, Chocolat chaud) | ✅ |
| X-021 | Réglages → 🎨 Ambiance : Classique, Scandinave (clair et sombre), Nuit étoilée (toujours sombre, petites étoiles) | ✅ |

