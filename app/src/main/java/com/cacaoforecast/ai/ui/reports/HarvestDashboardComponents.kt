package com.cacaoforecast.ai.ui.reports

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cacaoforecast.ai.domain.model.PlotReportRowUiModel
import com.cacaoforecast.ai.domain.model.ProductionBasis
import com.cacaoforecast.ai.ui.components.SeverityPill
import com.cacaoforecast.ai.ui.components.SolarCard
import com.cacaoforecast.ai.ui.theme.BoxHealthyColor
import com.cacaoforecast.ai.ui.theme.BoxMoniliaseColor
import com.cacaoforecast.ai.ui.theme.BoxPodridaoColor
import com.cacaoforecast.ai.ui.theme.BoxVassouraColor
import com.cacaoforecast.ai.ui.theme.CacaoForestContainer
import com.cacaoforecast.ai.ui.theme.CacaoForestPrimary
import com.cacaoforecast.ai.ui.theme.CacaoGoldAccent
import com.cacaoforecast.ai.ui.theme.CacaoPodSecondary
import com.cacaoforecast.ai.ui.theme.CacaoSurfaceVariant
import com.cacaoforecast.ai.ui.theme.MoniliaseQuarantineBg
import com.cacaoforecast.ai.ui.theme.MoniliaseQuarantineBorder
import com.cacaoforecast.ai.ui.theme.MoniliaseQuarantineText
import com.cacaoforecast.ai.ui.theme.PodridaoMiniBg
import com.cacaoforecast.ai.ui.theme.PodridaoMiniText
import com.cacaoforecast.ai.ui.theme.SeverityControlledBg
import com.cacaoforecast.ai.ui.theme.SeverityControlledGreen
import com.cacaoforecast.ai.ui.theme.SeverityCriticalBg
import com.cacaoforecast.ai.ui.theme.SeverityCriticalRed
import com.cacaoforecast.ai.ui.theme.SeverityWarningAmber
import com.cacaoforecast.ai.ui.theme.SeverityWarningBg
import com.cacaoforecast.ai.ui.theme.VassouraMiniBg
import com.cacaoforecast.ai.ui.theme.VassouraMiniText
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

