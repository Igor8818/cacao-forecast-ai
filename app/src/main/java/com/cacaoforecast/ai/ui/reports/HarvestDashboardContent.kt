package com.cacaoforecast.ai.ui.reports

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cacaoforecast.ai.domain.model.Farm
import com.cacaoforecast.ai.domain.model.FarmReportUiModel
import com.cacaoforecast.ai.domain.model.ProductionBasis
import com.cacaoforecast.ai.pdf.PdfReportGenerator
import com.cacaoforecast.ai.ui.components.SolarCard
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HarvestDashboardContent(
    farms: List<Farm>,
    filters: ReportFilterState,
    report: FarmReportUiModel?,
    isGeneratingPdf: Boolean,
    onSelectFarm: (Long) -> Unit,
    onSelectPeriod: (Long, Long, String) -> Unit,
    onSelectBasis: (ProductionBasis) -> Unit,
    onOpenPlotHistory: (Long, Long) -> Unit,
    onShareWhatsApp: () -> Unit,
    onShareGenericPdf: () -> Unit,
    onNavigateToFarms: () -> Unit
) {
    if (farms.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            SolarCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Nenhuma fazenda cadastrada", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Cadastre uma fazenda e faça as fotos das roças para acompanhar a previsão da colheita.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onNavigateToFarms,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text("Cadastrar Fazenda")
                    }
                }
            }
        }
        return
    }

    var farmExpanded by remember { mutableStateOf(false) }
    var showPeriodDialog by remember { mutableStateOf(false) }
    var pricePerArrobaText by rememberSaveable { mutableStateOf("350") }

    val selectedFarm = report?.farm ?: farms.first()
    val ptBr = remember { Locale("pt", "BR") }
    val currencyFmt = remember(ptBr) {
        NumberFormat.getCurrencyInstance(ptBr).apply { maximumFractionDigits = 0 }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ExposedDropdownMenuBox(
                expanded = farmExpanded,
                onExpandedChange = { farmExpanded = !farmExpanded },
                modifier = Modifier.weight(1.25f)
            ) {
                OutlinedTextField(
                    value = selectedFarm.nome,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Fazenda", maxLines = 1, softWrap = false) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(farmExpanded) },
                    singleLine = true,
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = farmExpanded,
                    onDismissRequest = { farmExpanded = false }
                ) {
                    farms.forEach { farm ->
                        DropdownMenuItem(
                            text = { Text(farm.nome) },
                            onClick = {
                                onSelectFarm(farm.id)
                                farmExpanded = false
                            }
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                OutlinedTextField(
                    value = filters.periodLabel,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Colheita", maxLines = 1, softWrap = false) },
                    leadingIcon = { Icon(Icons.Default.CalendarMonth, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable { showPeriodDialog = true }
                )
            }
        }

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = filters.basis == ProductionBasis.NET_HEALTHY_NFS,
                onClick = { onSelectBasis(ProductionBasis.NET_HEALTHY_NFS) },
                shape = SegmentedButtonDefaults.itemShape(0, 2)
            ) {
                Text("Só Cacau Bom", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            SegmentedButton(
                selected = filters.basis == ProductionBasis.GROSS_TOTAL_NFT,
                onClick = { onSelectBasis(ProductionBasis.GROSS_TOTAL_NFT) },
                shape = SegmentedButtonDefaults.itemShape(1, 2)
            ) {
                Text("Tudo no Pé", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        Text(
            text = if (filters.basis == ProductionBasis.GROSS_TOTAL_NFT) {
                "Contando todos os frutos da árvore (sadios + doentes)"
            } else {
                "Contando apenas frutos sadios (pronto p/ colheita e venda)"
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (report == null || report.rows.isEmpty()) {
            SolarCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Sem amostragens concluídas neste mês",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Conclua pelo menos 1 avaliação em ${selectedFarm.nome} (ou mude o mês) para ver o resumo da safra.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            val f = report.footer
            val netArrobas = f.totalLiquidaArrobas
            val grossArrobas = f.totalBrutaArrobas.coerceAtLeast(netArrobas)
            val lossArrobas = f.totalPerdaArrobas
            val healthySharePct = if (grossArrobas > 0.0) {
                ((netArrobas / grossArrobas) * 100.0).coerceIn(0.0, 100.0)
            } else {
                100.0
            }

            HarvestHeroScoreboardCard(
                basis = report.basis,
                displayedArrobas = f.totalProducaoExibidaArrobas,
                lossArrobas = lossArrobas,
                lossPct = f.perdasPonderadasPct,
                productivityPorHa = f.produtividadeConsolidadaPorHa,
                evaluatedPlots = f.totalPlotsEvaluated,
                activePlots = f.totalActivePlotsInFarm,
                healthySharePct = healthySharePct,
                ptBr = ptBr
            )

            PlotsHealthAndActionCard(
                farmId = report.farm.id,
                rows = report.rows,
                lossArrobas = lossArrobas,
                lossPct = f.perdasPonderadasPct,
                healthyFruits = f.totalHealthyFruits,
                podridaoFruits = f.totalPodridaoPardaFruits,
                vassouraFruits = f.totalVassouraBruxaFruits,
                moniliaseFruits = f.totalMoniliaseFruits,
                moniliasePlotNames = f.moniliaseAlertPlotNames,
                onOpenPlotHistory = onOpenPlotHistory,
                ptBr = ptBr
            )

            SimpleSaleEstimatorCard(
                pricePerArrobaText = pricePerArrobaText,
                onPriceChange = { raw ->
                    pricePerArrobaText = raw.filter { it.isDigit() || it == ',' || it == '.' }
                },
                netArrobas = netArrobas,
                lossArrobas = lossArrobas,
                currencyFmt = currencyFmt
            )

            Button(
                onClick = onShareWhatsApp,
                enabled = !isGeneratingPdf,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Icon(Icons.Default.Share, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isGeneratingPdf) "Gerando PDF..." else "Enviar Relatório PDF no WhatsApp")
            }

            OutlinedButton(
                onClick = onShareGenericPdf,
                enabled = !isGeneratingPdf,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Salvar / Outros Apps")
            }

            Text(
                text = PdfReportGenerator.DISCLAIMER_TEXT,
                style = MaterialTheme.typography.labelSmall,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (showPeriodDialog) {
        PeriodPickerDialog(
            currentPeriodLabel = filters.periodLabel,
            onDismiss = { showPeriodDialog = false },
            onSelectPeriod = { start, end, label ->
                onSelectPeriod(start, end, label)
                showPeriodDialog = false
            }
        )
    }
}
