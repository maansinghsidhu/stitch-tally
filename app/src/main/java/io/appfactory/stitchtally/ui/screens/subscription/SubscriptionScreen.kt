package io.appfactory.stitchtally.ui.screens.subscription

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.stitchtally.platform.AppTier
import io.appfactory.stitchtally.platform.DistributionInfo
import io.appfactory.stitchtally.ui.components.ProBadgePill
import io.appfactory.stitchtally.ui.theme.TabularMetricStyle

private enum class BillingPlanOption(val title: String, val price: String, val cadence: String, val badge: String?) {
    MONTHLY("Monthly Atelier", "$2.99", "per month · cancel anytime", null),
    YEARLY("Annual Pattern Book", "$19.99", "per year · $1.67 / mo", "Save 44%"),
    LIFETIME("Lifetime Maker Pass", "$39.99", "one-time purchase · yours forever", "Best Value"),
}

@Composable
fun SubscriptionScreen(
    tier: AppTier,
    isBillingLive: Boolean,
    onTogglePro: (Boolean) -> Unit,
    onRestorePurchases: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var selectedPlan by rememberSaveable { mutableStateOf(BillingPlanOption.YEARLY) }
    val isPro = tier == AppTier.PRO

    Surface(color = MaterialTheme.colorScheme.background, modifier = modifier.fillMaxSize()) {
        Column(
            modifier =
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SubscriptionTopBar(onBack = onBack)
            CurrentPlanCard(isPro = isPro, isBillingLive = isBillingLive)
            if (!DistributionInfo.IS_FOSS) {
                PricingOptionsSection(
                    selected = selectedPlan,
                    onSelect = { selectedPlan = it },
                )
            }
            FeatureComparisonCard()
            SubscriptionActionsSection(
                isPro = isPro,
                isBillingLive = isBillingLive,
                selectedPlan = selectedPlan,
                onActivatePreview = { onTogglePro(true) },
                onSwitchToFree = { onTogglePro(false) },
                onRestorePurchases = onRestorePurchases,
                onManagePlaySub = {
                    val intent =
                        Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("https://play.google.com/store/account/subscriptions"),
                        )
                    runCatching { context.startActivity(intent) }
                },
            )
            LegalFooterLinks(onOpenPrivacy = onOpenPrivacy, onOpenTerms = onOpenTerms)
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SubscriptionTopBar(onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("btn_subscription_back")) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Settings")
        }
        Text(
            text = "StitchTally Plans",
            style = MaterialTheme.typography.headlineSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CurrentPlanCard(isPro: Boolean, isBillingLive: Boolean) {
    val container =
        if (isPro) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow
    val contentColor =
        if (isPro) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
    Card(
        colors = CardDefaults.cardColors(containerColor = container),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth().testTag("card_current_plan"),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isPro) "StitchTally Pro" else "StitchTally Free",
                    style = MaterialTheme.typography.titleLarge,
                    color = contentColor,
                )
                ProBadgePill(if (isPro) "ACTIVE" else "FREE TIER")
            }
            val subtitle =
                when {
                    isPro && isBillingLive -> "Full access to Yarn Stash, Row Milestones, PDF Cards & AI Helper."
                    isPro -> "All Pro Atelier tools are active on this device."
                    DistributionInfo.IS_FOSS ->
                        "Open-source edition with unlimited counters. Unlock Pro Atelier tools anytime."
                    else ->
                        "Free forever for counting, repeats, spacing & gauge tools. Upgrade anytime for Pro Atelier."
                }
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = contentColor)
        }
    }
}

