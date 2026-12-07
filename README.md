# File Manager

Gerenciador de arquivos multiplataforma com interface nativa e permissões explícitas. O projeto se inspira na categoria de gerenciadores e compactadores de arquivos, sem copiar código, marca ou recursos proprietários de outros aplicativos.

## Versão 1.0.1 — implementação em desenvolvimento

### Reconhecimento de formatos e ferramentas internas
- Catálogo local por extensão e categoria: imagens/fotografia RAW, vetores/design, 3D/CAD, áudio, vídeo, legendas, Minecraft/mods, ROMs, Windows, Linux/Android, programação/web, documentos/e-books, dados científicos, compactados e imagens de máquinas virtuais.
- Extensões de Minecraft reconhecidas incluem `.jar`, `.mcpack`, `.mcpakc` (alias tolerado), `.mcaddon`, `.mcworld`, `.mctemplate`, `.mcstructure`, `.mcfunction` e `.mcmeta`.
- Arquivos ZIP de pacotes como JAR, MCPACK, MCADDON e MCWORLD podem ser inspecionados e extraídos pelo mecanismo de arquivos compactados; isso não executa mods nem instala conteúdo automaticamente.
- Reprodutor interno de áudio/vídeo usa os codecs disponibilizados pelo Android. A compatibilidade real depende do codec, perfil e dispositivo.
- Editor interno básico permite alterar e salvar texto simples nos formatos legíveis suportados, se o provedor de armazenamento conceder escrita.
- O catálogo informa a categoria de formatos sem visualizador próprio. Reconhecimento não equivale a decodificação, edição, execução ou compatibilidade total. Formatos proprietários, RAW, CAD, 3D, Office avançado e ROMs podem exigir módulos especializados ainda não integrados.
- Pacotes executáveis, scripts, APKs, JARs e ROMs nunca são executados automaticamente pelo reconhecedor.

### Toolchain estável do CI
- Ubuntu: `ubuntu-latest` (imagem GA mais recente do GitHub Actions).
- Windows: `windows-latest` (imagem GA mais recente do GitHub Actions).
- Java de build: Eclipse Temurin 25 LTS; o bytecode-fonte Android continua configurado para Java 17 por compatibilidade do app.
- Node.js: 26 LTS (a linha 27 está em Alpha e não é usada).
- Gradle: 9.9.1; Android Gradle Plugin: 9.5.0.
- Android SDK: API 36 / Build Tools 36.0.0 (API 36 permanece estável; não usar plataforma de preview).
- Android NDK: r30 LTS. CMake permanece em 3.22.1, a versão já integrada e validada na configuração Android atual, para evitar introduzir incompatibilidade no build nativo sem teste.
- O workflow usa `android-actions/setup-android@v4`; a versão anterior tentava instalar o pacote SDK legado `tools`, removido do repositório Android e causador direto da falha.

### Android
- Navegação por pastas autorizadas com Storage Access Framework (SAF).
- Opção de solicitar **Acesso a todos os arquivos** em Android 11 ou superior, usando a tela oficial de acesso especial do sistema.
- Operações SAF: criar pasta, renomear, copiar, mover, excluir e criar arquivos ZIP. A movimentação atual é implementada como cópia seguida da exclusão da origem; não é uma operação atômica.
- Visualizador interno inicial para imagens estáticas, PDF e texto (TXT, CSV, JSON, XML e LOG).
- Reprodução interna inicial de áudio e vídeo, condicionada aos codecs suportados pelo dispositivo.
- Leitura e extração de ZIP, 7Z, TAR, TGZ, TAR.GZ, TAR.BZ2, TBZ2, TAR.XZ e TXZ, por Apache Commons Compress. A extração usa cache privado, valida caminhos e aplica limites de arquivos e bytes.
- Sui/Shizuku: detecção do serviço e solicitação de autorização pela API oficial.
- Shizuku API estável 13.1.5 (Maven Central), com os módulos `api` e `provider` na mesma versão; o `ShizukuProvider` oficial é registrado no Manifest para inicialização e compatibilidade com Shizuku/Sui. Não é dependência beta ou experimental.
- SU: verificação de identidade root somente após ação explícita do usuário.
- Magisk, KernelSU e APatch: detecção dos aplicativos gerenciadores conhecidos e verificação do acesso SU. A presença do gerenciador não garante root funcional; nomes de pacote podem mudar ou ficar ocultos.
- ADB: documentado como canal de depuração externo. Um APK comum não pode habilitar ADB, criar uma conexão ADB consigo mesmo nem obter privilégios de shell por conta própria.
- Permissões declaradas para impedir suspensão durante tarefas que precisem manter a CPU ativa (`WAKE_LOCK`) e permitir serviços em primeiro plano (`FOREGROUND_SERVICE`); não mantêm o telefone acordado continuamente.
- Atalho para as configurações Android de instalação de apps desconhecidos (`REQUEST_INSTALL_PACKAGES`): o usuário decide manualmente se autoriza este app a iniciar instalações; o app não instala APKs silenciosamente. A distribuição pela Google Play está sujeita à política específica dessa permissão.
- SU/root: verificação simples, somente após ação explícita do usuário.

