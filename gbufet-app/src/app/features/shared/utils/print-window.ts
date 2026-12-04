/** Fenêtre d'impression ouverte avant que son document soit prêt. */
export interface FenetreImpression {
  /** Affiche le document, attend les images (armoiries), lance l'impression, puis ferme la fenêtre. */
  imprimer(html: string): void;
  fermer(): void;
}

/**
 * Ouvre tout de suite une fenêtre d'attente, pour un document préparé après un chargement.
 * À appeler pendant le clic : ouverte plus tard, la fenêtre serait bloquée par le navigateur.
 * @returns null si le navigateur a bloqué la fenêtre (pop-ups interdits)
 */
export function ouvrirFenetreImpression(): FenetreImpression | null {
  const win = window.open('', '_blank', 'width=1250,height=900');
  if (!win) return null;
  win.opener = null;
  win.document.write('<!DOCTYPE html><html lang="fr"><body style="font-family: Arial, sans-serif; padding: 24px;">Préparation du document…</body></html>');
  win.document.close();

  return {
    imprimer(html: string): void {
      if (win.closed) return;
      win.document.open();
      win.document.write(html);
      win.document.close();
      const images = Array.from(win.document.images).map(img => img.complete
        ? Promise.resolve()
        : new Promise<void>(fin => { img.onload = img.onerror = () => fin(); }));
      Promise.all(images).then(() => {
        win.focus();
        win.onafterprint = () => win.close();
        win.print();
      });
    },
    fermer(): void { if (!win.closed) win.close(); }
  };
}

/**
 * Ouvre un document HTML autonome dans une fenêtre, lance l'impression, puis ferme la fenêtre.
 * @returns false si le navigateur a bloqué la fenêtre (pop-ups interdits)
 */
export function printHtmlDocument(html: string): boolean {
  const blobUrl = URL.createObjectURL(new Blob([html], { type: 'text/html;charset=utf-8' }));
  const win = window.open(blobUrl, '_blank', 'width=1250,height=900');
  if (!win) {
    URL.revokeObjectURL(blobUrl);
    return false;
  }
  // Pas de 'noopener' dans les features : window.open renverrait null et l'impression serait impossible.
  win.opener = null;
  win.addEventListener('load', () => {
    win.focus();
    win.onafterprint = () => { win.close(); URL.revokeObjectURL(blobUrl); };
    setTimeout(() => win.print(), 200);
  });
  return true;
}
