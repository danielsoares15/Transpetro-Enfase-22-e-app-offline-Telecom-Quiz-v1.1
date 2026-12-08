# Transpetro Telecom Quiz & Provas Oficiais (Ênfase 22)

[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-BOM%202024.10.01-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Android](https://img.shields.io/badge/Android-API%2024--35-3DDC84?logo=android&logoColor=white)](https://developer.android.com/)
[![Offline TTS](https://img.shields.io/badge/Voz-pt--BR%20100%25%20Offline-008542)](#voz-offline-e-requisitos-do-dispositivo)

Repositório com o acervo oficial de provas e gabaritos da **Transpetro — Ênfase 22: Engenharia de Telecomunicações** (Fundação Cesgranrio) e o aplicativo Android **Transpetro Telecom Quiz**, desenvolvido em **Kotlin + Jetpack Compose** para treino rápido **100% offline** com narração e feedback por voz em português (`pt-BR`).

Autor: **[Daniel Soares De Oliveira (@danielsoares15)](https://github.com/danielsoares15)** • **[Download do APK (Releases)](https://github.com/danielsoares15/Transpetro-Enfase-22-e-app-offline-Telecom-Quiz-v1.1/releases)**

---

## Sumário

- [Visão Geral](#visão-geral)
- [Provas Oficiais Incluídas](#provas-oficiais-incluídas)
- [Funcionalidades do Aplicativo (`TranspetroQuizApp`)](#funcionalidades-do-aplicativo-transpetroquizapp)
- [Banco de Questões por Disciplina](#banco-de-questões-por-disciplina)
- [Arquitetura e Estrutura do Projeto](#arquitetura-e-estrutura-do-projeto)
- [Stack Técnica](#stack-técnica)
- [Como Compilar, Testar e Instalar](#como-compilar-testar-e-instalar)
- [Voz Offline e Requisitos do Dispositivo](#voz-offline-e-requisitos-do-dispositivo)

---

## Visão Geral

O projeto une duas frentes para estudo focado de Engenharia de Telecomunicações na Transpetro:

1. **Acervo oficial em PDF** na raiz do repositório com cadernos de provas e gabaritos definitivos (2012, 2018 e 2023).
2. **Aplicativo Android nativo (`TranspetroQuizApp`)** com 40 questões curadas sem dependência de diagramas/figuras, roteiros falados naturais para acerto/erro, timer configurável em ritmo acelerado e modo **Sprint Ouvinte** para estudar apenas ouvindo.

<p align="center">
  <img src="./docs/app-home.jpg" alt="Transpetro Telecom Quiz rodando no Android" width="320" />
</p>

---

## Provas Oficiais Incluídas

| Ano | Prova / Cargo (Cesgranrio) | Arquivo da Prova | Gabarito Definitivo |
| :--- | :--- | :--- | :--- |
| **2023** | Prova 21 — Engenharia de Telecomunicações | [`Transpetro_2023_Prova_21_Engenharia_de_Telecomunicacoes.pdf`](./Transpetro_2023_Prova_21_Engenharia_de_Telecomunicacoes.pdf) | [`Transpetro_2023_Gabarito_Definitivo_Nivel_Superior.pdf`](./Transpetro_2023_Gabarito_Definitivo_Nivel_Superior.pdf) |
| **2018** | Prova 29 — Engenheiro(a) Júnior (Telecomunicações) | [`Transpetro_2018_Prova_29_Engenheiro_Junior_Telecomunicacoes.pdf`](./Transpetro_2018_Prova_29_Engenheiro_Junior_Telecomunicacoes.pdf) | [`Transpetro_2018_Gabarito_Definitivo_Nivel_Superior.pdf`](./Transpetro_2018_Gabarito_Definitivo_Nivel_Superior.pdf) |
| **2012** | Prova 13 — Engenheiro(a) Júnior (Telecomunicações) | [`Transpetro_2012_Prova_13_Engenheiro_Junior_Telecomunicacoes.pdf`](./Transpetro_2012_Prova_13_Engenheiro_Junior_Telecomunicacoes.pdf) | [`Transpetro_2012_Gabarito_Definitivo_Nivel_Superior.pdf`](./Transpetro_2012_Gabarito_Definitivo_Nivel_Superior.pdf) |

---

## Funcionalidades do Aplicativo (`TranspetroQuizApp`)

- **4 Modos de Estudo:**
  - **Simulado Completo (40 questões):** percorre toda a base ou a disciplina filtrada, com opção de embaralhar questões.
  - **Sprint Rápido (10 questões):** seleção aleatória de 10 questões para treinos curtos.
  - **Sprint Ouvinte • Só Áudio (10 questões):** modo passivo em que você não precisa tocar nas alternativas — o app narra a pergunta (`1/2`), faz uma breve pausa, destaca automaticamente a alternativa correta em verde e explica o porquê (`2/2`), avançando para a próxima questão com controles de **Pausar / Retomar** e **Ver resposta / Próxima**.
  - **Refazer apenas as que errei:** revisão focada nas questões erradas e nas expiradas por tempo ao final de um simulado.
- **Timer Regressivo Configurável (`TimerPace`):**
  - **2x (4h em 2h):** `103s` (`1m43s`) por questão — metade do tempo útil de 4h para 70 questões.
  - **2x Bruto (4h30 em 2h15):** `116s` (`1m56s`) por questão.
  - **Real (4h úteis):** `206s` (`3m26s`) por questão.
  - **Livre:** cronômetro sem limite por questão.
- **Leitura e Feedback por Voz Offline:**
  - Narra automaticamente o enunciado ao abrir cada questão (configurável via toggle) e oferece botão **Ouvir / Parar** na tela da questão.
  - Ao responder, informa imediatamente o motivo do acerto ou erro com velocidade ajustável (`1.0x`, `1.25x`, `1.35x`, `1.5x`), tons curtos de confirmação (`ToneGenerator`) e feedback tátil (`VIBRATE` / `LocalHapticFeedback`).
  - Avanço automático para a próxima questão ao terminar a fala (`UtteranceProgressListener.onDone()`), com botão de pular fala a qualquer momento.
- **Interface Material 3 Responsiva:**
  - Suporte a tema claro/escuro automático, `enableEdgeToEdge()`, orientação retrato/paisagem e largura centralizada (`widthIn(max = 680.dp)`) para boa leitura em smartphones e tablets.

---

## Banco de Questões por Disciplina

O arquivo [`TranspetroQuizApp/app/src/main/assets/questoes_transpetro.json`](./TranspetroQuizApp/app/src/main/assets/questoes_transpetro.json) reúne **40 questões** sem dependência de figuras (**30** da prova Cesgranrio 2023 e **10** da prova Cesgranrio 2018), conferidas com os gabaritos definitivos pós-recursos:

| Disciplina | Quantidade |
| :--- | :---: |
| Redes IP e QoS | 7 |
| Sistemas Ópticos e SDH | 6 |
| Antenas e Propagação | 5 |
| Redes Locais e Wi-Fi | 5 |
| Segurança da Informação | 4 |
| Sistemas via Satélite | 4 |
| Comunicações Celulares (5G) | 2 |
| Regulação e Espectro | 2 |
| Telefonia e Videoconferência | 2 |
| Princípios de Telecomunicações | 1 |
| Probabilidade e Processos | 1 |
| Redes IP e MPLS | 1 |
| **Total** | **40** |

Cada questão no JSON segue a estrutura abaixo para evitar ruídos de leitura na síntese de voz:

```json
{
  "id": 1,
  "banca": "Cesgranrio - Transpetro 2023 (Q21)",
  "area": "Antenas e Propagação",
  "enunciado": "Texto limpo da questão...",
  "alternativas": [
    "A) ...",
    "B) ...",
    "C) ...",
    "D) ...",
    "E) ..."
  ],
  "correta": 1,
  "audio_acerto": "Boa! ...",
  "audio_erro": "Opa, a correta é a letra B. ..."
}
```

---

## Arquitetura e Estrutura do Projeto

```text
.
├── README.md
├── Transpetro_2012_Gabarito_Definitivo_Nivel_Superior.pdf
├── Transpetro_2012_Prova_13_Engenheiro_Junior_Telecomunicacoes.pdf
├── Transpetro_2018_Gabarito_Definitivo_Nivel_Superior.pdf
├── Transpetro_2018_Prova_29_Engenheiro_Junior_Telecomunicacoes.pdf
├── Transpetro_2023_Gabarito_Definitivo_Nivel_Superior.pdf
├── Transpetro_2023_Prova_21_Engenharia_de_Telecomunicacoes.pdf
└── TranspetroQuizApp/
    ├── .gitignore
    ├── README.md
    ├── build.gradle.kts
    ├── settings.gradle.kts
    ├── gradle.properties
    ├── gradlew / gradlew.bat
    ├── gradle/wrapper/
    └── app/
        ├── build.gradle.kts
        ├── proguard-rules.pro
        └── src/
            ├── main/
            │   ├── AndroidManifest.xml
            │   ├── assets/questoes_transpetro.json
            │   ├── res/
            │   └── java/com/transpetro/telecomquiz/
            │       ├── MainActivity.kt
            │       ├── audio/QuizAudioEngine.kt
            │       ├── data/QuestionRepository.kt
            │       ├── model/Question.kt
            │       └── ui/
            │           ├── QuizViewModel.kt
            │           ├── theme/Theme.kt
            │           └── screens/
            │               ├── HomeScreen.kt
            │               ├── QuizScreen.kt
            │               └── SummaryScreen.kt
            └── test/java/com/transpetro/telecomquiz/
                └── QuizLogicTest.kt
```

---

## Stack Técnica

- **Linguagem:** Kotlin `2.0.21` (JVM target `17`)
- **UI:** Jetpack Compose (BOM `2024.10.01`), Material 3 e Material Icons Extended
- **Build System:** Android Gradle Plugin `8.7.3` + Gradle `8.9`
- **SDK Android:** `compileSdk = 35`, `minSdk = 24` (Android 7.0+), `targetSdk = 35`
- **Voz Offline:** `android.speech.tts.TextToSpeech` (nativo Android) + `ToneGenerator`
- **Testes Unitários:** JUnit `4.13.2`

---

## Como Compilar, Testar e Instalar

### Pré-requisitos
- **JDK 17** (`JAVA_HOME` configurado)
- **Android SDK** com **API 35** (`platforms;android-35` e `build-tools;35.0.0`), ou abrir `TranspetroQuizApp/` diretamente no **Android Studio**.

### Comandos Gradle (dentro de `TranspetroQuizApp/`)

No Windows (PowerShell):

```powershell
cd TranspetroQuizApp
.\gradlew.bat testDebugUnitTest assembleDebug
```

No Linux / macOS:

```bash
cd TranspetroQuizApp
./gradlew testDebugUnitTest assembleDebug
```

- **APK Debug:** `TranspetroQuizApp/app/build/outputs/apk/debug/app-debug.apk`
- **APK Release (R8 + Resource Shrinking):**
  - Se houver um arquivo `TranspetroQuizApp/keystore.properties` (não versionado no `.gitignore`) com `storeFile`, `storePassword`, `keyAlias` e `keyPassword`, `assembleRelease` assina automaticamente o APK final:

```powershell
.\gradlew.bat testReleaseUnitTest assembleRelease
```

### Instalar via ADB

```powershell
adb install -r app/build/outputs/apk/release/app-release.apk
```

---

## Voz Offline e Requisitos do Dispositivo

O aplicativo usa a API nativa `android.speech.tts.TextToSpeech` para manter o APK leve (~1 MB na versão release otimizada). Para ouvir a narração das questões e das explicações:

1. O aparelho precisa ter um serviço `TTS_SERVICE` instalado (por exemplo, **Reconhecimento e síntese de voz do Google** ou **eSpeak NG**).
2. Baixe/ative o pacote de voz **Português (Brasil)** para uso 100% offline nas configurações de acessibilidade/TTS do Android.
3. O app realiza fallback automático entre motores instalados e idiomas (`pt-BR` -> `pt-PT` -> `pt`) e exibe um atalho direto para recarregar o TTS ou abrir as configurações de voz caso nenhum motor seja encontrado. No **Sprint Ouvinte**, se o dispositivo estiver sem motor TTS, o app mantém o avanço visual cronometrado para permitir o estudo pela tela.
