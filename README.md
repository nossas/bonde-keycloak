# BONDE Auth (Keycloak)

Primeiro execute o banco de dados:

```sh
docker compose up -d postgres
```

Após o `postgres` iniciado, execute o keycloak:

```sh
docker compose up -d keycloak
```

Você pode acessar ao `keycloak` em [http://localhost:8181](http://localhost:8181) com usuário `admin` e senha `admin`.

## Traduções (Realm Localization)

As labels dos campos de perfil de usuário e alguns textos do Admin Console vêm de
"Realm Localization" — configuração que vive no banco do realm, não neste repositório.
Veja [i18n/realm-localization/](i18n/realm-localization/) para o histórico versionado
desses textos e como reaplicá-los (`./apply-realm-localization.sh`) caso um ambiente
precise ser reprovisionado.