/**
 * Page renvoyée par l'API (Spring Data, sérialisation VIA_DTO) :
 * les métadonnées de pagination sont dans le sous-objet `page`.
 */
export interface Page<T> {
  content: T[];
  page: {
    size: number;
    number: number;
    totalElements: number;
    totalPages: number;
  };
}
