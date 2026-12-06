package io.appfactory.stitchtally.ui.screens.subscription

import android.content.Intent
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.stitchtally.R
import io.appfactory.stitchtally.platform.AppTier
import io.appfactory.stitchtally.platform.DistributionInfo
import io.appfactory.stitchtally.ui.components.ProBadgePill
import io.appfactory.stitchtally.ui.theme.TabularMetricStyle

private enum class BillingPlanOption(
    @StringRes val titleRes: Int,
    val price: String,
    @StringRes val cadenceRes: Int,
    @StringRes val badgeRes: Int?,
) {
    MONTHLY(R.string.sub_plan_monthly_title, "$2.99", R.string.sub_plan_monthly_cadence, null),
    YEARLY(R.string.sub_plan_yearly_title, "$19.99", R.string.sub_plan_yearly_cadence, R.string.sub_plan_yearly_badge),
    LIFETIME(
        R.string.sub_plan_lifetime_title,
        "$39.99",
        R.string.sub_plan_lifetime_cadence,
        R.string.sub_plan_lifetime_badge,
    ),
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
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.auth_back_cd))
        }
        Text(
            text = stringResource(R.string.sub_top_title),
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
                    text = stringResource(if (isPro) R.string.sub_pro_name else R.string.sub_free_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = contentColor,
                )
                ProBadgePill(
                    stringResource(if (isPro) R.string.sub_badge_active else R.string.sub_badge_free_tier),
                )
            }
            val subtitleRes =
                when {
                    isPro && isBillingLive -> R.string.sub_subtitle_pro_live
                    isPro -> R.string.sub_subtitle_pro_preview
                    DistributionInfo.IS_FOSS -> R.string.sub_subtitle_free_foss
                    else -> R.string.sub_subtitle_free_play
                }
            Text(text = stringResource(subtitleRes), style = MaterialTheme.typography.bodySmall, color = contentColor)
        }
    }
}

@Composable
private fun PricingOptionsSection(selected: BillingPlanOption, onSelect: (BillingPlanOption) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.sub_choose_plan), style = MaterialTheme.typography.titleMedium)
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
                    val titleColor =
                        if (isSelected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    val subtitleColor =
                        if (isSelected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    val priceColor =
                        if (isSelected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(option.titleRes),
                                style = MaterialTheme.typography.titleMedium,
                                color = titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            option.badgeRes?.let { ProBadgePill(stringResource(it)) }
                        }
                        Text(
                            text = stringResource(option.cadenceRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = subtitleColor,
                        )
                    }
                    Text(
                        text = option.price,
                        style = TabularMetricStyle,
                        color = priceColor,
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
            Text(stringResource(R.string.sub_free_forever_title), style = MaterialTheme.typography.titleMedium)
            FreeFeatureBullet(stringResource(R.string.sub_free_b1))
            FreeFeatureBullet(stringResource(R.string.sub_free_b2))
            FreeFeatureBullet(stringResource(R.string.sub_free_b3))
            FreeFeatureBullet(stringResource(R.string.sub_free_b4))
            HorizontalDivider()
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(18.dp),
                )
                Text(stringResource(R.string.sub_pro_unlocked_title), style = MaterialTheme.typography.titleMedium)
            }
            ProFeatureBullet(stringResource(R.string.sub_pro_b1))
            ProFeatureBullet(stringResource(R.string.sub_pro_b2))
            ProFeatureBullet(stringResource(R.string.sub_pro_b3))
            ProFeatureBullet(stringResource(R.string.sub_pro_b4))
            ProFeatureBullet(stringResource(R.string.sub_pro_b5))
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
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("btn_subscription_upgrade"),
            ) {
                val selectedTitle = stringResource(selectedPlan.titleRes)
                val cta =
                    when {
                        isBillingLive ->
                            stringResource(R.string.sub_cta_upgrade_live, selectedTitle, selectedPlan.price)
                        DistributionInfo.IS_FOSS -> stringResource(R.string.sub_cta_unlock_foss)
                        else -> stringResource(R.string.sub_cta_unlock_preview, selectedTitle)
                    }
                Text(cta, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            }
            if (!isBillingLive && !DistributionInfo.IS_FOSS) {
                Text(
                    text = stringResource(R.string.sub_preview_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            OutlinedButton(
                onClick = onSwitchToFree,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_subscription_downgrade"),
            ) {
                Text(
                    stringResource(R.string.sub_switch_free),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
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
                    Text(stringResource(R.string.action_restore), maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                    Text(stringResource(R.string.sub_manage_sub), maxLines = 1, overflow = TextOverflow.Ellipsis)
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
            Text(stringResource(R.string.sub_privacy_policy), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text("·", color = MaterialTheme.colorScheme.outline)
        TextButton(onClick = onOpenTerms, modifier = Modifier.testTag("btn_sub_terms")) {
            Text(stringResource(R.string.sub_terms_of_service), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
