/** Enregistre un contenu binaire sur le poste sous le nom donné (lien temporaire, clic). */
export function downloadBlob(blob: Blob, filename: string): void {
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = filename;
  link.click();
  URL.revokeObjectURL(url);
}

/**
 * Télécharge un contenu texte sous forme de fichier.
 * Le contenu est transmis tel quel : l'appelant ajoute son éventuel BOM et choisit le type MIME.
 */
export function downloadTextFile(content: string, filename: string, mimeType: string): void {
  downloadBlob(new Blob([content], { type: mimeType }), filename);
}