### Windows
- Aplicativo nativo C++/Win32 com navegação por pastas, criação de diretórios, cópia, movimentação e exclusão com confirmação.
- Build separado para x86, x86_64 e ARM64.
- Runtime MSVC configurado estaticamente (/MT); o executável atual não depende de DLLs redistribuíveis de terceiros. DLLs do próprio Windows continuam sendo fornecidas pelo sistema.

### Componentes e linguagens
- **Kotlin:** camada auxiliar de permissões e estado de acesso ao armazenamento Android.
- **Java:** interface Android, navegação SAF, visualizador e operações de arquivos.
- **C e C++:** biblioteca JNI para formatação de tamanhos e componentes nativos Android/Windows.
- **CMake:** compilação da biblioteca Android e do executável Windows.
- **XML:** manifesto Android e manifesto de compatibilidade Windows.
- **JavaScript (Node.js 24):** verificação de configuração das arquiteturas e plataformas na CI.
- **Python 3:** validação de que o APK contém a biblioteca nativa para todas as ABIs.
- C# não foi introduzido nesta etapa: o cliente Windows existente é nativo Win32/C++, e acrescentar um runtime .NET sem um componente .NET funcional criaria dependências e DLLs desnecessárias.

## Permissões e limites do Android

- **Android 11 (API 30) ou superior:** o manifesto declara `MANAGE_EXTERNAL_STORAGE`; o botão do aplicativo abre a página de acesso especial para o usuário autorizar manualmente.
- **Android 7.0 a 9:** o app solicita as permissões de leitura e gravação de armazenamento em tempo de execução.
- **Android 10:** usa o modelo de armazenamento com escopo e o seletor SAF; a permissão antiga de gravação não concede acesso irrestrito.
- Mesmo com “Acesso a todos os arquivos”, o Android mantém restrições sobre diretórios como `Android/data` e a maior parte de `Android`. Cartões SD e unidades USB podem exigir autorização própria pelo seletor do sistema.
- A permissão ampla é sensível e deve ser usada apenas porque o gerenciamento de arquivos é a função principal do aplicativo. Publicação na Google Play exige declaração e aprovação da permissão; a presença no manifesto não garante aprovação.

## Requisitos e compatibilidade

### Android
- **Mínimo: Android 7.0 (API 24).**
- A CI gera **um único APK universal**, sem APKs separados por arquitetura.
- ABIs incluídas: ARM 32 bits (`armeabi-v7a`), ARM 64 bits (`arm64-v8a`), x86 32 bits (`x86`) e x86_64 (`x86_64`).
- A biblioteca nativa é empacotada em `lib/<ABI>/libfilemanager_native.so`; o runtime C++ compartilhado do NDK também é incluído pelo empacotador quando necessário.
- A CI valida a presença da biblioteca JNI em todas as quatro ABIs antes de publicar o artefato.

### Windows
- **Mínimo: Windows 10 versão 1809 (build 17763) ou posterior.**
- O workflow gera ZIPs separados para x86, x86_64 e ARM64.
- O runtime C/C++ da Microsoft é ligado estaticamente. Não há DLL de terceiros a copiar no build atual; dependências nativas futuras deverão ser incluídas junto ao EXE em cada ZIP, com a arquitetura correspondente.
- ARM32 foi temporariamente retirado da matriz de CI devido à limitação do SDK/runner Windows (MSB8087).

## GitHub Actions