@Composable
internal fun HarvestHeroScoreboardCard(
    basis: ProductionBasis,
    displayedArrobas: Double,
    lossArrobas: Double,
    lossPct: Double,
    productivityPorHa: Double,
    evaluatedPlots: Int,
    activePlots: Int,
    healthySharePct: Double,
    ptBr: Locale
) {
    val activeKg = displayedArrobas * 15.0
    val bags60Kg = (activeKg / 60.0).roundToInt()
    val heroTitle = if (basis == ProductionBasis.NET_HEALTHY_NFS) {
        "Previsão de Cacau Bom"
    } else {
        "Carga Total no Pé"
    }
    val healthyPctInt = healthySharePct.roundToInt().coerceIn(0, 100)
    val diseasedPctInt = (100 - healthyPctInt).coerceIn(0, 100)
    val healthyFraction = (healthySharePct / 100.0).toFloat().coerceIn(0f, 1f)

    SolarCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Quanto vai colher?",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CacaoForestContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = heroTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = CacaoForestPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = String.format(ptBr, "%.1f arrobas", displayedArrobas),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = CacaoForestPrimary
                    )
                    Text(
                        text = String.format(ptBr, "≈ %d sacas de 60 kg • %,.0f kg secos", bags60Kg, activeKg),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CacaoSurfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Rendimento",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        Text(
                            text = String.format(ptBr, "%.1f @/ha", productivityPorHa),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = CacaoGoldAccent,
                            maxLines = 1
                        )
                        Text(
                            text = "$evaluatedPlots de $activePlots roças",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }

                val lossColor = if (lossPct >= 20.0) SeverityCriticalRed else CacaoPodSecondary
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CacaoSurfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Perda c/ Doenças",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        Text(
                            text = String.format(ptBr, "%.1f%%", lossPct),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = lossColor,
                            maxLines = 1
                        )
                        Text(
                            text = String.format(ptBr, "%.1f @ perdidas", lossArrobas),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(SeverityCriticalRed.copy(alpha = 0.85f))
                ) {
                    if (healthyFraction > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(healthyFraction)
                                .height(12.dp)
                                .background(SeverityControlledGreen)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "$healthyPctInt% frutos bons",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = SeverityControlledGreen
                    )
                    Text(
                        text = "$diseasedPctInt% doentes",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (diseasedPctInt > 0) SeverityCriticalRed else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
internal fun PlotsHealthAndActionCard(
    farmId: Long,
    rows: List<PlotReportRowUiModel>,
    lossArrobas: Double,
    lossPct: Double,
    healthyFruits: Int,
    podridaoFruits: Int,
    vassouraFruits: Int,
    moniliaseFruits: Int,
    moniliasePlotNames: List<String>,
    onOpenPlotHistory: (Long, Long) -> Unit,
    ptBr: Locale
) {
    val ordered = remember(rows) {
        rows.sortedByDescending { it.producaoExibidaArrobas }
    }
    val maxArrobas = remember(ordered) {
        ordered.maxOfOrNull { it.producaoExibidaArrobas }?.coerceAtLeast(1.0) ?: 1.0
    }
    val worstPlot = remember(rows) {
        rows.maxByOrNull { it.perdasPct }
    }
    var showDiseaseDetails by rememberSaveable {
        mutableStateOf(moniliaseFruits > 0 || lossPct >= 10.0)
    }

    SolarCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Minhas Roças — Saúde e Ação",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            when {
                moniliaseFruits > 0 -> {
                    ManagementNoticeBox(
                        title = "URGENTE: Suspeita de Monilíase (${moniliaseFruits} fruto(s))",
                        body = "Isole a roça ${moniliasePlotNames.joinToString(", ").ifBlank { "afetada" }}, não transporte frutos e chame a CEPLAC/ADAB.",
                        bgColor = MoniliaseQuarantineBg,
                        fgColor = MoniliaseQuarantineText,
                        borderColor = MoniliaseQuarantineBorder
                    )
                }
                lossArrobas > 0.0 && worstPlot != null -> {
                    ManagementNoticeBox(
                        title = String.format(ptBr, "Onde agir primeiro: %s (%.1f%% de perda)", worstPlot.plotName, worstPlot.perdasPct),
                        body = "Retire os frutos doentes dessa roça antes de se espalharem para os frutos sadios.",
                        bgColor = if (worstPlot.perdasPct >= 20.0) SeverityCriticalBg else SeverityWarningBg,
                        fgColor = if (worstPlot.perdasPct >= 20.0) SeverityCriticalRed else SeverityWarningAmber
                    )
                }
                else -> {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SeverityControlledBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = SeverityControlledGreen
                            )
                            Text(
                                "Lavoura sadia neste período. Continue acompanhando nas próximas colheitas.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CacaoForestPrimary
                            )
                        }
                    }
                }
            }

            ordered.forEachIndexed { idx, row ->
                if (idx > 0) HorizontalDivider(color = CacaoSurfaceVariant)
                val barFraction = (row.producaoExibidaArrobas / maxArrobas).toFloat().coerceIn(0.03f, 1f)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onOpenPlotHistory(farmId, row.plotId) }
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = row.plotName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        SeverityPill(severity = row.severity, lossPct = row.perdasPct)
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(CacaoSurfaceVariant)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(barFraction)
                                .height(10.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(CacaoForestPrimary)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = String.format(ptBr, "%.1f @ (%.1f @/ha)", row.producaoExibidaArrobas, row.produtividadeExibidaPorHa),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Lançar colheita real →",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = CacaoForestPrimary
                        )
                    }
                }
            }

            HorizontalDivider(color = CacaoSurfaceVariant)

            TextButton(
                onClick = { showDiseaseDetails = !showDiseaseDetails },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (showDiseaseDetails) "Ocultar detalhes por doença" else "Ver contagem por doença e manejo",
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = if (showDiseaseDetails) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null
                )
            }

            AnimatedVisibility(visible = showDiseaseDetails) {
                PhytosanitaryBreakdownSection(
                    healthyFruits = healthyFruits,
                    podridaoFruits = podridaoFruits,
                    vassouraFruits = vassouraFruits,
                    moniliaseFruits = moniliaseFruits,
                    ptBr = ptBr
                )
            }
        }
    }
}

