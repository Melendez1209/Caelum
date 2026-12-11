package com.melendez.caelum.util.llm

import androidx.annotation.StringRes
import com.melendez.caelum.R

/** Which preset a provider was added from; custom providers are filled in by the user. */
enum class LlmProviderOption(val value: Int, @StringRes val labelRes: Int) {
    LONG_CAT(1, R.string.llm_provider_longcat),
    DOUBAO(2, R.string.llm_provider_doubao),
    GLM(3, R.string.llm_provider_glm),
    QWEN(4, R.string.llm_provider_qwen),
    DEEPSEEK(5, R.string.llm_provider_deepseek),
    MIMO(6, R.string.llm_provider_mimo),
    KIMI(7, R.string.llm_provider_kimi),
    CUSTOM(8, R.string.llm_provider_custom);

    companion object {
        fun from(value: Int): LlmProviderOption =
            entries.firstOrNull { it.value == value } ?: CUSTOM
    }
}

/** The endpoint and model a provider preset fills in for the student. */
data class LlmProviderPreset(
    val option: LlmProviderOption,
    val defaultBaseUrl: String,
    val defaultModel: String
)

object LlmProviderPresets {
    val LONG_CAT = LlmProviderPreset(
        LlmProviderOption.LONG_CAT,
        "https://api.longcat.chat/openai",
        "LongCat-2.5"
    )

    // Volcengine Ark serves the OpenAI-compatible API under /api/v3, without a /v1 segment.
    val DOUBAO = LlmProviderPreset(
        LlmProviderOption.DOUBAO,
        "https://ark.cn-beijing.volces.com/api/v3",
        "doubao-pro-32k"
    )

    // Zhipu's compatible API lives under /api/paas/v4.
    val GLM = LlmProviderPreset(
        LlmProviderOption.GLM,
        "https://open.bigmodel.cn/api/paas/v4",
        "glm-4-flash"
    )

    val QWEN = LlmProviderPreset(
        LlmProviderOption.QWEN,
        "https://dashscope.aliyuncs.com/compatible-mode/v1",
        "qwen-plus"
    )

    val DEEPSEEK = LlmProviderPreset(
        LlmProviderOption.DEEPSEEK,
        "https://api.deepseek.com/v1",
        "deepseek-chat"
    )

    // Xiaomi MiMo's OpenAI-compatible API; the developer portal is platform.xiaomimimo.com.
    val MIMO = LlmProviderPreset(
        LlmProviderOption.MIMO,
        "https://api.xiaomimimo.com/v1",
        "mimo-v2.6-pro"
    )

    // Moonshot AI's OpenAI-compatible API.
    val KIMI = LlmProviderPreset(
        LlmProviderOption.KIMI,
        "https://api.moonshot.cn/v1",
        "kimi-k3.1-pro"
    )

    val CUSTOM = LlmProviderPreset(LlmProviderOption.CUSTOM, "", "")

    fun find(option: LlmProviderOption): LlmProviderPreset = when (option) {
        LlmProviderOption.LONG_CAT -> LONG_CAT
        LlmProviderOption.DOUBAO -> DOUBAO
        LlmProviderOption.GLM -> GLM
        LlmProviderOption.QWEN -> QWEN
        LlmProviderOption.DEEPSEEK -> DEEPSEEK
        LlmProviderOption.MIMO -> MIMO
        LlmProviderOption.KIMI -> KIMI
        LlmProviderOption.CUSTOM -> CUSTOM
    }
}

/** Stable grade values stored in settings, matching the desktop app's StudentGrade. */
object StudentGrade {
    const val NONE = 0
    const val JUNIOR_FIRST = 1
    const val JUNIOR_SECOND = 2
    const val JUNIOR_THIRD = 3
    const val SENIOR_FIRST = 4
    const val SENIOR_SECOND = 5
    const val SENIOR_THIRD = 6

    val ALL = listOf(
        JUNIOR_FIRST,
        JUNIOR_SECOND,
        JUNIOR_THIRD,
        SENIOR_FIRST,
        SENIOR_SECOND,
        SENIOR_THIRD
    )

    @StringRes
    fun label(grade: Int): Int = when (grade) {
        JUNIOR_FIRST -> R.string.grade_junior_first
        JUNIOR_SECOND -> R.string.grade_junior_second
        JUNIOR_THIRD -> R.string.grade_junior_third
        SENIOR_FIRST -> R.string.grade_senior_first
        SENIOR_SECOND -> R.string.grade_senior_second
        SENIOR_THIRD -> R.string.grade_senior_third
        else -> 0
    }
}
