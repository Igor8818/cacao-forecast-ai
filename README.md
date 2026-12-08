# CacauForecast IA

[![Android CI](https://github.com/Igor8818/cacao-forecast-ai/actions/workflows/android-ci.yml/badge.svg)](https://github.com/Igor8818/cacao-forecast-ai/actions/workflows/android-ci.yml)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![TensorFlow Lite](https://img.shields.io/badge/TFLite-2.16.1%20%7C%20GPU%20%2B%20XNNPACK-FF6F00?logo=tensorflow&logoColor=white)
![Unit Tests](https://img.shields.io/badge/Unit%20Tests-57%20Passing-2EA44F)
![License](https://img.shields.io/badge/License-MIT-0D6E4E)

Aplicativo Android nativo (**100% Offline-First**, pacote `com.cacaoforecast.ai`) para **previsão de safra de cacau (`@`, `kg`, sacas de 60 kg)**, **monitoramento fitossanitário em campo** e **alerta quarentenário de Monilíase** com visão computacional embarcada em dois estágios.

<details>
<summary>🇺🇸 <strong>Read in English — Executive Summary for Tech Recruiters &amp; Engineering Teams</strong></summary>

**CacauForecast IA** is a production-grade, **100% offline-first native Android application** (`Kotlin 2.0.21`, `Jetpack Compose Material 3`, `Room SQLite`, `CameraX 1.5.3`, `TensorFlow Lite 2.16.1`) built for cacao harvest forecasting, phytosanitary risk detection, and grower decision-making without internet connectivity.

- **Field-Ready Ergonomics & Plain-Language Reports:** 3-tab reporting hub (**`Resumo` → `Parcial` → `Cumulativo`**) designed for low-tech-literacy rural operators (`Só Cacau Bom` vs. `Tudo no Pé`, harvest scoreboard in arrobas/bags/kg, commercial revenue simulator in `R$/@`, and actionable plot guidance).
- **Resilient Field Sampling (`1..NPF`):** Atomic per-plant persistence in Room SQLite (`IN_PROGRESS` → `COMPLETED`) enables instant recovery after battery loss or OS process death, keeping temporary photos isolated in private storage and purging them upon completion.
- **Parallel Dual On-Device Computer Vision Pipeline:** Dedicated thread-affine executors (`cacao-ml-worker` & `cacao-ml-disease-worker`) sharing oriented bitmaps (`BitmapExifLoader.loadSharedOrientedBitmap`), centralized thresholds ([`DetectionConfig.kt`](app/src/main/java/com/cacaoforecast/ai/ml/DetectionConfig.kt)), native `DirectByteBuffer` I/O, optional `GpuDelegate` with synthetic non-zero output sanity validation and transparent CPU `XNNPACK` fallback, adaptive `2×2` mosaic inspection, and morpho-colorimetric disease refinement (`Podridão Parda`, `Monilíase`, `Sadio`, `Vassoura-de-Bruxa`).
- **Agronomic Math & Historical Snapshots:** Computes both **Gross Biological Potential (`NFT`)** and **Net Marketable Harvest (`NFS`)**, guards `NFT == 0`, deduplicates intra-month evaluations per plot, freezes historical plot parameters (`snapshot_*`), and triggers immediate quarantine alerts upon any `Monilíase` detection.
- **Reporting, Calibration & Backup:** Native multi-page `PdfDocument` generator with mandatory disclaimer footer and one-tap WhatsApp sharing (`FileProvider`), Excel-ready `.csv` research export (UTF-8 BOM), post-harvest `Estimated vs. Real (@)` cumulative chart, and integrity-checked SQLite backup/restore (`PRAGMA wal_checkpoint(FULL)` + `PRAGMA integrity_check` + automatic rollback).
- **Verified Quality:** **57 JVM + Robolectric unit tests across 15 suites** running automatically on GitHub Actions (`Android CI`).

</details>

---

## Capturas Reais (Samsung Galaxy A13 • Campo)

<div align="center">
  <table>
    <tr>
      <td align="center" width="33%">
        <b>IA Embarcada + Revisão 1-Toque</b><br/><br/>
        <img src="docs/assets/screen_deteccao_ia.jpg" width="230" alt="Detecção e Revisão CacauForecast IA" />
        <br/><sub>Modelos duplos TFLite com classificação Sadio, P. Parda, Monilíase e Vassoura</sub>
      </td>
      <td align="center" width="33%">
        <b>Resumo da Safra (`Só Cacau Bom`)</b><br/><br/>
        <img src="docs/assets/screen_resumo_topo.jpg" width="230" alt="Resumo Placar da Safra" />
        <br/><sub>Previsão em arrobas, sacas de 60 kg, kg secos, rendimento e barra de saúde</sub>
      </td>
      <td align="center" width="33%">
        <b>Ação, Valor R$ e PDF WhatsApp</b><br/><br/>
        <img src="docs/assets/screen_resumo_base.jpg" width="230" alt="Simulador Comercial e WhatsApp" />
        <br/><sub>Atalho para colheita real, simulador em R$ e envio de PDF em 1 toque</sub>
      </td>
    </tr>
  </table>
</div>

---

## Arquitetura do Pipeline Offline-First

```mermaid
flowchart TD
    Cam["CameraX 1600x1200 / Galeria"] --> Exif["BitmapExifLoader (Cache Compartilhado 1280px)"]
    Exif --> Buf["Buffers Nativos 640x640 RGB + Saida Plana"]
    Buf --> M1["detector.tflite (Thread worker / GPU ou XNNPACK)"]
    Buf --> M2["detector_doenca.tflite (Thread disease-worker / XNNPACK)"]
    M1 --> Fusion["Fusao IoU >= 0.20 + CacaoColorHeuristics + Mosaico 2x2"]
    M2 --> Fusion
    Fusion --> Review["Revisao Rapida 1-Toque (Sadio / PP / MO / VB)"]
    Review --> Room["Room SQLite (amostras_planta + avaliacoes snapshot_*)"]
    Room --> Calc["ForecastCalculator & FarmReportConsolidator"]
    Calc --> UI["Resumo da Safra + Parcial + Cumulativo + Alerta Moniliase"]
    Calc --> PDF["PdfDocument Multi-Pagina + FileProvider (WhatsApp / CSV)"]
```

## Principais Capacidades
- **Gestão Hierárquica Offline:** Cadastro e arquivamento seguro (*soft delete*) de Fazendas e Roças / Quadras (`Área ha`, `NPT`, `FA`, `NPF`) persistidos no Room (`SQLite`).
- **Amostragem Resiliente em Campo (`1..NPF`):** Captura via CameraX (`1600×1200`) ou `Galeria`, retomada automática de sessões `IN_PROGRESS` após queda de bateria/processo, trava de finalização antes de `NPF/NPF` e ajuste manual direto sobre a imagem.
- **Motor Duplo TFLite Otimizado (`TfliteFruitAnalysisEngine` + `DetectionConfig`):** Execução paralela em CPUs 6+ núcleos com decodificação compartilhada de imagem, leitura de pixels em lote, mosaico `2×2` adaptativo ao orçamento de latência, `GpuDelegate` opcional com validação real de tensores de saída e fallback automático para `XNNPACK`.
- **Relatórios Pensados para o Produtor (`Resumo` | `Parcial` | `Cumulativo`):** Alternância simples entre **`Só Cacau Bom` (`NFS`)** e **`Tudo no Pé` (`NFT`)**, semáforo fitossanitário, alerta quarentenário automático de Monilíase, deduplicação por quadra no mês e simulador comercial (`R$/@`, `kg`, `sacas 60 kg`).
- **Evolução Pós-Colheita & Backup `.db`:** Lançamento de **Produção Real (`@`)** no histórico da quadra, gráfico temporal `Estimada vs. Real (@)`, PDF multi-página com `Disclaimer` no WhatsApp, exportação `.csv` (UTF-8 BOM) e backup/restauração SQLite com `wal_checkpoint(FULL)` e rollback automático.

## Stack Técnica
- **Linguagem / UI:** Kotlin `2.0.21`, Jetpack Compose (Material 3), Navigation Compose `2.8.5`
- **Build / SDK:** AGP `8.9.1`, Gradle `8.11.1`, KSP `2.0.21-1.0.28`, `minSdk = 26`, `compileSdk = 35`, `targetSdk = 35`, Release ARM (`armeabi-v7a`, `arm64-v8a`) com R8
- **Persistência & ML:** Room `2.6.1`, CameraX `1.5.3`, TensorFlow Lite `2.16.1` (`tensorflow-lite` + `tensorflow-lite-gpu`), ExifInterface `1.3.7`
- **Testes:** JUnit 4, Kotlinx Coroutines Test `1.9.0`, Robolectric `4.14.1`, Room Testing

## Suíte de Testes Automatizados (57 Testes em 15 Suítes)

| Camada | Suítes | Cobertura Principal |
| :--- | :---: | :--- |
| **Domínio & Matemática** | 4 suítes | Fórmulas `NFT`/`NFS`, guarda `NFT == 0`, consolidação ponderada de painel, curva cumulativa e presets agronômicos |
| **Room & Backup SQLite** | 3 suítes | Snapshot histórico imutável, isolamento `IN_PROGRESS`, deduplicação mensal, seed demo `"Sempre Viva"`, WAL checkpoint e rollback |
| **Visão Computacional & ML** | 3 suítes | Decodificação YOLO `[1,5,8400]` / `[1,8,8400]`, NMS, fusão IoU `0.20`, heurística CEPEC, EXIF e headers `TFL3` |
| **ViewModels, PDF & CSV** | 5 suítes | Sessão `1..NPF`, seletor das 3 doenças, CRUD/filtros, paginação PDF multi-página, PDF cumulativo, alerta Monilíase e exportação `.csv` |

## Build e Verificação Local

**Linux / macOS:**
```bash
./gradlew testDebugUnitTest assembleDebug assembleRelease
```

**Windows (PowerShell):**
```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat testDebugUnitTest assembleDebug assembleRelease
```

## Documentação Adicional
- Guia prático em linguagem acessível: [docs/MANUAL_APRESENTACAO_E_USO.md](docs/MANUAL_APRESENTACAO_E_USO.md)
- Blueprint arquitetural e tarefas: [docs/PLAN.md](docs/PLAN.md)
