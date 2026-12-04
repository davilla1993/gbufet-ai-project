# Conventions de code — GBUFET (Angular 21)

---

## Nommage des fichiers

- Kebab-case pour tous les fichiers : `mon-composant.ts`, `mon-composant.html`, `mon-composant.scss`
- Les composants Angular omettent le suffixe `.component` : `elaboration.ts` (pas `elaboration.component.ts`)
- Un fichier = un composant ou service

---

## Composants Angular

### Standalone obligatoire

```typescript
@Component({
  selector: 'app-mon-composant',
  standalone: true,
  imports: [CommonModule, FormsModule, /* etc. */],
  templateUrl: './mon-composant.html',
  styleUrl: './mon-composant.scss',
})
export class MonComposantComponent { }
```

Pas de NgModule. Déclarer tous les imports nécessaires dans le composant lui-même.

### Signals pour l'état

```typescript
// État local
readonly items = signal<LigneBudgetaireDTO[]>([]);
readonly isLoading = signal(false);
readonly selectedItem = signal<LigneBudgetaireDTO | null>(null);

// Dérivé
readonly total = computed(() =>
  this.items().reduce((s, l) => s + l.montantPrevisionnel, 0)
);

// Mise à jour
this.items.set(response.content);          // remplacement
this.items.update(prev => [...prev, item]); // mise à jour basée sur l'ancienne valeur
```

**Attention** : ne jamais utiliser un Signal comme l-value dans un template Angular.
```html
<!-- INCORRECT — erreur de compilation -->
<input [(ngModel)]="mySignal">

<!-- CORRECT — utiliser une propriété ordinaire ou FormControl -->
<input [value]="mySignal()" (input)="mySignal.set($event.target.value)">
```

---

## Services

```typescript
@Injectable({ providedIn: 'root' })
export class MonService {
  constructor(private api: ApiService) {}

  getAll(page = 0, size = 20): Observable<Page<MonDTO>> {
    return this.api.get<Page<MonDTO>>('/mon-endpoint', { page, size });
  }
}
```

- `providedIn: 'root'` systématiquement (pas de `providers` dans le composant)
- Utiliser `ApiService` — jamais `HttpClient` directement dans un service métier
- Retourner des `Observable<T>` — la souscription est faite dans le composant

---

## DTOs & modèles

```typescript
// Toujours une interface (pas une class)
export interface LigneBudgetaireDTO {
  publicId: string;
  nomenclature: NomenclatureDTO;
  direction: DirectionDTO;
  montantPrevisionnel: number;
  statut: { code: string; libelle: string };
  // ...
}

// Pagination
export interface Page<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  pageable: { pageNumber: number; pageSize: number };
  last: boolean;
  first: boolean;
}
```

---

## Guards

```typescript
// Functional guard — pas de classe
export const monGuard: CanActivateFn = (route, state) => {
  const authService = inject(AuthService);
  const router = inject(Router);
  // ...
};
```

---

## Interceptors

```typescript
// Functional interceptor
export const monInterceptor: HttpInterceptorFn = (req, next) => {
  // ...
  return next(req);
};
```

---

## ApiService — usage

```typescript
// Paramètres de requête (query params)
this.api.get<Page<LigneBudgetaireDTO>>('/lignes-budgetaires', {
  exerciceId: this.exerciceId(),
  page: 0,
  size: 20,
  directionId: this.directionId() ?? undefined,
});

// Corps de requête
this.api.post<LigneBudgetaireDTO>('/lignes-budgetaires', dto);
this.api.put<LigneBudgetaireDTO>(`/lignes-budgetaires/${id}`, dto);
this.api.patch<void>(`/lignes-budgetaires/${id}/statut`, { statut: 'D2' });
this.api.delete<void>(`/lignes-budgetaires/${id}`);
```

---

## Vérification des permissions

### Dans le composant TypeScript

```typescript
export class MonComposant {
  private authService = inject(AuthService);

  readonly canCreate = computed(() => this.authService.hasPermission('budget:create'));
  readonly canValidate = computed(() => this.authService.hasPermission('budget:validate'));
}
```

### Dans le template HTML

```html
@if (canCreate()) {
  <button class="btn-primary" (click)="openForm()">Nouvelle ligne</button>
}
```

---

## Gestion des erreurs & toast

