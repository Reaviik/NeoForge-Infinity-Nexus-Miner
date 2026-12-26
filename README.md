# Infinity Ore Miner — setup multi-versão (NeoForge)

Um único projeto Gradle com **uma subpasta por versão do Minecraft**, migrado das pastas
`../NeoForge-Infinity-Nexus-Miner-<versão>` **sem alterar as origens**.

Cada versão tem seu próprio `build/`, `run/`, `libs/`, `src/generated/resources/`,
`META-INF/neoforge.mods.toml`, dependências e NeoForge — não há interferência entre elas.
`gradlew`, `gradle/`, `gradle.properties`, `common/` e o `build.gradle` central existem uma única vez.

## Versões migradas

| Pasta | Minecraft | NeoForge | Java | Versão do mod | Parchment |
|---|---|---|---|---|---|
| `versions/1.21` | 1.21 | 21.0.167 | 21 | 4.0.3-1.21.x | 2024.07.28 |
| `versions/1.21.1` | 1.21.1 | 21.1.235 | 21 | 6.0.3-1.21.1 | 2024.11.17 (convertido de NeoGradle) |
| `versions/1.21.5` | 1.21.5 | 21.5.66-beta | 21 | 6.0.4-1.21.5 | 2025.04.19 |
| `versions/26.1.2` | 26.1.2 | 26.1.2.124 | 25 | 8.1.0-26.1.2 | — |
| `versions/26.2` | 26.2 | 26.2.0.93 | 25 | 9.0.0-26.2 | — |
| `versions/26.3` | 26.3 | 26.3.0.103 | 25 | 10.0.0-26.3 | — |
| `versions/26.4` | 26.4 | 26.4.0.34-beta | 25 | 11.0.0-26.4 | — |
| `versions/26.4.1` | 26.4.1 | 26.4.1.5-beta | 25 | 12.0.0-26.4.1 | — |

A `26.2` foi portada a partir da `26.1.2` (código e resources), com dependências atualizadas
para 26.2 (GuideME, JEI, Jade e `infinity_nexus_core-9.0.0-26.2.jar` em `libs/`); a dependência
`pipez` não foi incluída porque não há artefato para 26.2.

A `26.3` foi portada a partir da `26.2`, com dependências atualizadas para 26.3 (GuideME, JEI,
Jade e `infinity_nexus_core-10.0.0-26.3.jar` em `libs/`) e ajustes de API do 26.3: config em
`ModConfig.Type.LOCAL` (não existe mais `COMMON`), `ConfigCommand` removido (comando `/reload`
próprio mantido), combustível via `DataComponents.COOKING_FUEL`, remoção dos codecs de bloco
(`MapCodec`/`codec()`), `PoseStack.rotate(...)` no lugar de `mulPose(Quaternionf)` e data gen
com `GatherDataRegistryEntriesEvent` (loot tables e recipes/avanços via `RecipeProvider`) e
`GatherDataEvent.Client` (tags e modelos), com os loot tables regerados no formato do 26.3.
O `runData` regerou apenas os 41 loot tables de bloco; o restante dos resources gerados ficou idêntico à 26.2.

A `26.4` foi portada a partir da `26.3`, com dependências atualizadas para 26.4 (JEI,
MezzConfig, Jade e `infinity_nexus_core-11.0.0-26.4.jar` em `libs/`; GuideME não tem versão
26.4 e foi removido) e ajustes de API do 26.4: sons de bloco via
`BlockBehaviour.Properties.sound(BlockSoundSets.*)` (não existe mais `SoundType`), registro de
telas e renderizadores de block entity com `DependentDeferredRegister` (no lugar de
`RegisterMenuScreensEvent` / `EntityRenderersEvent.RegisterRenderers`), menus com
`ExtendedMenuSupplier` e `writeClientSideData` (extra data enviado por `AdvancedOpenScreenPayload`),
telas com `extractLabels(GuiGraphicsExtractor)` / `extractBackground(GuiGraphicsExtractor)` de um
argumento e `GuiPipeline.TEXTURED`, `getUpdateTag(HolderGetter.Provider)` (o provider de
`saveWithFullMetadata` continua `HolderLookup.Provider`), data gen com
`GatherDataEvent.Client#addProvider` e os novos construtores dos providers, e argumentos de
comando com `StringArgument` / `DoubleArgument` (os tipos crus do Brigadier não são mais
serializáveis). O `runData` regerou os mesmos 125 arquivos de resources da 26.3, sem diferenças.

