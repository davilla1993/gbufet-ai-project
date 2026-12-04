import { PermissionDTO, PermissionGroup } from '../../models/user.model';

/**
 * Domaines métier de l'écran « Rôles et accès », dans l'ordre du cycle budgétaire.
 * Le préfixe d'une permission (« liquidation » dans « liquidation:write ») désigne son domaine ;
 * plusieurs préfixes peuvent partager un domaine (virements, transferts, réaffectations).
 */
const DOMAINES: { cle: string; libelle: string; icone: string; prefixes: string[] }[] = [
  { cle: 'exercice',     libelle: 'Exercices et trimestres',    icone: 'event',                  prefixes: ['exercice', 'trimestre'] },
  { cle: 'budget',       libelle: 'Élaboration du budget',      icone: 'edit_note',              prefixes: ['budget', 'saisie'] },
  { cle: 'ligne',        libelle: 'Lignes et nomenclature',     icone: 'list_alt',               prefixes: ['ligne', 'nomenclature'] },
  { cle: 'amenagement',  libelle: 'Aménagements budgétaires',   icone: 'swap_horiz',             prefixes: ['amenagement', 'virement'] },
  { cle: 'liquidation',  libelle: 'Liquidations',               icone: 'payments',               prefixes: ['liquidation', 'prestataire'] },
  { cle: 'compte',       libelle: 'Compte Fonds d\'Équipement', icone: 'account_balance',        prefixes: ['compte'] },
  { cle: 'restitution',  libelle: 'Tableaux de bord et états',  icone: 'insights',               prefixes: ['dashboard', 'reporting'] },
  { cle: 'navigation',   libelle: 'Menus et périmètre',         icone: 'menu_open',              prefixes: ['menu', 'scope', 'direction'] },
];

const AUTRES = { cle: 'autres', libelle: 'Autres', icone: 'more_horiz' };

function prefixe(p: PermissionDTO): string {
  return p.name.split(':')[0];
}

/**
 * Regroupe les permissions par domaine (ordre de DOMAINES, domaines vides omis), triées par
 * description dans chaque domaine. Un préfixe inconnu tombe dans « Autres ».
 */
export function grouperParDomaine(perms: PermissionDTO[]): PermissionGroup[] {
  const groupes = new Map<string, PermissionGroup>();
  const domaineDe = (p: PermissionDTO) => DOMAINES.find(d => d.prefixes.includes(prefixe(p))) ?? AUTRES;

  for (const p of perms) {
    const d = domaineDe(p);
    if (!groupes.has(d.cle)) groupes.set(d.cle, { name: d.cle, libelle: d.libelle, icone: d.icone, permissions: [] });
    groupes.get(d.cle)!.permissions.push(p);
  }
  const ordre = [...DOMAINES.map(d => d.cle), AUTRES.cle];
  return ordre
    .filter(cle => groupes.has(cle))
    .map(cle => {
      const g = groupes.get(cle)!;
      return { ...g, permissions: [...g.permissions].sort((a, b) => a.description.localeCompare(b.description, 'fr')) };
    });
}

/** Texte de recherche d'une permission : description et code technique, sans accents ni casse. */
export function normaliser(texte: string): string {
  return texte.normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase().trim();
}