```typescript
// Toujours dans le subscribe
this.ligneService.create(dto).subscribe({
  next: (result) => {
    this.toast.show('Ligne créée avec succès', 'success');
    this.loadItems();
  },
  error: (err) => {
    // L'interceptor gère déjà 401/403/500 automatiquement
    // Ajouter ici uniquement les erreurs métier spécifiques
    this.toast.show('Erreur lors de la création', 'error');
  }
});
```

Le `authInterceptor` gère automatiquement :
- 401 → logout + redirection /login
- 403 → toast "Accès refusé"
- 500/502/503 → toast "Erreur serveur"

---

## Routes & permissions

Toujours utiliser `authGuard` + `permissionGuard` pour les routes protégées :

```typescript
{
  path: 'budget/lignes',
  component: ElaborationComponent,
  canActivate: [authGuard, permissionGuard],
  data: { permission: 'ligne:read' }  // permission minimale pour accéder à la route
}
```

---

## Sidebar — ajout d'un item de menu

```typescript
// Dans sidebar.ts — chaque entrée porte la permission qui la rend visible
{
  label: 'Mon Module',
  icon: 'my_icon',
  route: '/mon-module',
  permission: 'module:read',   // la même que data.permission de la route
}
```

- Visibilité **par permission**, jamais par nom de rôle : c'est ce que vérifient la route (`permissionGuard`) et
  le serveur, et l'écran Rôles & Accès suffit pour ouvrir ou fermer un menu à un rôle.
- Une section (menu à sous-entrées) peut porter sa propre permission ; sans sous-entrée visible, elle est masquée.
- Pas de liste de rôles ni de liste d'exclusion dans la sidebar.

---

## Thème et styles

Classes CSS à utiliser (définies dans `styles.scss`) :

```html
<!-- Panneaux -->
<div class="glass-panel">...</div>
<div class="card">...</div>

<!-- Boutons -->
<button class="btn-primary">Valider</button>
<button class="btn-secondary">Annuler</button>

<!-- Tableaux -->
<table class="data-table">...</table>

<!-- Badges de statut -->
<span class="badge badge-success">Adopté</span>
<span class="badge badge-warning">En attente</span>
<span class="badge badge-danger">Rejeté</span>
<span class="badge badge-info">Soumis</span>

<!-- Formulaires -->
<input class="form-control" />
<select class="form-select">...</select>
```

---

## Impression

```html
<!-- Visible seulement à l'impression -->
<div class="print-only">En-tête officiel A4</div>

<!-- Masqué à l'impression -->
<div class="no-print">Boutons d'action</div>
```

Les en-têtes d'impression incluent le logo DGTCP, le titre du document et le nom du Secrétariat Général.

---

## Anti-patterns à éviter

| Éviter | Préférer |
|--------|---------|
| `HttpClient` directement dans les composants | `ApiService` |
| `class` pour les DTOs | `interface` |
| NgModule | Standalone components |
| Liste de rôles (`onlyRoles`, `excludeRoles`) dans la sidebar | `permission` sur chaque entrée (même permission que la route) |
| Signal comme l-value avec `ngModel` | Binding `[value]`/`(input)` ou FormControl |
| `Observable` non souscrit | Toujours `.subscribe()` ou `async` pipe |
| Permissions hardcodées dans le template | `hasPermission()` via computed signal |

---

## Montants et quantités

- **Montants en FCFA** : entiers (`Long` côté Java, `number` côté TypeScript), sans décimales — le franc CFA n'a pas de subdivision utilisée.
- **Quantités** : décimales admises (`Double`), positives ou nulles.
- **Montant d'une ligne** = quantité × prix unitaire, **arrondi au franc le plus proche** (demi-franc arrondi au-dessus) :
  - serveur, qui fait foi : `LigneBudgetaireService.calculerMontant` (calcul `BigDecimal`, `RoundingMode.HALF_UP`) ; le montant envoyé par le client est ignoré ;
  - écran (aperçus de saisie) : `montantLigne()` de `budget/utils/budget-format.ts`, même règle.
- Ne jamais convertir un produit en `double` par un simple cast `(long)` : il tronque (2,3 × 100 donnerait 229).

---

## Dépendances npm (frontend)

- **Installer** (poste, Docker, CI) : `npm ci` — npm 10 suffit.
- **Ajouter ou mettre à jour** une dépendance : **npm 11** (`npx npm@11 install …`). npm 10 échoue
  (`Cannot read properties of null (reading 'edgesOut')`) sur les dépendances optionnelles de Vitest.
- **Angular** : tous les paquets `@angular/*` à la même version, mis à jour ensemble (`ng update`).
- Contrôle : `npm audit --audit-level=high` (fait aussi par la CI).
