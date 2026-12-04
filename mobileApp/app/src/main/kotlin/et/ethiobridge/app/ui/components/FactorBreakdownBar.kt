package et.ethiobridge.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import et.ethiobridge.app.data.model.Factor
import et.ethiobridge.app.ui.theme.*

@Composable
fun FactorBreakdownCard(
    factors: List<Factor>,
    score: Double,
    modifier: Modifier = Modifier
) {
    val scorePercent = (score * 100).toInt()

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = AlabasterBackground),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Explainable Factor Attribution",
                    style = MaterialTheme.typography.titleMedium,
                    color = DeepCharcoal
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(JewelCyan)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "$scorePercent% AI Fit",
                        color = SurfaceWhite,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            factors.forEach { factor ->
                val contributionPercent = (factor.contribution.coerceIn(0.0, 1.0)).toFloat()
                val animatedProgress by animateFloatAsState(
                    targetValue = contributionPercent,
                    label = "factorProgress"
                )

                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = factor.name.replace(".", " ").uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateSteelBlue,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${(factor.weight * 100).toInt()}% weight",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateSteelBlue
                        )
                    }

                    Text(
                        text = factor.detail,
                        style = MaterialTheme.typography.bodyMedium,
                        color = DeepCharcoal,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(MistyRose)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(fraction = animatedProgress)
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    when {
                                        contributionPercent >= 0.4f -> JewelCyan
                                        contributionPercent >= 0.2f -> SlateSteelBlue
                                        else -> WarmTaupe
                                    }
                                )
                        )
                    }
                }
            }
        }
    }
}
