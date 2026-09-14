# Realm localization texts

O Admin Console do Keycloak resolve textos como `${profile.attributes.city}` (labels de
atributos do User Profile) e `${createUser}` (textos genéricos da UI, tipo botões e
títulos de página) via **Realm Localization** — pares chave/valor por locale, guardados
no banco do realm (`Realm Settings → Localization`). Isso **não** faz parte de nenhum
tema versionado neste repositório e não é exportado/importado automaticamente — se o
banco for recriado, restaurado de um snapshot antigo, ou se o realm for reprovisionado,
esses textos se perdem silenciosamente e as labels voltam a aparecer como a chave crua
(ex: `profile.attributes.participationFrequency`).

Esta pasta é a fonte da verdade versionada para reaplicar essas traduções em qualquer
ambiente, usando `apply-realm-localization.sh` (na raiz do repo).

## Arquivos

- `bonde-pt-BR.json` — labels e descrições de todos os atributos/grupos customizados do
  User Profile do realm `bonde` (perfil de usuário do BONDE). Nada disso existe
  nativamente no Keycloak; é 100% específico deste projeto.
- `master-pt-BR.json` — **apenas o delta** sobre a tradução pt-BR que já vem no
  Keycloak para o "chrome" do Admin Console (menus, botões, títulos). O Admin Console
  sempre autentica contra o realm `master`, então é de lá que esses textos vêm. Só
  incluímos aqui as poucas chaves que a tradução oficial do Keycloak deixa em inglês
  (gap upstream, não bug nosso) — não faz sentido duplicar as ~3800 chaves que o
  Keycloak já traduz sozinho.

## Pré-requisito nos realms (fora do escopo destes JSONs)

Estas flags de `Realm Settings → General → Localization` precisam estar assim em
**ambos** os realms (`master` e `bonde`) para que qualquer uma dessas traduções seja
sequer considerada — sem isso, o Admin Console ignora o realm default e usa o idioma do
navegador:

- Internationalization: **habilitado**
- Supported locales: **`pt-BR`** (único — é isso que força pt-BR independente do
  Accept-Language do navegador; se adicionar `en` de volta, navegador em inglês volta a
  ganhar prioridade)
- Default locale: **`pt-BR`**

Não há endpoint para "importar" esses três campos junto com os textos; se o realm for
recriado do zero, configure-os manualmente (ou via `kcadm.sh update realms/<realm> -s
internationalizationEnabled=true -s 'supportedLocales=["pt-BR"]' -s
defaultLocale=pt-BR`) antes de rodar o script de apply.

## Como reaplicar

```sh
./apply-realm-localization.sh
```

Veja `apply-realm-localization.sh --help` para apontar para outro ambiente. O apply é
um merge (`POST .../localization/{locale}`) — não apaga chaves existentes que não
estejam nos JSONs aqui.
