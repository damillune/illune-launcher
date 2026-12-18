# Illune Launcher — notice du projet

Launcher Android personnel d'Illune (GitHub : `damillune`), basé sur un fork de
[Lawnchair](https://github.com/LawnchairLauncher/lawnchair) (branche `16-dev`, licence Apache 2.0).

**Objectif :** le style du Pixel Launcher à l'identique, la personnalisation
poussée de Smart Launcher, une fluidité parfaite et une intégration Material 3 Expressive.

## Qui fait quoi

- **Illune** n'est pas développeur et n'installe aucun environnement (ni Android Studio, ni SDK).
  Il décrit ce qu'il veut, teste chaque version sur son téléphone et fait ses retours.
- **Claude** écrit le code, gère Git et la compilation, et explique en français simple :
  quel bouton, quel menu, une décision à la fois.
- Il n'y a **aucune compilation locale**. La seule vérification technique est le build GitHub
  Actions, et le seul test réel est l'installation sur le téléphone d'Illune. Il faut donc
  relire le code avec soin avant chaque envoi : chaque aller-retour coûte environ 10 minutes
  de build, plus le temps de test d'Illune.

## Dépôt et branches

- `origin` = https://github.com/damillune/illune-launcher (public)
- `upstream` = LawnchairLauncher/lawnchair (lecture seule : le push est désactivé)
- **`illune`** : branche de travail et branche par défaut. Tout le développement se fait ici.
- **`16-dev`** : copie intacte de Lawnchair. Ne jamais y faire de modifications.
- Les commits sont signés `damillune <265388047+damillune@users.noreply.github.com>`.
- Tickets : mettre `Refs #N` dans le message de commit (le commit apparaît dans le ticket).
  **Ne pas utiliser `Fixes #N`** : le ticket se fermerait dès l'envoi, avant le test.
  C'est Illune qui ferme le ticket après avoir validé la correction sur son téléphone.

## Compilation

- Le workflow `.github/workflows/illune_build.yml` se lance à chaque push sur `illune`
  (sauf pour les fichiers `.md` et les modèles de tickets), ou à la main depuis l'onglet Actions.
- Variante compilée : `assembleLawnWithQuickstepGithubRelease`. Identifiant : `app.illune.launcher`.
- Le résultat est un artifact zip `IlluneLauncher-<n°>`, conservé 30 jours.
  **Pas de GitHub Releases** : c'est le choix d'Illune.
- Les workflows de Lawnchair (CI, Crowdin Upload, Close low effort issues) sont désactivés
  dans l'interface GitHub. Ne pas compter sur eux.

## Signature (critique)

- La clé est dans `signature/` (PKCS12, alias `illune`). Ce dossier est exclu par
  `.git/info/exclude` et **ne doit jamais être commité** : le dépôt est public.
- Secrets GitHub : `KEYSTORE` (base64 sur une ligne), `KEYSTORE_PASSWORD`, `KEY_PASSWORD`, `KEY_ALIAS`.
- Le build vérifie que l'APK est signé avec le certificat SHA-256
  `d3ad54338dfecbf68c3a721ebb71deb5f0e6e368b292d18fe62122b29664ec23`.
  Une autre clé empêcherait les mises à jour sans désinstaller.

## Règles de code (pour limiter les conflits avec Lawnchair)

- Le nouveau code Illune va dans son propre package : `lawnchair/src/app/illune/…` (`package app.illune…`).
- Les nouvelles ressources vont dans des fichiers à part, préfixés `illune_`
  (ex. `lawnchair/res/values/illune_strings.xml`, avec l'anglais par défaut
  et le français dans `values-fr/`).
- Quand un fichier de Lawnchair doit être modifié, faire le changement le plus petit possible
  (un simple « branchement » vers le code Illune) et le marquer avec un commentaire `// Illune:`.
- Ne pas reformater ni réorganiser le code de Lawnchair.

## Récupérer les mises à jour de Lawnchair

```bash
git fetch upstream 16-dev
git merge upstream/16-dev          # sur la branche illune
# résoudre les conflits en gardant les ajouts Illune (rechercher "Illune:")
git push origin illune             # lance un build de contrôle
git push origin upstream/16-dev:16-dev   # met à jour la copie 16-dev du fork
```

Le clone local est partiel (`--filter=blob:none`) : Git télécharge les fichiers à la demande.

## Limites connues

- Sans root, l'écran des apps récentes et l'animation du geste « retour à l'accueil »
  appartiennent au launcher du système (Pixel Launcher).
- Play Protect peut bloquer l'installation de l'APK : il faut passer par
  « Plus de détails » puis « Installer quand même ».
- La vérification des développeurs Android (obligatoire partout en 2027) imposera soit le
  réglage « Apps from unverified developers », soit un compte développeur gratuit « hobbyist ».
