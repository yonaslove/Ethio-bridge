package et.ethiobridge.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import et.ethiobridge.app.data.model.Listing
import et.ethiobridge.app.data.model.ListingType
import et.ethiobridge.app.ui.theme.*

@Composable
fun ListingCard(
    listing: Listing,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pillarColor = when (listing.listingType) {
        ListingType.JOB -> PillarEmploymentColor
        ListingType.FREELANCE_PROJECT -> PillarFreelanceColor
        ListingType.LOCAL_SERVICE_REQUEST -> PillarLocalTradesColor
    }

    val pillarLabel = when (listing.listingType) {
        ListingType.JOB -> "Full-Time Job"
        ListingType.FREELANCE_PROJECT -> "Freelance Gig"
        ListingType.LOCAL_SERVICE_REQUEST -> "Local Trade"
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, WarmTaupe.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            // Pillar indicator stripe
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(pillarColor)
            )

            Column(
                modifier = Modifier
                    .padding(14.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(pillarColor.copy(alpha = 0.12f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = pillarLabel,
                            color = pillarColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (listing.budgetMax != null) {
                        Text(
                            text = "ETB %,.0f".format(listing.budgetMax),
                            style = MaterialTheme.typography.titleMedium,
                            color = JewelCyan
                        )
                    } else {
                        Text(
                            text = "Negotiable",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateSteelBlue
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = listing.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = DeepCharcoal,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = listing.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateSteelBlue,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Skills row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listing.skills.take(3).forEach { skill ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(AlabasterBackground)
                                .border(1.dp, WarmTaupe.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = skill.skillName ?: "Skill #${skill.skillId}",
                                fontSize = 11.sp,
                                color = DeepCharcoal
                            )
                        }
                    }
                }
            }
        }
    }
}
