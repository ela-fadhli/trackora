# Trackora — rapport LaTeX

## Structure

```
docs/report/
├── report.tex              # rapport principal (à compiler avec pdflatex)
├── diagrams/
│   ├── usecase.puml        # diagramme de cas d'utilisation
│   ├── class.puml          # diagramme de classes
│   ├── architecture.puml   # diagramme d'architecture
│   └── interfaces-tree.puml# arbre des interfaces
└── interfaces/             # captures d'écran (à fournir)
```

## Étape 1 — Générer les diagrammes (PlantUML, SVG)

```bash
cd docs/report
plantuml -tsvg diagrams/*.puml
```

`report.tex` consomme les SVG via `\includesvg` (paquet `svg`). Pour
compiler le PDF il faut donc :

- **Inkscape** installé (le paquet `svg` l'appelle pour convertir)
- compiler avec `--shell-escape` : `pdflatex --shell-escape report.tex`

Si PlantUML n'est pas installé : `apt install plantuml` (Debian/Ubuntu),
ou IntelliJ IDEA + plugin PlantUML, ou https://www.plantuml.com/plantuml/.

## Étape 2 — Déposer les captures d'écran

Crée tes captures et place-les dans `interfaces/` avec ces noms (déjà
référencés depuis `report.tex`) :

| Fichier attendu                       | Écran |
|---------------------------------------|---------------------------------------|
| `splash.png`                          | Splash                                |
| `login.png`                           | Connexion                             |
| `ctr_livraisons.png`                  | Contrôleur — Livraisons (recherche + filtres + FAB) |
| `ctr_dashboard.png`                   | Contrôleur — Tableau de bord          |
| `ctr_messages.png`                    | Contrôleur — Messages                 |
| `ctr_livreurs.png`                    | Contrôleur — Livreurs                 |
| `ctr_delivery_detail.png`             | Détail d'une livraison (contrôleur)   |
| `ctr_delivery_form.png`               | Formulaire création/modification livraison |
| `ctr_livreur_form.png`                | Formulaire création/modification livreur |
| `lv_tournee.png`                      | Livreur — Ma tournée                  |
| `lv_offline.png`                      | Livreur — Tournée hors ligne          |
| `lv_detail.png`                       | Livreur — Détail livraison            |
| `lv_reason.png`                       | Livreur — Bottom sheet motif          |
| `chat.png`                            | Conversation                          |
| `profile_menu.png`                    | Menu profil ouvert                    |
| `profile_change_password.png`         | Changer le mot de passe               |
| `profile_theme.png`                   | Sélecteur de thème                    |

## Étape 3 — Compiler le rapport

```bash
cd docs/report
pdflatex --shell-escape report.tex
pdflatex --shell-escape report.tex   # 2e passe pour la TOC
```

`--shell-escape` est requis car le paquet `svg` invoque Inkscape pour
convertir les SVG en PDF lors de la compilation.

Le PDF final est `report.pdf`.

## Notes

- Tout est en français, avec `babel french`. Aucun caractère em-dash
  n'est utilisé dans le corps du texte.
- Les listings Kotlin utilisent un `lstdefinelanguage{Kotlin}` minimal
  intégré au préambule ; pas de paquet externe à installer.
- Si une figure manque (image absente), `pdflatex` se contente d'un
  warning et continue ; tu peux donc compiler partiellement avant
  d'avoir toutes les captures.
