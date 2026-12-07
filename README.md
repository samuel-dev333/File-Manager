# File Manager

Gerenciador de arquivos multiplataforma com interface nativa e permissões explícitas. O projeto se inspira na categoria de gerenciadores e compactadores de arquivos, sem copiar código, marca ou recursos proprietários de outros aplicativos.

## Estado inicial 0.1.0

- Android: seletor de pastas pelo Storage Access Framework e listagem de conteúdo.
- Sui/Shizuku: detecção do serviço e solicitação de autorização pela API oficial.
- SU/root: verificação simples, somente após ação explícita do usuário.
- Windows: janela nativa inicial para escolher e listar pastas.
- Android: um único APK universal com suporte às quatro ABIs configuradas.
- Windows: automação para empacotar ZIPs separados por arquitetura.

## Requisitos mínimos e compatibilidade

### Android

- **Mínimo: Android 7.0 (API 24).**
- A CI gera **um único arquivo APK universal**, sem APKs separados por arquitetura.
- O pacote contempla ARM 32 bits (`armeabi-v7a`), ARM 64 bits (`arm64-v8a`), x86 32 bits (`x86`) e x86_64 (`x86_64`).
- O APK universal só poderá usar bibliotecas nativas de terceiros se elas também fornecerem binários compatíveis com as ABIs incluídas. A aplicação atual ainda não inclui bibliotecas nativas próprias.

### Windows

- **Mínimo: Windows 10 versão 1809 (build 17763) ou posterior.**
- O executável Win32 declara a compatibilidade com Windows 10 e usa como baseline de APIs o Windows 10 1809.
- Os pacotes ZIP permanecem separados por arquitetura: x86, x86_64, ARM32 e ARM64. A compilação ARM32 depende de suporte real do toolchain/runner; se o alvo não estiver disponível, o job correspondente falhará em vez de publicar um pacote incorreto.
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

## Build Android

Requer JDK 17 e Gradle 9.9.3:

    gradle --no-daemon :app:assembleDebug

A saída esperada é um único APK: `app/build/outputs/apk/debug/app-debug.apk`. A CI publica esse arquivo individualmente, sem colocá-lo dentro de ZIP. A assinatura atual é de depuração e serve para testes; uma distribuição pública exigirá uma chave de assinatura de release protegida.

## Build Windows

Requer Visual Studio C++ Build Tools e CMake:

    cmake -S windows -B build -A x64 -DCMAKE_BUILD_TYPE=Release
    cmake --build build --config Release

A configuração declara Windows 10 1809 como baseline. Os ZIPs de cada arquitetura são produzidos separadamente.

## Integrações Android

- Recursos avançados: Shizuku ou Sui instalado, iniciado e autorizado. Sui utiliza a Shizuku API; não é uma API independente.
- Root é opcional. O aplicativo não tenta obter root automaticamente.
- O acesso comum usa o seletor oficial de pastas do Android; não solicita acesso amplo ao armazenamento por padrão.

## Segurança e limitações atuais

- Nenhum comando privilegiado é executado em segundo plano.
- A checagem SU executa apenas o comando `id` para confirmar a identidade efetiva.
- Compactação/descompactação, operações em lote, exclusão, movimentação e operações privilegiadas ainda não foram implementadas.
- A compatibilidade declarada precisa ser confirmada por builds e testes nos sistemas e arquiteturas de destino. A configuração, sozinha, não prova que um artefato já foi compilado ou executado.

## Licença

O repositório ainda não definiu uma licença de distribuição.
