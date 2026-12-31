package ly.mihwar.weather.data.engine

import ly.mihwar.weather.data.model.ModelSnapshot
import kotlin.math.abs
import kotlin.math.roundToInt

data class AgreementResult(
    val confidencePct: Int,
    val tempSpreadC: Double,
    val precipSpreadPct: Int,
    val verdictAr: String
)

/**
 * Dynamically computes Model Agreement Confidence (%) from spread across
 * ECMWF (ecmwf_ifs025), ICON (icon_eu / icon_global), and GFS (gfs_seamless)
 * for temperature, precipitation probability, and precipitation totals.
 */
object ModelAgreementCalculator {

    fun compute(models: List<ModelSnapshot>): AgreementResult {
        val active = models.filter { it.available }
        if (active.size < 2) {
            return AgreementResult(
                confidencePct = 72,
                tempSpreadC = 0.0,
                precipSpreadPct = 0,
                verdictAr = "بيانات نموذج واحد متاحة حالياً"
            )
        }

        val temps = active.map { it.tempC.toDouble() }
        val tempSpread = (temps.max() - temps.min())

        val probs = active.map { it.precipProbPct }
        val probSpread = (probs.max() - probs.min())

        val rainAmounts = active.map { it.precipMm }
        val rainSpread = (rainAmounts.max() - rainAmounts.min())

        val snowAmounts = active.map { it.snowCm }
        val snowSpread = (snowAmounts.max() - snowAmounts.min())

        // Weighted penalty model calibrated for Mediterranean & Jabal Akhdar synoptic accuracy
        val tempPenalty = (tempSpread * 5.5).coerceAtMost(28.0)
        val probPenalty = (probSpread * 0.35).coerceAtMost(20.0)
        val rainPenalty = (rainSpread * 0.85).coerceAtMost(14.0)
        val snowPenalty = (snowSpread * 2.5).coerceAtMost(12.0)

        val rawScore = (98.0 - tempPenalty - probPenalty - rainPenalty - snowPenalty)
            .roundToInt()
            .coerceIn(42, 98)

        val verdict = when {
            rawScore >= 88 -> "توافق مرتفع جداً بين النماذج"
            rawScore >= 78 -> "توافق جيد بين النماذج العالمية"
            rawScore >= 65 -> "توافق متوسط — يُنصح بمتابعة التحديث"
            else -> "تباين ملحوظ بين النماذج — حالة جوية متقلبة"
        }

        return AgreementResult(
            confidencePct = rawScore,
            tempSpreadC = (tempSpread * 10.0).roundToInt() / 10.0,
            precipSpreadPct = abs(probSpread),
            verdictAr = verdict
        )
    }
}
