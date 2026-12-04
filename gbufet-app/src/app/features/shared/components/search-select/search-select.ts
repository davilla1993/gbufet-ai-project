import {
  Component, ElementRef, HostListener, TemplateRef, computed, contentChild, forwardRef,
  inject, input, output, signal, viewChild
} from '@angular/core';
import { NgTemplateOutlet } from '@angular/common';
import { ControlValueAccessor, NG_VALUE_ACCESSOR } from '@angular/forms';

let nextId = 0;

interface Groupe<T> { cle: string; premier: T; options: { item: T; index: number }[]; }

/**
 * Liste déroulante avec recherche (à la Select2), liée à un FormControl : la valeur est l'identifiant
 * de l'option (`valueFn`). Filtre côté navigateur sur `searchFn`. Gabarits facultatifs projetés :
 * `#option` (une option), `#selected` (option choisie), `#group` (en-tête de groupe, avec `count`).
 */
@Component({
  selector: 'app-search-select',
  standalone: true,
  imports: [NgTemplateOutlet],
  templateUrl: './search-select.html',
  styleUrl: './search-select.scss',
  providers: [{ provide: NG_VALUE_ACCESSOR, useExisting: forwardRef(() => SearchSelectComponent), multi: true }]
})
export class SearchSelectComponent<T = unknown> implements ControlValueAccessor {
  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef);

  items = input.required<T[]>();
  valueFn = input.required<(item: T) => string>();
  /** Texte affiché par défaut (option et sélection). */
  labelFn = input<(item: T) => string>(item => String(item));
  /** Texte sur lequel porte la recherche (par défaut : le libellé). */
  searchFn = input<((item: T) => string) | undefined>(undefined);
  /** Clé de regroupement (facultative). */
  groupFn = input<((item: T) => string) | undefined>(undefined);
  placeholder = input('Rechercher…');
  searchPlaceholder = input('Code ou libellé…');
  emptyText = input('Aucun résultat');
  invalid = input(false);
  ariaLabel = input<string | undefined>(undefined);

  /** Option choisie par l'utilisateur (null quand il efface). */
  selectedItem = output<T | null>();

  readonly optionTpl = contentChild<TemplateRef<{ $implicit: T }>>('option');
  readonly selectedTpl = contentChild<TemplateRef<{ $implicit: T }>>('selected');
  readonly groupTpl = contentChild<TemplateRef<{ $implicit: T; count: number }>>('group');
  private readonly searchInput = viewChild<ElementRef<HTMLInputElement>>('searchInput');
  private readonly triggerEl = viewChild<ElementRef<HTMLElement>>('trigger');

  readonly listId = `ss-list-${nextId++}`;
  value = signal('');
  disabled = signal(false);
  open = signal(false);
  query = signal('');
  active = signal(0);

  filtered = computed(() => {
    const q = this.query().toLowerCase().trim();
    if (!q) return this.items();
    const texte = this.searchFn() ?? this.labelFn();
    return this.items().filter(i => texte(i).toLowerCase().includes(q));
  });

  groupes = computed<Groupe<T>[]>(() => {
    const groupFn = this.groupFn();
    const map = new Map<string, Groupe<T>>();
    this.filtered().forEach((item, index) => {
      const cle = groupFn ? groupFn(item) : '';
      if (!map.has(cle)) map.set(cle, { cle, premier: item, options: [] });
      map.get(cle)!.options.push({ item, index });
    });
    return Array.from(map.values());
  });

  courant = computed(() => {
    const v = this.value();
    return v ? this.items().find(i => this.valueFn()(i) === v) ?? null : null;
  });

  private onChange: (v: string) => void = () => {};
  private onTouched: () => void = () => {};

  writeValue(v: string | null): void { this.value.set(v ?? ''); }
  registerOnChange(fn: (v: string) => void): void { this.onChange = fn; }
  registerOnTouched(fn: () => void): void { this.onTouched = fn; }
  setDisabledState(d: boolean): void { this.disabled.set(d); if (d) this.close(false); }

  optionId(index: number): string { return `${this.listId}-${index}`; }

  toggle(): void { this.open() ? this.close() : this.ouvrir(); }

  ouvrir(): void {
    if (this.disabled()) return;
    this.query.set('');
    const i = this.filtered().findIndex(it => this.valueFn()(it) === this.value());
    this.active.set(Math.max(i, 0));
    this.open.set(true);
    setTimeout(() => this.searchInput()?.nativeElement.focus());
  }

  close(refocus = true): void {
    if (!this.open()) return;
    this.open.set(false);
    this.onTouched();
    if (refocus) this.triggerEl()?.nativeElement.focus();
  }

  choisir(item: T): void {
    this.value.set(this.valueFn()(item));
    this.onChange(this.value());
    this.selectedItem.emit(item);
    this.close();
  }

  effacer(event: Event): void {
    event.stopPropagation();
    this.value.set('');
    this.onChange('');
    this.onTouched();
    this.selectedItem.emit(null);
  }

  onSearch(q: string): void { this.query.set(q); this.active.set(0); }

  onTriggerKey(e: KeyboardEvent): void {
    if (['Enter', ' ', 'ArrowDown'].includes(e.key)) { e.preventDefault(); this.ouvrir(); }
  }

  onSearchKey(e: KeyboardEvent): void {
    const n = this.filtered().length;
    switch (e.key) {
      case 'ArrowDown': e.preventDefault(); if (n) this.active.update(i => (i + 1) % n); this.scrollActive(); break;
      case 'ArrowUp':   e.preventDefault(); if (n) this.active.update(i => (i - 1 + n) % n); this.scrollActive(); break;
      case 'Enter':     e.preventDefault(); if (n) this.choisir(this.filtered()[this.active()]); break;
      case 'Escape':    e.preventDefault(); this.close(); break;
      case 'Tab':       this.close(false); break;
    }
  }

  private scrollActive(): void {
    setTimeout(() => this.host.nativeElement.querySelector(`#${this.optionId(this.active())}`)
      ?.scrollIntoView({ block: 'nearest' }));
  }

  @HostListener('document:mousedown', ['$event'])
  onDocument(e: MouseEvent): void {
    if (this.open() && !this.host.nativeElement.contains(e.target as Node)) this.close(false);
  }
}