Um único workflow, **File Manager - Android APK + Windows ZIPs**, executa jobs separados na mesma execução:
- `file-manager-universal-apk`: APK universal Android, publicado como arquivo APK individual.
- `file-manager-x86`: ZIP Windows x86.
- `file-manager-x86_64`: ZIP Windows x86_64.
- `file-manager-ARM64`: ZIP Windows ARM64.

A CI usa JDK 17, Gradle 9.9.3, Node.js 24, Android NDK 28.2.13676358 e CMake 3.22.1. O script JavaScript valida a matriz de plataformas; o script Python verifica as bibliotecas nativas do APK.

## Build Android

Requer JDK 17, Android SDK, NDK 28.2.13676358, CMake 3.22.1 e Gradle 9.9.3:

    gradle --no-daemon :app:assembleDebug

Saída esperada: `app/build/outputs/apk/debug/app-debug.apk`. A assinatura atual é de depuração e serve para testes.

## Build Windows

Requer Visual Studio C++ Build Tools e CMake:

    cmake -S windows -B build -A x64
    cmake --build build --config Release

## Funcionalidades ainda pendentes

- RAR e formatos GZ/BZ2/XZ avulsos.
- Extração direta de arquivos compactados para uma pasta escolhida pelo usuário; a extração atual ainda usa cache privado.
- Visualizadores e reprodutores internos no Windows; a abertura de arquivos ainda exibe um aviso de indisponibilidade.
- Visualização avançada de documentos Office.
- GIF animado e renderizador SVG dedicado.
- Busca avançada, favoritos, histórico, abas, operações em lote e fila de transferências.
- Renomeação no Windows, prevenção avançada de conflitos e fila de transferências.
- Testes em dispositivos Android físicos e nos três alvos Windows.

A compatibilidade declarada precisa ser confirmada por builds e testes nos sistemas e arquiteturas de destino. Um build bem-sucedido não substitui testes de execução nos dispositivos.

## Licença

O repositório ainda não definiu uma licença de distribuição.


## File Manager Unified API

O contrato único da API está em `api/openapi.yaml` (OpenAPI 3.1.0), com versão independente `1.0.0`. Ele define operações de arquivos, compactação, consulta de tarefas e capacidades.

A API prevê dois transportes com o mesmo contrato:
- **Local (Android):** comunicação por IPC/serviço Android entre dois aplicativos instalados no mesmo dispositivo. O File Manager atua como provedor e o outro app como cliente; o usuário concede acesso e o provedor valida cada operação.
- **Rede (HTTPS):** cliente chama o serviço hospedado e autenticado sem instalar o File Manager. Esse modo trabalha com arquivos enviados ao serviço ou já armazenados nele. Não pode acessar arquivos locais do telefone do cliente sem um agente local instalado.

**Estado atual da implementação (primeira etapa):**
- O transporte Android IPC agora possui um `ContentProvider` exportado em `com.samuel.filemanager.api.LocalApiProvider`.
- Métodos disponíveis: `getCapabilities`, `listFiles` e `getFile`.
- O cliente só pode listar ou consultar URIs de conteúdo para as quais já possui uma concessão de leitura SAF emitida pelo Android. O provedor valida a concessão do UID chamador antes de acessar o item.
- Os identificadores devolvidos em `listFiles` são opacos (Base64 URL-safe) e podem ser enviados a `getFile`.
- O IPC inicial é somente leitura. Cópia, movimentação, exclusão, criação/extração de arquivos compactados, fila de tarefas e escrita ainda não estão implementadas neste canal.
- O IPC não disponibiliza SU, root ou Shizuku.

Exemplo de chamada Android (Java), após o cliente obter sua própria URI de árvore por meio do seletor SAF e manter a concessão:
```java
Uri api = Uri.parse("content://com.samuel.filemanager.api");
Bundle request = new Bundle();
request.putString("uri", treeUri.toString());
Bundle result = getContentResolver().call(
    api, "listFiles", null, request
);
ArrayList<Bundle> items = result.getParcelableArrayList("items");
```

O arquivo OpenAPI descreve o contrato compartilhado, mas não significa que todos os endpoints estejam implementados. O transporte HTTPS continua **não hospedado e indisponível**: ainda seria necessário desenvolver o backend, autenticação, armazenamento, limites e hospedagem. Não há cobrança ou serviço externo necessário para testar o IPC local. Nunca se deve expor comandos SU/root pela rede.