@Composable
private fun PricingOptionsSection(selected: BillingPlanOption, onSelect: (BillingPlanOption) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Choose Your Plan", style = MaterialTheme.typography.titleMedium)
        BillingPlanOption.entries.forEach { option ->
            val isSelected = option == selected
            Card(
                onClick = { onSelect(option) },
                colors =
                CardDefaults.cardColors(
                    containerColor =
                    if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                ),
                border =
                if (isSelected) {
                    BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                } else {
                    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                },
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth().testTag("plan_option_${option.name.lowercase()}"),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = option.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            option.badge?.let { ProBadgePill(it) }
                        }
                        Text(
                            text = option.cadence,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = option.price,
                        style = TabularMetricStyle,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun FeatureComparisonCard() {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Included in Free Forever", style = MaterialTheme.typography.titleMedium)
            FreeFeatureBullet("Unlimited knitting & crochet projects with Tactile Stitch-Tap Ring")
            FreeFeatureBullet("Linked cable & raglan repeat counters with auto-wrap & Undo")
            FreeFeatureBullet("Even Increase/Decrease Spacing Calculator & Gauge Swatch Converter")
            FreeFeatureBullet("Glance Home Screen Widget, volume-key hands-free mode & JSON backup")
            HorizontalDivider()
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(18.dp),
                )
                Text("Unlocked with StitchTally Pro", style = MaterialTheme.typography.titleMedium)
            }
            ProFeatureBullet("Row-by-Row Pattern Milestones with automatic banner & haptic alerts")
            ProFeatureBullet("Offline Yarn Stash & Dye-Lot Vault with skein allocation")
            ProFeatureBullet("Yarn Substitution & Grist (m/100g) Yardage Estimator")
            ProFeatureBullet("Printable Atelier Project Card PDF export")
            ProFeatureBullet("AI Pattern & Yarn-Sub Helper (Gemini on Play / Offline Engine on FOSS)")
        }
    }
}

@Composable
private fun FreeFeatureBullet(text: String) {
    FeatureRow(text = text, tint = MaterialTheme.colorScheme.secondary)
}

@Composable
private fun ProFeatureBullet(text: String) {
    FeatureRow(text = text, tint = MaterialTheme.colorScheme.primary)
}

@Composable
private fun FeatureRow(text: String, tint: androidx.compose.ui.graphics.Color) {
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.padding(top = 2.dp).size(16.dp),
        )
        Text(text = text, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun SubscriptionActionsSection(
    isPro: Boolean,
    isBillingLive: Boolean,
    selectedPlan: BillingPlanOption,
    onActivatePreview: () -> Unit,
    onSwitchToFree: () -> Unit,
    onRestorePurchases: () -> Unit,
    onManagePlaySub: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!isPro) {
            Button(
                onClick = onActivatePreview,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("btn_subscription_upgrade"),
            ) {
                val cta =
                    when {
                        isBillingLive -> "Upgrade · ${selectedPlan.title} (${selectedPlan.price})"
                        DistributionInfo.IS_FOSS -> "Unlock Pro Atelier Tools"
                        else -> "Unlock ${selectedPlan.title} (Preview)"
                    }
                Text(cta, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (!isBillingLive && !DistributionInfo.IS_FOSS) {
                Text(
                    text =
                    "Store billing activates at public Play launch. Unlock now to preview every Pro tool locally.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            OutlinedButton(
                onClick = onSwitchToFree,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_subscription_downgrade"),
            ) {
                Text("Switch Back to Free Plan", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        if (!DistributionInfo.IS_FOSS) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onRestorePurchases,
                    modifier = Modifier.weight(1f).testTag("btn_restore_purchases"),
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Restore", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onManagePlaySub,
                    modifier = Modifier.weight(1f).testTag("btn_manage_subscription"),
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Manage Sub", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun LegalFooterLinks(onOpenPrivacy: () -> Unit, onOpenTerms: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(onClick = onOpenPrivacy, modifier = Modifier.testTag("btn_sub_privacy")) {
            Text("Privacy Policy", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text("·", color = MaterialTheme.colorScheme.outline)
        TextButton(onClick = onOpenTerms, modifier = Modifier.testTag("btn_sub_terms")) {
            Text("Terms of Service", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
