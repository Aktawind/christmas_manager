# ADR 0017 — Le livre de Noël, le journal et l'assistant « Nouveau Noël »

- Date : 2026-11-28
- Statut : accepté

## Décision

- **Le livre de chaque Noël** vit dans Mes Noëls (bouton « 📖 Le livre » sur chaque année), pas
  dans un nouvel onglet (choix de l'utilisatrice). Il est **calculé** (`ObserveYearBookUseCase`)
  à partir des modules : cadeaux offerts (par personne, nom figé), calendriers, repas et menus,
  traditions faites (souvenirs), bricolages terminés (photo du résultat), inspirations vues.
  Seuls les cadeaux **offerts** y figurent (pas de cadeaux reçus).
- **Bilan** en chiffres, avec ceux du Noël précédent en petit (« 2025 : 12 »), sans jugement.
- **Journal** (`journal_entry`, `journal_photo`) : moments avec texte, photos, date facultative,
  ⭐ marquant. Modifiable même pour un Noël archivé (CLAUDE.md). Accueil : « Raconter un moment ».
- **Assistant « Nouveau Noël »** : à la création d'une année, on coche ce qu'on reprend du
  dernier Noël (traditions au programme, enveloppes, calendriers, repas et plats, bricolages).
  Tout repart à zéro : pas de dates, rien de fait, d'acheté ni de commandé, pas de souvenir.
- **Export PDF** reporté (décision utilisatrice).
- Base Room v20, format de sauvegarde v12.
