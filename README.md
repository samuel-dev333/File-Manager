# File Manager

Gerenciador de arquivos multiplataforma com interface nativa e permissões explícitas. O projeto se inspira na categoria de gerenciadores e compactadores de arquivos, sem copiar código, marca ou recursos proprietários de outros aplicativos.

## Versão 1.0.1 — implementação em desenvolvimento

- Android: navegação em pastas autorizadas pelo Storage Access Framework e abertura de arquivos dentro do app.
- Android: visualizador interno inicial para imagens estáticas, PDF e texto (TXT, CSV, JSON, XML e LOG). A decodificação de imagens depende dos formatos suportados pelo Android.
- Android: reprodução interna inicial de áudio e vídeo, condicionada aos codecs suportados pelo dispositivo; extensões reconhecidas incluem MP3, WAV, OGG/Opus, FLAC, AAC, M4A, MP4, WebM, MKV, 3GP, AVI e MOV.
- Android: leitura e extração de ZIP, 7Z, TAR, TGZ, TAR.GZ, TAR.BZ2, TBZ2, TAR.XZ e TXZ, por Apache Commons Compress. A extração usa cache privado, valida caminhos e aplica limites de arquivos e bytes.
- Sui/Shizuku: detecção do serviço e solicitação de autorização pela API oficial.
- SU/root: verificação simples, somente após ação explícita do usuário.
- Windows: janela nativa inicial para escolher e listar pastas.
- Android: um único APK universal com suporte às quatro ABIs configuradas.
- CI: um único workflow do GitHub Actions reúne o build Android e os builds Windows.

## Requisitos mínimos e compatibilidade

### Android

- **Mínimo: Android 7.0 (API 24).**
- A CI gera **um único arquivo APK universal**, sem APKs separados por arquitetura.
- O pacote contempla ARM 32 bits (`armeabi-v7a`), ARM 64 bits (`arm64-v8a`), x86 32 bits (`x86`) e x86_64 (`x86_64`).
- O APK universal só poderá usar bibliotecas nativas de terceiros se elas também fornecerem binários compatíveis com as ABIs incluídas. A aplicação atual ainda não inclui bibliotecas nativas próprias.

### Windows

- **Mínimo: Windows 10 versão 1809 (build 17763) ou posterior.**
- O executável Win32 declara compatibilidade com Windows 10 e usa como baseline de APIs o Windows 10 1809.
- O workflow gera ZIPs separados para x86, x86_64 e ARM64.
- ARM32 foi temporariamente retirado da matriz de CI porque o Windows SDK 10.0.26100 instalado no runner GitHub não oferece suporte à compilação ARM de 32 bits (erro MSB8087). Isso não altera o mínimo de Windows suportado pelo aplicativo.
- O projeto Windows é C++/Win32. A restrição do Multrix que exclui ARM32 decorre do alvo desktop .NET 10 daquele projeto; ela não é automaticamente uma limitação do executável nativo C++ deste repositório.

### Política de evolução do Windows

O File Manager adota a política de compatibilidade documentada no README do repositório Multrix:

| Evento de lançamento oficial | Mínimo planejado do File Manager |
|---|---|
| Baseline atual | Windows 10 |
| Quando Windows 12 for oficialmente lançado | Windows 11 |
| Quando Windows 13 for oficialmente lançado | Windows 12 |
| Quando Windows 14 for oficialmente lançado | Windows 13 |

A regra continua para gerações futuras: após o lançamento oficial do Windows N, o mínimo planejado passa a ser Windows N−1. Isso é uma regra condicional de planejamento, não uma afirmação de que versões futuras já foram lançadas. Cada mudança exige revisão de APIs, toolchain, CI e testes de compatibilidade. O mínimo atual permanece Windows 10 versão 1809 até uma atualização deliberada.

## GitHub Actions

Um único workflow, **File Manager - Android APK + Windows ZIPs**, executa os dois ambientes em jobs separados na mesma execução:

- `file-manager-universal-apk`: APK universal Android, publicado como arquivo APK individual.
- `file-manager-x86`: ZIP Windows x86.
- `file-manager-x86_64`: ZIP Windows x86_64.
- `file-manager-ARM64`: ZIP Windows ARM64.

Os artefatos são publicados separadamente na mesma execução do Actions; o APK não é colocado dentro de ZIP.

## Build Android

Requer JDK 17 e Gradle 9.9.3:

    gradle --no-daemon :app:assembleDebug

A saída esperada é um único APK: `app/build/outputs/apk/debug/app-debug.apk`. A assinatura atual é de depuração e serve para testes; uma distribuição pública exigirá uma chave de assinatura de release protegida.

## Build Windows

Requer Visual Studio C++ Build Tools e CMake:

    cmake -S windows -B build -A x64
    cmake --build build --config Release

A configuração declara Windows 10 1809 como baseline. Os ZIPs de cada arquitetura são produzidos separadamente.

## Integrações Android

- Recursos avançados: Shizuku ou Sui instalado, iniciado e autorizado. Sui utiliza a Shizuku API; não é uma API independente.
- Root é opcional. O aplicativo não tenta obter root automaticamente.
- O acesso comum usa o seletor oficial de pastas do Android; não solicita acesso amplo ao armazenamento por padrão.

## Segurança e limitações atuais

- Nenhum comando privilegiado é executado em segundo plano.
- A checagem SU executa apenas o comando `id` para confirmar a identidade efetiva.
- Windows ainda possui somente a janela nativa de seleção/listagem de pastas; visualizadores internos, reprodutores e integração com arquivos compactados ainda não foram portados.
- RAR, GZ/BZ2/XZ avulsos, criação de arquivos compactados, edição/visualização avançada de documentos Office e suporte universal a codecs/formats ainda não foram implementados.
- APK e EXE são reconhecidos como arquivos, mas não são executados pelo visualizador interno. A instalação/execução depende do sistema operacional e de confirmação do usuário.
- Operações de copiar, mover, excluir, renomear e operações em lote ainda não foram implementadas.
- GIF é exibido como imagem estática nesta versão; animação GIF e SVG ainda não têm renderizador interno dedicado.
- A compatibilidade declarada precisa ser confirmada por builds e testes nos sistemas e arquiteturas de destino. A configuração, sozinha, não prova que um artefato já foi compilado ou executado.

## Licença

O repositório ainda não definiu uma licença de distribuição.
