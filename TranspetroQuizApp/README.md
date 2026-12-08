# Transpetro Telecom Quiz (Offline • Kotlin + Jetpack Compose + TTS)

[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-BOM%202024.10.01-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Android](https://img.shields.io/badge/Android-API%2024--35-3DDC84?logo=android&logoColor=white)](https://developer.android.com/)

Aplicativo Android **100% offline** para treino de questões da **Transpetro — Ênfase 22: Engenharia de Telecomunicações** (banca Fundação Cesgranrio), com narração dos enunciados, explicações imediatas por voz em `pt-BR` via `android.speech.tts.TextToSpeech` e modo passivo **Sprint Ouvinte**.

Autor: **[Daniel Soares De Oliveira (@danielsoares15)](https://github.com/danielsoares15)** • **[Download do APK (Releases)](https://github.com/danielsoares15/Transpetro-Enfase-22-e-app-offline-Telecom-Quiz-v1.1/releases)**

<p align="center">
  <img src="../docs/app-home.jpg" alt="Transpetro Telecom Quiz rodando no Android" width="320" />
</p>

---

## Principais Recursos (`v1.1`)

- **40 questões oficiais curadas:** `app/src/main/assets/questoes_transpetro.json` reúne **30 questões da prova de 2023** e **10 da prova de 2018** sem dependência de gráficos/figuras, conferidas contra os gabaritos definitivos pós-recursos e com roteiros de áudio (`audio_acerto` e `audio_erro`).
- **4 Modos de Sessão:**
  - **Simulado Completo (40 questões)** com filtro por disciplina e embaralhamento opcional.
  - **Sprint Rápido (10 questões aleatórias)** para revisões curtas.
  - **Sprint Ouvinte • Só Áudio (10 questões):** você não precisa responder nada — o app lê a pergunta (`1/2`), revela automaticamente a alternativa certa em verde e explica o porquê (`2/2`), avançando sozinho com botões de **Pausar / Retomar** e **Ver resposta / Próxima**.
  - **Refazer apenas as que errei:** revisão focada nos erros e questões expiradas no resumo final.
- **Timer Regressivo Configurável (`TimerPace`):**
  - `2x (4h em 2h)` — `103s` (`1m43s`) por questão
  - `2x Bruto (4h30 em 2h15)` — `116s` (`1m56s`) por questão
  - `Real (4h úteis)` — `206s` (`3m26s`) por questão
  - `Livre` — sem contagem limite
- **Voz Offline + Audio Feedback:**
  - Leitura automática do enunciado ao abrir cada questão (com toggle nas configurações e botão **Ouvir / Parar** na tela da questão).
  - Fallback entre motores TTS instalados no aparelho (`com.google.android.tts`, etc.) e idiomas (`pt-BR` -> `pt-PT` -> `pt`), com `AudioAttributes` (`USAGE_MEDIA` / `CONTENT_TYPE_SPEECH`).
  - Controle de velocidade (`1.0x`, `1.25x`, `1.35x`, `1.5x`), auto-avanço via `UtteranceProgressListener.onDone()`, tons de confirmação (`ToneGenerator`) e feedback tátil (`VIBRATE`).
  - Fallback visual cronometrado no **Sprint Ouvinte** caso o dispositivo/emulador não tenha serviço `TTS_SERVICE` instalado.
- **UI Material 3 Responsiva:** tema claro/escuro automático, `enableEdgeToEdge()`, suporte a retrato/paisagem/tablets (`widthIn(max = 680.dp)`).

---

## Estrutura do Código

```text
app/src/
├── main/
│   ├── AndroidManifest.xml
│   ├── assets/questoes_transpetro.json
│   ├── res/
│   └── java/com/transpetro/telecomquiz/
│       ├── MainActivity.kt               # Edge-to-edge, navegação de telas, ON_RESUME TTS refresh
│       ├── model/Question.kt             # Modelos, TimerPace, estatísticas e QuestionSpeechFormatter
│       ├── data/QuestionRepository.kt    # Parser do banco JSON em assets/
│       ├── audio/QuizAudioEngine.kt      # Engine TextToSpeech, fallbacks, ToneGenerator e háptico
│       └── ui/
│           ├── QuizViewModel.kt          # Estado, timer regressivo e fluxo do Sprint Ouvinte
│           ├── theme/Theme.kt            # Paleta clara e escura Material 3
│           └── screens/
│               ├── HomeScreen.kt         # Filtros, modos de estudo, timer e status do TTS
│               ├── QuizScreen.kt         # Questão, leitura em voz e painel do Sprint Ouvinte
│               └── SummaryScreen.kt      # Fechamento por disciplina e modo ouvinte
└── test/java/com/transpetro/telecomquiz/
    └── QuizLogicTest.kt                  # Testes JUnit de estatísticas, ritmos e formatter de fala
```

---

## Como Compilar e Testar

Requisitos: **JDK 17** e **Android SDK 35** (`platforms;android-35` e `build-tools;35.0.0`).

```powershell
# Rodar testes unitários e compilar APK Debug
.\gradlew.bat testDebugUnitTest assembleDebug

# Rodar testes unitários e compilar APK Release (R8 + shrinkResources)
.\gradlew.bat testReleaseUnitTest assembleRelease
```

Para assinar o build `release` localmente, crie `keystore.properties` na raiz de `TranspetroQuizApp/` (já listado no `.gitignore`, junto com `keystore/` e `local.properties`):

```properties
storeFile=keystore/seu-keystore.jks
storePassword=sua-senha
keyAlias=seu-alias
keyPassword=sua-senha
```

Instalação via `adb`:

```powershell
adb install -r app/build/outputs/apk/release/app-release.apk
```

> **Nota sobre voz offline:** certifique-se de que o dispositivo possui um serviço TTS ativo (como **Reconhecimento e síntese de voz do Google** ou **eSpeak NG**) com dados de voz em **Português (Brasil)** baixados. Em ROMs AOSP sem `TTS_SERVICE`, o banner inicial avisará a ausência do motor e o **Sprint Ouvinte** usará avanço automático por leitura visual.
