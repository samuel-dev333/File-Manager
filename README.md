# File Manager

Gerenciador de arquivos multiplataforma com interface nativa e permissões explícitas. O projeto se inspira na categoria de gerenciadores e compactadores de arquivos, sem copiar código, marca ou recursos proprietários de outros aplicativos.

## Estado inicial 0.1.0

- Android: seletor de pastas pelo Storage Access Framework e listagem de conteúdo.
- Sui/Shizuku: detecção do serviço e solicitação de autorização pela API oficial.
- SU/root: verificação simples, somente após ação explícita do usuário.
- Windows: janela nativa inicial para escolher e listar pastas.
- Android: quatro APKs por ABI e um APK universal, gerados como builds debug instaláveis.
- Windows: automação para empacotar ZIPs separados por arquitetura.

## APKs Android

| Pacote | ABI |
|---|---|
| ARM 32 bits | armeabi-v7a |
| ARM 64 bits | arm64-v8a |
| Emulador x86 | x86 |
| Emulador x86_64 | x86_64 |
| Universal | As quatro ABIs acima |

Os APKs são arquivos .apk individuais e não ficam dentro de ZIP. A primeira distribuição da CI usa assinatura de depuração para testes; antes de uma versão pública, será necessário configurar uma chave de assinatura de release.

## ZIPs Windows

A automação tenta gerar ZIPs separados para x86, x86_64, ARM32 e ARM64. A disponibilidade de ferramentas de compilação para Windows ARM32 depende do SDK/toolchain do runner; se o alvo não estiver disponível, o job falhará e nenhum ZIP falso será publicado.

## Requisitos

- Android 6.0 (API 23) ou superior.
- Windows compatível com a arquitetura do pacote.
- Recursos avançados Android: Shizuku ou Sui instalado, iniciado e autorizado. Sui utiliza a Shizuku API; não é uma API independente.
- Root é opcional. O aplicativo não tenta obter root automaticamente.

## Build Android

Requer JDK 17 e Gradle 9.9.3. A CI publica os APKs debug individuais:

    gradle --no-daemon :app:assembleRelease

## Build Windows

Requer Visual Studio 2022 C++ Build Tools e CMake:

    cmake -S windows -B build -A x64 -DCMAKE_BUILD_TYPE=Release
    cmake --build build --config Release

## Segurança e limitações atuais

- O acesso comum usa o seletor oficial de pastas do Android; não solicita acesso amplo ao armazenamento por padrão.
- Nenhum comando privilegiado é executado em segundo plano.
- A checagem SU executa apenas o comando id para confirmar a identidade efetiva.
- Compactação/descompactação, operações em lote, exclusão, movimentação e operações privilegiadas ainda não foram implementadas.

## Licença

O repositório ainda não definiu uma licença de distribuição.
