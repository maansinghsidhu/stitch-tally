# StitchTally — Política de Privacidade

**Última atualização:** 2026-12-03 · **ID do pacote:** `io.appfactory.stitchtally`

> **Idiomas:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | **Português (Brasil)** | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Dados de artesanato no dispositivo primeiro
Seus projetos de tricô e crochê, contadores vinculados, marcos de carreira, cálculos de amostra e estoque de fios rodam **100% no seu dispositivo** usando armazenamento local Room e DataStore.

## 2. Zero anúncios e zero rastreadores
O StitchTally não contém **SDKs de publicidade**, **análises comportamentais** nem **bibliotecas de rastreamento de terceiros**.

## 3. Modo offline de código aberto (Variante `foss`)
A compilação `foss` de código aberto (distribuída no F-Droid, IzzyOnDroid e GitHub Releases) contém **zero SDKs de nuvem e zero telemetria de rede**. Todos os projetos, contadores e exportações JSON/PDF permanecem estritamente no aparelho, salvo se você compartilhar um arquivo explicitamente pelo Android Share.

## 4. Sincronização na nuvem e Assistente IA opcionais (Variante `play`)
O login é estritamente opcional. Se você optar por entrar com Google ou E-mail na versão do Google Play:
- A autenticação é isolada no tenant dedicado do StitchTally no Identity Platform (`stitch-tally-bsqw3`).
- Snapshots de backup na nuvem são armazenados exclusivamente sob seu UID no banco isolado do StitchTally no Firestore (`stitch-tally`).
- O Assistente de IA só envia sua pergunta opcional quando você toca explicitamente no botão de orientação.
- Você pode sair ou excluir permanentemente sua conta e backups na nuvem a qualquer momento em **Ajustes**.

## 5. Controle local e portabilidade de dados
Você tem controle total sobre seus dados o tempo todo:
- Exporte todos os projetos, contadores, marcos e estoque de fios em JSON portátil diretamente em **Ajustes**.
- Exporte Fichas de Projeto imprimíveis em PDF pelo compartilhamento do Android.
- Limpe o cache temporário de exportação com um toque.
- Exclua projetos individuais ou sua conta na nuvem a qualquer momento dentro do aplicativo.
