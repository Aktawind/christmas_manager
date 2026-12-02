# ADR 0019 — Le grenier de Noël (v1.1.0)

## Contexte

Après la v1.0.0, l'utilisatrice a choisi : dates qui reviennent chaque année, cadeaux reçus,
couverture du livre, choix de la musique et du volume, ambiances.

## Décisions

- **Date annuelle** : colonne `date_yearly` sur `tradition`, `inspiration`, `craft` (base v24).
  La date garde son année d'origine ; à l'affichage, `effectiveDate()` lui donne l'année du Noël
  en cours (« 📅 dim. 6 déc. 🔁 »). Champ `YearlyDateField` dans `core:ui`.
- **Cadeaux reçus** : pas de nouvelle table ni d'onglet (choix utilisatrice). Une idée soufflée
  avait déjà un indicateur `received` : le type `RECEIVED` de l'écran unique est une idée soufflée
  reçue (« de la part de » = la personne à qui on l'avait soufflée). Passer d'idée soufflée à
  cadeau reçu garde le même enregistrement. Pas de case « merci dit ». Dans la fiche de la
  personne, une section « Cadeaux reçus » sous les idées soufflées. Hors des comptes.
- **Couverture** : `cover_photo_path` et `cover_text` sur `christmas_edition` ; modifiable même
  archivé (`SetBookCoverUseCase`). Sans photo choisie : celle d'un moment ⭐, sinon la première du
  journal (jamais enregistrée comme couverture, pour ne pas la supprimer par erreur).
- **Musique** : trois compositions originales générées par `tools/music/` (instruments partagés
  dans `instruments.py`) : la valse (2 min 17), une berceuse en 6/8 (1 min 55), « Chocolat chaud »
  en swing AABA (2 min 47). Chaque boucle s'éteint sous son début, qui remonte en fondu.
  Réglages DataStore `music_track`, `music_volume` ; le changement s'entend tout de suite.
- **Ambiances** : `Ambiance { CLASSIC, NORDIC, STARRY }` (DataStore `ambiance`). Chaque ambiance a
  ses schémas Material et ses couleurs magiques, dont le dégradé des grands bandeaux
  (`heroStart`, `heroEnd`, `onHero`), utilisé à la place des couleurs fixes. La nuit étoilée est
  toujours sombre et sème de petites étoiles (`Modifier.starrySky`). Le PDF reste classique.
- Réglages : le choix clair / sombre passe dans le sous-écran Ambiance ; l'écran principal reste court.
- Sauvegarde format 15 (champs facultatifs, les anciennes sauvegardes se lisent sans changement).
