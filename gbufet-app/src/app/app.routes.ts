import { Routes } from '@angular/router';
import { authGuard } from './core/guards/auth.guard';
import { permissionGuard } from './core/guards/permission.guard';
import { saisieNonEnregistreeGuard } from './core/guards/saisie-non-enregistree.guard';
import { LoginComponent } from './features/auth/components/login/login';

// Chaque écran est chargé à la première visite (loadComponent) : seul l'écran de connexion
// fait partie du chargement initial.
export const routes: Routes = [
  { path: 'login', component: LoginComponent, title: 'Connexion' },
  { path: 'auth/set-password', loadComponent: () => import('./features/auth/components/set-password/set-password').then(m => m.SetPasswordComponent), canActivate: [authGuard], title: 'Définir votre mot de passe' },
  { path: 'auth/verify-2fa',   loadComponent: () => import('./features/auth/components/verify-2fa/verify-2fa').then(m => m.VerifyTwoFaComponent), title: 'Double authentification' },
  { path: '', redirectTo: 'dashboard', pathMatch: 'full' },
  { path: 'mon-compte', loadComponent: () => import('./features/auth/components/mon-compte/mon-compte').then(m => m.MonCompteComponent), canActivate: [authGuard], data: { fil: ['Mon compte'] } },

  { path: 'dashboard',            loadComponent: () => import('./features/reporting/components/dashboard/dashboard').then(m => m.DashboardComponent), canActivate: [authGuard], data: { fil: ['Tableau de bord'] } },

  // Paramétrage
  { path: 'admin/permissions',    loadComponent: () => import('./features/iam/components/permissions/permissions').then(m => m.PermissionsComponent),       canActivate: [authGuard, permissionGuard], data: { fil: ['Administration', 'Rôles et accès'], permission: 'role:read' } },
  { path: 'admin/prestataires',   loadComponent: () => import('./features/execution/components/prestataires/prestataires').then(m => m.PrestatairesComponent), canActivate: [authGuard, permissionGuard], data: { fil: ['Paramétrage système', 'Prestataires'], permission: 'prestataire:read' } },
  { path: 'admin/directions',     loadComponent: () => import('./features/iam/components/directions/directions').then(m => m.DirectionsComponent),          canActivate: [authGuard, permissionGuard], data: { fil: ['Administration', 'Directions'], permission: 'direction:read' } },
  { path: 'admin/exercices',      loadComponent: () => import('./features/budget/components/exercices/exercices').then(m => m.ExercicesComponent),           canActivate: [authGuard, permissionGuard], data: { fil: ['Élaboration budgétaire', 'Exercices budgétaires'], permission: 'exercice:display' } },
  { path: 'admin/nomenclature',   loadComponent: () => import('./features/budget/components/nomenclature/nomenclature').then(m => m.NomenclatureComponent),  canActivate: [authGuard, permissionGuard], data: { fil: ['Paramétrage système', 'Nomenclature budgétaire'], permission: 'nomenclature:read' } },
  { path: 'admin/users',          loadComponent: () => import('./features/iam/components/users/users').then(m => m.UsersComponent),                          canActivate: [authGuard, permissionGuard], data: { fil: ['Administration', 'Utilisateurs'], permission: 'user:read' } },
  { path: 'admin/postes',         loadComponent: () => import('./features/iam/components/postes/postes').then(m => m.PostesComponent),                       canActivate: [authGuard, permissionGuard], data: { fil: ['Administration', 'Postes'], permission: 'direction:read' } },
  { path: 'admin/2fa',            loadComponent: () => import('./features/iam/components/two-fa-settings/two-fa-settings').then(m => m.TwoFaSettingsComponent), canActivate: [authGuard, permissionGuard], data: { fil: ['Administration', 'Double authentification'], permission: '2fa:manage' } },

  // Budget
  { path: 'budget/lignes',        loadComponent: () => import('./features/budget/components/elaboration/elaboration').then(m => m.ElaborationComponent),     canActivate: [authGuard, permissionGuard], canDeactivate: [saisieNonEnregistreeGuard], data: { fil: ['Élaboration budgétaire', 'Saisie des lignes'], permission: 'ligne:read' } },

  // Exécution
  { path: 'execution/liquidation', loadComponent: () => import('./features/execution/components/liquidation/liquidation').then(m => m.LiquidationComponent), canActivate: [authGuard, permissionGuard], data: { fil: ['Exécution budgétaire', 'Liquidations'], permission: 'liquidation:read' } },
  { path: 'execution/amenagement', loadComponent: () => import('./features/execution/components/amenagement/amenagement').then(m => m.AmenagementComponent), canActivate: [authGuard, permissionGuard], data: { fil: ['Exécution budgétaire', 'Aménagement budgétaire'], permission: 'amenagement:read' } },

  // Clôtures (trimestres et exercice) : OD, CDFM et TGE
  { path: 'clotures',             loadComponent: () => import('./features/cloture/components/clotures/clotures').then(m => m.CloturesComponent),           canActivate: [authGuard, permissionGuard], data: { fil: ['Clôtures'], permission: 'cloture:read' } },

  // Compte Fonds d'Équipement
  { path: 'compte/releve',        loadComponent: () => import('./features/execution/components/releve/releve').then(m => m.ReleveComponent),                 canActivate: [authGuard, permissionGuard], data: { fil: ["Compte Fonds d'Équipement"], permission: 'dashboard:compte' } },

  // Reporting
  { path: 'reporting/etats',      loadComponent: () => import('./features/reporting/components/reporting/reporting').then(m => m.ReportingComponent),         canActivate: [authGuard, permissionGuard], data: { fil: ['Reporting et rapports', 'États budgétaires'], permission: 'reporting:read' } },
  { path: 'reporting/display',    loadComponent: () => import('./features/reporting/components/reporting-display/reporting-display').then(m => m.ReportingDisplayComponent), canActivate: [authGuard, permissionGuard], data: { fil: ['Reporting et rapports', 'Reporting budgétaire'], permission: 'reporting:read' } },

  // Supervision
  { path: 'supervision/audit',    loadComponent: () => import('./features/supervision/components/audit/audit').then(m => m.AuditComponent),                  canActivate: [authGuard, permissionGuard], data: { fil: ['Supervision', "Journal d'audit"], permission: 'audit:read' } },
];
