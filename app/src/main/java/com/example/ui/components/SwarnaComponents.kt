package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.FormatUtils
import com.example.data.model.PosterTheme
import com.example.data.model.ShopSettings
import com.example.ui.theme.DisplaySerifFamily
import com.example.ui.theme.NumericMonoFamily

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    action: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (action != null) {
            Spacer(modifier = Modifier.width(8.dp))
            action()
        }
    }
}

@Composable
fun StatKpiCard(
    label: String,
    value: String,
    caption: String,
    icon: ImageVector,
    accentColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(containerColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = NumericMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = caption,
                style = MaterialTheme.typography.bodySmall,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = containerColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = contentColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun EmptyLedgerCard(
    icon: ImageVector,
    title: String,
    description: String,
    action: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (action != null) {
                Spacer(modifier = Modifier.height(16.dp))
                action()
            }
        }
    }
}

private data class PosterUiColors(
    val bgTop: Color,
    val bgBottom: Color,
    val cardBg: Color,
    val borderGold: Color,
    val titleGold: Color,
    val primaryText: Color,
    val mutedText: Color,
    val pillBg: Color,
    val pillText: Color
)

private fun posterUiColorsFor(theme: PosterTheme): PosterUiColors = when (theme) {
    PosterTheme.ROYAL_MAROON -> PosterUiColors(
        bgTop = Color(0xFF4D0F1E),
        bgBottom = Color(0xFF1D070C),
        cardBg = Color(0xFF2F0B14),
        borderGold = Color(0xFFE5BE67),
        titleGold = Color(0xFFF5D98E),
        primaryText = Color(0xFFFFF9EF),
        mutedText = Color(0xFFDFC7B8),
        pillBg = Color(0xFFC9962D),
        pillText = Color(0xFF240A0F)
    )
    PosterTheme.EMERALD_GOLD -> PosterUiColors(
        bgTop = Color(0xFF0D473A),
        bgBottom = Color(0xFF06221C),
        cardBg = Color(0xFF0B352B),
        borderGold = Color(0xFFE4C16F),
        titleGold = Color(0xFFF4DA92),
        primaryText = Color(0xFFF6FBF9),
        mutedText = Color(0xFFB9D9CF),
        pillBg = Color(0xFFD5A946),
        pillText = Color(0xFF07221B)
    )
    PosterTheme.IVORY_HERITAGE -> PosterUiColors(
        bgTop = Color(0xFFFCF8F0),
        bgBottom = Color(0xFFEFE4D1),
        cardBg = Color(0xFFFFFFFF),
        borderGold = Color(0xFFA87314),
        titleGold = Color(0xFF5B1424),
        primaryText = Color(0xFF1F1714),
        mutedText = Color(0xFF6B5B51),
        pillBg = Color(0xFF5B1424),
        pillText = Color(0xFFFBE8B8)
    )
    PosterTheme.OBSIDIAN_LUXE -> PosterUiColors(
        bgTop = Color(0xFF1C191F),
        bgBottom = Color(0xFF0B0A0D),
        cardBg = Color(0xFF262229),
        borderGold = Color(0xFFE6C068),
        titleGold = Color(0xFFF6DC93),
        primaryText = Color(0xFFFAF6F0),
        mutedText = Color(0xFFBEB3A9),
        pillBg = Color(0xFFE6C068),
        pillText = Color(0xFF18141A)
    )
}