A `26.4.1` foi portada a partir da `26.4`, com NeoForge `26.4.1.5-beta`, MezzConfig `0.7.6`
(JEI e Jade mantidos) e `infinity_nexus_core-12.0.0-26.4.1.jar` em `libs/`. Ajuste de API do
26.4.1 no construtor de `ModBlockLootTableProvider` (`LootTableSubProvider.Context` → `Context`).
O `runData` regerou os mesmos 125 arquivos de resources da 26.4, sem diferenças.

Notas da migração:
- Em `1.21.1` a origem usava NeoGradle com `implementation "net.neoforged:neoforge:${neo_version}"`;
  essa linha foi removida porque o ModDevGradle fornece o NeoForge via `neoForge { version = ... }`.
- Em `26.1.2` havia propriedades de Parchment (`2025.12.20`) sem repositório que as publicasse
  e sem configuração de Parchment no `build.gradle` original; foram removidas para manter o build válido.

## Estrutura

```text
├─ gradlew / gradlew.bat / gradle/wrapper/
├─ settings.gradle              # lista de versões
├─ build.gradle                 # ModDevGradle, toolchains, repos, runs, processResources
├─ gradle.properties            # mod_id, mod_name, mod_license, mod_authors, mod_description
├─ common/src/main/             # 248 arquivos idênticos nas versões portadas (java + resources)
└─ versions/<mc>/
   ├─ gradle.properties         # minecraft_version, neoforge_version, java_version, mod_version, ranges
   ├─ build.gradle              # dependências próprias (CurseMaven / libs locais)
   ├─ libs/                     # jars locais (infinity_nexus_core)
   └─ src/
      ├─ main/
      │  ├─ java/               # código específico desta versão
      │  └─ resources/
      │     ├─ META-INF/neoforge.mods.toml   # template original (placeholders expandidos)
      │     └─ ...              # assets/data que diferem entre versões
      └─ generated/resources/   # saída de data generation preservada
```

Os **248 arquivos com hash idêntico nas versões portadas** ficam em `common/src/main/` e são
adicionados como `srcDir` de cada subprojeto — cada versão compila o mesmo código contra o
**seu próprio** Minecraft/NeoForge, sem conflito de classpath entre versões. Os demais
arquivos (assets/data específicos de cada versão) ficam em `versions/<mc>/src/main/`, e
arquivos de uma versão têm prioridade sobre `common/` em caso de mesmo caminho.

`processResources` expande `META-INF/neoforge.mods.toml` com as propriedades compartilhadas
+ as de cada versão (`minecraft_version_range`, `neo_version_range`, `neo_version`,
`loader_version_range`, `mod_version`, etc.), preservando o conteúdo original de cada `mods.toml`.

## Comandos

```powershell
.\gradlew.bat :versions:1.21.1:runClient
.\gradlew.bat :versions:26.1.2:runClient
.\gradlew.bat :versions:26.1.2:build
.\gradlew.bat :versions:26.2:build
.\gradlew.bat build                 # gera os JARs das versões com src/
.\gradlew.bat jar_26.1.2            # gera apenas o JAR da 26.1.2
.\gradlew.bat runClient_26.1.2      # inicia apenas o cliente da 26.1.2
.\gradlew.bat runServer_26.1.2      # inicia apenas o servidor da 26.1.2
.\gradlew.bat runData_26.1.2        # roda apenas o data gen da 26.1.2
```

No painel Gradle do IntelliJ, as tasks por versão aparecem em
**InfinityNexusMiner > Tasks > jars** (`jar_<versao>`) e
**InfinityNexusMiner > Tasks > runs** (`runClient_<versao>`, `runServer_<versao>`,
`runData_<versao>`) — clique em uma para agir só naquela versão,
sem disparar as tasks agregadas de todas.

No IntelliJ: **File > Open** na pasta raiz e importe como projeto Gradle. Cada versão
aparece como um módulo com suas próprias run configurations.

## Adicionar ou atualizar uma versão

- Atualize `neo_version` / `mod_version` no `versions/<mc>/gradle.properties` (ou ajuste
  `minecraft_version_range` / `neo_version_range` se necessário).
- Para uma versão nova: crie `versions/<mc>/gradle.properties`, `build.gradle` (dependências),
  `libs/` e `src/main/`, e adicione `include 'versions:<mc>'` em `settings.gradle`.
- O JDK é provisionado automaticamente (21 e 25); não é preciso trocar `JAVA_HOME`.
- `.gradle/`, `build/` e `run/` estão no `.gitignore`.
