import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { NomenclatureEcranService } from '../../services/nomenclature-ecran.service';
import { NomenclatureElementFormComponent } from './nomenclature-element-form/nomenclature-element-form';
import { NomenclatureVersionFormComponent } from './nomenclature-version-form/nomenclature-version-form';
import { ModaleDirective } from '../../../shared/components/modale/modale';

/**
 * Écran Nomenclature : arbre article > paragraphe > ligne et gestion des versions.
 * L'état et les actions sont dans NomenclatureEcranService ; les formulaires dans des sous-composants.
 */
@Component({
  selector: 'app-nomenclature',
  standalone: true,
  imports: [ModaleDirective, FormsModule, NomenclatureElementFormComponent, NomenclatureVersionFormComponent],
  providers: [NomenclatureEcranService],
  templateUrl: './nomenclature.html',
  styleUrl: './nomenclature.scss'
})
export class NomenclatureComponent implements OnInit {
  readonly ecran = inject(NomenclatureEcranService);

  // Expand/collapse state
  expanded: { [publicId: string]: boolean } = {};

  toggle(publicId: string) {
    this.expanded[publicId] = !this.expanded[publicId];
  }

  isExpanded(publicId: string): boolean {
    return !!this.expanded[publicId];
  }

  ngOnInit() {
    this.ecran.loadVersions();
  }
}