@Composable
fun RatePosterPreviewCard(
    settings: ShopSettings,
    modifier: Modifier = Modifier
) {
    val palette = posterUiColorsFor(settings.resolvedPosterTheme())
    val rows = buildList {
        if (settings.show24k) {
            add(
                Triple(
                    "24K GOLD (99.9%)",
                    "${FormatUtils.inr(settings.gold24kPer10g)} / 10g",
                    "${FormatUtils.inr(settings.gold24kPer10g / 10.0)} / 1g"
                )
            )
        }
        if (settings.show22k) {
            add(
                Triple(
                    "22K GOLD (916)",
                    "${FormatUtils.inr(settings.gold22kPer10g())} / 10g",
                    "${FormatUtils.inr(settings.gold22kPer10g() / 10.0)} / 1g"
                )
            )
        }
        if (settings.show20k) {
            add(
                Triple(
                    "20K GOLD (833)",
                    "${FormatUtils.inr(settings.gold20kPer10g())} / 10g",
                    "${FormatUtils.inr(settings.gold20kPer10g() / 10.0)} / 1g"
                )
            )
        }
        if (settings.show18k) {
            add(
                Triple(
                    "18K GOLD (750)",
                    "${FormatUtils.inr(settings.gold18kPer10g())} / 10g",
                    "${FormatUtils.inr(settings.gold18kPer10g() / 10.0)} / 1g"
                )
            )
        }
        if (settings.show14k) {
            add(
                Triple(
                    "14K GOLD (585)",
                    "${FormatUtils.inr(settings.gold14kPer10g())} / 10g",
                    "${FormatUtils.inr(settings.gold14kPer10g() / 10.0)} / 1g"
                )
            )
        }
        if (settings.showSilver) {
            add(
                Triple(
                    "SILVER 999 FINE",
                    "${FormatUtils.inr(settings.silver999PerKg)} / kg",
                    "${FormatUtils.inr(settings.silver999Per10g())} / 10g"
                )
            )
            add(
                Triple(
                    "SILVER 925 STERLING",
                    "${FormatUtils.inr(settings.silver925PerKg())} / kg",
                    "${FormatUtils.inr(settings.silver925Per10g())} / 10g"
                )
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(palette.bgTop, palette.bgBottom)))
            .border(2.dp, palette.borderGold, RoundedCornerShape(22.dp))
            .padding(8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, palette.borderGold.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = settings.posterHeadline.ifBlank { "TODAY'S LIVE GOLD & SILVER RATES" }.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 1.6.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = palette.borderGold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = settings.shopName,
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontFamily = DisplaySerifFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = palette.titleGold,
                textAlign = TextAlign.Center
            )
            if (settings.tagline.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = settings.tagline,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedText,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = palette.pillBg
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (settings.showHallmarkBadge) {
                        Icon(
                            imageVector = Icons.Filled.Verified,
                            contentDescription = "Hallmark Certified",
                            tint = palette.pillText,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                    }
                    Text(
                        text = buildString {
                            append(FormatUtils.dateShort(System.currentTimeMillis()))
                            if (settings.showHallmarkBadge) append("  •  BIS 916 HALLMARKED")
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.pillText
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            rows.forEach { (metalTitle, primaryRate, subRate) ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = palette.cardBg,
                    border = BorderStroke(0.8.dp, palette.borderGold.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = metalTitle,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.titleGold
                            )
                            Text(
                                text = subRate,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = NumericMonoFamily),
                                color = palette.mutedText
                            )
                        }
                        Text(
                            text = primaryRate,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = NumericMonoFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = palette.primaryText
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = palette.borderGold.copy(alpha = 0.35f))
            Spacer(modifier = Modifier.height(10.dp))

            if (settings.showGstNote || settings.showMakingNote) {
                Text(
                    text = settings.posterFooterNote.ifBlank {
                        "GST ${settings.defaultGstPercent}% & making charges extra as applicable."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedText,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
            }

            val contact = listOf(
                settings.phone,
                settings.gstin.takeIf { it.isNotBlank() }?.let { "GSTIN: $it" }
            ).filterNotNull().filter { it.isNotBlank() }.joinToString("  •  ")

            if (contact.isNotBlank()) {
                Text(
                    text = contact,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.titleGold,
                    textAlign = TextAlign.Center
                )
            }
            if (settings.address.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = settings.address,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.primaryText.copy(alpha = 0.88f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
