package com.cacaoforecast.ai.ml

/**
 * Parâmetros centralizados do motor de visão computacional e pós-processamento.
 * Facilita auditoria, calibração em campo e ajuste de desempenho entre dispositivos.
 */
object DetectionConfig {
    const val ASSET_COUNT_MODEL = "detector.tflite"
    const val ASSET_DISEASE_MODEL = "detector_doenca.tflite"

    const val INPUT_SIZE = 640
    const val IMAGE_MAX_DECODE_DIM = 1280

    const val DEFAULT_COUNT_THRESHOLD = 0.30f
    const val DEFAULT_DISEASE_THRESHOLD = 0.25f
    const val GLOBAL_DISEASE_FLOOR = 0.16f
    const val MAX_RESULTS = 100

    const val NMS_IOU_SAME_CLASS = 0.45f
    const val NMS_IOU_CROSS_CLASS = 0.55f
    const val FUSION_MIN_IOU = 0.20f

    const val MOSAIC_MAX_BOX_NORM_SPAN = 0.24f
    const val MOSAIC_MIN_IOU = 0.12f
    const val MOSAIC_FAST_BUDGET_MS = 1200L
    const val MOSAIC_MID_BUDGET_MS = 2800L
    const val MOSAIC_FAST_MAX_CROPS = 12
    const val MOSAIC_MID_MAX_CROPS = 4

    const val GPU_PREFS_NAME = "cacao_gpu_guard"
    const val GPU_MAX_WARM_FRAME_MS = 900L
}