@Composable
internal fun PhytosanitaryBreakdownSection(
    healthyFruits: Int,
    podridaoFruits: Int,
    vassouraFruits: Int,
    moniliaseFruits: Int,
    ptBr: Locale
) {
    val totalFruits = healthyFruits + podridaoFruits + vassouraFruits + moniliaseFruits
    val healthyPct = if (totalFruits > 0) (healthyFruits * 100.0 / totalFruits) else 100.0
    val slices = remember(healthyFruits, podridaoFruits, vassouraFruits, moniliaseFruits) {
        listOf(
            Triple("Sadios", healthyFruits, BoxHealthyColor),
            Triple("Podridão Parda", podridaoFruits, BoxPodridaoColor),
            Triple("Vassoura-de-Bruxa", vassouraFruits, BoxVassouraColor),
            Triple("Monilíase", moniliaseFruits, BoxMoniliaseColor)
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier.size(110.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(100.dp)) {
                    val strokeW = 20.dp.toPx()
                    val inset = strokeW / 2f
                    val arcSize = Size(size.width - strokeW, size.height - strokeW)
                    val topLeft = Offset(inset, inset)
                    if (totalFruits <= 0) {
                        drawArc(
                            color = CacaoSurfaceVariant,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeW)
                        )
                    } else {
                        var startAngle = -90f
                        slices.forEach { (_, count, color) ->
                            if (count > 0) {
                                val sweep = (count.toFloat() / totalFruits.toFloat()) * 360f
                                drawArc(
                                    color = color,
                                    startAngle = startAngle,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                                )
                                startAngle += sweep
                            }
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = String.format(ptBr, "%.0f%%", healthyPct),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = CacaoForestPrimary
                    )
                    Text(
                        text = "Bons",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                slices.forEach { (label, count, color) ->
                    val pct = if (totalFruits > 0) (count * 100.0 / totalFruits) else 0.0
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .background(color, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = String.format(ptBr, "%d (%.1f%%)", count, pct),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Text(
                    text = "Total nas fotos: $totalFruits frutos",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (podridaoFruits > 0) {
            ManagementNoticeBox(
                title = "Podridão Parda ($podridaoFruits frutos)",
                body = "Colher os frutos maduros a cada 15 dias, retirar os frutos escuros/podres e aplicar fungicida cúprico nas roças mais afetadas.",
                bgColor = PodridaoMiniBg,
                fgColor = PodridaoMiniText
            )
        }
        if (vassouraFruits > 0) {
            ManagementNoticeBox(
                title = "Vassoura-de-Bruxa ($vassouraFruits frutos)",
                body = "Fazer a poda dos ramos secos ('vassouras') e retirar frutos empedrados antes do período das chuvas.",
                bgColor = VassouraMiniBg,
                fgColor = VassouraMiniText
            )
        }
    }
}

@Composable
internal fun ManagementNoticeBox(
    title: String,
    body: String,
    bgColor: Color,
    fgColor: Color,
    borderColor: Color = fgColor.copy(alpha = 0.25f)
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(18.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = fgColor
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = fgColor
                )
            }
        }
    }
}

@Composable
internal fun SimpleSaleEstimatorCard(
    pricePerArrobaText: String,
    onPriceChange: (String) -> Unit,
    netArrobas: Double,
    lossArrobas: Double,
    currencyFmt: NumberFormat
) {
    val price = pricePerArrobaText.replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val netRevenue = netArrobas * price
    val avoidedLossValue = lossArrobas * price

    SolarCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = CacaoForestContainer.copy(alpha = 0.28f)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Valor Estimado em R$",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = pricePerArrobaText,
                onValueChange = onPriceChange,
                label = { Text("Preço da arroba hoje (R$)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Valor estimado do cacau bom:",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = currencyFmt.format(netRevenue),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = CacaoForestPrimary
                        )
                    }

                    if (lossArrobas > 0.0) {
                        HorizontalDivider(color = CacaoSurfaceVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Deixou de ganhar com doenças:",
                                style = MaterialTheme.typography.bodySmall,
                                color = SeverityCriticalRed,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "- ${currencyFmt.format(avoidedLossValue)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = SeverityCriticalRed
                            )
                        }
                    }
                }
            }
        }
    }
}
