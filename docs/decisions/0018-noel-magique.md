# ADR 0018 — Noël magique (v1.0.0)

- Date : 2026-11-30
- Statut : accepté

## Décision

- **Traditions, inspirations, bricolages gérés de la même façon** (retour utilisatrice) : trois
  listes d'envies en cartes, une puce « + Au programme » ; le programme de chaque Noël vit dans
  l'onglet « Au programme », groupé par sorte, en cartes illustrées compactes, avec date, « fait », photo souvenir et petit mot.
  Données : `tradition_year`, `inspiration_year` (remplace `inspiration_done` et
  `inspiration_date`), `craft_year` (Au programme / Fait ; « En cours » supprimé, + note et date).
  Cas d'usage communs : `SetProgramPlannedUseCase`, `SaveProgramMemoryUseCase` (`ProgramKind`).
- **Inspirations** : Films (dessins animés compris), Livres, Musiques, Sorties, Décoration. Les
  activités sont retirées ; les idées déco deviennent des inspirations « Décoration » (l'endroit et
  le favori disparaissent, le commentaire passe en notes). Table `decor_idea` supprimée.
- **Historique figé** : retirer une tradition, une inspiration ou un bricolage déjà fait un Noël
  l'**archive** (`archived`) : il quitte les listes mais ses souvenirs restent dans les Noëls passés
  et leur livre. Jamais fait : il est supprimé. Retirer un élément du programme d'un nouveau Noël
  ne touche jamais aux années passées.
- **Cadeaux** : un seul écran pour un cadeau, une idée ou une idée soufflée ; changer le type
  transforme l'élément (l'ancien disparaît, sa photo est copiée). Croix de suppression rapide,
  « Dupliquer » pour les trois. Onglet Idées supprimé : les idées, comme les idées soufflées, ne
  sont que dans la fiche de chaque personne. « C'est bon pour cette personne » par Noël
  (`person_gifts_done`), affiché par une coche et un contour verts.
- **Repas** : coût réel par plat (`meal_dish.real_cost_cents`) ; prévu = estimé, dépensé = réel.
- **Touches féériques** : neige croissante jusqu'à Noël sur le compte à rebours, étincelle dorée
  en cochant ; réglage « Animations féériques », et rien si Android supprime les animations.
  **Aucune transition** entre les écrans (choix utilisatrice : « j'aime quand ça change vite »).
- **Export PDF** du livre de Noël (bilan, journal, cadeaux offerts par personne, calendriers,
  repas, préparations, traditions, bricolages, inspirations, photos) avec `PdfDocument`, partagé
  par le menu de partage d'Android. Mise en page dessinable aussi en images (tests).
- **Ménage des photos** inutilisées (Réglages, et après la suppression d'un Noël) ; les photos de
  moins d'une heure sont gardées (saisie en cours).
- **Recherche** : filtres par type et par Noël.
- Base Room v21, format de sauvegarde v13.

## Complément (test 3) : musique et mises en page

- **Musique** : une boîte à musique originale (valse en fa, 34 s en boucle, générée par
  `tools/music/compose.py`, OGG de 120 Ko dans `app/src/main/res/raw`). `BackgroundMusic`
  (MediaPlayer) joue à faible volume, respecte le focus audio et s'arrête dès que l'application
  n'est plus visible. Réglage « Petite musique » (activé par défaut).
- **Accueil** : les résumés deviennent des tuiles (`HomeTile`) en grille adaptative (≥ 300 dp) :
  pastille emoji, teinte douce dorée / sauge / bordeaux, petite étoile.
- **Cartes** : photos carrées partout dans les traditions ; programme 118 dp, listes 150 dp.
- **Livre** : grille d'images (`PhotoGrid`) ; PDF : `photoGrid`, `twoColumns`, tuiles du bilan
  et étoiles décoratives ; un titre de section n'est jamais seul en bas de page.

## Complément (test 4)

- **Lieu** : colonne `place` (texte, vide par défaut) sur `tradition_year`, `inspiration_year`
  et `craft_year` (base v22, migration 21→22 testée). C'est le lieu de l'année, comme la date.
  Champ facultatif `place` dans la sauvegarde (format 13 inchangé : les anciennes sauvegardes
  se lisent sans lieu).
- **Carte du programme** : titre sur 2 lignes, puis 2 lignes de détail (date, lieu), quel que
  soit le contenu, pour l'alignement. Fait = contour et rond verts (`success`).
- **Livre** : ordre unique pour l'écran et le PDF ; le journal est toujours imprimé.
- **Musique** : deux tours arrangés différemment (68 s, stéréo, ~640 Ko).
- **Accueil** : les tuiles n'ont plus de bouton ; on ajoute une idée depuis Cadeaux et un moment
  depuis le livre.

## Complément (test 5)

- **Bricolages** : plus de fournitures à l'écran ni de prix ; le poste « Atelier » ne fait plus
  partie du budget. Les tables `craft_supply` et `craft_supply_bought` sont gardées (pas de perte
  de données, sauvegarde inchangée) mais ne sont plus affichées.
- **Cartes** : titre sur une ligne (retour utilisatrice : deux lignes laissaient un blanc sous les
  titres courts) ; les deux lignes de détail (date, lieu) gardent l'alignement.

## Complément (test 6)

- **Musique** : quatre parties A1 · A2 · B (pont en ré mineur) · A3 (berceuse decrescendo),
  2 min 17, ~1,3 Mo. La dernière note et les cordes de A3 se prolongent sous le début de A1,
  qui monte en fondu sur deux mesures : la boucle ne s'entend plus.
- **Lieu** : affiché aussi sur les cartes des listes (ligne toujours présente pour l'alignement).

## Complément (test 7)

- **`MagicCheckbox`** (`core:designsystem`) remplace toutes les cases à cocher : rebond (ressort)
  et `SparkleBurst` au moment où l'on coche, rien si les animations féériques sont coupées.
- **Livre** : inspirations groupées par type ; préparations en `photoGrid` dans le PDF ; emoji
  du type de repas devant son titre.

## Complément (test 8) : date et lieu, simples informations

- Retour utilisatrice : saisir un lieu ou une date ne doit pas mettre au programme (un marché
  de Noël a un lieu, mais on n'y va pas tous les ans).
- La date et le lieu passent sur l'élément réutilisable (`tradition`, `inspiration`, `craft` :
  colonnes `date`, `place`, base v23, migration 22→23 qui reprend ceux de l'année la plus
  récente). Les colonnes des lignes d'année restent mais ne sont plus utilisées.
- Sauvegarde format 14 : conversion 13→14 qui fait de même.
- `SetItemInfoUseCase` remplace `SetTraditionDateUseCase` ; « au programme » ne dépend plus que
  de l'interrupteur ou du bouton.

## Complément (test 9)

- **Comptes** : bandeau dégradé vert sapin, chiffres en doré, `SoftBar` arrondie ; postes en
  tuiles teintées (couleur du poste) ; dépenses en cartes.
- **Livre** : `BookCalendar.forNames` (prénoms des destinataires) ; photos du journal 240 dp / 240 pt.
- **PDF** : les emojis (repas, types d'inspiration) sont dessinés en image (`emojiText`), car
  certains lecteurs PDF n'affichent pas les emojis écrits comme du texte.

