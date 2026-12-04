# En-têtes transmis à l'application (inclus dans chaque location de sygefe.conf).
proxy_http_version 1.1;
proxy_set_header Connection "";
proxy_set_header Host              $host;
# Chaîne des adresses : poste de l'agent, proxy central, puis ce nginx. L'application ne lit que les
# entrées posées par des proxys de confiance (TRUSTED_PROXIES dans .env) : elle retrouve ainsi
# l'adresse réelle de l'agent pour le journal d'audit et le limiteur de connexion.
proxy_set_header X-Forwarded-For   $proxy_add_x_forwarded_for;
proxy_set_header X-Forwarded-Proto $sygefe_proto;
proxy_set_header X-Forwarded-Host  $host;
# Référence de la requête, reprise dans les logs de l'application et ses messages d'erreur
proxy_set_header X-Request-Id      $request_id;
proxy_read_timeout 120s;
