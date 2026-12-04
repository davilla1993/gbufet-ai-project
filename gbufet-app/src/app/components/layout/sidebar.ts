import { Component, HostListener, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule, RouterLink, RouterLinkActive } from '@angular/router';
import { AuthService } from '../../features/auth/services/auth.service';
import { LayoutService } from '../../core/services/layout.service';
import { environment } from '../../../environments/environment';

interface NavItem {
  label: string;
  icon: string;
  route?: string;
  permission?: string;
  children?: NavItem[];
  expanded?: boolean;
}

@Component({
  selector: 'app-sidebar',
  standalone: true,
  imports: [CommonModule, RouterModule, RouterLink, RouterLinkActive],
  templateUrl: './sidebar.html',
  styleUrl: './sidebar.scss'
})
export class SidebarComponent {
  private authService = inject(AuthService);
  readonly layout = inject(LayoutService);

  @HostListener('document:keydown.escape')
  fermerSurEchap(): void { this.layout.fermerMenu(); }
  readonly envEtiquette = environment.etiquette;
  readonly envVersion = environment.version;

  private navItems = signal<NavItem[]>([
    {
      label: 'Tableau de bord',
      icon: 'dashboard',
      route: '/dashboard'
    },
    {
      label: 'Élaboration budgétaire',
      icon: 'pending_actions',
      expanded: true,
      permission: 'ligne:read',
      children: [
        { label: 'Saisie des lignes',        icon: 'edit_note',      route: '/budget/lignes' },
        { label: 'Exercices budgétaires',    icon: 'calendar_today', route: '/admin/exercices', permission: 'exercice:display' },
      ]
    },
    {
      label: 'Exécution budgétaire',
      icon: 'insights',
      expanded: false,
      permission: 'liquidation:read',
      children: [
        { label: 'Liquidations',        icon: 'payments',       route: '/execution/liquidation' },
        { label: 'Aménagement budgétaire',   icon: 'swap_horiz',     route: '/execution/amenagement', permission: 'amenagement:read' },
      ]
    },
    {
      label: 'Compte Fonds d\'Équipement',
      icon: 'account_balance',
      route: '/compte/releve',
      permission: 'dashboard:compte'
    },
    {
      label: 'Clôtures',
      icon: 'lock_clock',
      route: '/clotures',
      permission: 'cloture:read'
    },
    {
      label: 'Reporting et rapports',
      icon: 'description',
      expanded: false,
      permission: 'reporting:read',
      children: [
        { label: 'Reporting budgétaire', icon: 'visibility', route: '/reporting/display', permission: 'reporting:read' },
        { label: 'États budgétaires', icon: 'print',      route: '/reporting/etats',   permission: 'reporting:read' }
      ]
    },
    {
      label: 'Paramétrage système',
      icon: 'admin_panel_settings',
      expanded: false,
      permission: 'menu:settings',
      children: [
        { label: 'Nomenclature budgétaire', icon: 'folder_copy',    route: '/admin/nomenclature', permission: 'nomenclature:read' },
        { label: 'Prestataires',        icon: 'handshake',      route: '/admin/prestataires', permission: 'prestataire:read'  },
      ]
    },
    {
      label: 'Administration',
      icon: 'manage_accounts',
      expanded: false,
      permission: 'menu:admin',
      children: [
        { label: 'Utilisateurs',        icon: 'group',          route: '/admin/users',       permission: 'user:read'      },
        { label: 'Rôles et accès',      icon: 'security',       route: '/admin/permissions', permission: 'role:read'      },
        { label: 'Directions',         icon: 'apartment',      route: '/admin/directions',  permission: 'direction:read' },
        { label: 'Postes',             icon: 'work',           route: '/admin/postes',      permission: 'direction:read' },
        { label: 'Double authentification', icon: 'phonelink_lock', route: '/admin/2fa',         permission: '2fa:manage'     },
      ]
    },
    {
      label: 'Supervision',
      icon: 'troubleshoot',
      expanded: false,
      permission: 'menu:supervision',
      children: [
        { label: 'Journal d\'audit',    icon: 'manage_search',  route: '/supervision/audit'       },
      ]
    },
  ]);

  filteredNavItems = computed(() => {
    return this.navItems().reduce<NavItem[]>((acc, item) => {
      if (item.permission && !this.authService.hasPermission(item.permission)) {
        return acc;
      }
      if (item.children) {
        const visibleChildren = item.children.filter(child => {
          if (child.permission && !this.authService.hasPermission(child.permission)) return false;
          return true;
        });
        if (visibleChildren.length === 0) return acc;
        acc.push({ ...item, children: visibleChildren });
      } else {
        acc.push(item);
      }
      return acc;
    }, []);
  });

  toggleMenu(item: NavItem) {
    if (item.children) {
      this.navItems.update(items => {
        const original = items.find(i => i.label === item.label);
        if (original) original.expanded = !original.expanded;
        return [...items];
      });
    }
  }
}
